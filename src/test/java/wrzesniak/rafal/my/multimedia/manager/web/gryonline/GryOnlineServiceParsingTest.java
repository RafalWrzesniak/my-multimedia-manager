package wrzesniak.rafal.my.multimedia.manager.web.gryonline;

import dev.failsafe.RetryPolicy;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.json.JsonMapper;
import wrzesniak.rafal.my.multimedia.manager.domain.game.objects.GameDynamo;
import wrzesniak.rafal.my.multimedia.manager.domain.game.objects.GamePlatform;
import wrzesniak.rafal.my.multimedia.manager.domain.mapper.DtoMapper;
import wrzesniak.rafal.my.multimedia.manager.web.PageFetcher;
import wrzesniak.rafal.my.multimedia.manager.web.WebOperations;

import java.net.URL;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static wrzesniak.rafal.my.multimedia.manager.domain.game.objects.GamePlatform.*;
import static wrzesniak.rafal.my.multimedia.manager.util.StringFunctions.toURL;

// Works on HTML given in the test, unlike GryOnlineServiceTest, which reads the real pages.
class GryOnlineServiceParsingTest {

    private static final URL GAME_URL = toURL("https://www.gry-online.pl/gry/some-game/z1");
    private static final String GAME_DATA = """
            {"about": {"name": "Some game", "description": "d", "image": "https://cdn.example.test/a.jpg",
             "publisher": {"name": "p"}, "author": {"name": "a"}, "genre": ["Akcji"], "playMode": "SinglePlayer",
             "gamePlatform": ["PC Windows", "PlayStation 2", "Xbox One", "Nintendo Switch"]}}""";

    private final WebOperations webOperations = mock(WebOperations.class);
    private final GryOnlineService service = new GryOnlineService(JsonMapper.builder().build(),
            new PageFetcher(webOperations, RetryPolicy.ofDefaults()));

    @Test
    void shouldSkipUnsupportedPlatformsAndKeepTheGame() throws Exception {
        givenPage(gameData() + release("PC Windows", "9 grudnia 2024"));

        GameDynamo game = DtoMapper.mapToGame(service.createGameDtoFromUrl(GAME_URL, null).orElseThrow());

        assertThat(game.getGamePlatform()).containsExactlyInAnyOrder(PC, XBOX_ONE, Switch);
    }

    @ParameterizedTest
    @CsvSource({"PC, 2024-12-09", "PS5, 2025-04-17", "Switch, 2026-05-12", "XSX, 2024-12-10"})
    void shouldUseReleaseDateOfTheChosenPlatform(GamePlatform platform, LocalDate expected) throws Exception {
        givenPage(gameData() + release("Xbox One", "1 stycznia 2020") + release("Nintendo Switch", "12 maja 2026")
                + release("PlayStation 5", "17 kwietnia 2025") + release("PC Windows", "9 grudnia 2024")
                + release("Xbox Series X/S", "10 grudnia 2024"));

        assertThat(service.createGameDtoFromUrl(GAME_URL, platform).orElseThrow().getReleaseDate()).isEqualTo(expected);
    }

    @Test
    void shouldAcceptGameWithoutFullReleaseDate() throws Exception {
        givenPage(gameData() + release("PC Windows", "2027"));

        assertThat(service.createGameDtoFromUrl(GAME_URL, PC).orElseThrow().getReleaseDate()).isNull();
    }

    @Test
    void shouldReturnEmptyForPageWithoutGameData() throws Exception {
        givenPage("<p>nothing here</p>");

        assertThat(service.createGameDtoFromUrl(GAME_URL, PC)).isEmpty();
    }

    private void givenPage(String html) throws Exception {
        when(webOperations.parseUrl(GAME_URL)).thenReturn(Jsoup.parse(html));
    }

    private static String gameData() {
        return "<script type=\"application/ld+json\">" + GAME_DATA + "</script>";
    }

    private static String release(String platform, String date) {
        return """
                <div class="S016meta-plat-box2"><img class="plat-ico" alt="%s">
                <div><p class="S016meta-plat-tit"><b>%s</b></p><p class="S016meta-s-p5"><span>%s</span></p></div></div>
                """.formatted(platform, platform, date);
    }
}
