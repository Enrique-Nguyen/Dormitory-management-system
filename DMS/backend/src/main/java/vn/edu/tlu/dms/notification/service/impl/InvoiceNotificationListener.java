package vn.edu.tlu.dms.notification.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import vn.edu.tlu.dms.billing.domain.InvoicesIssuedEvent;
import vn.edu.tlu.dms.billing.domain.InvoicesIssuedEvent.IssuedInvoice;
import vn.edu.tlu.dms.common.constants.DmsConstants.InvoiceType;
import vn.edu.tlu.dms.common.constants.DmsConstants.NotificationSource;
import vn.edu.tlu.dms.common.constants.DmsConstants.NotificationText;
import vn.edu.tlu.dms.notification.service.NotificationService;
import vn.edu.tlu.dms.room.service.OccupancyQuery;

import java.text.NumberFormat;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Tạo thông báo hóa đơn sau khi đợt phát hành đã commit; không tạo phụ thuộc ngược từ billing. */
@Component
public class InvoiceNotificationListener {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(InvoiceNotificationListener.class);

    private static final Locale VIETNAMESE = Locale.forLanguageTag("vi-VN");

    private static final DateTimeFormatter DUE_DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final NotificationService service;
    private final OccupancyQuery occupancy;

    public InvoiceNotificationListener(NotificationService service, OccupancyQuery occupancy) {
        this.service = service;
        this.occupancy = occupancy;
    }

    /**
     * Gửi thông báo cho người phải nộp của từng hóa đơn vừa phát hành (FR-BIL-04, FR-BIL-07). Phí
     * phòng gửi sinh viên của hóa đơn; điện nước gửi mọi người đang ở trong phòng, gồm trưởng
     * phòng. Lỗi của một hóa đơn chỉ ghi log, không chặn các hóa đơn còn lại và không ảnh hưởng dữ
     * liệu đã phát hành.
     *
     * @param event các hóa đơn của đợt phát hành đã commit
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onInvoicesIssued(InvoicesIssuedEvent event) {
        for (IssuedInvoice invoice : event.invoices()) {
            try {
                notifyPayers(invoice);
            } catch (RuntimeException exception) {
                LOGGER.error(
                        "Không tạo được thông báo hóa đơn {}", invoice.invoiceId(), exception);
            }
        }
    }

    private void notifyPayers(IssuedInvoice invoice) {
        List<Long> recipients =
                InvoiceType.UTILITY.equals(invoice.type())
                        ? occupancy.findOccupantsAt(invoice.roomId(), OffsetDateTime.now()).stream()
                                .map(OccupancyQuery.Occupant::studentId)
                                .distinct()
                                .toList()
                        : List.of(invoice.studentId());
        String kind =
                InvoiceType.UTILITY.equals(invoice.type())
                        ? NotificationText.INVOICE_UTILITY
                        : NotificationText.INVOICE_ROOM_FEE;
        service.notifyUsers(
                recipients,
                NotificationText.INVOICE_TITLE.formatted(kind, invoice.code()),
                NotificationText.INVOICE_BODY.formatted(
                        NumberFormat.getIntegerInstance(VIETNAMESE).format(invoice.totalAmount()),
                        DUE_DATE_FORMAT.format(invoice.dueDate())),
                NotificationSource.INVOICE_ISSUED,
                invoice.invoiceId());
    }
}
