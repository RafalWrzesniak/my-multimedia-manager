package wrzesniak.rafal.my.multimedia.manager.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;
import software.amazon.awssdk.services.secretsmanager.model.GetSecretValueRequest;

import java.time.Duration;
import java.util.function.Function;

@Component
public class AwsSecretsManager {


    private static final Duration SECRET_CACHE_TTL = Duration.ofMinutes(15);

    private final Function<String, String> secretFetcher;
    private final Cache<String, String> secrets = Caffeine.newBuilder()
            .expireAfterWrite(SECRET_CACHE_TTL)
            .build();

    public AwsSecretsManager() {
        SecretsManagerClient client = SecretsManagerClient.builder()
                .region(Region.EU_CENTRAL_1)
                .credentialsProvider(DefaultCredentialsProvider.builder().build())
                .build();
        this.secretFetcher = secretName -> client.getSecretValue(GetSecretValueRequest.builder()
                .secretId(secretName)
                .build()).secretString();
    }

    AwsSecretsManager(Function<String, String> secretFetcher) {
        this.secretFetcher = secretFetcher;
    }

    public String getSecret(String secretName) {
        return secrets.get(secretName, secretFetcher);
    }

}
