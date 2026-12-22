package wrzesniak.rafal.my.multimedia.manager.util;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import wrzesniak.rafal.my.multimedia.manager.domain.error.InvalidTokenException;
import wrzesniak.rafal.my.multimedia.manager.service.AwsSecretsManager;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtTokenDecoder {

    private final ObjectMapper objectMapper;
    private final AwsSecretsManager awsSecretsManager;
    private final JwtDecoder jwtDecoder;
    public static final String TOKEN_HEADER = "Authorization";
    private static final String ADMIN_DATA_SECRET = "prod/admin/data";
    private static final String BEARER_PREFIX = "Bearer ";

    public String parseUsernameFromAuthorizationHeader(String jwtToken) {
        return mapAdminUsername(verify(jwtToken).getSubject());
    }

    public TokenUser parseUserFromAuthorizationHeader(String jwtToken) {
        Jwt jwt = verify(jwtToken);
        String email = jwt.getClaimAsString("email");
        String preferredUsername = jwt.getClaimAsString("preferred_username");
        if (isBlank(email) || isBlank(preferredUsername)) {
            throw new InvalidTokenException("Authorization token does not contain email and preferred_username claims");
        }
        return new TokenUser(mapAdminUsername(jwt.getSubject()), preferredUsername, email);
    }

    // The token is trusted only after its signature and claims are checked, wherever the request came from.
    private Jwt verify(String authorizationHeader) {
        if (isBlank(authorizationHeader)) {
            throw new InvalidTokenException("Missing authorization token");
        }
        String token = authorizationHeader.startsWith(BEARER_PREFIX)
                ? authorizationHeader.substring(BEARER_PREFIX.length())
                : authorizationHeader;
        Jwt jwt;
        try {
            jwt = jwtDecoder.decode(token);
        } catch (JwtException e) {
            log.warn("Rejected authorization token: {}", e.getMessage());
            throw new InvalidTokenException("Invalid authorization token");
        }
        if (isBlank(jwt.getSubject())) {
            throw new InvalidTokenException("Authorization token does not contain sub claim");
        }
        return jwt;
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
    private record AdminSecret(String adminCognitoUsername,
                               String adminOriginalUsername) {}

    public record TokenUser(String username,
                            String preferredUsername,
                            String email) {}
}
