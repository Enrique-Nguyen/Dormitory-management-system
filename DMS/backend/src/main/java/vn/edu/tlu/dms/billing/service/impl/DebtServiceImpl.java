package vn.edu.tlu.dms.billing.service.impl;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.tlu.dms.billing.api.DebtDtos;
import vn.edu.tlu.dms.billing.repository.InvoiceRepository;
import vn.edu.tlu.dms.billing.service.DebtService;
import vn.edu.tlu.dms.common.constants.DmsConstants.ApiField;
import vn.edu.tlu.dms.common.constants.DmsConstants.AssignmentKind;
import vn.edu.tlu.dms.common.constants.DmsConstants.ContractStatus;
import vn.edu.tlu.dms.common.constants.DmsConstants.DebtReport;
import vn.edu.tlu.dms.common.constants.DmsConstants.InvoiceStatus;
import vn.edu.tlu.dms.common.constants.DmsConstants.InvoiceType;
import vn.edu.tlu.dms.common.constants.DmsConstants.Permission;
import vn.edu.tlu.dms.common.constants.DmsConstants.Role;
import vn.edu.tlu.dms.common.constants.DmsConstants.ValidationMessage;
import vn.edu.tlu.dms.common.dto.PageResponse;
import vn.edu.tlu.dms.common.dto.SearchRequest;
import vn.edu.tlu.dms.common.exception.BusinessException;
import vn.edu.tlu.dms.common.security.CurrentUser;
import vn.edu.tlu.dms.common.security.ScopeGuard;
import vn.edu.tlu.dms.common.support.LikePattern;
import vn.edu.tlu.dms.common.support.SqlPage;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Báo cáo công nợ cho Staff (FR-BIL-11). Chỉ đọc: lọc phạm vi đơn vị, từ khóa và bộ lọc ngay trong
 * SQL trước cả phân trang lẫn đếm; số dư cọc lấy từ view v_deposit_balance, không lưu giá trị suy ra.
 */
@Service
@Transactional(readOnly = true)
public class DebtServiceImpl implements DebtService {

    private static final Set<String> STUDENT_SORT =
            Set.of(
                    "id",
                    "studentCode",
                    "fullName",
                    "unpaidRoomFee",
                    "unpaidInvoiceCount",
                    "oldestDueDate",
                    "topupNeeded",
                    "depositDebt",
                    "totalDebt");

    private static final Set<String> ROOM_SORT =
            Set.of(
                    "id",
                    "buildingCode",
                    "roomCode",
                    "unpaidUtility",
                    "unpaidInvoiceCount",
                    "oldestDueDate");

    private static final Set<String> CONTRACT_STATUSES =
            Set.of(
                    ContractStatus.PENDING,
                    ContractStatus.ACTIVE,
                    ContractStatus.CANCELLED,
                    ContractStatus.EXPIRED,
                    ContractStatus.TERMINATED);

    private static final DateTimeFormatter FILE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final JdbcTemplate jdbc;
    private final SqlPage sqlPage;
    private final ScopeGuard scopeGuard;
    private final CurrentUser currentUser;

    public DebtServiceImpl(
            JdbcTemplate jdbc, SqlPage sqlPage, ScopeGuard scopeGuard, CurrentUser currentUser) {
        this.jdbc = jdbc;
        this.sqlPage = sqlPage;
        this.scopeGuard = scopeGuard;
        this.currentUser = currentUser;
    }

    /** Công nợ sinh viên, phân trang và sắp xếp tại CSDL trong phạm vi đơn vị của người xem. */
    @Override
    public PageResponse<DebtDtos.StudentDebt> searchStudentsByPage(SearchRequest input) {
        requireStudentDebtAccess();
        var args = new ArrayList<Object>();
        String sql = studentSql(input, args);
        var page = sqlPage.search(sql, args, input, STUDENT_SORT, "totalDebt,desc");
        return new PageResponse<>(
                page.content().stream().map(DebtServiceImpl::toStudentDebt).toList(),
                page.page(),
                page.size(),
                page.totalElements(),
                page.totalPages());
    }

