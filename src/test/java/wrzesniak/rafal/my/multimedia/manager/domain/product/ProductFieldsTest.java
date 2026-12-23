package wrzesniak.rafal.my.multimedia.manager.domain.product;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import wrzesniak.rafal.my.multimedia.manager.domain.game.objects.GamePlatform;
import wrzesniak.rafal.my.multimedia.manager.domain.game.user.details.GameWithUserDetailsDto;
import wrzesniak.rafal.my.multimedia.manager.domain.movie.user.details.MovieWithUserDetailsDto;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class ProductFieldsTest {

    private static final GameWithUserDetailsDto SHORT = game("short", 5);
    private static final GameWithUserDetailsDto LONG = game("long", 50);
    private static final GameWithUserDetailsDto NOT_PLAYED = game("not played", null);

    @Test
    void shouldPutProductsWithoutValueLastInBothDirections() {
        assertThat(sorted("playedHours", true)).containsExactly(SHORT, LONG, NOT_PLAYED);
        assertThat(sorted("playedHours", false)).containsExactly(LONG, SHORT, NOT_PLAYED);
    }

    @ParameterizedTest
    @ValueSource(strings = {"genreList", "webImageUrl", "class", "unknown"})
    void shouldKeepOrderForOtherFields(String field) {
        assertThat(sorted(field, true)).containsExactly(NOT_PLAYED, LONG, SHORT);
    }

    @Test
    void shouldFilterByTextIgnoringCase() {
        GameWithUserDetailsDto game = GameWithUserDetailsDto.builder().title("Wiedźmin").gamePlatform(Set.of(GamePlatform.PS5)).build();

        assertThat(GameWithUserDetailsDto.FIELDS.contains(game, "title", "WIEDŹ")).isTrue();
        assertThat(GameWithUserDetailsDto.FIELDS.contains(game, "gamePlatform", "ps5")).isTrue();
        assertThat(GameWithUserDetailsDto.FIELDS.contains(game, "studio", "x")).isFalse();
        assertThat(GameWithUserDetailsDto.FIELDS.contains(game, "unknown", "x")).isFalse();
    }

    @Test
    void shouldFindMovieByOriginalTitleUnderTheNameUsedByFrontend() {
        MovieWithUserDetailsDto movie = MovieWithUserDetailsDto.builder().title("Bridge of Spies").polishTitle("Most szpiegów").build();

        assertThat(MovieWithUserDetailsDto.FIELDS.contains(movie, "titleOrg", "bridge")).isTrue();
    }

    private static List<GameWithUserDetailsDto> sorted(String field, boolean ascending) {
        return Stream.of(NOT_PLAYED, LONG, SHORT).sorted(GameWithUserDetailsDto.FIELDS.comparator(field, ascending)).toList();
    }

    private static GameWithUserDetailsDto game(String title, Integer playedHours) {
        return GameWithUserDetailsDto.builder().title(title).playedHours(playedHours).build();
    }
}
