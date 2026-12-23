package wrzesniak.rafal.my.multimedia.manager.domain.product;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import wrzesniak.rafal.my.multimedia.manager.domain.book.BookFacade;
import wrzesniak.rafal.my.multimedia.manager.domain.book.objects.*;
import wrzesniak.rafal.my.multimedia.manager.domain.book.service.BookCreatorService;
import wrzesniak.rafal.my.multimedia.manager.domain.book.user.details.*;
import wrzesniak.rafal.my.multimedia.manager.domain.content.*;
import wrzesniak.rafal.my.multimedia.manager.domain.dynamodb.*;
import wrzesniak.rafal.my.multimedia.manager.util.SimplePageRequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static wrzesniak.rafal.my.multimedia.manager.domain.content.ContentListType.BOOK_LIST;
import static wrzesniak.rafal.my.multimedia.manager.util.StringFunctions.toURL;

class ProductListRequestTest {

    @SuppressWarnings("unchecked")
    private final DynamoDbClientGeneric<BookDynamo> books = mock(DynamoDbClientGeneric.class);
    @SuppressWarnings("unchecked")
    private final DynamoDbClientGeneric<BookUserDetailsDynamo> details = mock(DynamoDbClientGeneric.class);
    private final ContentListDynamoService lists = mock(ContentListDynamoService.class);
    private final BookFacade facade = new BookFacade(
            new DefaultDynamoRepository<>(books, details, BookUserDetailsDynamo::new, BookWithUserDetailsDto::of),
            mock(BookCreatorService.class), lists);
    private final ContentListDynamo list = new ContentListDynamo("list", "user", BOOK_LIST, false);

    @BeforeEach
    void setUp() {
        when(lists.getListById("list", "user")).thenReturn(list);
        when(details.getItemById(anyString(), anyString())).thenReturn(Optional.empty());
        givenBook("1", "Żółta książka", new Series("Cykl", 10));
        givenBook("2", "Spider-Man", new Series("Cykl", 2));
        givenBook("3", "Bez cyklu", null);
    }

    @Test
    void shouldSortBySeriesPosition() {
        assertThat(titlesSortedBy("series")).containsExactly("Spider-Man", "Żółta książka", "Bez cyklu");
    }

    @Test
    void shouldKeepOrderForFieldThatCannotBeSorted() {
        assertThat(titlesSortedBy("lubimyCzytacUrl")).containsExactly("Żółta książka", "Spider-Man", "Bez cyklu");
    }

    private List<String> titlesSortedBy(String sortKey) {
        return facade.findListProductsWithRequest("list", null, null, new SimplePageRequest(0, 10, sortKey, "ASC"), "user")
                .getBookWithUserDetailsDtos().stream()
                .map(BookWithUserDetailsDto::title)
                .toList();
    }

    private void givenBook(String number, String title, Series series) {
        String id = "https://lubimyczytac.pl/ksiazka/" + number;
        list.addItem(new SimpleItem(id, title, "image"));
        when(books.getItemById(id)).thenReturn(Optional.of(BookDynamo.builder()
                .title(title).isbn(ISBN.empty()).series(series).lubimyCzytacUrl(toURL(id)).build()));
    }
}
