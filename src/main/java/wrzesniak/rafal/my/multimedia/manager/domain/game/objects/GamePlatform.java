package wrzesniak.rafal.my.multimedia.manager.domain.game.objects;

import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.Getter;

import java.util.Arrays;

public enum GamePlatform {

    PC("PC Windows"),
    PS3("PlayStation 3"), PS4("PlayStation 4"), PS5("PlayStation 5"),
    XBOX_ONE("Xbox One"), XSX("Xbox Series X/S"), XBOX_360("Xbox 360"),
    Switch("Switch"), Switch2("Switch 2");

    @Getter
    private final String alternateName;

    GamePlatform(String alternateName) {
        this.alternateName = alternateName;
    }

    @JsonCreator
    public static GamePlatform fromString(String value) {
        if(value == null) {
            return null;
        }
        if("Xbox Series X/S".equalsIgnoreCase(value)) {
            return XSX;
        }
        if("X360".equalsIgnoreCase(value) || "Xbox 360".equalsIgnoreCase(value)) {
            return XBOX_360;
        }
        if(value.contains("PC")) {
            return PC;
        }
        if(value.contains("Switch 2")) {
            return Switch2;
        }
        if(value.equalsIgnoreCase("Playstation 3")) {
            return PS3;
        }
        if(value.equalsIgnoreCase("Playstation 4")) {
            return PS4;
        }
        if(value.equalsIgnoreCase("Playstation 5")) {
            return PS5;
        }
        if("Nintendo Switch".equalsIgnoreCase(value)) {
            return Switch;
        }
        return Arrays.stream(values())
                .filter(platform -> platform.name().equalsIgnoreCase(value) || platform.alternateName.equalsIgnoreCase(value))
                .findFirst()
                .orElse(null);
    }
}
