package wrzesniak.rafal.my.multimedia.manager.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import wrzesniak.rafal.my.multimedia.manager.domain.user.UserDynamo;
import wrzesniak.rafal.my.multimedia.manager.util.JwtTokenDecoder;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "application.cors.allowed-origins=https://app.example.test")
class WebBoundaryTest {

    private static final String VALID_TOKEN = "Bearer valid";

    @Autowired
    private WebApplicationContext context;

    @MockitoSpyBean
    private JwtTokenDecoder jwtTokenDecoder;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        doReturn("user").when(jwtTokenDecoder).parseUsernameFromAuthorizationHeader(VALID_TOKEN);
    }

    @Test
    void shouldAllowConfiguredOrigin() throws Exception {
        mockMvc.perform(options("/book/list")
                        .header("Origin", "https://app.example.test")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://app.example.test"));
    }

    @Test
    void shouldRejectOtherOrigins() throws Exception {
        mockMvc.perform(options("/book/list")
                        .header("Origin", "https://evil.example.test")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void shouldRejectTooLargePage() throws Exception {
        mockMvc.perform(get("/book/list")
                        .param("listId", "some-list")
                        .param("pageSize", "101")
                        .header("Authorization", VALID_TOKEN))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectNonPositiveNumberOfPositions() throws Exception {
        mockMvc.perform(get("/book/lastFinished")
                        .param("productType", "BOOK")
                        .param("numberOfPositions", "-1")
                        .header("Authorization", VALID_TOKEN))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldAnswer401ForForgedToken() throws Exception {
        // Header and payload only: what anyone could write by hand, without Cognito's signature.
        String forged = "eyJhbGciOiJub25lIn0.eyJzdWIiOiJzb21lb25lIn0.";
        mockMvc.perform(get("/book/list")
                        .param("listId", "some-list")
                        .header("Authorization", forged))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldAnswer401WithoutToken() throws Exception {
        mockMvc.perform(get("/book/list").param("listId", "some-list"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/user/register"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldNotPutEmailInLogs() {
        assertFalse(new UserDynamo("sub", "Ala", "ala@example.test").toString().contains("ala@example.test"));
    }
}
