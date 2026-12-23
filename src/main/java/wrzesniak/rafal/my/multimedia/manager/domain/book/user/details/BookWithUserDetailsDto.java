package wrzesniak.rafal.my.multimedia.manager.domain.book.user.details;

import lombok.Builder;
import wrzesniak.rafal.my.multimedia.manager.domain.book.objects.BookDynamo;
import wrzesniak.rafal.my.multimedia.manager.domain.book.objects.BookFormat;
import wrzesniak.rafal.my.multimedia.manager.domain.book.objects.Series;
import wrzesniak.rafal.my.multimedia.manager.domain.product.ProductFields;
import wrzesniak.rafal.my.multimedia.manager.domain.product.ProductWithUserDetails;

import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Builder
public record BookWithUserDetailsDto(String id,
                                     String title,
                                     String category,
                                     String description,
                                     String publisher,
                                     int numberOfPages,
                                     String isbn,
                                     String author,
                                     URL lubimyCzytacUrl,
                                     BookFormat bookFormat,
                                     LocalDate datePublished,
                                     LocalDateTime createdOn,
                                     LocalDateTime updatedOn,
                                     Series series,
                                     LocalDate readOn,
                                     String webImageUrl) implements ProductWithUserDetails {

    public static final ProductFields<BookWithUserDetailsDto> FIELDS = new ProductFields<BookWithUserDetailsDto>()
            .sortable("id", BookWithUserDetailsDto::id)
            .sortable("title", BookWithUserDetailsDto::title)
            .sortable("category", BookWithUserDetailsDto::category)
            .sortable("description", BookWithUserDetailsDto::description)
            .sortable("publisher", BookWithUserDetailsDto::publisher)
            .sortable("author", BookWithUserDetailsDto::author)
            .sortable("isbn", BookWithUserDetailsDto::isbn)
            .sortable("series", BookWithUserDetailsDto::series)
            .sortable("bookFormat", BookWithUserDetailsDto::bookFormat)
            .sortable("numberOfPages", BookWithUserDetailsDto::numberOfPages)
            .sortable("datePublished", BookWithUserDetailsDto::datePublished)
            .sortable("createdOn", BookWithUserDetailsDto::createdOn)
            .sortable("updatedOn", BookWithUserDetailsDto::updatedOn)
            .sortable("readOn", BookWithUserDetailsDto::readOn);

    public static BookWithUserDetailsDto of(BookDynamo bookDynamo, BookUserDetailsDynamo bookUserDetailsDynamo) {
        return BookWithUserDetailsDto.builder()
                .id(bookDynamo.getId())
                .title(bookDynamo.getTitle())
                .category(bookDynamo.getCategory())
                .description(bookDynamo.getDescription())
                .publisher(bookDynamo.getPublisher())
                .numberOfPages(bookDynamo.getNumberOfPages())
                .isbn(bookDynamo.getIsbn().getValue())
                .author(bookDynamo.getAuthor())
                .lubimyCzytacUrl(bookDynamo.getLubimyCzytacUrl())
                .bookFormat(bookUserDetailsDynamo.getBookFormat())
                .datePublished(bookDynamo.getDatePublished())
                .createdOn(bookUserDetailsDynamo.getCreatedOn())
                .updatedOn(bookUserDetailsDynamo.getUpdatedOn())
                .readOn(bookUserDetailsDynamo.getReadOn())
                .series(bookDynamo.getSeries())
                .webImageUrl(bookDynamo.getWebImageUrl())
                .build();
    }

}
