package wrzesniak.rafal.my.multimedia.manager.util;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.net.URI;
import java.net.URL;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProductUrlsTest {

    private static final String HYPERION = "https://lubimyczytac.pl/ksiazka/231216/hyperion";

    private static URL url(String value) throws Exception {
        return URI.create(value).toURL();
    }

    private static Document pageWithCanonical(String href) {
        return Jsoup.parse("<html><head><link rel=\"canonical\" href=\"" + href + "\"></head><body></body></html>");
    }

    @ParameterizedTest
    @CsvSource({
            "https://lubimyczytac.pl/ksiazka/231216/hyperion?utm_source=facebook, " + HYPERION,
            "https://lubimyczytac.pl/ksiazka/231216/hyperion#opinie, " + HYPERION,
            "https://lubimyczytac.pl/ksiazka/231216/hyperion/, " + HYPERION,
            "https://LubimyCzytac.PL/ksiazka/231216/hyperion, " + HYPERION,
            "https://www.filmweb.pl/film/Kiler-1997-529/?ref=search, https://www.filmweb.pl/film/Kiler-1997-529",
            "https://www.filmweb.pl/film/%C5%BBycie-2000-1, https://www.filmweb.pl/film/%C5%BBycie-2000-1",
            "http://localhost:8080/page/, http://localhost:8080/page",
    })
    void shouldNormalizeTheSamePageToOneUrl(String given, String expected) throws Exception {
        assertEquals(expected, ProductUrls.normalize(url(given)).toString());
    }

    @Test
    void shouldLeaveACleanUrlUnchanged() throws Exception {
        assertEquals(HYPERION, ProductUrls.normalize(url(HYPERION)).toString());
    }

    @Test
    void shouldUseThePagesCanonicalUrl() throws Exception {
        URL requested = url("https://lubimyczytac.pl/ksiazka/231216/zly-slug");

        assertEquals(HYPERION, ProductUrls.canonical(pageWithCanonical(HYPERION + "?x=1"), requested).toString());
    }

    @Test
    void shouldIgnoreCanonicalUrlOnAnotherHost() throws Exception {
        URL requested = url(HYPERION);

        assertEquals(HYPERION, ProductUrls.canonical(pageWithCanonical("https://evil.example/ksiazka/1/x"), requested).toString());
    }

    @Test
    void shouldIgnoreCanonicalUrlOfAnotherKindOfPage() throws Exception {
        URL requested = url(HYPERION);

        assertEquals(HYPERION, ProductUrls.canonical(pageWithCanonical("https://lubimyczytac.pl/"), requested).toString());
    }

    @Test
    void shouldFallBackToTheNormalizedRequestedUrl() throws Exception {
        URL requested = url(HYPERION + "?utm_source=x");

        assertEquals(HYPERION, ProductUrls.canonical(Jsoup.parse("<html></html>"), requested).toString());
        assertEquals(HYPERION, ProductUrls.canonical(pageWithCanonical("/ksiazka/231216/hyperion"), requested).toString());
        assertEquals(HYPERION, ProductUrls.canonical(pageWithCanonical(""), requested).toString());
    }
}
