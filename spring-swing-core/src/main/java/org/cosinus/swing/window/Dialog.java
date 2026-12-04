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

package org.cosinus.swing.window;

import lombok.Getter;
import org.cosinus.swing.form.FormComponent;
import org.cosinus.swing.form.control.Control;
import org.cosinus.swing.listener.SimpleMouseListener;
import org.cosinus.swing.ui.ApplicationUIHandler;
import org.springframework.beans.factory.annotation.Autowired;

import javax.swing.*;
import java.awt.Frame;
import java.awt.event.ActionListener;
import java.awt.event.ComponentEvent;
import java.awt.event.ComponentListener;
import java.awt.event.MouseEvent;
import java.util.Optional;

import static java.awt.Dialog.ModalityType.MODELESS;
import static java.util.Optional.ofNullable;
import static org.cosinus.swing.context.ApplicationContextInjector.injectContext;

/**
 * Wrapper over a {@link JDialog}
 * which will automatically inject the application context.
 */
public abstract class Dialog<T> extends JDialog implements Window, FormComponent {

    @Autowired
    protected WindowSettingsHandler windowSettingsHandler;

    @Autowired
    protected ApplicationUIHandler uiHandler;

    private WindowSettings windowSettings;

    @Getter
    private boolean cancelled;

    public Dialog(java.awt.Window window, String title, boolean manageWindowSettings) {
        super(window, title, MODELESS);
        injectContext(this);
        if (manageWindowSettings) {
            windowSettings = createWindowSettings();
        }
    }

    public Dialog(java.awt.Window window, String title, ModalityType modalityType, boolean manageWindowSettings) {
        super(window, title, modalityType);
        injectContext(this);
        if (manageWindowSettings) {
            windowSettings = createWindowSettings();
        }
    }

    public Dialog(Frame frame, String title, boolean modal, boolean manageWindowSettings) {
        super(frame, title, modal);
        injectContext(this);
        if (manageWindowSettings) {
            windowSettings = createWindowSettings();
        }
    }

    public Dialog(java.awt.Dialog dialog, String title, boolean modal, boolean manageWindowSettings) {
        super(dialog, title, modal);
        injectContext(this);
        if (manageWindowSettings) {
            windowSettings = createWindowSettings();
        }
    }

    protected WindowSettings createWindowSettings() {
        WindowSettings windowSettings = new WindowSettings(getWindowName(), getTitle());
        windowSettingsHandler.loadWindowSettings(windowSettings);
        return windowSettings;
    }

    public void init() {
        initComponents();
        triggerFormUpdate();
        initPositionAndSize();
        initFrameBasicActions();
    }

    private void initPositionAndSize() {
        if (windowSettings != null) {
            setWindowPositionAndSize(windowSettings, uiHandler.getScreenBound());
            windowSettingsHandler.saveWindowSettings(windowSettings);
        } else {
            setLocationRelativeTo(getParent());
        }
    }

    private void initFrameBasicActions() {
        registerExitOnEscapeKey();

        if (windowSettings != null) {
            addComponentListener(new ComponentListener() {
                public void componentHidden(ComponentEvent e) {
                }

                public void componentMoved(ComponentEvent e) {
                    windowSettings
                        .setPosition(getX(), getY())
                        .setCentered(false);
                    windowSettingsHandler.saveWindowSettings(windowSettings);
                }

                public void componentResized(ComponentEvent e) {
                    windowSettings
                        .setSize(getWidth(), getHeight())
                        .setCentered(false);
                    windowSettingsHandler.saveWindowSettings(windowSettings);
                }

                public void componentShown(ComponentEvent e) {
                }
            });
        }
    }

    public Optional<T> response() {
        return isCancelled() ?
            Optional.empty() :
            ofNullable(getDialogResponse());
    }

    protected T getDialogResponse() {
        return null;
    }

    @Override
    public void cancel() {
        cancelled = true;
        close();
    }

    public void close() {
        dispose();
    }

    @Override
    public void translate() {
    }

    protected void registerAction(final Control<?> control, final ActionListener actionListener) {
        control.addActionListener(actionListener);
    }

    protected void registerDoubleClickOkAction(final Control<?> control) {
        control.getComponent().addMouseListener(new SimpleMouseListener() {
            @Override
            public void mouseDoubleClicked(MouseEvent event) {
                dispose();
            }
        });
    }
}