    /** Công nợ điện nước theo phòng, cùng phạm vi đơn vị với danh sách hóa đơn. */
    @Override
    public PageResponse<DebtDtos.RoomDebt> searchRoomsByPage(SearchRequest input) {
        requireRoomDebtAccess();
        var args = new ArrayList<Object>();
        String sql = roomSql(input, args);
        var page = sqlPage.search(sql, args, input, ROOM_SORT, "unpaidUtility,desc");
        return new PageResponse<>(
                page.content().stream().map(DebtServiceImpl::toRoomDebt).toList(),
                page.page(),
                page.size(),
                page.totalElements(),
                page.totalPages());
    }

    /** Xuất toàn bộ kết quả của bộ lọc (tối đa 5.000 dòng), một sheet và dòng tổng cuối bảng. */
    @Override
    public DebtDtos.Export export(String kind, SearchRequest input) {
        boolean students = DebtReport.KIND_STUDENT.equals(kind);
        if (!students && !DebtReport.KIND_ROOM.equals(kind)) {
            throw BusinessException.invalid(ApiField.KIND, ValidationMessage.DEBT_KIND_INVALID);
        }
        if (students) {
            requireStudentDebtAccess();
        } else {
            requireRoomDebtAccess();
        }
        var args = new ArrayList<Object>();
        String sql = students ? studentSql(input, args) : roomSql(input, args);
        String ordering = students ? "total_debt DESC, id" : "unpaid_utility DESC, id";
        var parameters = new ArrayList<Object>(args);
        parameters.add(DebtReport.MAX_EXPORT_ROWS + 1);
        var rows =
                sqlPage.list(
                        "SELECT * FROM (" + sql + ") results ORDER BY " + ordering + " LIMIT ?",
                        parameters.toArray());
        if (rows.size() > DebtReport.MAX_EXPORT_ROWS) {
            throw BusinessException.invalid(ApiField.KIND, ValidationMessage.DEBT_EXPORT_TOO_MANY);
        }
        byte[] content =
                students
                        ? studentWorkbook(rows.stream().map(DebtServiceImpl::toStudentDebt).toList())
                        : roomWorkbook(rows.stream().map(DebtServiceImpl::toRoomDebt).toList());
        return new DebtDtos.Export(fileName(students, input), content);
    }

    /** Công nợ sinh viên gồm cả sổ cọc nên cần cả quyền đọc hóa đơn và đọc sổ cọc. */
    private void requireStudentDebtAccess() {
        scopeGuard.requirePermission(Permission.INVOICE_READ);
        scopeGuard.requirePermission(Permission.DEPOSIT_READ);
        scopeGuard.requireRole(Role.STAFF);
    }

    private void requireRoomDebtAccess() {
        scopeGuard.requirePermission(Permission.INVOICE_READ);
        scopeGuard.requireRole(Role.STAFF);
    }

