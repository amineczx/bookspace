package ma.amine.bookspace;

import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.time.LocalDate;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(properties = {"app.jwt.secret=test-secret-0123456789-0123456789-abcdef",
        "management.health.mail.enabled=false"}) // the mail sender is a mock here
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Testcontainers
class BookingIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @MockitoBean
    private JavaMailSender mailSender;

    @Test
    void bookConflictAndCancel() throws Exception {
        MimeMessage mail = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mail);
        String admin = login("admin@bookspace.local", "Admin123!");
        String user = login("user@bookspace.local", "User123!");
        String room = """
                {"name":"Test room","capacity":6,"floor":1,"equipment":["PROJECTOR"]}""";
        send(post("/api/rooms"), user, room).andExpect(status().isForbidden());
        long roomId = id(send(post("/api/rooms"), admin, room).andExpect(status().isCreated()));

        LocalDate day = LocalDate.now().plusDays(30);
        String booking = """
                {"roomId":%d,"title":"Demo","start":"%sT10:00","end":"%sT11:00","participants":4}"""
                .formatted(roomId, day, day);
        long bookingId = id(send(post("/api/bookings"), user, booking).andExpect(status().isCreated()));
        verify(mailSender, timeout(5000)).send(mail);
        send(post("/api/bookings"), admin, booking).andExpect(status().isConflict());

        // 08:00 to 20:00 in half hours; 10:00 is the fifth slot.
        mvc.perform(get("/api/rooms/{id}/availability", roomId).param("date", day.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + user))
                .andExpect(jsonPath("$.slots.length()").value(24))
                .andExpect(jsonPath("$.slots[3].available").value(true))
                .andExpect(jsonPath("$.slots[4].available").value(false))
                .andExpect(jsonPath("$.slots[6].available").value(true));
        mvc.perform(get("/api/bookings").param("roomId", "" + roomId).param("date", day.toString())
                        .param("status", "CONFIRMED").header(HttpHeaders.AUTHORIZATION, "Bearer " + admin))
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/bookings").header(HttpHeaders.AUTHORIZATION, "Bearer " + user))
                .andExpect(status().isForbidden());

        send(patch("/api/bookings/{id}/cancel", bookingId), user, "").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        // The period is free again.
        send(post("/api/bookings"), admin, booking).andExpect(status().isCreated());

        // The calendar is open to everyone, without the details of other people's bookings.
        mvc.perform(get("/api/bookings/calendar").param("from", day.toString()).param("to", day.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + user))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].mine").value(false))
                .andExpect(jsonPath("$[0].title").value(org.hamcrest.Matchers.nullValue()));
        mvc.perform(get("/api/stats").header(HttpHeaders.AUTHORIZATION, "Bearer " + user))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/stats").header(HttpHeaders.AUTHORIZATION, "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingsPerDay.length()").value(7));
    }

    private ResultActions send(MockHttpServletRequestBuilder request,
                               String token, String body) throws Exception {
        return mvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private long id(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString()).get("id").asLong();
    }

    private String login(String email, String password) throws Exception {
        ResultActions result = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)));
        return json.readTree(result.andReturn().getResponse().getContentAsString()).get("token").asText();
    }
}
