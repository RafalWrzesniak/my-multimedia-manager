package wrzesniak.rafal.my.multimedia.manager.util;

import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import tools.jackson.databind.json.JsonMapper;
import wrzesniak.rafal.my.multimedia.manager.config.CognitoJwtConfiguration;
import wrzesniak.rafal.my.multimedia.manager.domain.error.InvalidTokenException;
import wrzesniak.rafal.my.multimedia.manager.service.AwsSecretsManager;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtTokenDecoderTest {

    private static final String ISSUER = "https://cognito-idp.eu-central-1.amazonaws.com/eu-central-1_test";
    private static final String CLIENT_ID = "test-client";

    private static KeyPair cognitoKeys;
    private static KeyPair otherKeys;
    private JwtTokenDecoder decoder;

    @BeforeAll
    static void generateKeys() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        cognitoKeys = generator.generateKeyPair();
        otherKeys = generator.generateKeyPair();
    }

    @BeforeEach
    void setUp() {
        AwsSecretsManager secrets = mock(AwsSecretsManager.class);
        when(secrets.getSecret("prod/admin/data"))
                .thenReturn("{\"adminCognitoUsername\":\"admin-sub\",\"adminOriginalUsername\":\"admin\"}");
        NimbusJwtDecoder jwtDecoder = NimbusJwtDecoder.withPublicKey((RSAPublicKey) cognitoKeys.getPublic()).build();
        jwtDecoder.setJwtValidator(CognitoJwtConfiguration.idTokenValidator(ISSUER, CLIENT_ID));
        decoder = new JwtTokenDecoder(JsonMapper.builder().build(), secrets, jwtDecoder);
    }

    // A valid Cognito ID token for "sub-1"; `change` adjusts the claims for a test case.
    private static JWTClaimsSet.Builder idTokenClaims(String sub) {
        Instant now = Instant.now();
        return new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .audience(CLIENT_ID)
                .subject(sub)
                .claim("token_use", "id")
                .claim("email", "ala@example.com")
                .claim("preferred_username", "Ala")
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(3600)));
    }

    private static String token(UnaryOperator<JWTClaimsSet.Builder> change) throws Exception {
        return sign(change.apply(idTokenClaims("sub-1")).build(), cognitoKeys);
    }

    private static String sign(JWTClaimsSet claims, KeyPair keys) throws Exception {
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).type(JOSEObjectType.JWT).build(), claims);
        jwt.sign(new RSASSASigner((RSAPrivateKey) keys.getPrivate()));
        return jwt.serialize();
    }

    @Test
    void shouldReadUserFromVerifiedIdToken() throws Exception {
        JwtTokenDecoder.TokenUser user = decoder.parseUserFromAuthorizationHeader(token(c -> c));

        assertEquals(new JwtTokenDecoder.TokenUser("sub-1", "Ala", "ala@example.com"), user);
        assertEquals("sub-1", decoder.parseUsernameFromAuthorizationHeader(token(c -> c)));
    }

    @Test
    void shouldAcceptBearerPrefix() throws Exception {
        assertEquals("sub-1", decoder.parseUsernameFromAuthorizationHeader("Bearer " + token(c -> c)));
    }

    @Test
    void shouldMapAdminUsername() throws Exception {
        String jwt = sign(idTokenClaims("admin-sub").build(), cognitoKeys);

        assertEquals("admin", decoder.parseUserFromAuthorizationHeader(jwt).username());
        assertEquals("admin", decoder.parseUsernameFromAuthorizationHeader(jwt));
    }

    @Test
    void shouldRejectTokenSignedWithAnotherKey() throws Exception {
        String forged = sign(idTokenClaims("someone-else").build(), otherKeys);

        assertThrows(InvalidTokenException.class, () -> decoder.parseUsernameFromAuthorizationHeader(forged));
    }

    @Test
    void shouldRejectUnsignedToken() {
        String unsigned = new PlainJWT(idTokenClaims("someone-else").build()).serialize();

        assertThrows(InvalidTokenException.class, () -> decoder.parseUsernameFromAuthorizationHeader(unsigned));
    }

    @Test
    void shouldRejectTokenWithChangedClaims() throws Exception {
        String[] parts = token(c -> c).split("\\.");
        String otherPayload = sign(idTokenClaims("someone-else").build(), otherKeys).split("\\.")[1];
        String tampered = parts[0] + "." + otherPayload + "." + parts[2];

        assertThrows(InvalidTokenException.class, () -> decoder.parseUsernameFromAuthorizationHeader(tampered));
    }

    @Test
    void shouldRejectExpiredToken() throws Exception {
        String expired = token(c -> c.issueTime(Date.from(Instant.now().minusSeconds(7200)))
                .expirationTime(Date.from(Instant.now().minusSeconds(3600))));

        assertThrows(InvalidTokenException.class, () -> decoder.parseUsernameFromAuthorizationHeader(expired));
    }

    @Test
    void shouldRejectTokenFromAnotherUserPool() throws Exception {
        String jwt = token(c -> c.issuer("https://cognito-idp.eu-central-1.amazonaws.com/eu-central-1_other"));

        assertThrows(InvalidTokenException.class, () -> decoder.parseUsernameFromAuthorizationHeader(jwt));
    }

    @Test
    void shouldRejectTokenForAnotherApp() throws Exception {
        String jwt = token(c -> c.audience("other-client"));

        assertThrows(InvalidTokenException.class, () -> decoder.parseUsernameFromAuthorizationHeader(jwt));
    }

    @Test
    void shouldRejectAccessToken() throws Exception {
        String jwt = token(c -> c.claim("token_use", "access"));

        assertThrows(InvalidTokenException.class, () -> decoder.parseUsernameFromAuthorizationHeader(jwt));
    }

    @Test
    void shouldRejectTokenWithoutProfileClaims() throws Exception {
        String jwt = token(c -> c.claim("email", null));

        assertThrows(InvalidTokenException.class, () -> decoder.parseUserFromAuthorizationHeader(jwt));
    }

    @Test
    void shouldRejectMalformedOrMissingToken() {
        assertThrows(InvalidTokenException.class, () -> decoder.parseUsernameFromAuthorizationHeader("not-a-jwt"));
        assertThrows(InvalidTokenException.class, () -> decoder.parseUsernameFromAuthorizationHeader("a.%%%.c"));
        assertThrows(InvalidTokenException.class, () -> decoder.parseUsernameFromAuthorizationHeader(""));
        assertThrows(InvalidTokenException.class, () -> decoder.parseUsernameFromAuthorizationHeader(null));
    }
}
