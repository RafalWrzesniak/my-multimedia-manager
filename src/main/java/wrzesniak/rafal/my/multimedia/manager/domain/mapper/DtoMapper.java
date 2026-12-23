package wrzesniak.rafal.my.multimedia.manager.domain.mapper;

import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import wrzesniak.rafal.my.multimedia.manager.domain.book.objects.BookDto;
import wrzesniak.rafal.my.multimedia.manager.domain.book.objects.BookDynamo;
import wrzesniak.rafal.my.multimedia.manager.domain.book.objects.ISBN;
import wrzesniak.rafal.my.multimedia.manager.domain.game.objects.GameDto;
import wrzesniak.rafal.my.multimedia.manager.domain.game.objects.GameDynamo;

import java.math.BigDecimal;
import java.net.URL;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static lombok.AccessLevel.PRIVATE;
import static wrzesniak.rafal.my.multimedia.manager.util.StringFunctions.toURL;

@Slf4j
@NoArgsConstructor(access = PRIVATE)
public class DtoMapper {

    public static BookDynamo mapToBook(BookDto bookDto) {
        return BookDynamo.builder()
                .title(bookDto.getName())
                .author(bookDto.getAuthor().getName())
                .category(bookDto.getGenre().substring(bookDto.getGenre().lastIndexOf("/") + 1))
                .description(bookDto.getDescription())
                .publisher(bookDto.getPublisher())
                .numberOfPages(bookDto.getNumberOfPages())
                .isbn(ISBN.of(bookDto.getIsbn()))
                .lubimyCzytacUrl(toURL(bookDto.getUrl()))
                .datePublished(bookDto.getDatePublished())
                .series(bookDto.getSeries())
                .createdOn(LocalDateTime.now())
                .webImageUrl(bookDto.getImage())
                .build();
    }

    public static GameDynamo mapToGame(GameDto gameDto) {
        return GameDynamo.builder()
                .title(gameDto.getName())
                .gryOnlineUrl(gameDto.getUrl())
                .description(gameDto.getDescription())
                .ratingValue(Optional.ofNullable(gameDto.getAggregateRating()).map(GameDto.AggregateRating::ratingValue).orElse(BigDecimal.ZERO))
                .ratingCount(Optional.ofNullable(gameDto.getAggregateRating()).map(GameDto.AggregateRating::ratingCount).orElse(0))
                .studio(gameDto.getAuthor().name())
                .publisher(gameDto.getPublisher())
                .playModes(toSetWithoutNulls(gameDto.getPlayMode()))
                .gamePlatform(toSetWithoutNulls(gameDto.getGamePlatform()))
                .genreList(nullIfEmpty(toSetWithoutNulls(gameDto.getGenre())))
                .releaseDate(gameDto.getReleaseDate())
                .webImageUrl(Optional.ofNullable(gameDto.getImage()).map(URL::toString).orElse(null))
                .createdOn(LocalDateTime.now())
                .build();
    }

    private static <T> Set<T> toSetWithoutNulls(Collection<T> values) {
        return Optional.ofNullable(values).stream()
                .flatMap(Collection::stream)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    public static Set<String> nullIfEmpty(Set<String> values) {
        return values.isEmpty() ? null : values;
    }
}
