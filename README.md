# notifications

Email and SMS messages to TripForge customers, and the sent log. Sending is event-driven. Owned by
the Customer team; runs in `tripforge-customer`. Java 17, Spring Boot 3.3.5.

## API

| Method | Path | |
|---|---|---|
| `GET` | `/messages?customerId=&page=0&size=50` | The customer's sent log, newest first: `{messages, page, size, total}`; each message has `eventType`, `bookingId`, `channel`, `recipient`, `subject`, `body`, `status`, `sender`, `sentAt`. |

## Events consumed (consumer group `notifications`)

| Topic | Channels (default) | Message |
|---|---|---|
| `booking.confirmed` | EMAIL, SMS | booking confirmation with total and items |
| `booking.cancelled` | EMAIL, SMS | cancellation (with the reason, if given) |
| `payment.refunded` | EMAIL | refund amount |
| `loyalty.points-changed` | EMAIL | points earned / redeemed / reversed, balance, new tier |

- **Who:** `customerId` from the event. A `payment.refunded` without one is matched to the customer of
  an earlier message for the same `bookingId`; an event with neither is logged and skipped.
- **Address:** `contact.email` / `email` and `contact.phone` / `phone` from the event when present;
  otherwise the message is addressed `customer:<id>` for the provider to resolve.
- **Once only:** `(event key, channel)` is unique in the sent log. The event key is the event's
  `eventId` if it has one, else its topic/partition/offset, so a redelivered event is not sent again.

## Senders

`MessageSender` is the pluggable delivery interface, chosen with `notifications.sender`. The only
implementation here is `sent-log` (test environments): nothing leaves TripForge and "sending" is
the row written to the sent log. A real email/SMS provider is another `MessageSender`. A sender that
throws makes the event be retried.

## Data

PostgreSQL, Flyway migrations in `src/main/resources/db/migration`: `sent_message`.

## Configuration

| Key / env | Default | |
|---|---|---|
| `DB_HOST`, `DB_PORT`, `DB_NAME` | `localhost`, `5432`, `notifications` | perf: `notifications_perf`. |
| `DB_USERNAME`, `DB_PASSWORD` | | Secret `tripforge/<env>/notifications/db`. |
| `KAFKA_BOOTSTRAP` | `localhost:9092` | Set by the platform. |
| `notifications.sender` | `sent-log` | |
| `notifications.channels.[<topic>]` | see table | Channels per event. |
| `notifications.messages.default-page-size` / `max-page-size` | `50` / `200` | |

## Build and deploy

`mvn -B -ntp verify` (JDK 17) builds `target/app.jar`. Deployed with the platform chart and
`deploy/values*.yaml`. Actuator: `health` (liveness/readiness), `info`, `env`, `prometheus`.
