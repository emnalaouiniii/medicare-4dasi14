package tn.esprit.medicare.appointment.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import tn.esprit.medicare.appointment.entity.Appointment;
import java.time.LocalDateTime;
import java.util.List;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class BookingPublisherTest {
    @Test void retryUntilBrokerConfirms() throws Exception {
        var a = new Appointment();
        a.setId(41L);
        a.setPatientId(8L);
        a.setDateTime(LocalDateTime.of(2027,2,2,15,0));
        a.setReason("private");
        var event = new BookingEvent(a);
        var em = mock(EntityManager.class);
        var rabbit = mock(RabbitTemplate.class);
        var json = new ObjectMapper().findAndRegisterModules().disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        var publisher = new BookingPublisher(em,rabbit,json);
        TypedQuery<BookingEvent> query = mock(TypedQuery.class, RETURNS_SELF);
        when(em.createQuery(anyString(),eq(BookingEvent.class))).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(event));
        doAnswer(call -> {
            Message message = call.getArgument(2);
            var data = json.readTree(message.getBody());
            assertEquals(8, data.get("patientId").asInt());
            assertEquals(event.getEventId(), data.get("eventId").asText());
            assertFalse(data.has("reason"));
            CorrelationData receipt = call.getArgument(3);
            receipt.getFuture().complete(new CorrelationData.Confirm(false,"nack"));
            return null;
        }).doAnswer(call -> {
            CorrelationData receipt = call.getArgument(3);
            receipt.getFuture().complete(new CorrelationData.Confirm(true,null));
            return null;
        }).when(rabbit).send(eq(RabbitTopology.EXCHANGE),eq(RabbitTopology.KEY),any(Message.class),any(CorrelationData.class));
        assertThrows(IllegalStateException.class, publisher::publishNext);
        verify(em,never()).remove(event);
        publisher.publishNext();
        verify(em).remove(event);
    }
}
