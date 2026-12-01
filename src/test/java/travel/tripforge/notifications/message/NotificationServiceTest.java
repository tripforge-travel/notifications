package travel.tripforge.notifications.message;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import travel.tripforge.notifications.config.ClockConfig;
import travel.tripforge.notifications.sender.SentLogSender;

/** Against H2 with the real migrations and the channel config from application.yaml. */
@DataJpaTest
@EnableConfigurationProperties(NotificationProperties.class)
@Import({NotificationService.class, SentLogQuery.class, MessageComposer.class, SentLogSender.class,
    ClockConfig.class})
class NotificationServiceTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Autowired
    NotificationService notifications;

    @Autowired
    SentLogQuery query;

    @Autowired
    SentMessageRepository sentLog;

    private JsonNode json(String s) throws Exception {
        return mapper.readTree(s);
    }

    private JsonNode confirmed() throws Exception {
        return json("""
                {"bookingId":"b-1","customerId":"cust-1","totalAmount":812.40,"currency":"GBP",
                 "contact":{"email":"ava@example.test"},
                 "items":[{"type":"FLIGHT","description":"LHR-JFK"},{"type":"HOTEL"}]}
                """);
    }

    @Test
    void aConfirmedBookingIsSentByEmailAndSms() throws Exception {
        int sent = notifications.handle("booking.confirmed", "booking.confirmed-0@1", confirmed());

        assertThat(sent).isEqualTo(2);
        List<SentMessage> messages = query.forCustomer("cust-1", 0, null).getContent();
        assertThat(messages).extracting(SentMessage::getChannel)
                .containsExactlyInAnyOrder(Channel.EMAIL, Channel.SMS);
        SentMessage email = messages.stream().filter(m -> m.getChannel() == Channel.EMAIL).findFirst().orElseThrow();
        assertThat(email.getRecipient()).isEqualTo("ava@example.test");
        assertThat(email.getSubject()).contains("b-1").contains("confirmed");
        assertThat(email.getBody()).contains("812.40 GBP").contains("flight LHR-JFK");
        assertThat(email.getSender()).isEqualTo("sent-log");
        assertThat(email.getStatus()).isEqualTo("SENT");
        SentMessage sms = messages.stream().filter(m -> m.getChannel() == Channel.SMS).findFirst().orElseThrow();
        assertThat(sms.getRecipient()).isEqualTo("customer:cust-1");
        assertThat(sms.getSubject()).isNull();
    }

    @Test
    void aRedeliveredEventIsNotSentAgain() throws Exception {
        notifications.handle("booking.confirmed", "booking.confirmed-0@7", confirmed());
        int again = notifications.handle("booking.confirmed", "booking.confirmed-0@7", confirmed());

        assertThat(again).isZero();
        assertThat(sentLog.count()).isEqualTo(2);
    }

    @Test
    void aRefundWithoutCustomerIdFindsTheCustomerFromTheBooking() throws Exception {
        notifications.handle("booking.confirmed", "booking.confirmed-0@1", confirmed());

        int sent = notifications.handle("payment.refunded", "payment.refunded-0@1",
                json("{\"refundId\":\"r-1\",\"bookingId\":\"b-1\",\"amount\":100.00,\"currency\":\"GBP\"}"));

        assertThat(sent).isEqualTo(1);
        assertThat(query.forCustomer("cust-1", 0, null).getContent().get(0).getBody())
                .contains("refunded 100.00 GBP");
    }

    @Test
    void anEventForNoKnownCustomerIsSkipped() throws Exception {
        assertThat(notifications.handle("payment.refunded", "k", json("{\"bookingId\":\"unknown\"}"))).isZero();
        assertThat(sentLog.count()).isZero();
    }

    @Test
    void pointsChangesAreEmailed() throws Exception {
        int sent = notifications.handle("loyalty.points-changed", "loyalty.points-changed:e-1", json("""
                {"eventId":"e-1","customerId":"cust-2","reason":"EARN","delta":812,"balance":10200,
                 "tier":"SILVER","previousTier":"BLUE"}
                """));

        assertThat(sent).isEqualTo(1);
        SentMessage m = query.forCustomer("cust-2", 0, null).getContent().get(0);
        assertThat(m.getChannel()).isEqualTo(Channel.EMAIL);
        assertThat(m.getBody()).isEqualTo("You earned 812 points. Your balance is 10200 points. "
                + "Your tier is now SILVER.");
    }

    @Test
    void theSentLogIsPagedNewestFirst() throws Exception {
        notifications.handle("booking.confirmed", "k1", confirmed());
        notifications.handle("booking.cancelled", "k2",
                json("{\"bookingId\":\"b-1\",\"customerId\":\"cust-1\",\"reason\":\"changed plans\"}"));

        var page = query.forCustomer("cust-1", 0, 3);
        assertThat(page.getTotalElements()).isEqualTo(4);
        assertThat(page.getContent()).hasSize(3);
        assertThat(page.getContent().get(0).getEventType()).isEqualTo("booking.cancelled");
        assertThat(query.forCustomer("cust-1", 0, 10_000).getSize()).isEqualTo(200);
    }
}
