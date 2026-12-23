package wrzesniak.rafal.my.multimedia.manager.domain.user;

import lombok.Data;
import wrzesniak.rafal.my.multimedia.manager.domain.book.user.details.BookListWithUserDetails;
import wrzesniak.rafal.my.multimedia.manager.domain.content.ListWithUserDetails;
import wrzesniak.rafal.my.multimedia.manager.domain.game.user.details.GameListWithUserDetails;
import wrzesniak.rafal.my.multimedia.manager.domain.movie.user.details.MovieListWithUserDetails;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

@Data
public class UserLists {

    private List<BookListWithUserDetails> bookLists;
    private List<MovieListWithUserDetails> movieLists;
    private List<GameListWithUserDetails> gameLists;

    public UserLists(List<BookListWithUserDetails> bookLists, List<MovieListWithUserDetails> movieLists, List<GameListWithUserDetails> gameLists) {
        this.bookLists = new ArrayList<>(bookLists);
        this.movieLists = new ArrayList<>(movieLists);
        this.gameLists = new ArrayList<>(gameLists);
    }

    public boolean isEmpty() {
        return bookLists.isEmpty() && movieLists.isEmpty() && gameLists.isEmpty();
    }

    public List<ListWithUserDetails> getAllLists() {
        return Stream.of(bookLists, movieLists, gameLists)
                .<ListWithUserDetails>flatMap(List::stream)
                .toList();
    }

    public UserLists withListIdsIn(Set<String> listIds) {
        return new UserLists(
                withIdsIn(bookLists, listIds),
                withIdsIn(movieLists, listIds),
                withIdsIn(gameLists, listIds));
    }

    public UserLists mergedWith(UserLists given, Collection<String> removedListIds) {
        return new UserLists(
                merge(bookLists, given.bookLists, removedListIds),
                merge(movieLists, given.movieLists, removedListIds),
                merge(gameLists, given.gameLists, removedListIds));
    }

    public UserLists sortedByName() {
        return new UserLists(sortByName(bookLists), sortByName(movieLists), sortByName(gameLists));
    }

    private static <T extends ListWithUserDetails> List<T> withIdsIn(List<T> lists, Set<String> listIds) {
        return lists.stream()
                .filter(list -> list != null && listIds.contains(list.getId()))
                .toList();
    }

    private static <T extends ListWithUserDetails> List<T> merge(List<T> current, List<T> given, Collection<String> removedListIds) {
        Stream<T> missing = given.stream()
                .filter(list -> !current.contains(list))
                .filter(list -> !removedListIds.contains(list.getId()))
                .distinct();
        return Stream.concat(current.stream(), missing).toList();
    }

    private static <T extends ListWithUserDetails> List<T> sortByName(List<T> lists) {
        return lists.stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(ListWithUserDetails::getName))
                .toList();
    }
}
