package travel.tripforge.notifications.sender;

import travel.tripforge.notifications.message.OutboundMessage;

/**
 * Delivers a message to the customer. Implementations are chosen with {@code notifications.sender};
 * a real email/SMS provider plugs in here. Throwing makes the event be retried.
 */
public interface MessageSender {

    /** The sender's name, recorded in the sent log. */
    String name();

    /** Sends the message and returns the provider's message id. */
    String send(OutboundMessage message);
}
