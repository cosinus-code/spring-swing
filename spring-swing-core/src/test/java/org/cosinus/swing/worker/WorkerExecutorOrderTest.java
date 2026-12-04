/*
 * Copyright 2025 Cosinus Software
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.cosinus.swing.worker;

import org.cosinus.swing.action.execute.ActionExecutors;
import org.cosinus.swing.action.execute.ActionModel;
import org.cosinus.swing.progress.ProgressModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import static java.util.UUID.randomUUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for the order of the workers of a {@link WorkerExecutor}:
 * the running workers are returned in the order they were started,
 * which is kept when workers are removed.
 * <p>
 * The test workers are not executed: starting them only adds them to the executor.
 * A worker started with the id of a running worker replaces it,
 * and the replaced worker must not remove its replacement when it finishes.
 * Many workers are started, so that a hash order would not match the start order by chance.
 */
@Timeout(10)
class WorkerExecutorOrderTest {

    private static final int WORKERS_COUNT = 50;

    private TestWorkerExecutor executor;

    @BeforeEach
    void setUp() {
        executor = new TestWorkerExecutor();
    }

    @Test
    void workersAreReturnedInTheOrderTheyWereStarted() {
        List<TestWorker> started = startWorkers(WORKERS_COUNT);

        assertThat(executor.getWorkers()).containsExactlyElementsOf(started);
    }

    @Test
    void removedWorkersKeepTheOrderOfTheOthers() {
        List<TestWorker> started = startWorkers(WORKERS_COUNT);

        List<TestWorker> remaining = new ArrayList<>(started);
        for (int index = 0; index < started.size(); index += 3) {
            executor.remove(started.get(index).getId());
            remaining.remove(started.get(index));
        }

        assertThat(executor.getWorkers()).containsExactlyElementsOf(remaining);
    }

    @Test
    void workerStartedAfterARemovalIsTheLast() {
        List<TestWorker> started = startWorkers(3);
        executor.remove(started.get(1).getId());

        TestWorker last = startWorker();

        assertThat(executor.getWorkers()).containsExactly(started.get(0), started.get(2), last);
    }

    @Test
    void invalidWorkerIsNotAdded() {
        TestWorker first = startWorker();
        executor.valid = false;
        startWorker();

        assertThat(executor.getWorkers()).containsExactly(first);
    }

    @Test
    void workersAreASnapshot() {
        List<TestWorker> started = startWorkers(2);

        List<TestWorker> workers = executor.getWorkers();
        startWorker();
        executor.remove(started.get(0).getId());

        assertThat(workers).containsExactlyElementsOf(started);
        assertThatThrownBy(() -> workers.add(started.get(0)))
            .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void workersCanBeReadWhileWorkersAreStartedAndRemoved() throws Exception {
        ExecutorService threads = Executors.newFixedThreadPool(2);
        CountDownLatch go = new CountDownLatch(1);
        try {
            Future<?> writer = threads.submit(() -> {
                go.await();
                for (int index = 0; index < 2000; index++) {
                    executor.remove(startWorker().getId());
                    startWorker();
                }
                return null;
            });
            Future<?> reader = threads.submit(() -> {
                go.await();
                while (!writer.isDone()) {
                    List<TestWorker> workers = executor.getWorkers();
                    assertThat(workers).doesNotContainNull();
                }
                return null;
            });

            go.countDown();
            writer.get();
            reader.get();
        } finally {
            threads.shutdownNow();
        }

        assertThat(executor.getWorkers()).hasSize(2000);
    }

    @Test
    void workerStartedWithTheIdOfARunningWorkerReplacesIt() {
        TestWorker first = startWorker("id");
        TestWorker second = startWorker("id");

        assertThat(first.isCancelled()).isTrue();
        assertThat(executor.getWorkers()).singleElement().isSameAs(second);
    }

    @Test
    void replacedWorkerDoesNotRemoveTheWorkerWhichReplacedIt() {
        TestWorker first = startWorker("id");
        TestWorker second = startWorker("id");

        executor.remove(first);

        assertThat(executor.getWorkers()).singleElement().isSameAs(second);
        assertThat(executor.isWorkerRunning("id")).isTrue();
    }

    @Test
    void workerIsRemovedByItself() {
        TestWorker other = startWorker();
        TestWorker worker = startWorker();

        executor.remove(worker);

        assertThat(executor.getWorkers()).containsExactly(other);
    }

    @Test
    void removingAnUnknownWorkerKeepsTheWorkers() {
        List<TestWorker> started = startWorkers(2);

        executor.remove(new TestWorker(new TestActionModel()));

        assertThat(executor.getWorkers()).containsExactlyElementsOf(started);
    }

    @Test
    void finishedReplacedWorkerDoesNotRemoveTheWorkerWhichReplacedIt() {
        TestWorker first = startWorker("id");
        TestWorker second = startWorker("id");
        first.actionExecutors = new ActionExecutors(Set.of(executor));

        first.done();

        assertThat(executor.getWorkers()).singleElement().isSameAs(second);
    }

    @Test
    void finishedWorkerRemovesItself() {
        TestWorker other = startWorker();
        TestWorker worker = startWorker();
        worker.cancel();
        worker.actionExecutors = new ActionExecutors(Set.of(executor));

        worker.done();

        assertThat(executor.getWorkers()).containsExactly(other);
    }

    private List<TestWorker> startWorkers(int count) {
        return IntStream.range(0, count)
            .mapToObj(index -> startWorker())
            .toList();
    }

    private TestWorker startWorker() {
        return startWorker(new TestActionModel());
    }

    private TestWorker startWorker(String id) {
        return startWorker(new TestActionModel(id));
    }

    private TestWorker startWorker(TestActionModel actionModel) {
        executor.execute(actionModel);
        return executor.lastWorker;
    }

    private record TestActionModel(String executionId) implements ActionModel {

        TestActionModel() {
            this(randomUUID().toString());
        }

        @Override
        public String getExecutionId() {
            return executionId;
        }

        @Override
        public String getActionId() {
            return "test";
        }
    }

    private static class TestWorker extends Worker<WorkerModel<Object>, Object, ProgressModel> {

        TestWorker(ActionModel actionModel) {
            super(actionModel, (ProgressModel) null);
        }

        /**
         * The test worker is not executed.
         */
        @Override
        public void start() {
        }

        @Override
        protected void doWork() {
        }
    }

    private static class TestWorkerExecutor extends WorkerExecutor<TestActionModel, TestWorker> {

        private volatile TestWorker lastWorker;

        private volatile boolean valid = true;

        @Override
        protected TestWorker createWorker(TestActionModel actionModel) {
            lastWorker = new TestWorker(actionModel);
            return lastWorker;
        }

        @Override
        protected boolean isValid(TestWorker worker) {
            return valid;
        }

        @Override
        public String getHandledAction() {
            return "test";
        }
    }
}
