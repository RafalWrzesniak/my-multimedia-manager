package wrzesniak.rafal.my.multimedia.manager.controller;

import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import wrzesniak.rafal.my.multimedia.manager.domain.movie.MovieFacade;
import wrzesniak.rafal.my.multimedia.manager.domain.movie.objects.MovieDynamo;
import wrzesniak.rafal.my.multimedia.manager.domain.movie.user.details.MovieListWithUserDetails;
import wrzesniak.rafal.my.multimedia.manager.domain.movie.user.details.MovieUserDetailsDynamo;
import wrzesniak.rafal.my.multimedia.manager.domain.movie.user.details.MovieWithUserDetailsDto;

import java.time.LocalDate;
import java.util.Optional;

import static wrzesniak.rafal.my.multimedia.manager.util.ProductUrls.normalize;
import static wrzesniak.rafal.my.multimedia.manager.util.StringFunctions.toURL;

@Validated
@RestController
@RequestMapping("movie")
public class MovieController extends BaseProductController<MovieWithUserDetailsDto, MovieUserDetailsDynamo, MovieListWithUserDetails, MovieDynamo> {

    private final MovieFacade movieFacade;

    public MovieController(MovieFacade movieFacade) {
        super(movieFacade);
        this.movieFacade = movieFacade;
    }

    @PostMapping("/create")
    public MovieWithUserDetailsDto createMovieFromUrl(@RequestParam String url,
                                                      @RequestParam(required = false) @Size(min = 3, max = 50) String listId,
                                                      @CurrentUser String username) {
        MovieWithUserDetailsDto movie = movieFacade.createFromUrl(normalize(toURL(url)), username);
        Optional.ofNullable(listId).ifPresent(list -> movieFacade.addProductToList(movie.id(), list, username));
        return movie;
    }

    @PostMapping("/finish")
    public void markProductAsFinished(@RequestParam String id,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate finishDate,
                                      @CurrentUser String username) {
        movieFacade.markProductAsFinished(id, finishDate, username);
    }
}
