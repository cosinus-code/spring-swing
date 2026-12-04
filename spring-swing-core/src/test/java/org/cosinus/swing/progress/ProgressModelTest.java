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

import org.junit.jupiter.api.Test;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for combining {@link ProgressModel}s running in parallel.
 */
class ProgressModelTest {

    @Test
    void progressIsIndeterminateWhileNothingIsDoneOrTheSizeIsUnknown() {
        assertThat(new ProgressModel().isIndeterminate()).isTrue();
        assertThat(progress(0, 100, 0).isIndeterminate()).isTrue();
        assertThat(progress(50, 0, 0).isIndeterminate()).isTrue();
        assertThat(progress(50, 100, 0).isIndeterminate()).isFalse();
    }

    @Test
    void combineSumsTheProgressesAndComputesThePercentAndTheRemainingTime() {
        ProgressModel combined = progress(100, 400, 10)
            .combine(progress(200, 600, 30));

        assertThat(combined.getProgressDone()).isEqualTo(300);
        assertThat(combined.getProgressTotalSize()).isEqualTo(1000);
        assertThat(combined.getSpeed()).isEqualTo(40);
        assertThat(combined.getProgressPercent()).isEqualTo(30);
        // remaining 700 at 40 per second
        assertThat(combined.getRemainingTime()).isEqualTo(17);
    }

    @Test
    void combineDoesNotChangeTheCombinedProgresses() {
        ProgressModel progress1 = progress(100, 400, 10);
        ProgressModel progress2 = progress(200, 600, 30);

        progress1.combine(progress2);

        assertThat(progress1.getProgressDone()).isEqualTo(100);
        assertThat(progress1.getProgressTotalSize()).isEqualTo(400);
        assertThat(progress2.getProgressDone()).isEqualTo(200);
        assertThat(progress2.getProgressTotalSize()).isEqualTo(600);
    }

    @Test
    void newProgressIsNeutralForCombining() {
        ProgressModel combined = new ProgressModel()
            .combine(progress(50, 200, 25));

        assertThat(combined.getProgressDone()).isEqualTo(50);
        assertThat(combined.getProgressTotalSize()).isEqualTo(200);
        assertThat(combined.getSpeed()).isEqualTo(25);
        assertThat(combined.getProgressPercent()).isEqualTo(25);
        assertThat(combined.getRemainingTime()).isEqualTo(6);
    }

    @Test
    void progressesAreReducedByCombining() {
        ProgressModel combined = Stream.of(
                progress(10, 100, 1),
                progress(20, 100, 2),
                progress(30, 100, 3))
            .reduce(new ProgressModel(), ProgressModel::combine);

        assertThat(combined.getProgressDone()).isEqualTo(60);
        assertThat(combined.getProgressTotalSize()).isEqualTo(300);
        assertThat(combined.getSpeed()).isEqualTo(6);
        assertThat(combined.getProgressPercent()).isEqualTo(20);
        assertThat(combined.getRemainingTime()).isEqualTo(40);
    }

    @Test
    void combinedProgressWithoutSizeOrSpeedHasNoPercentAndNoRemainingTime() {
        ProgressModel combined = new ProgressModel()
            .combine(new ProgressModel());

        assertThat(combined.getProgressPercent()).isZero();
        assertThat(combined.getRemainingTime()).isZero();
    }

    @Test
    void combinedPercentDoesNotExceedHundred() {
        ProgressModel combined = new ProgressModel()
            .combine(progress(150, 100, 0));

        assertThat(combined.getProgressPercent()).isEqualTo(100);
    }

    @Test
    void finishedProgressIsFullyDoneWithoutSpeed() {
        ProgressModel finished = progress(30, 120, 10).finished();

        assertThat(finished.getProgressDone()).isEqualTo(120);
        assertThat(finished.getProgressTotalSize()).isEqualTo(120);
        assertThat(finished.getProgressPercent()).isEqualTo(100);
        assertThat(finished.getSpeed()).isZero();
        assertThat(finished.getRemainingTime()).isZero();
    }

    /**
     * Create a progress with a given speed, instead of the speed computed from the elapsed time.
     */
    private ProgressModel progress(long progressDone, long progressTotalSize, long speed) {
        ProgressModel progress = new ProgressModel() {
            @Override
            public long getSpeed() {
                return speed;
            }
        };
        progress.updateProgress(progressDone, progressTotalSize);
        return progress;
    }
}
