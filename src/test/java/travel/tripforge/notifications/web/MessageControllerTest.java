package travel.tripforge.notifications.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.web.servlet.MockMvc;
import travel.tripforge.notifications.message.Channel;
import travel.tripforge.notifications.message.OutboundMessage;
import travel.tripforge.notifications.message.SentLogQuery;
import travel.tripforge.notifications.message.SentMessage;

@WebMvcTest(MessageController.class)
class MessageControllerTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    SentLogQuery query;

    @Test
    void servesTheSentLog() throws Exception {
        SentMessage m = new SentMessage("k", "booking.confirmed", "cust-1", "b-1",
                new OutboundMessage(Channel.EMAIL, "ava@example.test", "Confirmed", "Body"), "SENT", "sent-log",
                "sentlog-1", Instant.parse("2026-03-01T10:00:00Z"));
        when(query.forCustomer(eq("cust-1"), eq(0), any()))
                .thenReturn(new PageImpl<>(List.of(m), PageRequest.of(0, 50), 1));

        mvc.perform(get("/messages").param("customerId", "cust-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messages[0].channel").value("EMAIL"))
                .andExpect(jsonPath("$.messages[0].recipient").value("ava@example.test"))
                .andExpect(jsonPath("$.messages[0].sentAt").value("2026-03-01T10:00:00Z"))
                .andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void customerIdIsRequired() throws Exception {
        mvc.perform(get("/messages")).andExpect(status().isBadRequest());
    }
}
