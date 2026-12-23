package wrzesniak.rafal.my.multimedia.manager.domain.game.objects;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class GamePlatformTest {

    @ParameterizedTest
    @CsvSource({
            "PC Windows, PC", "PlayStation 3, PS3", "PlayStation 4, PS4", "PlayStation 5, PS5",
            "Xbox One, XBOX_ONE", "Xbox Series X/S, XSX", "Xbox 360, XBOX_360", "X360, XBOX_360",
            "Nintendo Switch, Switch", "Switch, Switch", "Switch 2, Switch2",
    })
    void shouldRecognizeNamesUsedByGryOnline(String name, GamePlatform expected) {
        assertThat(GamePlatform.fromString(name)).isEqualTo(expected);
    }

    @ParameterizedTest
    @EnumSource
    void shouldRecognizeItsOwnNames(GamePlatform platform) {
        assertThat(GamePlatform.fromString(platform.name())).isEqualTo(platform);
    }

    @Test
    void shouldReturnNullForUnsupportedPlatform() {
        assertThat(GamePlatform.fromString("PlayStation 2")).isNull();
    }
}
