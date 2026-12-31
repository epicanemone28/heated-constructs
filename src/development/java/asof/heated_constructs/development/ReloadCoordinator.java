package asof.heated_constructs.development;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

final class ReloadCoordinator {

    static final ReloadCoordinator CLIENT = new ReloadCoordinator("assets");
    static final ReloadCoordinator SERVER = new ReloadCoordinator("data");

    private static final String RETRIES_PROPERTY = "heated_constructs.reloadRetries";

    private static final int DEFAULT_RETRIES = 2;

    private static final long LOCK_RETRY_DELAY = 250L;
    private static final long FAILURE_RETRY_DELAY = 2000L;

    private final String side;

    private long pending;
    private long applied;
    private long epoch;
    private long retryAt;

    private int failures;

    private ReloadCoordinator(String side) {
        this.side = side;
    }

    synchronized void queue(ResourceSync.Changes changes) {
        if (!changes.affects(side)) {
            return;
        }

        failures = 0;
        retryAt = 0;

        LiveDatagen.LOGGER.info(
                "Queued {} revision {}",
                side,
                ++pending
        );
    }

    synchronized void stopped() {
        epoch++;

        applied = pending;
        failures = 0;
    }

    synchronized void tick(Supplier<CompletableFuture<Void>> reload) {
        if (!canReload()) {
            return;
        }

        PublicationLock lease = acquirePublication();

        if (lease == null) {
            return;
        }

        long revision = pending;
        long generation = epoch;
        long start = System.nanoTime();

        LiveDatagen.LOGGER.info(
                "Reloading {} revision {}",
                side,
                revision
        );

        executeReload(reload).whenComplete(
                (ignored, error) -> complete(
                        lease,
                        revision,
                        generation,
                        start,
                        error
                )
        );
    }

    private boolean canReload() {
        return hasPendingRevision()
                && hasRemainingAttempts()
                && retryDelayElapsed();
    }

    private boolean hasPendingRevision() {
        return pending != applied;
    }

    private boolean hasRemainingAttempts() {
        return failures <= Integer.getInteger(
                RETRIES_PROPERTY,
                DEFAULT_RETRIES
        );
    }

    private boolean retryDelayElapsed() {
        return System.currentTimeMillis() >= retryAt;
    }

    private PublicationLock acquirePublication() {
        try {
            PublicationLock lease = PublicationLock.acquire(false);

            if (lease == null) {
                scheduleRetry(LOCK_RETRY_DELAY);
            }

            return lease;
        } catch (IOException e) {
            handleLockFailure(e);

            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            return null;
        }
    }

    private void handleLockFailure(IOException error) {
        failures++;

        scheduleRetry(FAILURE_RETRY_DELAY);

        LiveDatagen.LOGGER.error(
                "Cannot lock resources for {}",
                side,
                error
        );
    }

    private void scheduleRetry(long delay) {
        retryAt = System.currentTimeMillis() + delay;
    }

    private CompletableFuture<Void> executeReload(
            Supplier<CompletableFuture<Void>> reload
    ) {
        try {
            return reload.get();
        } catch (RuntimeException e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    private synchronized void complete(
            PublicationLock lease,
            long revision,
            long generation,
            long start,
            Throwable error
    ) {
        lease.close();

        if (generation != epoch) {
            return;
        }

        if (error != null) {
            handleReloadFailure(revision, error);

            return;
        }

        handleReloadSuccess(revision, start);
    }

    private void handleReloadSuccess(long revision, long start) {
        applied = revision;

        LiveDatagen.LOGGER.info(
                "Applied {} revision {} in {} ms",
                side,
                revision,
                (System.nanoTime() - start) / 1_000_000
        );
    }

    private void handleReloadFailure(long revision, Throwable error) {
        if (revision == pending) {
            failures++;

            scheduleRetry(FAILURE_RETRY_DELAY);
        }

        LiveDatagen.LOGGER.error(
                "{} revision {} still pending after failure {}",
                side,
                revision,
                failures,
                error
        );
    }
}