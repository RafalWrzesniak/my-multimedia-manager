package wrzesniak.rafal.my.multimedia.manager.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.util.List;

@Slf4j
@Configuration
public class CognitoJwtConfiguration {

    @Bean
    public JwtDecoder cognitoJwtDecoder(@Value("${application.cognito.region}") String configuredRegion,
                                       @Value("${application.cognito.user-pool-id}") String configuredUserPoolId,
                                       @Value("${application.cognito.client-id}") String configuredClientId) {
        // Values pasted into environment variables easily carry stray spaces, which would break the issuer URL.
        String region = configuredRegion.strip();
        String userPoolId = configuredUserPoolId.strip();
        String clientId = configuredClientId.strip();
        if (userPoolId.isBlank() || clientId.isBlank()) {
            log.error("Cognito user pool id or client id is not set, every token will be rejected");
            return token -> {
                throw new BadJwtException("Cognito is not configured");
            };
        }
        String issuer = "https://cognito-idp." + region + ".amazonaws.com/" + userPoolId;
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(issuer + "/.well-known/jwks.json").build();
        decoder.setJwtValidator(idTokenValidator(issuer, clientId));
        return decoder;
    }

    public static OAuth2TokenValidator<Jwt> idTokenValidator(String issuer, String clientId) {
        return new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer),
                new JwtClaimValidator<String>("token_use", "id"::equals),
                new JwtClaimValidator<List<String>>(JwtClaimNames.AUD, audience -> audience != null && audience.contains(clientId)));
    }
}
