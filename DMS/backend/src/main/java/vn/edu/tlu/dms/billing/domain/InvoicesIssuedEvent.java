package vn.edu.tlu.dms.billing.domain;

import java.time.LocalDate;
import java.util.List;

/**
 * Sự kiện thông báo của một đợt phát hành hóa đơn (FR-BIL-07); chỉ chứa dữ liệu của các hóa đơn vừa
 * tạo, không chứa hóa đơn bị bỏ qua hoặc hóa đơn lập tay.
 */
public record InvoicesIssuedEvent(List<IssuedInvoice> invoices) {

    /**
     * Một hóa đơn vừa phát hành. Phí phòng có {@code studentId}; điện nước có {@code roomId}.
     */
    public record IssuedInvoice(
            Long invoiceId,
            String code,
            String type,
            Long studentId,
            Long roomId,
            long totalAmount,
            LocalDate dueDate) {}
}
