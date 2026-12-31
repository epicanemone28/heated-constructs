package asof.heated_constructs.development;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;

final class PublicationLock implements AutoCloseable {

    private static final String PROJECT_PROPERTY = "heated_constructs.projectDir";
    private static final String LOCK_FILE = "live-publication.lock";

    private static final Semaphore LOCAL = new Semaphore(1, true);

    private final AtomicBoolean closed = new AtomicBoolean();

    private FileChannel channel;
    private FileLock lock;

    private PublicationLock() {
    }

    static void initialize() {
        // Initialize the class before launching the datagen worker.
    }

    static PublicationLock acquire(
            boolean wait
    ) throws IOException, InterruptedException {
        if (!acquireLocal(wait)) {
            return null;
        }

        PublicationLock lease = new PublicationLock();

        try {
            if (lease.acquireFile(wait)) {
                return lease;
            }

            lease.close();

            return null;
        } catch (IOException | RuntimeException | Error failure) {
            lease.close();

            throw failure;
        }
    }

    private static boolean acquireLocal(
            boolean wait
    ) throws InterruptedException {
        if (!wait) {
            return LOCAL.tryAcquire();
        }

        LOCAL.acquire();

        return true;
    }

    private boolean acquireFile(boolean wait) throws IOException {
        String root = System.getProperty(PROJECT_PROPERTY);

        if (root == null) {
            return true;
        }

        Path path = Path.of(root, "run", LOCK_FILE);

        Files.createDirectories(path.getParent());

        channel = FileChannel.open(
                path,
                StandardOpenOption.CREATE,
                StandardOpenOption.WRITE
        );

        return acquireChannel(wait);
    }

    private boolean acquireChannel(boolean wait) throws IOException {
        try {
            lock = wait
                    ? channel.lock()
                    : channel.tryLock();

            return lock != null;
        } catch (OverlappingFileLockException failure) {
            if (wait) {
                throw new IOException(
                        "Overlapping live publication lock",
                        failure
                );
            }

            return false;
        }
    }

    private void releaseLock() {
        if (lock == null) {
            return;
        }

        try {
            lock.release();
        } catch (IOException failure) {
            LiveDatagen.LOGGER.error(
                    "Could not release live publication lock",
                    failure
            );
        } finally {
            lock = null;
        }
    }

    private void closeChannel() {
        if (channel == null) {
            return;
        }

        try {
            channel.close();
        } catch (IOException failure) {
            LiveDatagen.LOGGER.error(
                    "Could not close live publication channel",
                    failure
            );
        } finally {
            channel = null;
        }
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }

        try {
            releaseLock();
        } finally {
            try {
                closeChannel();
            } finally {
                LOCAL.release();
            }
        }
    }
}