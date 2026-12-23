package wrzesniak.rafal.my.multimedia.manager.domain.book;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import wrzesniak.rafal.my.multimedia.manager.domain.book.objects.BookDynamo;
import wrzesniak.rafal.my.multimedia.manager.domain.book.service.BookCreatorService;
import wrzesniak.rafal.my.multimedia.manager.domain.book.user.details.BookUserDetailsDynamo;
import wrzesniak.rafal.my.multimedia.manager.domain.book.user.details.BookWithUserDetailsDto;
import wrzesniak.rafal.my.multimedia.manager.domain.content.ContentListDynamoService;
import wrzesniak.rafal.my.multimedia.manager.domain.dynamodb.DefaultDynamoRepository;

import java.net.URL;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static wrzesniak.rafal.my.multimedia.manager.domain.book.objects.BookFormat.Digital;
import static wrzesniak.rafal.my.multimedia.manager.domain.content.ContentListType.BOOK_LIST;
import static wrzesniak.rafal.my.multimedia.manager.util.StringFunctions.toURL;

@ExtendWith(MockitoExtension.class)
class BookFacadeTest {

    private static final String USERNAME = "user";
    private static final URL BOOK_URL = toURL("https://lubimyczytac.pl/ksiazka/231216/hyperion");
    private static final String BOOK_ID = BOOK_URL.toString();

    @Mock
    private DefaultDynamoRepository<BookWithUserDetailsDto, BookUserDetailsDynamo, BookDynamo> bookRepository;
    @Mock
    private BookCreatorService bookCreatorService;
    @Mock
    private ContentListDynamoService contentListDynamoService;

    @InjectMocks
    private BookFacade bookFacade;

    private final BookDynamo bookDynamo = BookDynamo.builder().lubimyCzytacUrl(BOOK_URL).title("Hyperion").build();
    private final BookUserDetailsDynamo userDetails = new BookUserDetailsDynamo(USERNAME, BOOK_ID);
    private final BookWithUserDetailsDto createdBook = BookWithUserDetailsDto.builder().id(BOOK_ID).lubimyCzytacUrl(BOOK_URL).build();

    @Test
    void shouldReturnTheBookWithTheChosenFormat() {
        // given
        BookWithUserDetailsDto storedBook = BookWithUserDetailsDto.builder().id(BOOK_ID).lubimyCzytacUrl(BOOK_URL).bookFormat(Digital).build();
        when(bookCreatorService.createProductFromUrl(BOOK_URL, USERNAME)).thenReturn(createdBook);
        when(bookRepository.getRawProductById(BOOK_ID)).thenReturn(Optional.of(bookDynamo));
        when(bookRepository.getProductUserDetails(BOOK_ID, USERNAME)).thenReturn(userDetails);
        when(bookRepository.mergeProductWithDetails(bookDynamo, userDetails)).thenReturn(storedBook);

        // when
        BookWithUserDetailsDto result = bookFacade.createBookFromUrl(BOOK_URL, Digital, USERNAME, "list-1");

        // then
        assertThat(result.bookFormat()).isEqualTo(Digital);
        verify(bookRepository).changeUserDetails(eq(BOOK_ID), eq(USERNAME), argThat(change -> change.apply(userDetails).getBookFormat() == Digital));
        verify(contentListDynamoService).addProductToAllProductsList(any(), eq(BOOK_LIST), eq(USERNAME));
        verify(contentListDynamoService).addProductToList(any(), eq("list-1"), eq(USERNAME));
    }

    @Test
    void shouldKeepTheExistingFormatWhenNoneIsChosen() {
        // given
        when(bookCreatorService.createProductFromUrl(BOOK_URL, USERNAME)).thenReturn(createdBook);
        when(bookRepository.getRawProductById(BOOK_ID)).thenReturn(Optional.of(bookDynamo));
        when(bookRepository.getProductUserDetails(BOOK_ID, USERNAME)).thenReturn(userDetails);
        when(bookRepository.mergeProductWithDetails(bookDynamo, userDetails)).thenReturn(createdBook);

        // when
        bookFacade.createBookFromUrl(BOOK_URL, null, USERNAME, null);

        // then
        verify(bookRepository, never()).changeUserDetails(any(), any(), any());
    }
}
