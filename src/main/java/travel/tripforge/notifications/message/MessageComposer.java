package travel.tripforge.notifications.message;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.RoundingMode;
import org.springframework.stereotype.Component;

/** The text of each message, from the event that triggers it. */
@Component
public class MessageComposer {

    public static final String BOOKING_CONFIRMED = "booking.confirmed";
    public static final String BOOKING_CANCELLED = "booking.cancelled";
    public static final String PAYMENT_REFUNDED = "payment.refunded";
    public static final String POINTS_CHANGED = "loyalty.points-changed";

    public record Content(String subject, String email, String sms) {
    }

    public Content compose(String eventType, JsonNode e) {
        String booking = text(e, "bookingId");
        return switch (eventType) {
            case BOOKING_CONFIRMED -> new Content(
                    "Your TripForge booking " + booking + " is confirmed",
                    "Thank you for booking with TripForge. Your booking " + booking + " is confirmed"
                            + money(e, " (total ", ")") + "." + items(e)
                            + " You can see and manage it in My trips.",
                    "TripForge: booking " + booking + " is confirmed. Details in My trips.");
            case BOOKING_CANCELLED -> new Content(
                    "Your TripForge booking " + booking + " has been cancelled",
                    "Your booking " + booking + " has been cancelled"
                            + (e.hasNonNull("reason") ? " (" + e.get("reason").asText() + ")" : "") + "."
                            + " Any payment taken will be refunded.",
                    "TripForge: booking " + booking + " has been cancelled.");
            case PAYMENT_REFUNDED -> new Content(
                    "Your TripForge refund" + (booking.isEmpty() ? "" : " for booking " + booking),
                    "We have refunded" + money(e, " ", "") + " to your card"
                            + (booking.isEmpty() ? "" : " for booking " + booking)
                            + ". It can take a few days to appear on your statement.",
                    "TripForge: we have refunded" + money(e, " ", "") + " to your card.");
            case POINTS_CHANGED -> pointsChanged(e);
            default -> throw new IllegalArgumentException("No message for event type " + eventType);
        };
    }

    private Content pointsChanged(JsonNode e) {
        long delta = e.path("delta").asLong();
        String reason = text(e, "reason");
        String change = switch (reason) {
            case "REDEEM" -> "You redeemed " + Math.abs(delta) + " points.";
            case "REVERSAL" -> Math.abs(delta) + " points were removed after a cancellation.";
            default -> "You earned " + delta + " points.";
        };
        String tier = text(e, "tier");
        String previous = text(e, "previousTier");
        String tierLine = (!tier.isEmpty() && !previous.isEmpty() && !tier.equals(previous))
                ? " Your tier is now " + tier + "." : "";
        String body = change + " Your balance is " + e.path("balance").asLong() + " points." + tierLine;
        return new Content("Your TripForge points", body, "TripForge: " + body);
    }

    private static String items(JsonNode e) {
        JsonNode items = e.path("items");
        if (!items.isArray() || items.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(" Your trip:");
        for (JsonNode item : items) {
            String description = text(item, "description");
            sb.append(" ").append(text(item, "type").toLowerCase())
                    .append(description.isEmpty() ? "" : " " + description).append(";");
        }
        return sb.substring(0, sb.length() - 1) + ".";
    }

    private static String money(JsonNode e, String prefix, String suffix) {
        JsonNode amount = first(e, "totalAmount", "total", "amount");
        if (amount == null) {
            return "";
        }
        String currency = text(e, "currency");
        return prefix + amount.decimalValue().setScale(2, RoundingMode.HALF_EVEN).toPlainString() + (currency.isEmpty() ? "" : " " + currency) + suffix;
    }

    static JsonNode first(JsonNode e, String... names) {
        for (String name : names) {
            if (e.hasNonNull(name)) {
                return e.get(name);
            }
        }
        return null;
    }

    static String text(JsonNode e, String name) {
        return e.hasNonNull(name) ? e.get(name).asText() : "";
    }
}
