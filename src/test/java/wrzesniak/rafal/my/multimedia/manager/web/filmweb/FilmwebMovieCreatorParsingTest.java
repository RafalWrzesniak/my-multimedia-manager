package wrzesniak.rafal.my.multimedia.manager.web.filmweb;

import dev.failsafe.RetryPolicy;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import wrzesniak.rafal.my.multimedia.manager.domain.movie.objects.MovieDynamo;
import wrzesniak.rafal.my.multimedia.manager.web.PageFetcher;
import wrzesniak.rafal.my.multimedia.manager.web.WebOperations;

import java.net.URL;
import java.time.LocalDate;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static wrzesniak.rafal.my.multimedia.manager.util.StringFunctions.toURL;

// Works on HTML given in the test, unlike FilmwebMovieCreatorTest, which reads the real pages.
class FilmwebMovieCreatorParsingTest {

    private static final URL MOVIE_URL = toURL("https://www.filmweb.pl/film/Some-2024-1");
    private static final String PAGE = """
            <h1 itemprop="name">Film</h1><p itemprop="description">opis</p><meta itemprop="image" content="a.jpg">
            <span itemprop="datePublished" content="">17 kwietnia 2025</span>""";

    private final WebOperations webOperations = mock(WebOperations.class);
    private final FilmwebMovieCreator creator = new FilmwebMovieCreator(new PageFetcher(webOperations, RetryPolicy.ofDefaults()));

    @Test
    void shouldParsePolishDateWithoutChangingTheDefaultLocale() {
        Locale original = Locale.getDefault();
        Locale.setDefault(Locale.US);
        try {
            assertThat(creator.parseReleaseDate(Jsoup.parse(PAGE))).isEqualTo(LocalDate.of(2025, 4, 17));
            assertThat(Locale.getDefault()).isEqualTo(Locale.US);
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    void shouldNotSaveEmptySetsForMovieWithoutGenresAndCountries() throws Exception {
        when(webOperations.parseUrl(MOVIE_URL)).thenReturn(Jsoup.parse(PAGE));

        MovieDynamo movie = creator.createMovieFromUrl(MOVIE_URL);

        assertThat(TableSchema.fromBean(MovieDynamo.class).itemToMap(movie, true)).doesNotContainKeys("genreList", "countryList");
    }
}
