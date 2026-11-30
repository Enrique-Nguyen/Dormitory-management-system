package vn.edu.tlu.dms.notification.service.impl;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import vn.edu.tlu.dms.billing.domain.InvoicesIssuedEvent;
import vn.edu.tlu.dms.billing.domain.InvoicesIssuedEvent.IssuedInvoice;
import vn.edu.tlu.dms.common.constants.DmsConstants.InvoiceType;
import vn.edu.tlu.dms.common.constants.DmsConstants.NotificationSource;
import vn.edu.tlu.dms.notification.service.NotificationService;
import vn.edu.tlu.dms.room.service.OccupancyQuery;

import java.time.LocalDate;
import java.util.List;

class InvoiceNotificationListenerTest {

    private final NotificationService service = mock(NotificationService.class);
    private final OccupancyQuery occupancy = mock(OccupancyQuery.class);
    private final InvoiceNotificationListener listener =
            new InvoiceNotificationListener(service, occupancy);

    private static IssuedInvoice roomFee(long id, long studentId) {
        return new IssuedInvoice(
                id,
                "HP-" + id,
                InvoiceType.ROOM_FEE,
                studentId,
                null,
                3_000_000L,
                LocalDate.of(2026, 12, 7));
    }

    private static IssuedInvoice utility(long id, long roomId) {
        return new IssuedInvoice(
                id,
                "DN-" + id,
                InvoiceType.UTILITY,
                null,
                roomId,
                240_000L,
                LocalDate.of(2026, 12, 7));
    }

    @Test
    void roomFeeNotifiesInvoiceStudentWithAmountAndDueDate() {
        listener.onInvoicesIssued(new InvoicesIssuedEvent(List.of(roomFee(11L, 7L))));

        verify(service)
                .notifyUsers(
                        eq(List.of(7L)),
                        eq("Hóa đơn phí phòng mới HP-11"),
                        contains("3.000.000 đ, hạn đóng 07/12/2026"),
                        eq(NotificationSource.INVOICE_ISSUED),
                        eq(11L));
        verifyNoInteractions(occupancy);
    }

    @Test
    void utilityNotifiesEveryCurrentResidentOnce() {
        when(occupancy.findOccupantsAt(eq(3L), any()))
                .thenReturn(
                        List.of(
                                new OccupancyQuery.Occupant(7L, 70L),
                                new OccupancyQuery.Occupant(8L, 80L),
                                new OccupancyQuery.Occupant(7L, 71L)));

        listener.onInvoicesIssued(new InvoicesIssuedEvent(List.of(utility(12L, 3L))));

        verify(service)
                .notifyUsers(
                        eq(List.of(7L, 8L)),
                        eq("Hóa đơn điện nước mới DN-12"),
                        contains("240.000 đ"),
                        eq(NotificationSource.INVOICE_ISSUED),
                        eq(12L));
    }

    @Test
    void failureOfOneInvoiceDoesNotBlockTheOthers() {
        doThrow(new IllegalStateException("lỗi giả lập"))
                .when(service)
                .notifyUsers(eq(List.of(7L)), any(), any(), any(), any());

        listener.onInvoicesIssued(
                new InvoicesIssuedEvent(List.of(roomFee(11L, 7L), roomFee(13L, 9L))));

        verify(service).notifyUsers(eq(List.of(9L)), any(), any(), any(), eq(13L));
    }
}
