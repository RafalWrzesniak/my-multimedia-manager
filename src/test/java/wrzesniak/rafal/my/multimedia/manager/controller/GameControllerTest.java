package wrzesniak.rafal.my.multimedia.manager.controller;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import wrzesniak.rafal.my.multimedia.manager.domain.error.ProductNotFoundException;
import wrzesniak.rafal.my.multimedia.manager.domain.game.GameFacade;
import wrzesniak.rafal.my.multimedia.manager.util.JwtTokenDecoder;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GameControllerTest {

    private static final String ID = "https://www.gry-online.pl/gry/some-game/z1";

    private final GameFacade gameFacade = mock(GameFacade.class);
    private final JwtTokenDecoder jwtTokenDecoder = mock(JwtTokenDecoder.class);
    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new GameController(gameFacade))
            .setCustomArgumentResolvers(new CurrentUserArgumentResolver(jwtTokenDecoder))
            .setControllerAdvice(new ExceptionHandlerAdvice())
            .build();

    @Test
    void shouldFilterByTextExactlyAsGiven() throws Exception {
        mockMvc.perform(get("/game/list").param("listId", "list").param("propertyName", "title").param("value", "żółć-2")
                        .header("Authorization", "token"))
                .andExpect(status().isOk());

        verify(gameFacade).findListProductsWithRequest(eq("list"), eq("title"), eq("żółć-2"), any(), any());
    }

    @Test
    void shouldFinishGameForTheUserFromTheToken() throws Exception {
        when(jwtTokenDecoder.parseUsernameFromAuthorizationHeader("token")).thenReturn("user");

        mockMvc.perform(post("/game/finishGame").param("gameId", ID).param("finishDate", "2026-01-02").param("playedHours", "5")
                        .param("username", "someone-else").header("Authorization", "token"))
                .andExpect(status().isOk());

        verify(gameFacade).markProductAsFinished(ID, LocalDate.of(2026, 1, 2), "user");
        verify(gameFacade).setHoursPlayedForUser(ID, 5, "user");
    }

    @Test
    void shouldAnswer400ForInvalidUrl() throws Exception {
        mockMvc.perform(post("/game/createGameUrl").param("url", "not-a-url").header("Authorization", "token"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldAnswer404ForUnknownProduct() throws Exception {
        doThrow(new ProductNotFoundException()).when(gameFacade).addProductToList(any(), any(), any());

        mockMvc.perform(post("/game/list/add").param("listId", "list").param("productId", ID).header("Authorization", "token"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldAnswer404ForEndpointsNotAvailableForGames() throws Exception {
        mockMvc.perform(post("/game/create").param("url", ID).header("Authorization", "token"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/game/finish").param("id", ID).header("Authorization", "token"))
                .andExpect(status().isNotFound());
    }
}
