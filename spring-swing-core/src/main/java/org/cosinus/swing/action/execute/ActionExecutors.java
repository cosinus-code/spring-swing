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

package org.cosinus.swing.action.execute;

import org.cosinus.swing.progress.ProgressModel;
import org.cosinus.swing.worker.Worker;
import org.cosinus.swing.worker.WorkerExecutor;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static java.util.Collections.unmodifiableCollection;
import static java.util.Optional.ofNullable;
import static java.util.function.Predicate.not;

/**
 * Handler for action executors
 */
public class ActionExecutors {

    private final Map<String, ActionExecutor<? extends ActionModel>> executorsMap;

    public ActionExecutors(Set<ActionExecutor<?>> executors) {
        this.executorsMap = executors
            .stream()
            .collect(Collectors.toMap(ActionExecutor::getHandledAction,
                Function.identity()));
    }

    /**
     * Get the action executor corresponding to an action model class.
     *
     * @param actionModel the action model to search for
     * @param <A>         the type of action model
     * @return the found action executor, or {@link Optional#empty}
     */
    public <A extends ActionModel>
    Optional<ActionExecutor<? extends ActionModel>> getActionExecutor(A actionModel) {
        return ofNullable(executorsMap.get(actionModel.getActionId()));
    }

    /**
     * Get all the action executors.
     *
     * @return the action executors
     */
    public Collection<ActionExecutor<? extends ActionModel>> getActionExecutors() {
        return unmodifiableCollection(executorsMap.values());
    }

    /**
     * Execute an action.
     *
     * @param actionModel the action model to execute
     * @param <A>         the type of the action model
     */
    public <A extends ActionModel> void execute(A actionModel) {
        getActionExecutor(actionModel)
            .ifPresent(executor -> ((ActionExecutor<A>) executor).execute(actionModel));
    }

    public Optional<Integer> findActionProgress(ActionExecutors actionExecutors, Predicate<ProgressModel> condition) {
        return actionExecutors.getActionExecutors()
            .stream()
            .filter(WorkerExecutor.class::isInstance)
            .map(executor -> (WorkerExecutor<?, ?>) executor)
            .<Worker<?, ?, ?>>flatMap(executor -> executor.getWorkers().stream())
            .filter(not(Worker::isDone))
            .map(Worker::getProgressModel)
            .filter(condition)
            .findFirst()
            .map(ProgressModel::getProgressPercent);
    }
}
