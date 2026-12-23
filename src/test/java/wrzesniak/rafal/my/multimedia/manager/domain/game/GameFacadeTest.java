package wrzesniak.rafal.my.multimedia.manager.domain.game;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import wrzesniak.rafal.my.multimedia.manager.domain.content.ContentListDynamoService;
import wrzesniak.rafal.my.multimedia.manager.domain.dynamodb.DefaultDynamoRepository;
import wrzesniak.rafal.my.multimedia.manager.domain.game.objects.GameDynamo;
import wrzesniak.rafal.my.multimedia.manager.domain.game.service.GameCreatorService;
import wrzesniak.rafal.my.multimedia.manager.domain.game.user.details.GameUserDetailsDynamo;
import wrzesniak.rafal.my.multimedia.manager.domain.game.user.details.GameWithUserDetailsDto;

import java.net.URL;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static wrzesniak.rafal.my.multimedia.manager.domain.content.ContentListType.GAME_LIST;
import static wrzesniak.rafal.my.multimedia.manager.domain.game.objects.GamePlatform.PS5;
import static wrzesniak.rafal.my.multimedia.manager.util.StringFunctions.toURL;

@ExtendWith(MockitoExtension.class)
class GameFacadeTest {

    private static final String USERNAME = "user";
    private static final URL GAME_URL = toURL("https://www.gry-online.pl/gry/some-game/z1");
    private static final String GAME_ID = GAME_URL.toString();

    @Mock
    private DefaultDynamoRepository<GameWithUserDetailsDto, GameUserDetailsDynamo, GameDynamo> gameRepository;
    @Mock
    private GameCreatorService gameCreatorService;
    @Mock
    private ContentListDynamoService contentListDynamoService;

    @InjectMocks
    private GameFacade gameFacade;

    private final GameDynamo gameDynamo = GameDynamo.builder().gryOnlineUrl(GAME_URL).title("Some game").build();
    private final GameUserDetailsDynamo userDetails = new GameUserDetailsDynamo(USERNAME, GAME_ID);
    private final GameWithUserDetailsDto createdGame = GameWithUserDetailsDto.builder().id(GAME_ID).gryOnlineUrl(GAME_URL).build();

    @Test
    void shouldReadTheGameOnceAndReturnItWithTheChosenPlatform() {
        // given
        GameWithUserDetailsDto storedGame = GameWithUserDetailsDto.builder().id(GAME_ID).gryOnlineUrl(GAME_URL).userGamePlatform(PS5).build();
        when(gameCreatorService.createGameFromUrl(GAME_URL, PS5, USERNAME)).thenReturn(createdGame);
        when(gameRepository.getRawProductById(GAME_ID)).thenReturn(Optional.of(gameDynamo));
        when(gameRepository.getProductUserDetails(GAME_ID, USERNAME)).thenReturn(userDetails);
        when(gameRepository.mergeProductWithDetails(gameDynamo, userDetails)).thenReturn(storedGame);

        // when
        GameWithUserDetailsDto result = gameFacade.createGameFromUrl(GAME_URL, PS5, USERNAME, "list-1");

        // then
        assertThat(result.userGamePlatform()).isEqualTo(PS5);
        verify(gameCreatorService, never()).createProductFromUrl(any(), any());
        verify(gameRepository).changeUserDetails(eq(GAME_ID), eq(USERNAME), argThat(change -> change.apply(userDetails).getGamePlatform() == PS5));
        verify(contentListDynamoService).addProductToAllProductsList(any(), eq(GAME_LIST), eq(USERNAME));
        verify(contentListDynamoService).addProductToList(any(), eq("list-1"), eq(USERNAME));
    }

    @Test
    void shouldNotTouchThePlatformWhenNoneIsChosen() {
        // given
        when(gameCreatorService.createGameFromUrl(GAME_URL, null, USERNAME)).thenReturn(createdGame);
        when(gameRepository.getRawProductById(GAME_ID)).thenReturn(Optional.of(gameDynamo));
        when(gameRepository.getProductUserDetails(GAME_ID, USERNAME)).thenReturn(userDetails);
        when(gameRepository.mergeProductWithDetails(gameDynamo, userDetails)).thenReturn(createdGame);

        // when
        GameWithUserDetailsDto result = gameFacade.createGameFromUrl(GAME_URL, null, USERNAME, null);

        // then
        assertThat(result).isEqualTo(createdGame);
        verify(gameRepository, never()).changeUserDetails(any(), any(), any());
        verify(contentListDynamoService, never()).addProductToList(any(), any(), any());
    }
}
