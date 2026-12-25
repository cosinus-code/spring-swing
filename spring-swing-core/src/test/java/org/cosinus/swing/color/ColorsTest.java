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

package org.cosinus.swing.color;

import org.junit.jupiter.api.Test;

import java.awt.Color;

import static org.assertj.core.api.Assertions.assertThat;
import static org.cosinus.swing.color.Colors.blendColor;
import static org.cosinus.swing.color.Colors.blendColorWithBiTintAlpha;
import static org.cosinus.swing.color.Colors.blendColorWithTintAlpha;

class ColorsTest {

    private static final Color[] COLORS = {
        Color.white, Color.black, Color.red, Color.green, Color.blue, Color.yellow, new Color(43, 45, 48)
    };

    @Test
    void tintAlphaDependsOnTheColorDarkness() {
        assertThat(blendColorWithTintAlpha(Color.white, Color.blue)).isEqualTo(blendColor(Color.white, Color.blue, 0.25f));
        assertThat(blendColorWithTintAlpha(Color.black, Color.blue)).isEqualTo(blendColor(Color.black, Color.blue, 0.35f));
    }

    @Test
    void biTintAlphaIsTwiceTheTintAlpha() {
        assertThat(blendColorWithBiTintAlpha(Color.white, Color.blue)).isEqualTo(blendColor(Color.white, Color.blue, 0.5f));
        assertThat(blendColorWithBiTintAlpha(Color.black, Color.blue)).isEqualTo(blendColor(Color.black, Color.blue, 0.7f));
    }

    @Test
    void tintsStayInTheColorRange() {
        for (Color color : COLORS) {
            for (Color tint : COLORS) {
                assertThat(blendColorWithTintAlpha(color, tint)).isNotNull();
                assertThat(blendColorWithBiTintAlpha(color, tint)).isNotNull();
            }
        }
    }
}
