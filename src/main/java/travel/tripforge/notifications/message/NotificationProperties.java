package travel.tripforge.notifications.message;

import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "notifications")
public record NotificationProperties(
        @DefaultValue("sent-log") String sender,
        Map<String, List<Channel>> channels,
        @DefaultValue Messages messages) {

    public NotificationProperties {
        channels = channels == null ? Map.of() : Map.copyOf(channels);
    }

    public List<Channel> channelsFor(String eventType) {
        return channels.getOrDefault(eventType, List.of());
    }

    public record Messages(@DefaultValue("50") int defaultPageSize, @DefaultValue("200") int maxPageSize) {
    }
}
