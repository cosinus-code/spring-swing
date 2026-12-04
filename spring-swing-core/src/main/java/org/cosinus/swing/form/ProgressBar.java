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

package org.cosinus.swing.form;

import org.cosinus.swing.ui.ApplicationUIHandler;
import org.springframework.beans.factory.annotation.Autowired;

import javax.swing.*;

import java.awt.*;

import static org.cosinus.swing.context.ApplicationContextInjector.injectContext;

/**
 * Extension of the {@link JProgressBar}
 * which will automatically inject the application context.
 */
public class ProgressBar extends JProgressBar implements FormComponent {

    public static final int DISABLED_PROGRESS_VEIL_ALPHA = 150;

    @Autowired
    private ApplicationUIHandler uiHandler;

    public ProgressBar() {
        injectContext(this);
    }

    public ProgressBar(int orient) {
        super(orient);
        injectContext(this);
    }

    public ProgressBar(int min, int max) {
        super(min, max);
        injectContext(this);
    }

    public ProgressBar(int orient, int min, int max) {
        super(orient, min, max);
        injectContext(this);
    }

    public ProgressBar(BoundedRangeModel newModel) {
        super(newModel);
        injectContext(this);
    }

    @Override
    public void paint(Graphics graphics) {
        super.paint(graphics);
        if (!isEnabled() && uiHandler.isLookAndFeelGTK()) {
            paintDisabledVeil(graphics);
        }
    }

    private void paintDisabledVeil(Graphics graphics) {
        Color background = uiHandler.getControlColor();
        Graphics veilGraphics = graphics.create();
        try {
            veilGraphics.setColor(new Color(
                background.getRed(),
                background.getGreen(),
                background.getBlue(),
                DISABLED_PROGRESS_VEIL_ALPHA));
            veilGraphics.fillRect(0, 0, getWidth(), getHeight());
        } finally {
            veilGraphics.dispose();
        }
    }
}
