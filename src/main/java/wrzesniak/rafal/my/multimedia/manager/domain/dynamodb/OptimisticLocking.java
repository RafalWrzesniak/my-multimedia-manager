package wrzesniak.rafal.my.multimedia.manager.domain.dynamodb;

import dev.failsafe.Failsafe;
import dev.failsafe.RetryPolicy;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import wrzesniak.rafal.my.multimedia.manager.domain.error.ConcurrentUpdateException;

import java.time.temporal.ChronoUnit;
import java.util.function.Supplier;

/**
 * Repeats a change of a versioned record when someone else saved the record in the meantime.
 * The whole change is repeated, so it has to read the record itself, with getLatestItemById.
 */
@Slf4j
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class OptimisticLocking {

    private static final RetryPolicy<Object> RETRY_ON_CONFLICT = RetryPolicy.builder()
            .handle(ConditionalCheckFailedException.class)
            .withMaxRetries(5)
            .withBackoff(20, 300, ChronoUnit.MILLIS)
            .withJitter(0.5)
            .onRetry(_ -> log.info("Record changed in the meantime, repeating the update"))
            .build();

    public static void repeatOnConflict(Runnable change) {
        repeatOnConflict(() -> {
            change.run();
            return null;
        });
    }

    public static <T> T repeatOnConflict(Supplier<T> change) {
        try {
            return Failsafe.with(RETRY_ON_CONFLICT).get(change::get);
        } catch (ConditionalCheckFailedException _) {
            log.warn("Record keeps being changed by others, giving up");
            throw new ConcurrentUpdateException();
        }
    }
}
