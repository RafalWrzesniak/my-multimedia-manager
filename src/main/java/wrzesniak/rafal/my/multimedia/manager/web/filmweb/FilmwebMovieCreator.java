package wrzesniak.rafal.my.multimedia.manager.web.filmweb;

import wrzesniak.rafal.my.multimedia.manager.util.ProductUrls;
import dev.failsafe.Failsafe;
import dev.failsafe.RetryPolicy;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import wrzesniak.rafal.my.multimedia.manager.domain.movie.objects.MovieDynamo;
import wrzesniak.rafal.my.multimedia.manager.domain.movie.objects.SeriesInfo;
import wrzesniak.rafal.my.multimedia.manager.domain.validation.filmweb.FilmwebMovieUrl;
import wrzesniak.rafal.my.multimedia.manager.util.StringFunctions;
import wrzesniak.rafal.my.multimedia.manager.web.WebOperations;

import java.math.BigDecimal;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.FormatStyle;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static wrzesniak.rafal.my.multimedia.manager.domain.mapper.DtoMapper.nullIfEmpty;
import static wrzesniak.rafal.my.multimedia.manager.util.StringFunctions.firstNotEmpty;


@Service
@Validated
@RequiredArgsConstructor
public class FilmwebMovieCreator {

    private final static String ITEMPROP = "itemprop";
    private final static String CLASS = "class";
    private final static String HREF = "href";

    private final WebOperations webOperations;
    private final RetryPolicy<Object> retryPolicy;

    @SneakyThrows
    public MovieDynamo createMovieFromUrl(@FilmwebMovieUrl URL filmwebUrl) {
        AtomicReference<Document> parsedUrlAtomic = new AtomicReference<>();
        Failsafe.with(retryPolicy).run(() -> parsedUrlAtomic.set(webOperations.parseUrl(filmwebUrl)));
        Document document = parsedUrlAtomic.get();

        return MovieDynamo.builder()
                .title(firstNotEmpty(parseTitle(document), parsePolishTitle(document)))
                .filmwebUrl(ProductUrls.canonical(document, filmwebUrl))
                .polishTitle(parsePolishTitle(document))
                .releaseDate(parseReleaseDate(document))
                .runtimeMins(parseDuration(document))
                .rating(BigDecimal.valueOf(parseRating(document)))
                .ratingVotes(parseRatingCount(document))
                .genreList(nullIfEmpty(parseGenres(document)))
                .countryList(nullIfEmpty(parseCountries(document)))
                .plotLocal(parseDescription(document))
                .webImageUrl(parseImage(document))
                .createdOn(LocalDateTime.now())
                .seriesInfo(parseSeriesInfo(document))
                .build();
    }

    String parseTitle(Document document) {
        Element element = document.getElementsByAttributeValue("class", "filmCoverSection__originalTitle").first();
        return Objects.isNull(element) ? "" : element.ownText();
    }

    String parsePolishTitle(Document document) {
        return document.getElementsByAttributeValue(ITEMPROP, "name").first().text();
    }
    
    LocalDate parseReleaseDate(Document document) {
        try {
            return LocalDate.parse(document.getElementsByAttributeValue(ITEMPROP, "datePublished").first().attr("content"), DateTimeFormatter.ofPattern("d.MM.yyyy"));
        } catch(DateTimeParseException _) {
            String foundStringDate = document.getElementsByAttributeValue(ITEMPROP, "datePublished").text();
            return LocalDate.parse(foundStringDate.substring(0, StringFunctions.findLastDigitIndexBeforeComma(foundStringDate)+1), DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(Locale.of("pl", "PL")));
        } catch (NullPointerException _) {
            Elements keywords = document.getElementsByAttributeValueContaining(CLASS, "filmInfo__group");
            String globalPremiereDateString = "globalPremiereDate";
            String globalPremiereDateRawString = keywords.stream()
                    .map(Element::firstChild)
                    .filter(Objects::nonNull)
                    .map(Node::toString)
                    .filter(s -> s.contains(globalPremiereDateString))
                    .findFirst()
                    .orElseThrow();
            String globalPremiereDate = globalPremiereDateRawString
                    .substring(globalPremiereDateRawString.indexOf(globalPremiereDateString) + globalPremiereDateString.length(), globalPremiereDateRawString.indexOf(globalPremiereDateString) + globalPremiereDateString.length() + 15)
                    .replaceAll("[\":, ]", "");
            return LocalDate.parse(globalPremiereDate);
        }
    }
    
    Integer parseDuration(Document document) {
        return Optional.ofNullable(document.getElementsByAttributeValue(ITEMPROP, "timeRequired").first())
                .map(element -> element.attr("data-duration"))
                .map(Integer::valueOf)
                .orElse(null);
    }
    
    double parseRating(Document document) {
        try {
            return Double.parseDouble(document.getElementsByAttributeValue(CLASS, "filmRating__rateValue").first().text().replaceAll(",", "."));
        } catch (NumberFormatException | NullPointerException _) {
            return 0;
        }
    }

    int parseRatingCount(Document document) {
        try {
            return Integer.parseInt(document.getElementsByAttributeValueContaining(CLASS, "filmRating--filmRate").first().attr("data-count"));
        } catch (NumberFormatException | NullPointerException _) {
            return 0;
        }
    }

    String parseDescription(Document document) {
        return document.getElementsByAttributeValue(ITEMPROP, "description").first().text();
    }

    Set<String> parseGenres(Document document) {
        return document.getElementsByAttributeValue(ITEMPROP, "genre").stream().map(Element::text).collect(Collectors.toSet());
    }

    Set<String> parseCountries(Document document) {
        Set<String> filmGenres = parseSetOfTextHrefAttributes(document, "/ranking/film/country");
        return filmGenres.isEmpty() ? parseSetOfTextHrefAttributes(document, "/ranking/serial/country") : filmGenres;
    }

    private Set<String> parseSetOfTextHrefAttributes(Document document, String href) {
        return document.getElementsByAttributeValueContaining(HREF, href).stream().map(Element::text).collect(Collectors.toSet());
    }

    public String parseImage(Document document) {
        return document.getElementsByAttributeValue(ITEMPROP, "image").first().attr("content");
    }

    @SneakyThrows
    public SeriesInfo parseSeriesInfo(Document document) {
        Element sourceElement = document.getElementsByAttributeValue(CLASS, "source").first();
        if(sourceElement == null || sourceElement.firstChild() == null) {
            return null;
        }
        String parsed = sourceElement.firstChild().toString();
        Pattern seasonPattern = Pattern.compile("'count'\\s*:\\s*(\\d+)");
        Pattern episodePattern = Pattern.compile("setSource\\(\"allEpisodesCount\",\\s*(\\d+)\\s*\\)");
        int seasonCount = findNumberFromPatter(seasonPattern, parsed);
        int episodesCount = findNumberFromPatter(episodePattern, parsed);
        return new SeriesInfo(seasonCount, episodesCount);
    }

    private int findNumberFromPatter(Pattern pattern, String text) {
        Matcher seasonMatcher = pattern.matcher(text);
        seasonMatcher.find();
        return Integer.parseInt(seasonMatcher.group(1));
    }

}
