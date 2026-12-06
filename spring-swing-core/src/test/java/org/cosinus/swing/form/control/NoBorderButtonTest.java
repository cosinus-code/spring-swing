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

package org.cosinus.swing.form.control;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.*;

import static javax.swing.SwingUtilities.updateComponentTreeUI;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * Unit tests for {@link NoBorderButton}: it keeps the basic button UI and its empty border,
 * also after a look-and-feel change.
 */
class NoBorderButtonTest {

    private LookAndFeel initialLookAndFeel;

    @BeforeEach
    void setUp() throws Exception {
        initialLookAndFeel = UIManager.getLookAndFeel();
        UIManager.setLookAndFeel("javax.swing.plaf.metal.MetalLookAndFeel");
    }

    @AfterEach
    void tearDown() throws Exception {
        UIManager.setLookAndFeel(initialLookAndFeel);
    }

    @Test
    void buttonHasBasicUIAndEmptyBorder() {
        NoBorderButton button = new NoBorderButton("text");

        assertNoBorder(button);
    }

    @Test
    void buttonKeepsBasicUIAndEmptyBorderAfterLookAndFeelChange() throws Exception {
        NoBorderButton button = new NoBorderButton("text");
        JPanel panel = new JPanel();
        panel.add(button);

        UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        updateComponentTreeUI(panel);

        assertNoBorder(button);
    }

    private void assertNoBorder(NoBorderButton button) {
        assertEquals(BasicButtonUI.class, button.getUI().getClass());
        EmptyBorder border = assertInstanceOf(EmptyBorder.class, button.getBorder());
        assertEquals(new Insets(2, 5, 2, 5), border.getBorderInsets());
    }
}
