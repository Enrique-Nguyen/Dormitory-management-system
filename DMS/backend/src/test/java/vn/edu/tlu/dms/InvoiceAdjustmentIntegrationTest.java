package vn.edu.tlu.dms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.tlu.dms.billing.api.InvoiceDtos;
import vn.edu.tlu.dms.billing.service.InvoiceService;
import vn.edu.tlu.dms.common.constants.DmsConstants.ApiField;
import vn.edu.tlu.dms.common.constants.DmsConstants.ApplicationStatus;
import vn.edu.tlu.dms.common.constants.DmsConstants.AuditAction;
import vn.edu.tlu.dms.common.constants.DmsConstants.BusinessAction;
import vn.edu.tlu.dms.common.constants.DmsConstants.EntityType;
import vn.edu.tlu.dms.common.constants.DmsConstants.ErrorCode;
import vn.edu.tlu.dms.common.constants.DmsConstants.InvoiceSource;
import vn.edu.tlu.dms.common.constants.DmsConstants.InvoiceStatus;
import vn.edu.tlu.dms.common.constants.DmsConstants.InvoiceType;
import vn.edu.tlu.dms.common.constants.DmsConstants.Permission;
import vn.edu.tlu.dms.common.constants.DmsConstants.RegistrationKind;
import vn.edu.tlu.dms.common.constants.DmsConstants.Role;
import vn.edu.tlu.dms.common.constants.DmsConstants.SemesterType;
import vn.edu.tlu.dms.common.exception.BusinessException;
import vn.edu.tlu.dms.common.security.Actor;
import vn.edu.tlu.dms.common.security.CurrentUser;
import vn.edu.tlu.dms.common.service.RolePermissionService;
import vn.edu.tlu.dms.support.FutureSemesterFixture;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** FR-BIL-12: điều chỉnh sau thanh toán bằng dòng ADJUSTMENT ở hóa đơn phát hành chưa thanh toán. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class InvoiceAdjustmentIntegrationTest {

    @Autowired InvoiceService invoices;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager entityManager;
    @MockitoBean CurrentUser currentUser;
    @MockitoBean RolePermissionService rolePermissions;

    private String suffix;
    private Long unit;
    private Long otherUnit;
    private Long staffId;
    private Long studentId;
    private Long otherStudentId;
    private Long paidInvoice;
    private Long unpaidInvoice;
    private Long roomId;
    private final LocalDate dueDate = LocalDate.now().plusDays(30);

    @BeforeEach
    void setUp() {
        suffix = UUID.randomUUID().toString().substring(0, 8);
        unit = insertUnit("K");
        otherUnit = insertUnit("N");
        staffId = insertUser("staff", Role.STAFF, unit);
        studentId = insertStudent("sv1");
        otherStudentId = insertStudent("sv2");
        var first = FutureSemesterFixture.create(jdbc, SemesterType.HK1, "A " + suffix, 30);
        var second = FutureSemesterFixture.create(jdbc, SemesterType.HK2, "B " + suffix, 30);
        insertApplication(studentId, first.id(), unit);
        insertApplication(studentId, second.id(), unit);
        insertApplication(otherStudentId, first.id(), unit);
        paidInvoice = insertRoomFee(studentId, first.id(), 1_000_000L, true, InvoiceSource.ISSUED);
        unpaidInvoice = insertRoomFee(studentId, second.id(), 1_000_000L, false, InvoiceSource.ISSUED);
        when(rolePermissions.getGrantedPermissions(anyString()))
                .thenReturn(List.of(Permission.INVOICE_READ, Permission.INVOICE_UPDATE));
        asStaff(unit, false);
    }

    @Test
    void negativeAdjustmentReducesTotalAndKeepsPaidInvoiceUntouched() {
        long auditBefore = auditCount();
        var result =
                invoices.addAdjustment(
                        unpaidInvoice,
                        new InvoiceDtos.Adjustment(paidInvoice, -300_000L, "  Hoàn chênh giá phòng  "));

        assertThat(result.totalAmount()).isEqualTo(700_000L);
        assertThat(result.items())
                .anySatisfy(
                        item -> {
                            assertThat(item.itemType()).isEqualTo(InvoiceType.ADJUSTMENT_ITEM);
                            assertThat(item.amount()).isEqualTo(-300_000L);
                            assertThat(item.note()).isEqualTo("Hoàn chênh giá phòng");
                        });
        assertThat(jdbc.queryForObject(
                        "SELECT adjusts_invoice_id FROM invoice_item WHERE invoice_id=? AND item_type=?",
                        Long.class,
                        unpaidInvoice,
                        InvoiceType.ADJUSTMENT_ITEM))
                .isEqualTo(paidInvoice);
        assertThat(total(paidInvoice)).isEqualTo(1_000_000L);
        assertThat(status(paidInvoice)).isEqualTo(InvoiceStatus.PAID);
        assertThat(auditCount()).isEqualTo(auditBefore + 1);
        assertThat(jdbc.queryForObject(
                        "SELECT action FROM audit_log WHERE entity_type=? AND entity_id=? ORDER BY id DESC LIMIT 1",
                        String.class,
                        EntityType.INVOICE,
                        unpaidInvoice))
                .isEqualTo(AuditAction.INVOICE_ADJUST);
    }

    @Test
    void positiveAdjustmentIncreasesTotal() {
        var result =
                invoices.addAdjustment(
                        unpaidInvoice, new InvoiceDtos.Adjustment(paidInvoice, 50_000L, "Thu bù"));

        assertThat(result.totalAmount()).isEqualTo(1_050_000L);
    }

    @Test
    void detailOffersAdjustmentOnlyWhenThereIsPaidInvoiceToAdjust() {
        var detail = invoices.getInvoiceById(unpaidInvoice);
        assertThat(detail.allowedActions()).contains(BusinessAction.ADD_ADJUSTMENT);
        assertThat(detail.adjustableInvoices())
                .singleElement()
                .satisfies(candidate -> assertThat(candidate.id()).isEqualTo(paidInvoice));

        jdbc.update("DELETE FROM invoice WHERE id=?", paidInvoice);
        var without = invoices.getInvoiceById(unpaidInvoice);
        assertThat(without.allowedActions()).doesNotContain(BusinessAction.ADD_ADJUSTMENT);
        assertThat(without.adjustableInvoices()).isNull();
    }

    @Test
    void negativeResultIsRejectedWithTotalAfterAndNothingIsWritten() {
        long auditBefore = auditCount();

        assertThatThrownBy(
                        () ->
                                invoices.addAdjustment(
                                        unpaidInvoice,
                                        new InvoiceDtos.Adjustment(paidInvoice, -1_000_001L, "Quá tay")))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        error -> {
                            assertThat(error.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
                            assertThat(error.getErrorCode()).isEqualTo(ErrorCode.ADJUSTMENT_INVALID);
                            assertThat(error.getDetails().get(ApiField.TOTAL_AFTER)).isEqualTo(-1L);
                        });

        assertThat(total(unpaidInvoice)).isEqualTo(1_000_000L);
        assertThat(itemCount(unpaidInvoice)).isZero();
        assertThat(auditCount()).isEqualTo(auditBefore);
    }

    @Test
    void zeroAmountOrBlankReasonIsValidationError() {
        assertStatus(
                () -> invoices.addAdjustment(unpaidInvoice, new InvoiceDtos.Adjustment(paidInvoice, 0L, "x")),
                HttpStatus.BAD_REQUEST);
        assertStatus(
                () -> invoices.addAdjustment(unpaidInvoice, new InvoiceDtos.Adjustment(paidInvoice, 10L, "   ")),
                HttpStatus.BAD_REQUEST);
        assertThat(itemCount(unpaidInvoice)).isZero();
    }

    @Test
    void onlyPaidInvoiceOfSameOwnerCanBeAdjusted() {
        Long otherPaid =
                insertRoomFee(
                        otherStudentId,
                        jdbc.queryForObject("SELECT semester_id FROM invoice WHERE id=?", Long.class, paidInvoice),
                        500_000L,
                        true,
                        InvoiceSource.ISSUED);
        var summerC = FutureSemesterFixture.create(jdbc, SemesterType.SUMMER, "C " + suffix, 30);
        insertApplication(studentId, summerC.id(), unit);
        Long anotherUnpaid =
                insertRoomFee(
                        studentId,
                        summerC.id(),
                        400_000L,
                        false,
                        InvoiceSource.ISSUED);

        for (Long wrong : List.of(otherPaid, anotherUnpaid, unpaidInvoice)) {
            assertConflict(
                    () -> invoices.addAdjustment(unpaidInvoice, new InvoiceDtos.Adjustment(wrong, -10L, "Sai")),
                    ErrorCode.ADJUSTMENT_INVALID);
        }
        assertThat(itemCount(unpaidInvoice)).isZero();
    }

    @Test
    void paidOrManualTargetCannotReceiveAdjustment() {
        assertConflict(
                () -> invoices.addAdjustment(paidInvoice, new InvoiceDtos.Adjustment(paidInvoice, -10L, "Sai")),
                ErrorCode.ADJUSTMENT_INVALID);
        var summerD = FutureSemesterFixture.create(jdbc, SemesterType.SUMMER, "D " + suffix, 30);
        insertApplication(studentId, summerD.id(), unit);
        Long anotherPaid =
                insertRoomFee(
                        studentId,
                        summerD.id(),
                        200_000L,
                        true,
                        InvoiceSource.ISSUED);
        assertConflict(
                () -> invoices.addAdjustment(anotherPaid, new InvoiceDtos.Adjustment(paidInvoice, -10L, "Đã đóng")),
                ErrorCode.INVOICE_ALREADY_PAID);
        jdbc.update("UPDATE invoice SET creation_source=? WHERE id=?", InvoiceSource.MANUAL, unpaidInvoice);
        assertConflict(
                () -> invoices.addAdjustment(unpaidInvoice, new InvoiceDtos.Adjustment(paidInvoice, -10L, "Tạo tay")),
                ErrorCode.ADJUSTMENT_INVALID);
    }

    @Test
    void staffOfAnotherUnitGetsNotFoundEvenWithAggregateRead() {
        for (boolean crossUnit : new boolean[] {false, true}) {
            asStaff(otherUnit, crossUnit);
            assertStatus(
                    () -> invoices.addAdjustment(unpaidInvoice, new InvoiceDtos.Adjustment(paidInvoice, -10L, "Ngoài đơn vị")),
                    HttpStatus.NOT_FOUND);
        }
        assertThat(total(unpaidInvoice)).isEqualTo(1_000_000L);
        assertThat(itemCount(unpaidInvoice)).isZero();
    }

    @Test
    void permissionAndRoleAreChecked() {
        when(rolePermissions.getGrantedPermissions(anyString())).thenReturn(List.of(Permission.INVOICE_READ));
        assertStatus(
                () -> invoices.addAdjustment(unpaidInvoice, new InvoiceDtos.Adjustment(paidInvoice, -10L, "Thiếu quyền")),
                HttpStatus.FORBIDDEN);
        when(rolePermissions.getGrantedPermissions(anyString()))
                .thenReturn(List.of(Permission.INVOICE_READ, Permission.INVOICE_UPDATE));
        when(currentUser.get()).thenReturn(new Actor(studentId, Role.STUDENT, null, false, false));
        assertStatus(
                () -> invoices.addAdjustment(unpaidInvoice, new InvoiceDtos.Adjustment(paidInvoice, -10L, "Sinh viên")),
                HttpStatus.FORBIDDEN);
        assertThat(itemCount(unpaidInvoice)).isZero();
    }

    @Test
    void databaseKeepsTotalNonNegativeUnderTheConstraintMappedToAdjustmentInvalid() {
        assertThatThrownBy(() -> jdbc.update("UPDATE invoice SET total_amount = -1 WHERE id = ?", unpaidInvoice))
                .hasMessageContaining("invoice_total_amount_check");
    }

    @Test
    void adminCanAdjustAcrossUnits() {
        Long adminId = insertUser("admin", Role.ADMIN, null);
        when(currentUser.get()).thenReturn(new Actor(adminId, Role.ADMIN, null, false, false));

        var result =
                invoices.addAdjustment(
                        unpaidInvoice, new InvoiceDtos.Adjustment(paidInvoice, -1L, "Admin điều chỉnh"));

        assertThat(result.totalAmount()).isEqualTo(999_999L);
    }

    @Test
    void utilityInvoicesAreAdjustedWithinTheSameRoomOnly() {
        roomId = insertRoom(unit);
        Long otherRoom = insertRoom(unit);
        LocalDate month = LocalDate.now().withDayOfMonth(1);
        Long paid = insertUtility(roomId, month.minusMonths(1), 300_000L, true);
        Long unpaid = insertUtility(roomId, month, 200_000L, false);
        Long otherRoomPaid = insertUtility(otherRoom, month.minusMonths(1), 100_000L, true);

        assertConflict(
                () -> invoices.addAdjustment(unpaid, new InvoiceDtos.Adjustment(otherRoomPaid, 1_000L, "Khác phòng")),
                ErrorCode.ADJUSTMENT_INVALID);
        var result = invoices.addAdjustment(unpaid, new InvoiceDtos.Adjustment(paid, 25_000L, "Đọc sai chỉ số"));

        assertThat(result.totalAmount()).isEqualTo(225_000L);
    }

    private void assertStatus(Runnable action, HttpStatus status) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        error -> assertThat(error.getStatus()).isEqualTo(status.value()));
    }

    private void assertConflict(Runnable action, String errorCode) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        error -> {
                            assertThat(error.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
                            assertThat(error.getErrorCode()).isEqualTo(errorCode);
                        });
    }

    private void asStaff(Long unitId, boolean crossUnit) {
        when(currentUser.get()).thenReturn(new Actor(staffId, Role.STAFF, unitId, crossUnit, false));
    }

    private long total(Long id) {
        return jdbc.queryForObject("SELECT total_amount FROM invoice WHERE id=?", Long.class, id);
    }

    private String status(Long id) {
        return jdbc.queryForObject("SELECT status FROM invoice WHERE id=?", String.class, id);
    }

    private long itemCount(Long invoiceId) {
        return jdbc.queryForObject(
                "SELECT count(*) FROM invoice_item WHERE invoice_id=? AND item_type=?",
                Long.class,
                invoiceId,
                InvoiceType.ADJUSTMENT_ITEM);
    }

    private long auditCount() {
        entityManager.flush();
        return jdbc.queryForObject(
                "SELECT count(*) FROM audit_log WHERE entity_type=? AND action=?",
                Long.class,
                EntityType.INVOICE,
                AuditAction.INVOICE_ADJUST);
    }

    private Long insertUnit(String prefix) {
        return jdbc.queryForObject(
                "INSERT INTO management_unit(code, name) VALUES(?, ?) RETURNING id",
                Long.class,
                prefix + suffix,
                prefix + " " + suffix);
    }

    private Long insertUser(String prefix, String role, Long unitId) {
        return jdbc.queryForObject(
                "INSERT INTO app_user(username, role, management_unit_id, full_name, password_hash)"
                        + " VALUES(?, ?, ?, ?, 'hash') RETURNING id",
                Long.class,
                prefix + "_" + suffix,
                role,
                unitId,
                prefix);
    }

    private Long insertStudent(String prefix) {
        Long id = insertUser(prefix, Role.STUDENT, null);
        jdbc.update(
                "INSERT INTO student_profile(user_id, student_code, gender) VALUES(?, ?, 'M')",
                id,
                prefix + suffix);
        return id;
    }

    private void insertApplication(Long student, Long semester, Long unitId) {
        Long period =
                jdbc.queryForObject(
                        "INSERT INTO registration_period(semester_id, kind, name, open_at, close_at, created_by)"
                                + " VALUES(?, ?, ?, now(), now() + interval '1 day', ?) RETURNING id",
                        Long.class,
                        semester,
                        RegistrationKind.REGULAR,
                        "P " + UUID.randomUUID(),
                        staffId);
        jdbc.update(
                "INSERT INTO room_application(student_id, period_id, preferred_unit_id, status)"
                        + " VALUES(?, ?, ?, ?)",
                student,
                period,
                unitId,
                ApplicationStatus.ASSIGNED);
    }

    private Long insertRoomFee(Long student, Long semester, long amount, boolean paid, String source) {
        return jdbc.queryForObject(
                "INSERT INTO invoice(code, type, student_id, semester_id, total_amount, due_date, status,"
                        + " issued_by, creation_source, payment_method, paid_at, confirmed_by)"
                        + " VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id",
                Long.class,
                "HP" + UUID.randomUUID().toString().substring(0, 8),
                InvoiceType.ROOM_FEE,
                student,
                semester,
                amount,
                dueDate,
                paid ? InvoiceStatus.PAID : InvoiceStatus.UNPAID,
                staffId,
                source,
                paid ? "CASH" : null,
                paid ? java.sql.Timestamp.valueOf(java.time.LocalDateTime.now()) : null,
                paid ? staffId : null);
    }

    private Long insertRoom(Long unitId) {
        String code = UUID.randomUUID().toString().substring(0, 8);
        Long building =
                jdbc.queryForObject(
                        "INSERT INTO building(code, name, management_unit_id, deposit_amount)"
                                + " VALUES(?, ?, ?, 1000) RETURNING id",
                        Long.class,
                        code,
                        "Building " + code,
                        unitId);
        Long roomType =
                jdbc.queryForObject(
                        "INSERT INTO room_type(name, bed_count, price_main, price_summer)"
                                + " VALUES(?, 1, 100, 100) RETURNING id",
                        Long.class,
                        "Type " + code);
        jdbc.update(
                "INSERT INTO building_floor(building_id,floor,name) VALUES(?,1,'Tang 1') ON CONFLICT DO NOTHING",
                building);
        return jdbc.queryForObject(
                "INSERT INTO room(building_id, room_type_id, code, floor, gender)"
                        + " VALUES(?, ?, ?, 1, 'M') RETURNING id",
                Long.class,
                building,
                roomType,
                code);
    }

    private Long insertUtility(Long room, LocalDate month, long amount, boolean paid) {
        return jdbc.queryForObject(
                "INSERT INTO invoice(code, type, room_id, billing_month, total_amount, due_date, status,"
                        + " issued_by, creation_source, payment_method, paid_at, confirmed_by)"
                        + " VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id",
                Long.class,
                "DN" + UUID.randomUUID().toString().substring(0, 8),
                InvoiceType.UTILITY,
                room,
                month,
                amount,
                dueDate,
                paid ? InvoiceStatus.PAID : InvoiceStatus.UNPAID,
                staffId,
                InvoiceSource.ISSUED,
                paid ? "CASH" : null,
                paid ? java.sql.Timestamp.valueOf(java.time.LocalDateTime.now()) : null,
                paid ? staffId : null);
    }
}
