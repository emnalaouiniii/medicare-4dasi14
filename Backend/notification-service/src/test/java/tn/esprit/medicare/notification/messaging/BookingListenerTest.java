package tn.esprit.medicare.notification.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.dao.DuplicateKeyException;
import tn.esprit.medicare.notification.document.Notification;
import tn.esprit.medicare.notification.repository.NotificationRepository;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class BookingListenerTest {
    private final NotificationRepository repo = mock(NotificationRepository.class);
    private final BookingListener listener = new BookingListener(repo, new ObjectMapper().findAndRegisterModules());
    private final Message message = new Message("""
            {"eventId":"1924a980-511a-48e6-8a0b-7355085cd321","appointmentId":41,
             "patientId":8,"scheduledAt":"2027-02-02T15:00:00"}
            """.getBytes());

    @Test void redeliveryDoesNotOverwriteExistingNotification() throws Exception {
        String id = "booking-1924a980-511a-48e6-8a0b-7355085cd321";
        when(repo.insert(any(Notification.class))).thenReturn(new Notification())
                .thenThrow(new DuplicateKeyException("duplicate"));
        when(repo.existsById(id)).thenReturn(true);
        listener.receive(message);
        listener.receive(message);
        verify(repo, times(2)).insert(org.mockito.ArgumentMatchers.<Notification>argThat(
                n -> id.equals(n.getId()) && n.getRecipientId().equals("8") && n.getMessage().contains("15:00")));
        verify(repo, never()).save(any(Notification.class));
    }

    @Test void rejectsInvalidPayload() {
        assertThrows(IllegalArgumentException.class, () -> listener.receive(new Message("{}".getBytes())));
        verifyNoInteractions(repo);
    }
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({
        "prescription.created.v1,PRESCRIPTION_CREATED",
        "payment.completed.v1,PAYMENT_COMPLETED",
        "certificate.issued.v1,CERTIFICATE_ISSUED"
    })
    void newEvents(String key, String type) throws Exception {
        var repo = mock(NotificationRepository.class);
        var mapper = new ObjectMapper();
        var listener = new BookingListener(repo, mapper);
        var id = java.util.UUID.randomUUID();
        var message = new Message(mapper.writeValueAsBytes(new BookingListener.PatientEvent(id, 41, 8)));
        message.getMessageProperties().setReceivedRoutingKey(key);
        listener.receivePatientEvent(message);
        verify(repo).insert(argThat((Notification n) -> n.getType().name().equals(type)
                && n.getRecipientId().equals("8") && n.getId().equals(key + "-" + id)
                && n.getMessage().contains("#41")));
    }
}
