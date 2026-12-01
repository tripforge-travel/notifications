package travel.tripforge.notifications.message;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SentLogQuery {

    private final SentMessageRepository sentLog;
    private final NotificationProperties props;

    public SentLogQuery(SentMessageRepository sentLog, NotificationProperties props) {
        this.sentLog = sentLog;
        this.props = props;
    }

    /** A customer's messages, newest first. */
    @Transactional(readOnly = true)
    public Page<SentMessage> forCustomer(String customerId, int page, Integer size) {
        NotificationProperties.Messages m = props.messages();
        int pageSize = Math.min(size == null ? m.defaultPageSize() : Math.max(1, size), m.maxPageSize());
        Sort newestFirst = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
        return sentLog.findByCustomerId(customerId, PageRequest.of(Math.max(0, page), pageSize, newestFirst));
    }
}
