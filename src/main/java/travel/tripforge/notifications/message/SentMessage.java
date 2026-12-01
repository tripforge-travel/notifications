package travel.tripforge.notifications.message;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** A row of the sent log. */
@Entity
@Table(name = "sent_message")
public class SentMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_key", nullable = false)
    private String eventKey;

    @Column(name = "event_type", nullable = false)
    private String eventType;

    @Column(name = "customer_id", nullable = false)
    private String customerId;

    @Column(name = "booking_id")
    private String bookingId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Channel channel;

    @Column(nullable = false)
    private String recipient;

    private String subject;

    @Column(nullable = false)
    private String body;

    @Column(nullable = false)
    private String status;

    @Column(nullable = false)
    private String sender;

    @Column(name = "provider_message_id")
    private String providerMessageId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected SentMessage() {
    }

    public SentMessage(String eventKey, String eventType, String customerId, String bookingId,
                       OutboundMessage message, String status, String sender, String providerMessageId,
                       Instant createdAt) {
        this.eventKey = eventKey;
        this.eventType = eventType;
        this.customerId = customerId;
        this.bookingId = bookingId;
        this.channel = message.channel();
        this.recipient = message.recipient();
        this.subject = message.subject();
        this.body = message.body();
        this.status = status;
        this.sender = sender;
        this.providerMessageId = providerMessageId;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getEventKey() {
        return eventKey;
    }

    public String getEventType() {
        return eventType;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getBookingId() {
        return bookingId;
    }

    public Channel getChannel() {
        return channel;
    }

    public String getRecipient() {
        return recipient;
    }

    public String getSubject() {
        return subject;
    }

    public String getBody() {
        return body;
    }

    public String getStatus() {
        return status;
    }

    public String getSender() {
        return sender;
    }

    public String getProviderMessageId() {
        return providerMessageId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
