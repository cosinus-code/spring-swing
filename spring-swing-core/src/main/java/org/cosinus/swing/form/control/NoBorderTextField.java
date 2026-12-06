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

import javax.swing.*;
import javax.swing.plaf.basic.BasicTextFieldUI;
import javax.swing.text.Document;
import java.awt.*;

import static org.cosinus.swing.border.Borders.emptyBorder;

/**
 * Text field without the border of the look-and-feel:
 * it has the basic text field UI and an empty border, also after a look-and-feel change.
 */
public class NoBorderTextField extends TextField {

    public NoBorderTextField() {
        super();
    }

    public NoBorderTextField(String text) {
        super(text);
    }

    public NoBorderTextField(int columns) {
        super(columns);
    }

    public NoBorderTextField(String text, int columns) {
        super(text, columns);
    }

    public NoBorderTextField(Document doc, String text, int columns) {
        super(doc, text, columns);
    }

    public NoBorderTextField(Runnable action) {
        super(action);
    }

    /**
     * Keep the basic text field UI with an empty border whenever the UI is updated,
     * including when the look-and-feel is changed: {@link SwingUtilities#updateComponentTreeUI(Component)}
     * would otherwise replace the basic text field UI with the text field UI of the new look-and-feel,
     * which paints its own border.
     */
    @Override
    public void updateUI() {
        setUI(new BasicTextFieldUI());
        setBorder(emptyBorder(3, 5, 3, 5));
    }
}
