package travel.tripforge.notifications.message;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class MessageComposerTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private final MessageComposer composer = new MessageComposer();

    @Test
    void cancellationIncludesTheReason() throws Exception {
        MessageComposer.Content c = composer.compose("booking.cancelled",
                mapper.readTree("{\"bookingId\":\"b-9\",\"reason\":\"payment declined\"}"));

        assertThat(c.subject()).isEqualTo("Your TripForge booking b-9 has been cancelled");
        assertThat(c.email()).contains("(payment declined)");
        assertThat(c.sms()).isEqualTo("TripForge: booking b-9 has been cancelled.");
    }

    @Test
    void redemptionAndReversalRead() throws Exception {
        assertThat(composer.compose("loyalty.points-changed",
                mapper.readTree("{\"reason\":\"REDEEM\",\"delta\":-500,\"balance\":20,\"tier\":\"BLUE\","
                        + "\"previousTier\":\"BLUE\"}")).email())
                .isEqualTo("You redeemed 500 points. Your balance is 20 points.");
        assertThat(composer.compose("loyalty.points-changed",
                mapper.readTree("{\"reason\":\"REVERSAL\",\"delta\":-300,\"balance\":0}")).email())
                .startsWith("300 points were removed after a cancellation.");
    }

    @Test
    void recipientPrefersTheEventsAddress() throws Exception {
        assertThat(NotificationService.recipient(mapper.readTree("{\"phone\":\"+15550001\"}"), Channel.SMS, "c"))
                .isEqualTo("+15550001");
        assertThat(NotificationService.recipient(mapper.readTree("{}"), Channel.EMAIL, "c"))
                .isEqualTo("customer:c");
    }

    @Test
    void unknownEventTypeIsAnError() {
        assertThatThrownBy(() -> composer.compose("booking.created", mapper.createObjectNode()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
