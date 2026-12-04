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

import org.cosinus.swing.action.execute.ActionModel;
import org.cosinus.swing.progress.ProgressModel;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link Worker#equals(Object)} and {@link Worker#hashCode()}:
 * workers are equal by class and id.
 */
class WorkerEqualityTest {

    @Test
    void workerIsEqualToItself() {
        TestWorker worker = new TestWorker("id");

        assertThat(worker).isEqualTo(worker);
    }

    @Test
    void workersWithTheSameIdAreEqual() {
        TestWorker worker = new TestWorker("id");
        TestWorker other = new TestWorker("id");

        assertThat(worker).isEqualTo(other);
        assertThat(other).isEqualTo(worker);
        assertThat(worker).hasSameHashCodeAs(other);
    }

    @Test
    void workersWithDifferentIdsAreNotEqual() {
        assertThat(new TestWorker("id")).isNotEqualTo(new TestWorker("other"));
    }

    @Test
    void workersOfDifferentClassesAreNotEqual() {
        TestWorker worker = new TestWorker("id");
        OtherTestWorker other = new OtherTestWorker("id");

        assertThat(worker).isNotEqualTo(other);
        assertThat(other).isNotEqualTo(worker);
    }

    @Test
    void workerIsNotEqualToNullOrAnotherType() {
        TestWorker worker = new TestWorker("id");

        assertThat(worker.equals(null)).isFalse();
        assertThat(worker).isNotEqualTo("id");
    }

    @Test
    void workersWithNullIdsAreEqual() {
        assertThat(new TestWorker(null)).isEqualTo(new TestWorker(null))
            .hasSameHashCodeAs(new TestWorker(null));
    }

    @Test
    void workersWithTheSameIdAreFoundInAHashSet() {
        Set<Worker<?, ?, ?>> workers = new HashSet<>();
        workers.add(new TestWorker("id"));

        assertThat(workers).contains(new TestWorker("id"));
        assertThat(workers.add(new TestWorker("id"))).isFalse();
        assertThat(workers).doesNotContain(new TestWorker("other"), new OtherTestWorker("id"));
    }

    private record TestActionModel(String executionId) implements ActionModel {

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

        TestWorker(String id) {
            super(new TestActionModel(id), (ProgressModel) null);
        }

        @Override
        protected void doWork() {
        }
    }

    private static class OtherTestWorker extends TestWorker {

        OtherTestWorker(String id) {
            super(id);
        }
    }
}
