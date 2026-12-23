package wrzesniak.rafal.my.multimedia.manager.domain.game.user.details;

import lombok.Builder;
import wrzesniak.rafal.my.multimedia.manager.domain.game.objects.GameDynamo;
import wrzesniak.rafal.my.multimedia.manager.domain.game.objects.GamePlatform;
import wrzesniak.rafal.my.multimedia.manager.domain.game.objects.PlayMode;
import wrzesniak.rafal.my.multimedia.manager.domain.product.ProductFields;
import wrzesniak.rafal.my.multimedia.manager.domain.product.ProductWithUserDetails;

import java.math.BigDecimal;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

@Builder
public record GameWithUserDetailsDto(String id,
                                     String title,
                                     URL gryOnlineUrl,
                                     String description,
                                     BigDecimal ratingValue,
                                     Integer ratingCount,
                                     String studio,
                                     String publisher,
                                     Set<PlayMode> playModes,
                                     Set<GamePlatform> gamePlatform,
                                     Set<String> genreList,
                                     LocalDate releaseDate,
                                     LocalDateTime createdOn,
                                     LocalDateTime updatedOn,
                                     GamePlatform userGamePlatform,
                                     LocalDate finishedOn,
                                     Integer playedHours,
                                     String webImageUrl) implements ProductWithUserDetails {

    public static final ProductFields<GameWithUserDetailsDto> FIELDS = new ProductFields<GameWithUserDetailsDto>()
            .sortable("id", GameWithUserDetailsDto::id)
            .sortable("title", GameWithUserDetailsDto::title)
            .sortable("description", GameWithUserDetailsDto::description)
            .sortable("publisher", GameWithUserDetailsDto::publisher)
            .sortable("studio", GameWithUserDetailsDto::studio)
            .sortable("userGamePlatform", GameWithUserDetailsDto::userGamePlatform)
            .sortable("releaseDate", GameWithUserDetailsDto::releaseDate)
            .sortable("ratingValue", GameWithUserDetailsDto::ratingValue)
            .sortable("ratingCount", GameWithUserDetailsDto::ratingCount)
            .sortable("playedHours", GameWithUserDetailsDto::playedHours)
            .sortable("createdOn", GameWithUserDetailsDto::createdOn)
            .sortable("updatedOn", GameWithUserDetailsDto::updatedOn)
            .sortable("finishedOn", GameWithUserDetailsDto::finishedOn)
            .filterable("playModes", GameWithUserDetailsDto::playModes)
            .filterable("gamePlatform", GameWithUserDetailsDto::gamePlatform)
            .filterable("genreList", GameWithUserDetailsDto::genreList);

    public static GameWithUserDetailsDto of(GameDynamo game, GameUserDetailsDynamo gameUserDetailsDynamo) {
        return GameWithUserDetailsDto.builder()
                .id(game.getId())
                .title(game.getTitle())
                .gryOnlineUrl(game.getGryOnlineUrl())
                .description(game.getDescription())
                .ratingValue(game.getRatingValue())
                .ratingCount(game.getRatingCount())
                .studio(game.getStudio())
                .publisher(game.getPublisher())
                .playModes(game.getPlayModes())
                .gamePlatform(game.getGamePlatform())
                .genreList(game.getGenreList())
                .releaseDate(game.getReleaseDate())
                .createdOn(gameUserDetailsDynamo.getCreatedOn())
                .updatedOn(gameUserDetailsDynamo.getUpdatedOn())
                .userGamePlatform(gameUserDetailsDynamo.getGamePlatform())
                .finishedOn(gameUserDetailsDynamo.getFinishedOn())
                .playedHours(gameUserDetailsDynamo.getPlayedHours())
                .webImageUrl(game.getWebImageUrl())
                .build();
    }

}
