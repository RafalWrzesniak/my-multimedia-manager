package wrzesniak.rafal.my.multimedia.manager.domain.movie.user.details;

import lombok.Builder;
import lombok.With;
import wrzesniak.rafal.my.multimedia.manager.domain.movie.objects.MovieDynamo;
import wrzesniak.rafal.my.multimedia.manager.domain.movie.objects.SeriesInfo;
import wrzesniak.rafal.my.multimedia.manager.domain.product.ProductFields;
import wrzesniak.rafal.my.multimedia.manager.domain.product.ProductWithUserDetails;

import java.math.BigDecimal;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

@With
@Builder
public record MovieWithUserDetailsDto(String id,
                                      String title,
                                      String polishTitle,
                                      LocalDate releaseDate,
                                      Integer runtimeMins,
                                      BigDecimal imDbRating,
                                      Integer imDbRatingVotes,
                                      URL filmwebUrl,
                                      Set<String> genreList,
                                      Set<String> countryList,
                                      String plotLocal,
                                      LocalDateTime createdOn,
                                      LocalDateTime updatedOn,
                                      LocalDate watchedOn,
                                      String webImageUrl,
                                      SeriesInfo seriesInfo) implements ProductWithUserDetails {

    public static final ProductFields<MovieWithUserDetailsDto> FIELDS = new ProductFields<MovieWithUserDetailsDto>()
            .sortable("id", MovieWithUserDetailsDto::id)
            .sortable("title", MovieWithUserDetailsDto::title)
            .sortable("polishTitle", MovieWithUserDetailsDto::polishTitle)
            .sortable("plotLocal", MovieWithUserDetailsDto::plotLocal)
            .sortable("releaseDate", MovieWithUserDetailsDto::releaseDate)
            .sortable("runtimeMins", MovieWithUserDetailsDto::runtimeMins)
            .sortable("imDbRating", MovieWithUserDetailsDto::imDbRating)
            .sortable("imDbRatingVotes", MovieWithUserDetailsDto::imDbRatingVotes)
            .sortable("createdOn", MovieWithUserDetailsDto::createdOn)
            .sortable("updatedOn", MovieWithUserDetailsDto::updatedOn)
            .sortable("watchedOn", MovieWithUserDetailsDto::watchedOn)
            .filterable("genreList", MovieWithUserDetailsDto::genreList)
            .filterable("countryList", MovieWithUserDetailsDto::countryList)
            // The name the frontend uses for the original title.
            .filterable("titleOrg", MovieWithUserDetailsDto::title);

    public static MovieWithUserDetailsDto of(MovieDynamo movieDynamo, MovieUserDetailsDynamo movieUserDetailsDynamo) {
        return MovieWithUserDetailsDto.builder()
                .id(movieDynamo.getMovieId())
                .title(movieDynamo.getTitle())
                .polishTitle(movieDynamo.getPolishTitle())
                .releaseDate(movieDynamo.getReleaseDate())
                .runtimeMins(movieDynamo.getRuntimeMins())
                .imDbRating(movieDynamo.getRating())
                .imDbRatingVotes(movieDynamo.getRatingVotes())
                .filmwebUrl(movieDynamo.getFilmwebUrl())
                .genreList(movieDynamo.getGenreList())
                .countryList(movieDynamo.getCountryList())
                .plotLocal(movieDynamo.getPlotLocal())
                .createdOn(movieUserDetailsDynamo.getCreatedOn())
                .updatedOn(movieUserDetailsDynamo.getUpdatedOn())
                .watchedOn(movieUserDetailsDynamo.getWatchedOn())
                .webImageUrl(movieDynamo.getWebImageUrl())
                .seriesInfo(movieDynamo.getSeriesInfo())
                .build();
    }

}
