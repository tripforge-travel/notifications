package travel.tripforge.notifications.web;

import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import travel.tripforge.notifications.message.Channel;
import travel.tripforge.notifications.message.SentLogQuery;
import travel.tripforge.notifications.message.SentMessage;

/** The sent log. */
@RestController
public class MessageController {

    private final SentLogQuery query;

    public MessageController(SentLogQuery query) {
        this.query = query;
    }

    @GetMapping("/messages")
    public MessagePage messages(@RequestParam String customerId,
                                @RequestParam(defaultValue = "0") int page,
                                @RequestParam(required = false) Integer size) {
        return MessagePage.of(query.forCustomer(customerId, page, size));
    }

    public record MessageView(Long id, String eventType, String customerId, String bookingId, Channel channel,
                              String recipient, String subject, String body, String status, String sender,
                              Instant sentAt) {

        static MessageView of(SentMessage m) {
            return new MessageView(m.getId(), m.getEventType(), m.getCustomerId(), m.getBookingId(), m.getChannel(),
                    m.getRecipient(), m.getSubject(), m.getBody(), m.getStatus(), m.getSender(), m.getCreatedAt());
        }
    }

    public record MessagePage(List<MessageView> messages, int page, int size, long total) {

        static MessagePage of(Page<SentMessage> p) {
            return new MessagePage(p.getContent().stream().map(MessageView::of).toList(), p.getNumber(), p.getSize(),
                    p.getTotalElements());
        }
    }
}
