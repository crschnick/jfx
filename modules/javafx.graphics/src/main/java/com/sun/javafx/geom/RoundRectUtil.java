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

package com.sun.javafx.geom;

/**
 * Utility methods for rounded rectangles whose corners can have different
 * radii.
 * <p>
 * The radii of such a rectangle are specified by an array of
 * {@link #NUM_RADII} values, which holds the horizontal radius followed by
 * the vertical radius of the top-left, top-right, bottom-right and
 * bottom-left corner, in that order.
 */
public final class RoundRectUtil {

    public static final int NUM_RADII = 8;

    private RoundRectUtil() {
    }

    /**
     * Converts the given radii to radii that can be rendered for a rectangle
     * of the given size.
     * <p>
     * A corner is only rounded if both of its radii are greater than zero,
     * otherwise both of its radii are set to zero. If the radii of two
     * adjacent corners are larger than the side of the rectangle that they
     * share, then all radii are scaled down by the same factor until none of
     * them overlap.
     *
     * @param result the array that receives the normalized radii, which may
     *               be the same array as {@code radii}
     */
    public static void normalizeRadii(float[] radii, float width, float height, float[] result) {
        for (int i = 0; i < NUM_RADII; i += 2) {
            float hr = radii[i];
            float vr = radii[i + 1];
            // written this way to also reject NaN values
            if (!(hr > 0f && vr > 0f)) {
                hr = vr = 0f;
            }
            result[i] = hr;
            result[i + 1] = vr;
        }

        float scale = 1f;
        scale = fit(scale, result[0] + result[2], width);   // top
        scale = fit(scale, result[6] + result[4], width);   // bottom
        scale = fit(scale, result[1] + result[7], height);  // left
        scale = fit(scale, result[3] + result[5], height);  // right
        if (scale < 1f) {
            for (int i = 0; i < NUM_RADII; i++) {
                result[i] *= scale;
            }
        }
    }

    private static float fit(float scale, float sum, float size) {
        return (sum > size) ? Math.min(scale, Math.max(size, 0f) / sum) : scale;
    }

    /**
     * Appends a closed rounded rectangle to the given path.
     * The radii are normalized as described by
     * {@link #normalizeRadii(float[], float, float, float[])}.
     */
    public static void appendRoundRect(Path2D path, float x, float y, float width, float height, float[] radii) {
        float[] r = new float[NUM_RADII];
        normalizeRadii(radii, width, height, r);

        float x1 = x + width;
        float y1 = y + height;
        appendCorner(path, x, y + r[1], x, y, x + r[0], y, true);
        appendCorner(path, x1 - r[2], y, x1, y, x1, y + r[3], false);
        appendCorner(path, x1, y1 - r[5], x1, y1, x1 - r[4], y1, false);
        appendCorner(path, x + r[6], y1, x, y1, x, y1 - r[7], false);
        path.closePath();
    }

    /**
     * Creates the path of the area between an outer and an inner rounded
     * rectangle, or of the outer one if the inner rectangle is empty.
     */
    public static Path2D createRing(float ox, float oy, float owidth, float oheight, float[] oradii,
                                    float ix, float iy, float iwidth, float iheight, float[] iradii) {
        Path2D path = new Path2D(Path2D.WIND_EVEN_ODD);
        appendRoundRect(path, ox, oy, owidth, oheight, oradii);
        if (iwidth > 0 && iheight > 0) {
            appendRoundRect(path, ix, iy, iwidth, iheight, iradii);
        }
        return path;
    }

    private static void appendCorner(Path2D path, float sx, float sy, float cx, float cy,
                                     float ex, float ey, boolean newPath) {
        if (sx != ex && sy != ey) {
            path.appendOvalQuadrant(sx, sy, cx, cy, ex, ey, 0f, 1f,
                                    newPath ? Path2D.CornerPrefix.MOVE_THEN_CORNER
                                            : Path2D.CornerPrefix.LINE_THEN_CORNER);
        } else if (newPath) {
            path.moveTo(cx, cy);
        } else {
            path.lineTo(cx, cy);
        }
    }
}
