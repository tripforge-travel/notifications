package travel.tripforge.notifications.message;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SentMessageRepository extends JpaRepository<SentMessage, Long> {

    boolean existsByEventKeyAndChannel(String eventKey, Channel channel);

    Page<SentMessage> findByCustomerId(String customerId, Pageable pageable);

    Optional<SentMessage> findFirstByBookingIdOrderByIdAsc(String bookingId);
}