    /**
     * Gom phí phòng chưa đóng theo sinh viên và nợ cọc theo hợp đồng; chỉ giữ sinh viên còn nợ. Học
     * kỳ giới hạn hóa đơn của kỳ đó và các hợp đồng có phân phòng giao với kỳ; tòa giới hạn theo nơi
     * ở của sinh viên; trạng thái chỉ giữ sinh viên có hợp đồng ở trạng thái được chọn.
     */
    private String studentSql(SearchRequest input, List<Object> args) {
        validateContractStatuses(input.statuses());
        var actor = currentUser.get();
        var sql = new StringBuilder();
        sql.append(
                """
                WITH fee AS (
                    SELECT i.student_id, SUM(i.total_amount) AS unpaid_room_fee,
                           COUNT(*) AS unpaid_invoice_count, MIN(i.due_date) AS oldest_due_date
                    FROM invoice i
                    WHERE i.type = ? AND i.status = ? AND i.total_amount > 0
                """);
        args.add(InvoiceType.ROOM_FEE);
        args.add(InvoiceStatus.UNPAID);
        if (!actor.canReadAllUnits()) {
            sql.append(" AND (").append(positionalStaffScope()).append(")\n");
            addUnitArgs(args, actor.unitId());
        }
        if (input.semesterId() != null) {
            sql.append(" AND i.semester_id = ?\n");
            args.add(input.semesterId());
        }
        sql.append(
                """
                    GROUP BY i.student_id
                ), dep AS (
                    SELECT c.student_id, SUM(COALESCE(v.topup_needed, 0)) AS topup_needed,
                           SUM(COALESCE(v.deposit_debt, 0)) AS deposit_debt
                    FROM dormitory_contract c
                    JOIN room_application ap ON ap.id = c.application_id
                    JOIN v_deposit_balance v ON v.contract_id = c.id
                    WHERE TRUE
                """);
        if (!actor.canReadAllUnits()) {
            sql.append(" AND ap.preferred_unit_id = ?\n");
            args.add(actor.unitId());
        }
        if (input.semesterId() != null) {
            sql.append(
                    """
                     AND EXISTS (SELECT 1 FROM room_assignment_history h
                         JOIN semester s ON s.id = ?
                         WHERE h.contract_id = c.id AND h.started_at < s.end_date + 1
                           AND (h.ended_at IS NULL OR h.ended_at >= s.start_date))
                    """);
            args.add(input.semesterId());
        }
        sql.append(
                """
                    GROUP BY c.student_id
                )
                SELECT sp.user_id AS id, sp.student_code, u.full_name,
                       COALESCE(f.unpaid_room_fee, 0) AS unpaid_room_fee,
                       COALESCE(f.unpaid_invoice_count, 0) AS unpaid_invoice_count,
                       f.oldest_due_date,
                       COALESCE(f.oldest_due_date < CURRENT_DATE, false) AS overdue,
                       COALESCE(d.topup_needed, 0) AS topup_needed,
                       COALESCE(d.deposit_debt, 0) AS deposit_debt,
                       COALESCE(f.unpaid_room_fee, 0) + COALESCE(d.topup_needed, 0)
                           + COALESCE(d.deposit_debt, 0) AS total_debt
                FROM student_profile sp
                JOIN app_user u ON u.id = sp.user_id
                LEFT JOIN fee f ON f.student_id = sp.user_id
                LEFT JOIN dep d ON d.student_id = sp.user_id
                WHERE COALESCE(f.unpaid_room_fee, 0) + COALESCE(d.topup_needed, 0)
                          + COALESCE(d.deposit_debt, 0) > 0
                  AND (u.full_name ILIKE ? OR sp.student_code ILIKE ?)
                """);
        String like = LikePattern.contains(input.q());
        args.add(like);
        args.add(like);
        List<String> statuses = input.statuses();
        if (statuses != null && !statuses.isEmpty()) {
            sql.append(
                    " AND EXISTS (SELECT 1 FROM dormitory_contract cs"
                            + " WHERE cs.student_id = sp.user_id AND cs.status IN (");
            sql.append(String.join(",", Collections.nCopies(statuses.size(), "?"))).append("))\n");
            args.addAll(statuses);
        }
        if (input.buildingId() != null) {
            sql.append(
                    """
                      AND EXISTS (SELECT 1 FROM room_assignment_history a
                          JOIN bed b ON b.id = a.bed_id JOIN room r ON r.id = b.room_id
                    """);
            if (input.semesterId() != null) {
                sql.append(" JOIN semester sm ON sm.id = ?\n");
                args.add(input.semesterId());
            }
            sql.append(" WHERE a.student_id = sp.user_id AND r.building_id = ? AND a.kind = ?\n");
            args.add(input.buildingId());
            args.add(AssignmentKind.STAY);
            if (input.semesterId() != null) {
                sql.append(
                        " AND a.started_at < sm.end_date + 1"
                                + " AND (a.ended_at IS NULL OR a.ended_at >= sm.start_date)\n");
            }
            sql.append(")\n");
        }
        return sql.toString();
    }

