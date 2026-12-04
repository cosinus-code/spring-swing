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

package org.cosinus.swing.progress;

import lombok.Getter;
import lombok.Setter;

import static java.lang.Math.max;

/**
 * Progress model
 */
public class ProgressModel {

    @Setter
    @Getter
    private long progressTotalSize;

    @Getter
    private long progressDone;

    @Getter
    private int progressPercent;

    private long startTime;

    @Getter
    private long speed;

    @Getter
    private long remainingTime;

    public void startProgress() {
        startTime = System.currentTimeMillis();
        this.progressDone = 0;
        this.progressPercent = 0;
    }

    public void addTotalProgress(long value) {
        progressTotalSize += value;
    }

    public void startProgress(long totalProgressSize) {
        setProgressTotalSize(totalProgressSize);
        startProgress();
    }

    public void addProgress(long value) {
        updateProgress(progressDone + value);
    }

    public void updateProgress(long progressDone) {
        updateProgress(progressDone, progressTotalSize);
    }

    public void updateProgress(long progressDone, long progressTotalSize) {
        this.progressDone = progressDone;
        this.progressTotalSize = progressTotalSize;
        if (progressTotalSize != 0) {
            progressPercent = (int) ((progressDone * 100) / progressTotalSize);
        }

        long spentTime = System.currentTimeMillis() - startTime;
        if (spentTime > 0) {
            speed = 1000 * progressDone / spentTime;
            remainingTime = progressDone != 0 ?
                (progressTotalSize - progressDone) * spentTime / (1000 * progressDone) :
                0;
        }
    }

    public void finishProgress() {
        progressPercent = 100;
    }

    /**
     * Check if the progress is indeterminate:
     * nothing was done yet (e.g. the progress is being prepared) or the total progress size is unknown.
     *
     * @return true if the progress is indeterminate
     */
    public boolean isIndeterminate() {
        return getProgressDone() <= 0 || getProgressTotalSize() <= 0;
    }

    /**
     * Combine this progress with another one, running in parallel, into a new progress:
     * the progress done, the total progress size and the speed are summed,
     * the progress percent and the remaining time are computed from the sums.
     * <p>
     * A new {@link ProgressModel} is neutral for combining,
     * so progresses can be reduced with {@code reduce(new ProgressModel(), ProgressModel::combine)}.
     *
     * @param other the other progress
     * @return the new combined progress
     */
    public ProgressModel combine(ProgressModel other) {
        ProgressModel combined = new ProgressModel();
        combined.progressDone = positive(progressDone) + positive(other.getProgressDone());
        combined.progressTotalSize = positive(progressTotalSize) + positive(other.getProgressTotalSize());
        combined.speed = positive(getSpeed()) + positive(other.getSpeed());
        combined.progressPercent = combined.progressTotalSize > 0 ?
            (int) Math.min(100, combined.progressDone * 100 / combined.progressTotalSize) :
            0;
        combined.remainingTime = combined.speed > 0 ?
            max(0, combined.progressTotalSize - combined.progressDone) / combined.speed :
            0;
        return combined;
    }

    private long positive(long value) {
        return max(0, value);
    }

    /**
     * Get a copy of this progress, counted as fully done:
     * the progress done is the total progress size, with no more speed and remaining time.
     *
     * @return the finished copy of this progress
     */
    public ProgressModel finished() {
        ProgressModel finished = new ProgressModel();
        finished.progressTotalSize = max(0, getProgressTotalSize());
        finished.progressDone = finished.progressTotalSize;
        finished.progressPercent = 100;
        return finished;
    }
}
