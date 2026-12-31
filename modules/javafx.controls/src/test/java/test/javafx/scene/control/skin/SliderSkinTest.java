/*
 * Copyright (c) 2011, 2026, Oracle and/or its affiliates. All rights reserved.
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 * This code is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License version 2 only, as
 * published by the Free Software Foundation.  Oracle designates this
 * particular file as subject to the "Classpath" exception as provided
 * by Oracle in the LICENSE file that accompanied this code.
 *
 * This code is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License
 * version 2 for more details (a copy is included in the LICENSE file that
 * accompanied this code).
 *
 * You should have received a copy of the GNU General Public License version
 * 2 along with this work; if not, write to the Free Software Foundation,
 * Inc., 51 Franklin St, Fifth Floor, Boston, MA 02110-1301 USA.
 *
 * Please contact Oracle, 500 Oracle Parkway, Redwood Shores, CA 94065 USA
 * or visit www.oracle.com if you need additional information or have any
 * questions.
 */

package test.javafx.scene.control.skin;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.sun.javafx.tk.Toolkit;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.control.Slider;
import javafx.scene.control.skin.SliderSkin;
import javafx.scene.input.MouseEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import test.com.sun.javafx.scene.control.infrastructure.MouseEventFirer;
import test.com.sun.javafx.scene.control.infrastructure.StageLoader;

/**
 */
public class SliderSkinTest {
    private Slider slider;
    private SliderSkinMock skin;
    private StageLoader stageLoader;

    @BeforeEach
    public void setup() {
        slider = new Slider();
        skin = new SliderSkinMock(slider);
        slider.setSkin(skin);
    }

    @AfterEach
    public void cleanup() {
        if (stageLoader != null) {
            stageLoader.dispose();
        }
    }

    private MouseEventFirer showAndGetThumbFirer() {
        slider.setValue(50);
        stageLoader = new StageLoader(slider);
        Toolkit.getToolkit().firePulse();
        Node thumb = slider.lookup(".thumb");
        assertNotNull(thumb);
        return new MouseEventFirer(thumb);
    }

    // The press can be consumed elsewhere, e.g. by an auto-hiding popup that it closed
    @Test public void thumbDragWithoutPressIsIgnored() {
        MouseEventFirer firer = showAndGetThumbFirer();
        assertDoesNotThrow(() -> firer.fireMouseEvent(MouseEvent.MOUSE_DRAGGED, 20, 0));
        assertEquals(50, slider.getValue(), 0);
    }

    @Test public void thumbDragAfterReleaseWithoutPressIsIgnored() {
        MouseEventFirer firer = showAndGetThumbFirer();
        firer.fireMousePressed();
        firer.fireMouseReleased();
        firer.fireMouseEvent(MouseEvent.MOUSE_DRAGGED, 20, 0);
        assertEquals(50, slider.getValue(), 0);
    }

    @Test public void thumbDragAfterPressChangesValue() {
        MouseEventFirer firer = showAndGetThumbFirer();
        firer.fireMousePressed();
        firer.fireMouseEvent(MouseEvent.MOUSE_DRAGGED, 20, 0);
        firer.fireMouseReleased(20, 0);
        assertTrue(slider.getValue() > 50);
    }

    @Test public void maxWidthTracksPreferred() {
        slider.setOrientation(Orientation.VERTICAL);
        slider.setPrefWidth(500);
        assertEquals(500, slider.maxWidth(-1), 0);
    }

    @Test public void maxHeightTracksPreferred() {
        slider.setOrientation(Orientation.HORIZONTAL);
        slider.setPrefHeight(500);
        assertEquals(500, slider.maxHeight(-1), 0);
    }

    public static final class SliderSkinMock extends SliderSkin {
        boolean propertyChanged = false;
        int propertyChangeCount = 0;
        public SliderSkinMock(Slider slider) {
            super(slider);
        }

        public void addWatchedProperty(ObservableValue<?> p) {
            p.addListener(o -> {
                propertyChanged = true;
                propertyChangeCount++;
            });
        }
    }
}