    /** Hóa đơn điện nước chưa đóng gom theo phòng; Staff chỉ thấy phòng thuộc đơn vị của mình. */
    private String roomSql(SearchRequest input, List<Object> args) {
        var actor = currentUser.get();
        var sql = new StringBuilder();
        sql.append(
                """
                SELECT r.id AS id, bd.code AS building_code, r.code AS room_code,
                       SUM(i.total_amount) AS unpaid_utility,
                       COUNT(*) AS unpaid_invoice_count, MIN(i.due_date) AS oldest_due_date,
                       (MIN(i.due_date) < CURRENT_DATE) AS overdue
                FROM invoice i
                JOIN room r ON r.id = i.room_id
                JOIN building bd ON bd.id = r.building_id
                WHERE i.type = ? AND i.status = ? AND i.total_amount > 0
                  AND r.code ILIKE ?
                """);
        args.add(InvoiceType.UTILITY);
        args.add(InvoiceStatus.UNPAID);
        args.add(LikePattern.contains(input.q()));
        if (!actor.canReadAllUnits()) {
            sql.append(" AND bd.management_unit_id = ?\n");
            args.add(actor.unitId());
        }
        if (input.billingMonth() != null) {
            sql.append(" AND i.billing_month = ?\n");
            args.add(input.billingMonth());
        }
        if (input.buildingId() != null) {
            sql.append(" AND bd.id = ?\n");
            args.add(input.buildingId());
        }
        sql.append(" GROUP BY r.id, bd.code, r.code\n");
        return sql.toString();
    }

    /** Phạm vi đơn vị của hóa đơn dùng chung với danh sách hóa đơn, đổi tham số tên sang dấu ?. */
    private static String positionalStaffScope() {
        return InvoiceRepository.STAFF_UNIT_SCOPE.replace(":unitId", "?");
    }

    private static void addUnitArgs(List<Object> args, Long unitId) {
        long parameters = InvoiceRepository.STAFF_UNIT_SCOPE.chars().filter(c -> c == ':').count();
        for (long i = 0; i < parameters; i++) {
            args.add(unitId);
        }
    }

    private static void validateContractStatuses(List<String> statuses) {
        if (statuses != null
                && statuses.stream().anyMatch(status -> !CONTRACT_STATUSES.contains(status))) {
            throw BusinessException.invalid(
                    ApiField.STATUS, ValidationMessage.CONTRACT_STATUS_INVALID);
        }
    }

    private static DebtDtos.StudentDebt toStudentDebt(Map<String, Object> row) {
        return new DebtDtos.StudentDebt(
                ((Number) row.get("id")).longValue(),
                (String) row.get("studentCode"),
                (String) row.get("fullName"),
                ((Number) row.get("unpaidRoomFee")).longValue(),
                ((Number) row.get("unpaidInvoiceCount")).longValue(),
                (LocalDate) row.get("oldestDueDate"),
                (Boolean) row.get("overdue"),
                ((Number) row.get("topupNeeded")).longValue(),
                ((Number) row.get("depositDebt")).longValue(),
                ((Number) row.get("totalDebt")).longValue());
    }

    private static DebtDtos.RoomDebt toRoomDebt(Map<String, Object> row) {
        return new DebtDtos.RoomDebt(
                ((Number) row.get("id")).longValue(),
                (String) row.get("buildingCode"),
                (String) row.get("roomCode"),
                ((Number) row.get("unpaidUtility")).longValue(),
                ((Number) row.get("unpaidInvoiceCount")).longValue(),
                (LocalDate) row.get("oldestDueDate"),
                (Boolean) row.get("overdue"));
    }

    /** Tên file: cong-no-sinh-vien_<mã học kỳ>_<yyyyMMdd>.xlsx; bỏ mã học kỳ khi không lọc kỳ. */
    private String fileName(boolean students, SearchRequest input) {
        var name =
                new StringBuilder(
                        students ? DebtReport.STUDENT_FILE_PREFIX : DebtReport.ROOM_FILE_PREFIX);
        if (students && input.semesterId() != null) {
            List<String> codes =
                    jdbc.queryForList(
                            "SELECT code FROM semester WHERE id = ?",
                            String.class,
                            input.semesterId());
            if (!codes.isEmpty()) {
                name.append('_').append(codes.get(0));
            }
        }
        if (!students && input.billingMonth() != null) {
            name.append('_').append(input.billingMonth().toString(), 0, 7);
        }
        return name.append('_')
                .append(LocalDate.now().format(FILE_DATE))
                .append(DebtReport.FILE_EXTENSION)
                .toString();
    }

