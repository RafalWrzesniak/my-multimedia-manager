package wrzesniak.rafal.my.multimedia.manager.web.gryonline;

import wrzesniak.rafal.my.multimedia.manager.util.ProductUrls;
import dev.failsafe.Failsafe;
import dev.failsafe.RetryPolicy;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import wrzesniak.rafal.my.multimedia.manager.domain.game.objects.GameDto;
import wrzesniak.rafal.my.multimedia.manager.domain.game.objects.GamePlatform;
import wrzesniak.rafal.my.multimedia.manager.web.WebOperations;

import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static wrzesniak.rafal.my.multimedia.manager.util.StringFunctions.toURL;

@Slf4j
@Service
@RequiredArgsConstructor
public class GryOnlineService {

    private final ObjectMapper objectMapper;
    private final WebOperations webOperations;
    private final RetryPolicy<Object> retryPolicy;

    @SneakyThrows
    public Optional<GameDto> createGameDtoFromUrl(URL gryOnlineUrl, GamePlatform platform) {
        log.info("Trying to parse game information from {}", gryOnlineUrl);
        AtomicReference<Document> parsedUrl = new AtomicReference<>();
        Failsafe.with(retryPolicy)
                .run(() -> parsedUrl.set(webOperations.parseUrl(gryOnlineUrl)));
        Element dataElement = parsedUrl.get().getElementsByAttributeValue("type", "application/ld+json")
                .first();
        String data = Optional.ofNullable(dataElement)
                .map(Element::data)
                .orElse(null);
        if(data == null) {
            log.warn("Could not find game data on {}", gryOnlineUrl);
            return Optional.empty();
        }
        GameDto gameDto;
        try {
            gameDto = objectMapper.readValue(data, GameDtoWrapper.class).about();
        } catch (JacksonException e) {
            log.warn("Failed to map object to GameDto because `{}` from data: {}", e.getMessage(), data);
            return Optional.empty();
        }
        LocalDate releaseDate = getDateReleaseDateForPlatform(parsedUrl.get(), platform);
        gameDto.setReleaseDate(releaseDate);
        gameDto.setUrl(ProductUrls.canonical(parsedUrl.get(), gryOnlineUrl));
        Optional.ofNullable(getGameImageUrl(parsedUrl.get())).ifPresent(gameDto::setImage);
        log.info("Created GameDto: {}", gameDto);
        return Optional.of(gameDto);
    }

    private URL getGameImageUrl(Document parsedUrl) {
        return Optional.ofNullable(parsedUrl.getElementsByAttribute("data-pelna").first())
                .map(element -> toURL(element.attr("data-pelna")))
                .orElse(null);
    }

    private LocalDate getDateReleaseDateForPlatform(Document parsedUrl, GamePlatform platform) {
        Elements premiereElements = parsedUrl.getElementsByClass("S016meta-plat-box2");
        Element platformReleaseDateElement = getReleaseDateElementForPlatform(premiereElements, platform);
        Optional<String> stringDate = buildStringDateFromElement(platformReleaseDateElement);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.of("pl"));
        return stringDate
                .map(dateString -> dateString.contains(" za ") ? dateString.substring(0, dateString.indexOf(" za ")) : dateString)
                .flatMap(dateString -> parseDate(dateString, formatter))
                .orElse(null);
    }

    // Unreleased games have only a year or a quarter here.
    private Optional<LocalDate> parseDate(String dateString, DateTimeFormatter formatter) {
        try {
            return Optional.of(LocalDate.parse(dateString, formatter));
        } catch (DateTimeParseException _) {
            log.info("Release date `{}` is not a full date, skipping it", dateString);
            return Optional.empty();
        }
    }

    private Optional<String> buildStringDateFromElement(Element element) {
        return Optional.ofNullable(element)
                .map(el -> el.getElementsByClass("S016meta-s-p5").first())
                .map(Element::text);
    }

    private Element getReleaseDateElementForPlatform(Elements premiereElements, GamePlatform platform) {
        if(platform == null) {
            return premiereElements.first();
        }
        return premiereElements.stream()
                .filter(element -> element.getElementsByAttribute("alt").stream()
                        .anyMatch(icon -> platform == GamePlatform.fromString(icon.attr("alt"))))
                .findFirst()
                .orElse(premiereElements.first());
    }

    private record GameDtoWrapper(GameDto about) {}

}
