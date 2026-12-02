package cop4027.serverside;

/** Shares a stop request between threads. */
public class StopFlag {
    private volatile boolean stopRequested;

    public void requestStop() {
        stopRequested = true;
    }

    public boolean shouldStop() {
        return stopRequested;
    }
}
