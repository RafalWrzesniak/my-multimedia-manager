package wrzesniak.rafal.my.multimedia.manager.util;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import wrzesniak.rafal.my.multimedia.manager.service.AwsSecretsManager;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtTokenDecoder {

    private final ObjectMapper objectMapper;
    private final AwsSecretsManager awsSecretsManager;
    public static final String TOKEN_HEADER = "Authorization";
    private static final String ADMIN_DATA_SECRET = "prod/admin/data";

    public String parseUsernameFromAuthorizationHeader(String jwtToken) {
        return mapAdminUsername(parsePayload(jwtToken).sub());
    }

    public TokenUser parseUserFromAuthorizationHeader(String jwtToken) {
        JwtPayload payload = parsePayload(jwtToken);
        if (isBlank(payload.email()) || isBlank(payload.preferredUsername())) {
            throw new IllegalArgumentException("Authorization token does not contain email and preferred_username claims");
        }
        return new TokenUser(mapAdminUsername(payload.sub()), payload.preferredUsername(), payload.email());
    }

    private JwtPayload parsePayload(String jwtToken) {
        String[] chunks = jwtToken == null ? new String[0] : jwtToken.split("\\.");
        if (chunks.length < 2) {
            throw new IllegalArgumentException("Failed to parse authorization header");
        }
        JwtPayload jwtPayload;
        try {
            String payload = new String(Base64.getUrlDecoder().decode(chunks[1]), StandardCharsets.UTF_8);
            jwtPayload = objectMapper.readValue(payload, JwtPayload.class);
        } catch (JacksonException | IllegalArgumentException e) {
            log.error("Failed to parse authorization header: {}", e.getMessage());
            throw new IllegalArgumentException("Failed to parse authorization header");
        }
        if (isBlank(jwtPayload.sub())) {
            throw new IllegalArgumentException("Authorization token does not contain sub claim");
        }
        return jwtPayload;
    }

    private String mapAdminUsername(String username) {
        try {
            AdminSecret adminSecret = objectMapper.readValue(awsSecretsManager.getSecret(ADMIN_DATA_SECRET), AdminSecret.class);
            return username.equals(adminSecret.adminCognitoUsername()) ? adminSecret.adminOriginalUsername() : username;
        } catch (JacksonException _) {
            throw new IllegalStateException("Failed to parse admin secret");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record JwtPayload(String sub,
                              String email,
                              @JsonProperty("preferred_username") String preferredUsername) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record AdminSecret(String adminCognitoUsername,
                               String adminOriginalUsername) {}

    public record TokenUser(String username,
                            String preferredUsername,
                            String email) {}
}
