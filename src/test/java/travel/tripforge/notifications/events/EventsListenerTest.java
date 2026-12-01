package travel.tripforge.notifications.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import travel.tripforge.notifications.message.NotificationService;

class EventsListenerTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void keysAnEventByItsIdOrItsOffset() throws Exception {
        ConsumerRecord<String, String> record = new ConsumerRecord<>("booking.confirmed", 3, 42L, "b-1", "{}");

        assertThat(EventsListener.eventKey(record, mapper.readTree("{\"eventId\":\"e-7\"}")))
                .isEqualTo("booking.confirmed:e-7");
        assertThat(EventsListener.eventKey(record, mapper.readTree("{}"))).isEqualTo("booking.confirmed-3@42");
    }

    @Test
    void handsTheEventToTheService() throws Exception {
        NotificationService service = mock(NotificationService.class);
        new EventsListener(mapper, service).on(
                new ConsumerRecord<>("payment.refunded", 0, 5L, "b-1", "{\"bookingId\":\"b-1\"}"));

        verify(service).handle(eq("payment.refunded"), eq("payment.refunded-0@5"), any());
    }
}
