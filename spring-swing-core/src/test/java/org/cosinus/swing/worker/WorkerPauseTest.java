/*
 * Copyright 2025 Cosinus Software
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 *
 */

package org.cosinus.swing.worker;

import org.cosinus.swing.action.execute.ActionModel;
import org.cosinus.swing.error.AbortActionException;
import org.cosinus.swing.progress.ProgressModel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static java.lang.Thread.State.TERMINATED;
import static java.lang.Thread.State.WAITING;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for pausing, resuming and cancelling a {@link Worker}.
 * <p>
 * The worker status is checked on a separate thread, which waits while the worker is paused.
 */
@Timeout(10)
class WorkerPauseTest {

    private static final long THREAD_TIMEOUT_MILLIS = 5000;

    private TestWorker worker;

    private Thread workerThread;

    private final AtomicReference<Throwable> workerError = new AtomicReference<>();

    @BeforeEach
    void setUp() {
        worker = new TestWorker();
    }

    @AfterEach
    void tearDown() throws InterruptedException {
        if (workerThread != null && workerThread.isAlive()) {
            workerThread.interrupt();
            workerThread.join(THREAD_TIMEOUT_MILLIS);
        }
    }

    @Test
    void checkWorkerStatusDoesNotWaitWhenNotPaused() {
        assertThat(worker.isPaused()).isFalse();

        worker.checkWorkerStatus();
    }

    @Test
    void pausedWorkerWaitsUntilResumed() throws InterruptedException {
        worker.setPaused(true);
        assertThat(worker.isPaused()).isTrue();

        startCheckingWorkerStatus();
        awaitThreadState(WAITING);

        worker.setPaused(false);

        awaitThreadState(TERMINATED);
        assertThat(worker.isPaused()).isFalse();
        assertThat(workerError.get()).isNull();
    }

    @Test
    void pausedWorkerStaysPausedWhilePausedAgain() throws InterruptedException {
        worker.setPaused(true);
        startCheckingWorkerStatus();
        awaitThreadState(WAITING);

        worker.setPaused(true);
        Thread.sleep(100);
        assertThat(workerThread.getState()).isEqualTo(WAITING);

        worker.setPaused(false);
        awaitThreadState(TERMINATED);
        assertThat(workerError.get()).isNull();
    }

    @Test
    void workerResumedBeforeCheckingStatusDoesNotWait() {
        worker.setPaused(true);
        worker.setPaused(false);

        worker.checkWorkerStatus();

        assertThat(worker.isPaused()).isFalse();
    }

    @Test
    void cancelledPausedWorkerIsWokenUpAndAborted() throws InterruptedException {
        worker.setPaused(true);
        startCheckingWorkerStatus();
        awaitThreadState(WAITING);

        worker.cancel();

        awaitThreadState(TERMINATED);
        assertThat(workerError.get()).isInstanceOf(AbortActionException.class);
    }

    @Test
    void cancelledWorkerIsAbortedWithoutWaiting() {
        worker.setPaused(true);
        worker.cancel();

        assertThatThrownBy(worker::checkWorkerStatus)
            .isInstanceOf(AbortActionException.class);
    }

    private void startCheckingWorkerStatus() {
        workerThread = new Thread(() -> {
            try {
                worker.checkWorkerStatus();
            } catch (Throwable throwable) {
                workerError.set(throwable);
            }
        }, "worker-pause-test");
        workerThread.setDaemon(true);
        workerThread.start();
    }

    private void awaitThreadState(Thread.State expectedState) throws InterruptedException {
        long deadline = System.currentTimeMillis() + THREAD_TIMEOUT_MILLIS;
        while (workerThread.getState() != expectedState && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        assertThat(workerThread.getState()).isEqualTo(expectedState);
    }

    private static class TestWorker extends Worker<WorkerModel<Object>, Object, ProgressModel> {

        TestWorker() {
            super(new TestActionModel(), new TestWorkerModel());
            workerProperties = new WorkerProperties();
        }

        @Override
        protected void doWork() {
        }
    }

    private static class TestActionModel implements ActionModel {

        @Override
        public String getExecutionId() {
            return "test-execution";
        }

        @Override
        public String getActionId() {
            return "test-action";
        }
    }

    private static class TestWorkerModel implements WorkerModel<Object> {

        @Override
        public void update(List<Object> items) {
        }
    }
}
