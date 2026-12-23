package wrzesniak.rafal.my.multimedia.manager.controller;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import wrzesniak.rafal.my.multimedia.manager.domain.book.BookFacade;
import wrzesniak.rafal.my.multimedia.manager.domain.book.objects.BookDynamo;
import wrzesniak.rafal.my.multimedia.manager.domain.book.objects.BookFormat;
import wrzesniak.rafal.my.multimedia.manager.domain.book.user.details.BookListWithUserDetails;
import wrzesniak.rafal.my.multimedia.manager.domain.book.user.details.BookUserDetailsDynamo;
import wrzesniak.rafal.my.multimedia.manager.domain.book.user.details.BookWithUserDetailsDto;

import java.time.LocalDate;

import static wrzesniak.rafal.my.multimedia.manager.util.ProductUrls.normalize;
import static wrzesniak.rafal.my.multimedia.manager.util.StringFunctions.toURL;

@Validated
@RestController
@RequestMapping("book")
public class BookController extends BaseProductController<BookWithUserDetailsDto, BookUserDetailsDynamo, BookListWithUserDetails, BookDynamo> {

    private final BookFacade bookFacade;

    public BookController(BookFacade bookFacade) {
        super(bookFacade);
        this.bookFacade = bookFacade;
    }

    @PostMapping("/createBookUrl")
    public BookWithUserDetailsDto createBookFromUrl(@RequestParam String url,
                                                    @RequestParam(required = false) BookFormat bookFormat,
                                                    @RequestParam(required = false) String listId,
                                                    @CurrentUser String username) {
        return bookFacade.createBookFromUrl(normalize(toURL(url)), bookFormat, username, listId);
    }


    @PostMapping("/finish")
    public void markProductAsFinished(@RequestParam String id,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate finishDate,
                                      @CurrentUser String username) {
        bookFacade.markProductAsFinished(id, finishDate, username);
    }

    @PostMapping("/format")
    public void setBookFormat(@RequestParam String bookId,
                              @RequestParam BookFormat bookFormat,
                              @CurrentUser String username) {
        bookFacade.setFormatForUserBook(bookId, bookFormat, username);
    }

}
