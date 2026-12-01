package travel.tripforge.notifications.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import travel.tripforge.notifications.message.MessageComposer;
import travel.tripforge.notifications.message.NotificationService;

/** Sending is event-driven: one listener for every topic that triggers a message. */
@Component
public class EventsListener {

    private final ObjectMapper mapper;
    private final NotificationService notifications;

    public EventsListener(ObjectMapper mapper, NotificationService notifications) {
        this.mapper = mapper;
        this.notifications = notifications;
    }

    @KafkaListener(topics = {
        MessageComposer.BOOKING_CONFIRMED,
        MessageComposer.BOOKING_CANCELLED,
        MessageComposer.PAYMENT_REFUNDED,
        MessageComposer.POINTS_CHANGED
    })
    public void on(ConsumerRecord<String, String> record) throws JsonProcessingException {
        JsonNode event = mapper.readTree(record.value());
        notifications.handle(record.topic(), eventKey(record, event), event);
    }

    /** The event's own id if it has one, else its position in the topic (stable across redeliveries). */
    static String eventKey(ConsumerRecord<String, String> record, JsonNode event) {
        if (event.hasNonNull("eventId")) {
            return record.topic() + ":" + event.get("eventId").asText();
        }
        return record.topic() + "-" + record.partition() + "@" + record.offset();
    }
}
