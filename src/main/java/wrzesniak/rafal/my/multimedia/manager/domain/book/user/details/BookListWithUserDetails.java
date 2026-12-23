package wrzesniak.rafal.my.multimedia.manager.domain.book.user.details;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;
import wrzesniak.rafal.my.multimedia.manager.domain.content.ContentListDynamo;
import wrzesniak.rafal.my.multimedia.manager.domain.content.ContentListType;
import wrzesniak.rafal.my.multimedia.manager.domain.content.ListWithUserDetails;

import java.util.List;

import static wrzesniak.rafal.my.multimedia.manager.domain.content.ContentListType.BOOK_LIST;

@With
@Value
@Builder
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class BookListWithUserDetails implements ListWithUserDetails {

    @EqualsAndHashCode.Include
    String id;
    String name;
    int productsNumber;
    boolean allBooksList;
    ContentListType listType;
    List<BookWithUserDetailsDto> bookWithUserDetailsDtos;

    public static BookListWithUserDetails of(ContentListDynamo contentListDynamo, List<BookWithUserDetailsDto> bookWithUserDetailsDtos, int productsNumber) {
        return BookListWithUserDetails.builder()
                .id(contentListDynamo.getListId())
                .name(contentListDynamo.getListName())
                .allBooksList(contentListDynamo.isAllContentList())
                .productsNumber(productsNumber)
                .listType(BOOK_LIST)
                .bookWithUserDetailsDtos(bookWithUserDetailsDtos)
                .build();
    }
}
