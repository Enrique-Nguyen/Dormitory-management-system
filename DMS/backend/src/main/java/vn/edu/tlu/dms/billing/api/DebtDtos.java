package vn.edu.tlu.dms.billing.api;

import java.time.LocalDate;

/** Dữ liệu báo cáo công nợ cho Staff (FR-BIL-11); tiền tính bằng đồng, không lưu giá trị suy ra. */
public final class DebtDtos {

    private DebtDtos() {}

    /** Công nợ của một sinh viên: phí phòng chưa đóng, cần bù cọc và nợ cọc sau trả phòng. */
    public record StudentDebt(
            Long id,
            String studentCode,
            String fullName,
            long unpaidRoomFee,
            long unpaidInvoiceCount,
            LocalDate oldestDueDate,
            boolean overdue,
            long topupNeeded,
            long depositDebt,
            long totalDebt) {}

    /** Công nợ điện nước chưa đóng của một phòng. */
    public record RoomDebt(
            Long id,
            String buildingCode,
            String roomCode,
            long unpaidUtility,
            long unpaidInvoiceCount,
            LocalDate oldestDueDate,
            boolean overdue) {}

    /** File .xlsx đã dựng sẵn cùng tên file gợi ý cho header Content-Disposition. */
    public record Export(String fileName, byte[] content) {}
}
