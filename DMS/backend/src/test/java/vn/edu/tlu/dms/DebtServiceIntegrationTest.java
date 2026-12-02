package vn.edu.tlu.dms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.tlu.dms.billing.api.DebtDtos;
import vn.edu.tlu.dms.billing.service.DebtService;
import vn.edu.tlu.dms.common.constants.DmsConstants.ApplicationStatus;
import vn.edu.tlu.dms.common.constants.DmsConstants.AssignmentKind;
import vn.edu.tlu.dms.common.constants.DmsConstants.ContractStatus;
import vn.edu.tlu.dms.common.constants.DmsConstants.DebtReport;
import vn.edu.tlu.dms.common.constants.DmsConstants.InvoiceSource;
import vn.edu.tlu.dms.common.constants.DmsConstants.InvoiceStatus;
import vn.edu.tlu.dms.common.constants.DmsConstants.InvoiceType;
import vn.edu.tlu.dms.common.constants.DmsConstants.Permission;
import vn.edu.tlu.dms.common.constants.DmsConstants.RegistrationKind;
import vn.edu.tlu.dms.common.constants.DmsConstants.Role;
import vn.edu.tlu.dms.common.constants.DmsConstants.SemesterType;
import vn.edu.tlu.dms.common.dto.SearchRequest;
import vn.edu.tlu.dms.common.exception.BusinessException;
import vn.edu.tlu.dms.common.security.Actor;
import vn.edu.tlu.dms.common.security.CurrentUser;
import vn.edu.tlu.dms.common.service.RolePermissionService;
import vn.edu.tlu.dms.support.FutureSemesterFixture;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** FR-BIL-11: công nợ theo sinh viên và theo phòng, phạm vi đơn vị và xuất .xlsx. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class DebtServiceIntegrationTest {

    @Autowired DebtService debts;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean CurrentUser currentUser;
    @MockitoBean RolePermissionService rolePermissions;

    private String suffix;
    private Long unitA;
    private Long unitB;
    private Long staffA;
    private Long staffB;
    private Long studentA;
    private Long studentB;
    private Long buildingA;
    private Long roomA;
    private Long roomB;
    private FutureSemesterFixture.Created semester;
    private FutureSemesterFixture.Created otherSemester;
    private final LocalDate today = LocalDate.now();

    @BeforeEach
    void setUp() {
        suffix = UUID.randomUUID().toString().substring(0, 8);
        unitA = insertUnit("A");
        unitB = insertUnit("B");
        staffA = insertUser("staffa", Role.STAFF, unitA);
        staffB = insertUser("staffb", Role.STAFF, unitB);
        studentA = insertStudent("sva");
        studentB = insertStudent("svb");
        semester = FutureSemesterFixture.create(jdbc, SemesterType.HK1, "S1 " + suffix, 30);
        otherSemester = FutureSemesterFixture.create(jdbc, SemesterType.HK2, "S2 " + suffix, 30);
        Long applicationA = insertApplication(studentA, semester.id(), unitA);
        Long applicationB = insertApplication(studentB, semester.id(), unitB);
        insertApplication(studentA, otherSemester.id(), unitA);

        // Sinh viên A: phí phòng quá hạn 500k, hợp đồng ACTIVE thiếu 400k cọc.
        insertRoomFee(studentA, semester.id(), 500_000L, today.minusDays(1));
        Long contractA = insertContract(studentA, applicationA, ContractStatus.ACTIVE);
        insertDeposit(contractA, "DEPOSIT", 600_000L);
        // Sinh viên B: phí phòng 300k còn hạn, hợp đồng EXPIRED có số dư âm 200k.
        insertRoomFee(studentB, semester.id(), 300_000L, today.plusDays(5));
        Long contractB = insertContract(studentB, applicationB, ContractStatus.EXPIRED);
        insertDeposit(contractB, "DEPOSIT", 100_000L);
        insertDeposit(contractB, "REFUND", -300_000L);

        buildingA = insertBuilding(unitA);
        roomA = insertRoom(buildingA);
        roomB = insertRoom(insertBuilding(unitB));
        LocalDate month = today.withDayOfMonth(1);
        insertUtility(roomA, month.minusMonths(1), 120_000L, today.minusDays(3));
        insertUtility(roomA, month, 80_000L, today.plusDays(7));
        insertUtility(roomB, month, 50_000L, today.plusDays(7));
        insertBedStay(studentA, contractA, roomA);

        when(rolePermissions.getGrantedPermissions(anyString()))
                .thenReturn(List.of(Permission.INVOICE_READ, Permission.DEPOSIT_READ));
        asStaff(staffA, unitA, false);
    }

    @Test
    void staffSeesOnlyStudentsOfOwnUnitWithRoomFeeAndDepositParts() {
        var page = debts.searchStudentsByPage(new SearchRequest());

        assertThat(page.totalElements()).isEqualTo(1);
        DebtDtos.StudentDebt row = page.content().get(0);
        assertThat(row.id()).isEqualTo(studentA);
        assertThat(row.unpaidRoomFee()).isEqualTo(500_000L);
        assertThat(row.unpaidInvoiceCount()).isEqualTo(1L);
        assertThat(row.overdue()).isTrue();
        assertThat(row.topupNeeded()).isEqualTo(400_000L);
        assertThat(row.depositDebt()).isZero();
        assertThat(row.totalDebt()).isEqualTo(900_000L);
    }

    @Test
    void depositDebtAfterMoveOutAndScopeOfOtherUnit() {
        asStaff(staffB, unitB, false);

        var page = debts.searchStudentsByPage(new SearchRequest());

        assertThat(page.totalElements()).isEqualTo(1);
        DebtDtos.StudentDebt row = page.content().get(0);
        assertThat(row.id()).isEqualTo(studentB);
        assertThat(row.overdue()).isFalse();
        assertThat(row.depositDebt()).isEqualTo(200_000L);
        assertThat(row.totalDebt()).isEqualTo(500_000L);
    }

    @Test
    void aggregateReadSeesEveryUnitOrderedByTotalDebt() {
        asStaff(staffA, unitA, true);

        var page = debts.searchStudentsByPage(new SearchRequest());

        assertThat(page.content()).extracting(DebtDtos.StudentDebt::id).containsSubsequence(studentA, studentB);
        assertThat(page.content()).extracting(DebtDtos.StudentDebt::totalDebt).isSortedAccordingTo(
                java.util.Comparator.reverseOrder());
    }

    @Test
    void filtersBySemesterContractStatusAndKeyword() {
        asStaff(staffA, unitA, true);

        var bySemester = searchStudents(request(semester.id(), null, null, null));
        assertThat(bySemester.content()).extracting(DebtDtos.StudentDebt::id).contains(studentA, studentB);
        // Kỳ khác: không còn hóa đơn của kỳ này; sinh viên A vẫn ở nên chỉ còn khoản bù cọc.
        var other = searchStudents(request(otherSemester.id(), null, null, null));
        assertThat(other.content()).extracting(DebtDtos.StudentDebt::id).contains(studentA).doesNotContain(studentB);
        assertThat(other.content())
                .filteredOn(row -> row.id().equals(studentA))
                .singleElement()
                .satisfies(
                        row -> {
                            assertThat(row.unpaidRoomFee()).isZero();
                            assertThat(row.topupNeeded()).isEqualTo(400_000L);
                        });

        var expired = searchStudents(request(null, null, ContractStatus.EXPIRED, null));
        assertThat(expired.content()).extracting(DebtDtos.StudentDebt::id).contains(studentB).doesNotContain(studentA);

        var byCode = searchStudents(request(null, null, null, "sva" + suffix));
        assertThat(byCode.content()).extracting(DebtDtos.StudentDebt::id).containsExactly(studentA);
    }

    @Test
    void buildingFilterUsesTheStayOfTheStudent() {
        var inBuilding = searchStudents(request(null, buildingA, null, null));
        assertThat(inBuilding.content()).extracting(DebtDtos.StudentDebt::id).containsExactly(studentA);
        var elsewhere = searchStudents(request(null, insertBuilding(unitA), null, null));
        assertThat(elsewhere.content()).isEmpty();
    }

    @Test
    void invalidContractStatusAndSortAreRejected() {
        assertStatus(
                () -> searchStudents(request(null, null, "UNKNOWN", null)), HttpStatus.BAD_REQUEST);
        var sorted = new SearchRequest();
        setField(sorted, "sort", List.of("passwordHash,asc"));
        assertStatus(() -> debts.searchStudentsByPage(sorted), HttpStatus.BAD_REQUEST);
    }

    @Test
    void roomDebtsAreGroupedPerRoomInsideTheUnit() {
        var page = debts.searchRoomsByPage(new SearchRequest());

        assertThat(page.totalElements()).isEqualTo(1);
        DebtDtos.RoomDebt row = page.content().get(0);
        assertThat(row.id()).isEqualTo(roomA);
        assertThat(row.unpaidUtility()).isEqualTo(200_000L);
        assertThat(row.unpaidInvoiceCount()).isEqualTo(2L);
        assertThat(row.overdue()).isTrue();

        var month = new SearchRequest();
        setField(month, "billingMonth", today.withDayOfMonth(1));
        assertThat(debts.searchRoomsByPage(month).content())
                .singleElement()
                .satisfies(only -> assertThat(only.unpaidUtility()).isEqualTo(80_000L));

        asStaff(staffB, unitB, false);
        assertThat(debts.searchRoomsByPage(new SearchRequest()).content())
                .extracting(DebtDtos.RoomDebt::id)
                .containsExactly(roomB);
    }

    @Test
    void permissionsAndRolesAreEnforced() {
        when(rolePermissions.getGrantedPermissions(anyString())).thenReturn(List.of(Permission.INVOICE_READ));
        assertStatus(() -> debts.searchStudentsByPage(new SearchRequest()), HttpStatus.FORBIDDEN);
        assertThat(debts.searchRoomsByPage(new SearchRequest()).totalElements()).isEqualTo(1);

        when(rolePermissions.getGrantedPermissions(anyString()))
                .thenReturn(List.of(Permission.INVOICE_READ, Permission.DEPOSIT_READ));
        when(currentUser.get()).thenReturn(new Actor(studentA, Role.STUDENT, null, false, false));
        assertStatus(() -> debts.searchStudentsByPage(new SearchRequest()), HttpStatus.FORBIDDEN);
        assertStatus(() -> debts.searchRoomsByPage(new SearchRequest()), HttpStatus.FORBIDDEN);
        assertStatus(() -> debts.export(DebtReport.KIND_ROOM, new SearchRequest()), HttpStatus.FORBIDDEN);
    }

    @Test
    void exportBuildsWorkbookWithTotalRowAndRejectsUnknownKind() throws IOException {
        var students = debts.export(DebtReport.KIND_STUDENT, request(semester.id(), null, null, null));
        String semesterCode =
                jdbc.queryForObject("SELECT code FROM semester WHERE id=?", String.class, semester.id());
        assertThat(students.fileName())
                .startsWith(DebtReport.STUDENT_FILE_PREFIX + "_" + semesterCode + "_")
                .endsWith(DebtReport.FILE_EXTENSION);
        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(students.content()))) {
            var sheet = workbook.getSheet(DebtReport.STUDENT_SHEET);
            assertThat(sheet.getRow(0).getCell(0).getStringCellValue())
                    .isEqualTo(DebtReport.STUDENT_HEADERS.get(0));
            assertThat(sheet.getRow(1).getCell(2).getNumericCellValue()).isEqualTo(500_000d);
            var total = sheet.getRow(sheet.getLastRowNum());
            assertThat(total.getCell(0).getStringCellValue()).isEqualTo(DebtReport.TOTAL_LABEL);
            assertThat(total.getCell(2).getNumericCellValue()).isEqualTo(500_000d);
        }

        var rooms = debts.export(DebtReport.KIND_ROOM, new SearchRequest());
        assertThat(rooms.fileName()).startsWith(DebtReport.ROOM_FILE_PREFIX);
        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(rooms.content()))) {
            var sheet = workbook.getSheet(DebtReport.ROOM_SHEET);
            assertThat(sheet.getRow(sheet.getLastRowNum()).getCell(2).getNumericCellValue())
                    .isEqualTo(200_000d);
        }
        assertStatus(() -> debts.export("OTHER", new SearchRequest()), HttpStatus.BAD_REQUEST);
    }

    private vn.edu.tlu.dms.common.dto.PageResponse<DebtDtos.StudentDebt> searchStudents(SearchRequest request) {
        return debts.searchStudentsByPage(request);
    }

    private SearchRequest request(Long semesterId, Long buildingId, String status, String q) {
        var request = new SearchRequest();
        setField(request, "semesterId", semesterId);
        setField(request, "buildingId", buildingId);
        if (status != null) {
            setField(request, "status", List.of(status));
        }
        if (q != null) {
            setField(request, "q", q);
        }
        return request;
    }

    /** SearchRequest chỉ có trường private (nhận từ JSON), nên test gán trực tiếp bằng reflection. */
    private static void setField(SearchRequest request, String name, Object value) {
        try {
            var field = SearchRequest.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(request, value);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private void assertStatus(Runnable action, HttpStatus status) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        error -> assertThat(error.getStatus()).isEqualTo(status.value()));
    }

    private void asStaff(Long staff, Long unit, boolean crossUnit) {
        when(currentUser.get()).thenReturn(new Actor(staff, Role.STAFF, unit, crossUnit, false));
    }

    private Long insertUnit(String prefix) {
        return jdbc.queryForObject(
                "INSERT INTO management_unit(code, name) VALUES(?, ?) RETURNING id",
                Long.class,
                prefix + suffix,
                prefix + " " + suffix);
    }

    private Long insertUser(String prefix, String role, Long unit) {
        return jdbc.queryForObject(
                "INSERT INTO app_user(username, role, management_unit_id, full_name, password_hash)"
                        + " VALUES(?, ?, ?, ?, 'hash') RETURNING id",
                Long.class,
                prefix + "_" + suffix,
                role,
                unit,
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

    private Long insertApplication(Long student, Long semesterId, Long unit) {
        Long period =
                jdbc.queryForObject(
                        "INSERT INTO registration_period(semester_id, kind, name, open_at, close_at, created_by)"
                                + " VALUES(?, ?, ?, now(), now() + interval '1 day', ?) RETURNING id",
                        Long.class,
                        semesterId,
                        RegistrationKind.REGULAR,
                        "P " + UUID.randomUUID(),
                        staffA);
        return jdbc.queryForObject(
                "INSERT INTO room_application(student_id, period_id, preferred_unit_id, status)"
                        + " VALUES(?, ?, ?, ?) RETURNING id",
                Long.class,
                student,
                period,
                unit,
                ApplicationStatus.ASSIGNED);
    }

    private void insertRoomFee(Long student, Long semesterId, long amount, LocalDate due) {
        jdbc.update(
                "INSERT INTO invoice(code, type, student_id, semester_id, total_amount, issued_at, due_date,"
                        + " status, issued_by, creation_source) VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                "HP" + UUID.randomUUID().toString().substring(0, 8),
                InvoiceType.ROOM_FEE,
                student,
                semesterId,
                amount,
                java.sql.Timestamp.valueOf(due.minusDays(10).atStartOfDay()),
                due,
                InvoiceStatus.UNPAID,
                staffA,
                InvoiceSource.ISSUED);
    }

    private Long insertContract(Long student, Long application, String status) {
        return jdbc.queryForObject(
                "INSERT INTO dormitory_contract(code, student_id, application_id, start_date, end_date,"
                        + " status, activation_deadline, deposit_required, activated_at)"
                        + " VALUES(?, ?, ?, ?, ?, ?, now(), 1000000, now()) RETURNING id",
                Long.class,
                "HD" + UUID.randomUUID().toString().substring(0, 8),
                student,
                application,
                semester.startDate(),
                otherSemester.endDate(),
                status);
    }

    private void insertDeposit(Long contract, String type, long amount) {
        jdbc.update(
                "INSERT INTO deposit_transaction(contract_id, type, amount, confirmed_by) VALUES(?, ?, ?, ?)",
                contract,
                type,
                amount,
                staffA);
    }

    private Long insertBuilding(Long unit) {
        String code = UUID.randomUUID().toString().substring(0, 8);
        return jdbc.queryForObject(
                "INSERT INTO building(code, name, management_unit_id, deposit_amount)"
                        + " VALUES(?, ?, ?, 1000) RETURNING id",
                Long.class,
                code,
                "Building " + code,
                unit);
    }

    private Long insertRoom(Long building) {
        String code = UUID.randomUUID().toString().substring(0, 8);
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

    private void insertUtility(Long room, LocalDate month, long amount, LocalDate due) {
        jdbc.update(
                "INSERT INTO invoice(code, type, room_id, billing_month, total_amount, issued_at, due_date,"
                        + " status, issued_by, creation_source) VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                "DN" + UUID.randomUUID().toString().substring(0, 8),
                InvoiceType.UTILITY,
                room,
                month,
                amount,
                java.sql.Timestamp.valueOf(due.minusDays(10).atStartOfDay()),
                due,
                InvoiceStatus.UNPAID,
                staffA,
                InvoiceSource.ISSUED);
    }

    private void insertBedStay(Long student, Long contract, Long room) {
        Long bed =
                jdbc.queryForObject(
                        "INSERT INTO bed(room_id, code) VALUES(?, '01') RETURNING id", Long.class, room);
        jdbc.update(
                "INSERT INTO room_assignment_history(student_id, contract_id, bed_id, kind, started_at,"
                        + " stay_started_at, price_main, price_summer, created_by)"
                        + " VALUES(?, ?, ?, ?, ?, ?, 100, 100, ?)",
                student,
                contract,
                bed,
                AssignmentKind.STAY,
                java.sql.Timestamp.valueOf(semester.startDate().atStartOfDay()),
                java.sql.Timestamp.valueOf(semester.startDate().atStartOfDay()),
                staffA);
    }
}
