package asof.heated_constructs.development;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

final class ReloadCoordinator {
    static final ReloadCoordinator CLIENT = new ReloadCoordinator("assets");
    static final ReloadCoordinator SERVER = new ReloadCoordinator("data");
    private final String side;
    private long pending;
    private long applied;
    private long epoch;
    private int failures;
    private long retryAt;

    private ReloadCoordinator(String side) {
        this.side = side;
    }

    synchronized void queue(ResourceSync.Changes changes) {
        if (changes.affects(side)) {
            failures = 0;
            retryAt = 0;
            LiveDatagen.LOGGER.info("Queued {} revision {}", side, ++pending);
        }
    }

    synchronized void stopped() {
        epoch++;
        applied = pending;
        failures = 0;
    }

    synchronized void tick(Supplier<CompletableFuture<Void>> reload) {
        if (pending == applied || failures > Integer.getInteger("heated_constructs.reloadRetries", 2)
                || System.currentTimeMillis() < retryAt) return;
        PublicationLock lease;
        try {
            lease = PublicationLock.acquire(false);
            if (lease == null) {
                retryAt = System.currentTimeMillis() + 250;
                return;
            }
        } catch (java.io.IOException e) {
            failures++;
            retryAt = System.currentTimeMillis() + 2000;
            LiveDatagen.LOGGER.error("Cannot lock resources for {}", side, e);
            return;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }
        long revision = pending;
        long generation = epoch;
        long start = System.nanoTime();
        LiveDatagen.LOGGER.info("Reloading {} revision {}", side, revision);
        CompletableFuture<Void> result;
        try {
            result = reload.get();
        } catch (RuntimeException e) {
            result = CompletableFuture.failedFuture(e);
        }
        result.whenComplete((ignored, error) -> {
            synchronized (this) {
                lease.close();
                if (generation != epoch) return;
                if (error == null) {
                    applied = revision;
                    LiveDatagen.LOGGER.info("Applied {} revision {} in {} ms", side, revision,
                            (System.nanoTime() - start) / 1_000_000);
                } else {
                    if (revision == pending) {
                        failures++;
                        retryAt = System.currentTimeMillis() + 2000;
                    }
                    LiveDatagen.LOGGER.error("{} revision {} still pending after failure {}", side, revision, failures, error);
                }
            }
        });
    }
}
