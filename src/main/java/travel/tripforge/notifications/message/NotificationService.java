package travel.tripforge.notifications.message;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Clock;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import travel.tripforge.notifications.sender.MessageSender;

/**
 * Turns an event into one message per configured channel, sends each through the
 * {@link MessageSender} and records it in the sent log. A message already in the sent log
 * for the same event and channel is not sent again.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final SentMessageRepository sentLog;
    private final MessageComposer composer;
    private final MessageSender sender;
    private final NotificationProperties props;
    private final Clock clock;

    public NotificationService(SentMessageRepository sentLog, MessageComposer composer, MessageSender sender,
                               NotificationProperties props, Clock clock) {
        this.sentLog = sentLog;
        this.composer = composer;
        this.sender = sender;
        this.props = props;
        this.clock = clock;
    }

    public int handle(String eventType, String eventKey, JsonNode event) {
        String bookingId = MessageComposer.text(event, "bookingId");
        Optional<String> customerId = customerId(event, bookingId);
        if (customerId.isEmpty()) {
            log.warn("Ignoring {} {}: no customerId, and no earlier message for booking '{}'",
                    eventType, eventKey, bookingId);
            return 0;
        }
        MessageComposer.Content content = null;
        int sent = 0;
        for (Channel channel : props.channelsFor(eventType)) {
            if (sentLog.existsByEventKeyAndChannel(eventKey, channel)) {
                log.info("{} for {} already sent by {}", channel, eventType, eventKey);
                continue;
            }
            if (content == null) {
                content = composer.compose(eventType, event);
            }
            OutboundMessage message = new OutboundMessage(channel, recipient(event, channel, customerId.get()),
                    channel == Channel.EMAIL ? content.subject() : null,
                    channel == Channel.EMAIL ? content.email() : content.sms());
            String providerId = sender.send(message);
            sentLog.save(new SentMessage(eventKey, eventType, customerId.get(),
                    bookingId.isEmpty() ? null : bookingId, message, "SENT", sender.name(), providerId,
                    clock.instant()));
            sent++;
        }
        return sent;
    }

    /** From the event; otherwise the customer of an earlier message about the same booking. */
    private Optional<String> customerId(JsonNode event, String bookingId) {
        String id = MessageComposer.text(event, "customerId");
        if (!id.isEmpty()) {
            return Optional.of(id);
        }
        if (bookingId.isEmpty()) {
            return Optional.empty();
        }
        return sentLog.findFirstByBookingIdOrderByIdAsc(bookingId).map(SentMessage::getCustomerId);
    }

    /**
     * The address in the event ({@code contact.email}/{@code email}, {@code contact.phone}/{@code phone})
     * if there is one; otherwise the customer's id, for the provider to resolve to the address on file.
     */
    static String recipient(JsonNode event, Channel channel, String customerId) {
        String field = channel == Channel.EMAIL ? "email" : "phone";
        String address = MessageComposer.text(event.path("contact"), field);
        if (address.isEmpty()) {
            address = MessageComposer.text(event, field);
        }
        return address.isEmpty() ? "customer:" + customerId : address;
    }
}
