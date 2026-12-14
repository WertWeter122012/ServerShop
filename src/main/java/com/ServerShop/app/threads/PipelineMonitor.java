package com.ServerShop.app.threads;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.w3c.dom.Document;

/**
 * Shared monitor that coordinates the pipeline threads.
 * Thread 2 waits for stage 1, threads 3 and 4 wait for stage 2.
 * Access is guarded by synchronized methods with wait/notifyAll.
 */
public final class PipelineMonitor {

    /**
     * Logger of monitor state transitions.
     * DEBUG - stage changes and waits, WARN - pipeline cancellation.
     */
    private static final Logger LOG = LogManager.getLogger(PipelineMonitor.class);

    private int stage;
    private boolean failed;
    private Document document;

    /**
     * Called by thread 1 when the source XML is loaded.
     *
     * @param document parsed XML document
     */
    public synchronized void completeLoad(Document document) {
        this.document = document;
        stage = 1;
        LOG.debug("Монитор: этап 1 завершён (stage=1), notifyAll");
        notifyAll();
    }

    /**
     * Blocks thread 2 until the data is loaded.
     *
     * @return loaded XML document
     * @throws InterruptedException if the thread is interrupted while waiting
     */
    public synchronized Document awaitLoaded() throws InterruptedException {
        LOG.debug("Монитор: ожидание этапа 1 (wait)");
        while (stage < 1 && !failed) {
            wait();
        }
        if (failed) {
            throw new IllegalStateException("Конвейер остановлен из-за ошибки на предыдущем этапе.");
        }
        return document;
    }

    /**
     * Called by thread 2 when the edited XML file is written.
     */
    public synchronized void completeEdit() {
        stage = 2;
        LOG.debug("Монитор: этап 2 завершён (stage=2), notifyAll");
        notifyAll();
    }

    /**
     * Blocks report threads until the edited XML file is ready.
     *
     * @throws InterruptedException if the thread is interrupted while waiting
     */
    public synchronized void awaitEdited() throws InterruptedException {
        LOG.debug("Монитор: ожидание этапа 2 (wait)");
        while (stage < 2 && !failed) {
            wait();
        }
        if (failed) {
            throw new IllegalStateException("Конвейер остановлен из-за ошибки на предыдущем этапе.");
        }
    }

    /**
     * Cancels the pipeline and releases all waiting threads.
     */
    public synchronized void fail() {
        failed = true;
        LOG.warn("Монитор: конвейер остановлен из-за ошибки (failed=true), notifyAll");
        notifyAll();
    }
}