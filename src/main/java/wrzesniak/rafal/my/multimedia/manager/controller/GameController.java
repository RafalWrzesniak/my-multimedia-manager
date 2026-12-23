package wrzesniak.rafal.my.multimedia.manager.controller;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import wrzesniak.rafal.my.multimedia.manager.domain.game.GameFacade;
import wrzesniak.rafal.my.multimedia.manager.domain.game.objects.GameDynamo;
import wrzesniak.rafal.my.multimedia.manager.domain.game.objects.GamePlatform;
import wrzesniak.rafal.my.multimedia.manager.domain.game.user.details.GameListWithUserDetails;
import wrzesniak.rafal.my.multimedia.manager.domain.game.user.details.GameUserDetailsDynamo;
import wrzesniak.rafal.my.multimedia.manager.domain.game.user.details.GameWithUserDetailsDto;

import java.time.LocalDate;
import java.util.Optional;

import static wrzesniak.rafal.my.multimedia.manager.util.ProductUrls.normalize;
import static wrzesniak.rafal.my.multimedia.manager.util.StringFunctions.toURL;

@Validated
@RestController
@RequestMapping("game")
public class GameController extends BaseProductController<GameWithUserDetailsDto, GameUserDetailsDynamo, GameListWithUserDetails, GameDynamo> {

    private final GameFacade gameFacade;

    public GameController(GameFacade gameFacade) {
        super(gameFacade);
        this.gameFacade = gameFacade;
    }

    @PostMapping("/createGameUrl")
    public GameWithUserDetailsDto createGameFromUrl(@RequestParam String url,
                                                    @RequestParam(required = false) GamePlatform gamePlatform,
                                                    @RequestParam(required = false) String listId,
                                                    @CurrentUser String username) {
        return gameFacade.createGameFromUrl(normalize(toURL(url)), gamePlatform, username, listId);
    }

    @PostMapping("/finishGame")
    public void markGameAsFinished(@RequestParam String gameId,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate finishDate,
                                   @RequestParam(required = false) Integer playedHours,
                                   @CurrentUser String username) {
        gameFacade.markProductAsFinished(gameId, finishDate, username);
        Optional.ofNullable(playedHours).ifPresent(timeSpent -> gameFacade.setHoursPlayedForUser(gameId, timeSpent, username));
    }

    @PostMapping("/platform")
    public void setGamePlatform(@RequestParam String gameId,
                                @RequestParam GamePlatform gamePlatform,
                                @CurrentUser String username) {
        gameFacade.setPlatformForUserGame(gameId, gamePlatform, username);
    }

}
