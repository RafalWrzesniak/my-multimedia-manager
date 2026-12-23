package wrzesniak.rafal.my.multimedia.manager.util;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import wrzesniak.rafal.my.multimedia.manager.domain.game.objects.GameDto;
import wrzesniak.rafal.my.multimedia.manager.domain.game.objects.GameDynamo;
import wrzesniak.rafal.my.multimedia.manager.domain.mapper.DtoMapper;
import wrzesniak.rafal.my.multimedia.manager.domain.user.SyncInfo;

import static org.assertj.core.api.Assertions.assertThat;
import static wrzesniak.rafal.my.multimedia.manager.util.StringFunctions.toURL;

class EmptyCollectionsTest {

    @Test
    void shouldReadBackGameWithoutPlayModes() {
        PlayModeSetConverter converter = new PlayModeSetConverter();

        assertThat(converter.transformTo(converter.transformFrom(Set.of()))).isEmpty();
    }

    @Test
    void shouldReadBackSynchronizationWithoutChangedLists() {
        SynchronizationConverter converter = new SynchronizationConverter();
        SyncInfo syncInfo = new SyncInfo(LocalDateTime.of(2026, 1, 1, 12, 0), List.of());

        AttributeValue saved = converter.transformFrom(List.of(syncInfo));

        assertThat(saved.l().getFirst().m().values()).noneMatch(AttributeValue::hasSs);
        assertThat(converter.transformTo(saved)).containsExactly(syncInfo);
    }

    @Test
    void shouldSaveGameWithoutGenresPlatformsAndPlayModes() {
        GameDto gameDto = GameDto.builder().name("Some game").url(toURL("https://www.gry-online.pl/gry/some-game/z1"))
                .author(new GameDto.Author("a")).publisher(new GameDto.Publisher("p")).build();
        TableSchema<GameDynamo> schema = TableSchema.fromBean(GameDynamo.class);

        Map<String, AttributeValue> saved = schema.itemToMap(DtoMapper.mapToGame(gameDto), true);

        assertThat(saved).doesNotContainKey("genreList");
        GameDynamo game = schema.mapToItem(saved);
        assertThat(game.getGenreList()).isEmpty();
        assertThat(game.getPlayModes()).isEmpty();
        assertThat(game.getGamePlatform()).isEmpty();
    }
}
