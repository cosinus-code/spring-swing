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

import org.cosinus.swing.action.execute.ActionExecutor;
import org.cosinus.swing.action.execute.ActionModel;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static java.util.Collections.synchronizedMap;

import static java.util.Optional.ofNullable;

/**
 * Implementation of {@link ActionExecutor} for deleting streamers based on {@link Worker}
 */
public abstract class WorkerExecutor<A extends ActionModel, W extends Worker<?, ?, ?>>
    implements ActionExecutor<A> {

    /**
     * The running workers by id, in the order they were started
     */
    private final Map<String, W> workersMap = synchronizedMap(new LinkedHashMap<>());

    @Override
    public void execute(A actionModel) {
        ofNullable(actionModel)
            .map(this::createWorker)
            .filter(this::isValid)
            .ifPresent(worker -> {
                cancel(worker.getId());
                workersMap.put(worker.getId(), worker);
                worker.start();
            });
    }

    protected boolean isValid(W worker) {
        return true;
    }

    @Override
    public void cancel(String workerId) {
        ofNullable(workersMap.get(workerId))
            .ifPresent(SwingWorker::cancel);
    }

    @Override
    public void remove(String workerId) {
        workersMap.remove(workerId);
    }

    /**
     * Remove a finished worker, only if it is still the one registered for its id.
     * <p>
     * A worker started with the id of a running worker cancels and replaces it:
     * when the replaced worker finishes, it must not remove the worker which replaced it.
     * The workers are compared by identity, since workers with the same id are equal.
     *
     * @param worker the worker to remove
     */
    public void remove(Worker<?, ?, ?> worker) {
        workersMap.computeIfPresent(worker.getId(), (id, registered) -> registered == worker ? null : registered);
    }

    /**
     * Get the workers of this executor which were started and not finished yet.
     *
     * @return a snapshot of the workers, in the order they were started
     */
    public List<W> getWorkers() {
        synchronized (workersMap) {
            return List.copyOf(workersMap.values());
        }
    }

    public boolean isWorkerRunning(String workerId) {
        return ofNullable(workersMap.get(workerId))
            .isPresent();
    }

    protected abstract W createWorker(A actionModel);
}
