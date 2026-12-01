package travel.tripforge.notifications.message;

/** A message ready to send. SMS messages have no subject. */
public record OutboundMessage(Channel channel, String recipient, String subject, String body) {
}
