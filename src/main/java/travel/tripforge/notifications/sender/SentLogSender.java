package travel.tripforge.notifications.sender;

import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import travel.tripforge.notifications.message.OutboundMessage;

/**
 * The test-environment sender: nothing leaves TripForge; "sending" is the entry the
 * notification service writes to the sent log.
 */
@Component
@ConditionalOnProperty(name = "notifications.sender", havingValue = SentLogSender.NAME, matchIfMissing = true)
public class SentLogSender implements MessageSender {

    public static final String NAME = "sent-log";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public String send(OutboundMessage message) {
        return "sentlog-" + UUID.randomUUID();
    }
}
