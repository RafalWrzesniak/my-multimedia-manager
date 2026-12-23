package wrzesniak.rafal.my.multimedia.manager.domain.user;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import wrzesniak.rafal.my.multimedia.manager.domain.book.user.details.BookListWithUserDetails;
import wrzesniak.rafal.my.multimedia.manager.domain.book.user.details.BookWithUserDetailsDto;
import wrzesniak.rafal.my.multimedia.manager.domain.game.user.details.GameListWithUserDetails;
import wrzesniak.rafal.my.multimedia.manager.domain.movie.user.details.MovieListWithUserDetails;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static wrzesniak.rafal.my.multimedia.manager.domain.content.ContentListType.*;

// The frontend reads these names and sends the lists back in the same shape.
class UserListsJsonTest {

    private static final String BOOKS = """
            {"id":"b","name":"Books","productsNumber":1,"allBooksList":true,"listType":"BOOK_LIST","bookWithUserDetailsDtos":[]}""";
    private static final String MOVIES = """
            {"id":"m","name":"Movies","productsNumber":2,"allMoviesList":false,"listType":"MOVIE_LIST","movieWithUserDetailsDtos":[]}""";
    private static final String GAMES = """
            {"id":"g","name":"Games","productsNumber":3,"allGamesList":false,"listType":"GAME_LIST","gameWithUserDetailsDtos":[]}""";
    private static final String JSON = """
            {"bookLists":[%1$s],"movieLists":[%2$s],"gameLists":[%3$s],"empty":false,"allLists":[%1$s,%2$s,%3$s]}"""
            .formatted(BOOKS, MOVIES, GAMES);

    private final JsonMapper mapper = JsonMapper.builder().build();
    private final UserLists lists = new UserLists(
            List.of(new BookListWithUserDetails("b", "Books", 1, true, BOOK_LIST, List.of())),
            List.of(new MovieListWithUserDetails("m", "Movies", 2, false, MOVIE_LIST, List.of())),
            List.of(new GameListWithUserDetails("g", "Games", 3, false, GAME_LIST, List.of())));

    @Test
    void shouldKeepTheShapeReadByFrontend() {
        assertEquals(mapper.readTree(JSON), mapper.readTree(mapper.writeValueAsString(lists)));
    }

    @Test
    void shouldReadListsSentBackByFrontend() {
        assertEquals(lists, mapper.readValue(JSON, UserLists.class));
    }

    @Test
    void shouldNotAddAnythingToTheProduct() {
        String json = mapper.writeValueAsString(BookWithUserDetailsDto.builder().id("id").build());

        assertEquals(16, mapper.readTree(json).size());
    }
}
