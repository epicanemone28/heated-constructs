package asof.heated_constructs.development;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.concurrent.Semaphore;

// Keep one lease until the asynchronous reload completes, even on another thread.
final class PublicationLock implements AutoCloseable {
    private static final Semaphore LOCAL = new Semaphore(1);
    private FileChannel channel;

    private PublicationLock() {}

    static PublicationLock acquire(boolean wait) throws IOException, InterruptedException {
        if (wait) LOCAL.acquire();
        else if (!LOCAL.tryAcquire()) return null;
        PublicationLock lease = new PublicationLock();
        try {
            String root = System.getProperty("heated_constructs.projectDir");
            if (root == null) return lease;
            lease.channel = FileChannel.open(Path.of(root, "run", "live-publication.lock"),
                    StandardOpenOption.WRITE, StandardOpenOption.CREATE);
            if (wait) lease.channel.lock();
            else if (lease.channel.tryLock() == null) {
                lease.close();
                return null;
            }
            return lease;
        } catch (IOException | RuntimeException failure) {
            lease.close();
            throw failure;
        }
    }

    @Override
    public void close() {
        try {
            if (channel != null) channel.close();
        } catch (IOException e) {
            LiveDatagen.LOGGER.error("Could not release live resource lock", e);
        } finally {
            LOCAL.release();
        }
    }
}