    private byte[] studentWorkbook(List<DebtDtos.StudentDebt> rows) {
        try (var workbook = new XSSFWorkbook();
                var output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(DebtReport.STUDENT_SHEET);
            var styles = new Styles(workbook);
            header(sheet, styles, DebtReport.STUDENT_HEADERS);
            long fee = 0;
            long topup = 0;
            long debt = 0;
            long total = 0;
            int index = 1;
            for (var row : rows) {
                Row line = sheet.createRow(index++);
                text(line, 0, row.studentCode(), null);
                text(line, 1, row.fullName(), null);
                number(line, 2, row.unpaidRoomFee(), styles.money);
                number(line, 3, row.unpaidInvoiceCount(), styles.money);
                text(line, 4, row.oldestDueDate() == null ? "" : row.oldestDueDate().toString(), null);
                number(line, 5, row.topupNeeded(), styles.money);
                number(line, 6, row.depositDebt(), styles.money);
                number(line, 7, row.totalDebt(), styles.money);
                fee += row.unpaidRoomFee();
                topup += row.topupNeeded();
                debt += row.depositDebt();
                total += row.totalDebt();
            }
            Row sum = sheet.createRow(index);
            text(sum, 0, DebtReport.TOTAL_LABEL, styles.bold);
            number(sum, 2, fee, styles.moneyBold);
            number(sum, 5, topup, styles.moneyBold);
            number(sum, 6, debt, styles.moneyBold);
            number(sum, 7, total, styles.moneyBold);
            for (int column = 0; column < DebtReport.STUDENT_HEADERS.size(); column++) {
                sheet.autoSizeColumn(column);
            }
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private byte[] roomWorkbook(List<DebtDtos.RoomDebt> rows) {
        try (var workbook = new XSSFWorkbook();
                var output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(DebtReport.ROOM_SHEET);
            var styles = new Styles(workbook);
            header(sheet, styles, DebtReport.ROOM_HEADERS);
            long total = 0;
            int index = 1;
            for (var row : rows) {
                Row line = sheet.createRow(index++);
                text(line, 0, row.buildingCode(), null);
                text(line, 1, row.roomCode(), null);
                number(line, 2, row.unpaidUtility(), styles.money);
                number(line, 3, row.unpaidInvoiceCount(), styles.money);
                text(line, 4, row.oldestDueDate() == null ? "" : row.oldestDueDate().toString(), null);
                total += row.unpaidUtility();
            }
            Row sum = sheet.createRow(index);
            text(sum, 0, DebtReport.TOTAL_LABEL, styles.bold);
            number(sum, 2, total, styles.moneyBold);
            for (int column = 0; column < DebtReport.ROOM_HEADERS.size(); column++) {
                sheet.autoSizeColumn(column);
            }
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void header(Sheet sheet, Styles styles, List<String> titles) {
        Row row = sheet.createRow(0);
        for (int column = 0; column < titles.size(); column++) {
            text(row, column, titles.get(column), styles.bold);
        }
    }

    private static void text(Row row, int column, String value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value == null ? "" : value);
        if (style != null) {
            cell.setCellStyle(style);
        }
    }

    private static void number(Row row, int column, long value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    /** Kiểu ô dùng chung: tiêu đề/tổng in đậm, tiền định dạng #,##0. */
    private static final class Styles {
        final CellStyle bold;
        final CellStyle money;
        final CellStyle moneyBold;

        Styles(XSSFWorkbook workbook) {
            Font font = workbook.createFont();
            font.setBold(true);
            bold = workbook.createCellStyle();
            bold.setFont(font);
            var format = workbook.createDataFormat().getFormat(DebtReport.NUMBER_FORMAT);
            money = workbook.createCellStyle();
            money.setDataFormat(format);
            moneyBold = workbook.createCellStyle();
            moneyBold.setDataFormat(format);
            moneyBold.setFont(font);
        }
    }
}
