package wrzesniak.rafal.my.multimedia.manager.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import wrzesniak.rafal.my.multimedia.manager.service.AwsSecretsManager;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtTokenDecoderTest {

    private JwtTokenDecoder decoder;

    @BeforeEach
    void setUp() {
        AwsSecretsManager secrets = mock(AwsSecretsManager.class);
        when(secrets.getSecret("prod/admin/data"))
                .thenReturn("{\"adminCognitoUsername\":\"admin-sub\",\"adminOriginalUsername\":\"admin\"}");
        decoder = new JwtTokenDecoder(JsonMapper.builder().build(), secrets);
    }

    private static String token(String payloadJson) {
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        return encoder.encodeToString("{\"alg\":\"RS256\"}".getBytes(StandardCharsets.UTF_8)) + "."
                + encoder.encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8)) + ".signature";
    }

    @Test
    void shouldReadUserFromIdTokenClaims() {
        String jwt = token("{\"sub\":\"sub-1\",\"email\":\"ala@example.com\",\"preferred_username\":\"Ala\",\"token_use\":\"id\"}");

        JwtTokenDecoder.TokenUser user = decoder.parseUserFromAuthorizationHeader(jwt);

        assertEquals(new JwtTokenDecoder.TokenUser("sub-1", "Ala", "ala@example.com"), user);
    }

    @Test
    void shouldMapAdminUsername() {
        String jwt = token("{\"sub\":\"admin-sub\",\"email\":\"a@example.com\",\"preferred_username\":\"A\"}");

        assertEquals("admin", decoder.parseUserFromAuthorizationHeader(jwt).username());
        assertEquals("admin", decoder.parseUsernameFromAuthorizationHeader(jwt));
    }

    @Test
    void shouldRejectTokenWithoutProfileClaims() {
        String jwt = token("{\"sub\":\"sub-1\"}");

        assertThrows(IllegalArgumentException.class, () -> decoder.parseUserFromAuthorizationHeader(jwt));
    }

    @Test
    void shouldRejectMalformedToken() {
        assertThrows(IllegalArgumentException.class, () -> decoder.parseUsernameFromAuthorizationHeader("not-a-jwt"));
        assertThrows(IllegalArgumentException.class, () -> decoder.parseUsernameFromAuthorizationHeader("a.%%%.c"));
        assertThrows(IllegalArgumentException.class, () -> decoder.parseUsernameFromAuthorizationHeader(token("{}")));
    }
}
