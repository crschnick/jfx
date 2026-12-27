/*
 * Copyright (c) 2026, Oracle and/or its affiliates. All rights reserved.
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

package test.com.sun.javafx.geom;

import com.sun.javafx.geom.Path2D;
import com.sun.javafx.geom.RectBounds;
import com.sun.javafx.geom.RoundRectUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class RoundRectUtilTest {

    private static float[] normalize(float width, float height, float... radii) {
        float[] result = new float[RoundRectUtil.NUM_RADII];
        RoundRectUtil.normalizeRadii(radii, width, height, result);
        return result;
    }

    @Test
    public void radiiThatFitAreNotChanged() {
        float[] radii = { 10, 5, 20, 15, 30, 25, 40, 35 };
        assertArrayEquals(radii, normalize(100, 80, radii));
    }

    @Test
    public void cornerWithoutPositiveRadiiIsNotRounded() {
        float[] expected = { 0, 0, 0, 0, 0, 0, 4, 5 };
        assertArrayEquals(expected, normalize(100, 80, 0, 10, 10, -1, Float.NaN, 10, 4, 5));
    }

    @Test
    public void overlappingRadiiAreScaledByTheSameFactor() {
        // The radii of the top side add up to twice the width.
        float[] expected = { 60, 10, 40, 5, 10, 10, 5, 5 };
        assertArrayEquals(expected, normalize(100, 80, 120, 20, 80, 10, 20, 20, 10, 10), 1e-5f);

        // The radii of the right side overlap more than those of the top side.
        expected = new float[] { 15, 5, 15, 20, 5, 20, 5, 5 };
        assertArrayEquals(expected, normalize(100, 40, 60, 20, 60, 80, 20, 80, 20, 20), 1e-5f);
    }

    @Test
    public void radiiCanBeNormalizedInPlace() {
        float[] radii = { 100, 100, 100, 100, 0, 5, 5, 0 };
        RoundRectUtil.normalizeRadii(radii, 100, 100, radii);
        assertArrayEquals(new float[] { 50, 50, 50, 50, 0, 0, 0, 0 }, radii, 1e-5f);
    }

    @Test
    public void pathRoundsOnlyTheSpecifiedCorners() {
        Path2D path = new Path2D();
        RoundRectUtil.appendRoundRect(path, 10, 20, 100, 60, new float[] { 20, 20, 0, 0, 30, 10, 0, 0 });

        RectBounds bounds = path.getBounds();
        assertEquals(10, bounds.getMinX(), 1e-4);
        assertEquals(20, bounds.getMinY(), 1e-4);
        assertEquals(110, bounds.getMaxX(), 1e-4);
        assertEquals(80, bounds.getMaxY(), 1e-4);

        assertTrue(path.contains(60, 50));
        // top left: circular arc with a radius of 20
        assertFalse(path.contains(13, 23));
        assertTrue(path.contains(17, 27));
        // top right: not rounded
        assertTrue(path.contains(109.5f, 20.5f));
        // bottom right: elliptical arc with the radii 30 and 10
        assertFalse(path.contains(107, 78));
        assertTrue(path.contains(100, 76));
        // bottom left: not rounded
        assertTrue(path.contains(10.5f, 79.5f));
    }

    @Test
    public void pathNormalizesRadii() {
        Path2D path = new Path2D();
        RoundRectUtil.appendRoundRect(path, 0, 0, 100, 100, new float[] { 100, 100, 100, 100, 100, 100, 100, 100 });

        // The radii are scaled down to 50, which makes the path a circle.
        assertTrue(path.contains(50, 1));
        assertTrue(path.contains(16, 16));
        assertFalse(path.contains(13, 13));
        assertFalse(path.contains(87, 87));
    }
}
