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

package test.javafx.scene.layout;

import java.util.concurrent.CountDownLatch;
import javafx.application.Platform;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Border;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.BorderStrokeStyle;
import javafx.scene.layout.BorderWidths;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.transform.Transform;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import test.util.Util;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class RegionCornerRadiiTest {

    private static final int WIDTH = 100;
    private static final int HEIGHT = 60;
    private static final Color FILL = Color.BLUE;
    private static final Color NONE = Color.TRANSPARENT;
    private static final double TOLERANCE = 0.07;

    @BeforeAll
    public static void setupOnce() {
        CountDownLatch startupLatch = new CountDownLatch(1);
        Util.startup(startupLatch, () -> {
            Platform.setImplicitExit(false);
            startupLatch.countDown();
        });
    }

    @AfterAll
    public static void teardownOnce() {
        Util.shutdown();
    }

    private static PixelReader render(String style, Transform transform) {
        return render(style, transform, WIDTH, HEIGHT);
    }

    private static PixelReader render(String style, Transform transform, int width, int height) {
        WritableImage[] image = new WritableImage[1];
        Util.runAndWait(() -> {
            Region region = new Region();
            region.setStyle(style);
            region.setMinSize(width, height);
            region.setPrefSize(width, height);
            region.setMaxSize(width, height);
            // The style is only applied to a node that is part of a scene.
            new Scene(new Group(region));
            SnapshotParameters params = new SnapshotParameters();
            params.setFill(Color.TRANSPARENT);
            if (transform != null) {
                params.setTransform(transform);
            }
            image[0] = region.snapshot(params, null);
        });
        return image[0].getPixelReader();
    }

    private static PixelReader render(String style) {
        return render(style, null);
    }

    private static void assertColor(Color expected, PixelReader image, int x, int y) {
        Color actual = image.getColor(x, y);
        String message = "pixel " + x + "," + y + " is " + actual + ", expected " + expected;
        assertEquals(expected.getOpacity(), actual.getOpacity(), TOLERANCE, message);
        // The colors of a snapshot are not premultiplied, so the color of a transparent pixel does not matter.
        if (expected.getOpacity() > 0) {
            assertEquals(expected.getRed(), actual.getRed(), TOLERANCE, message);
            assertEquals(expected.getGreen(), actual.getGreen(), TOLERANCE, message);
            assertEquals(expected.getBlue(), actual.getBlue(), TOLERANCE, message);
        }
    }

    /**
     * Checks a corner whose arc has the given radius. The corner pixel is identified by its coordinates,
     * and dx and dy are the directions towards the inside of the region.
     */
    private static void assertCorner(PixelReader image, int x, int y, int dx, int dy, int radius) {
        if (radius == 0) {
            assertColor(FILL, image, x, y);
            return;
        }
        // The arc intersects the diagonal of the corner at a distance of (1 - sqrt(0.5)) * radius from both edges.
        double distance = (1 - Math.sqrt(0.5)) * radius;
        int outside = (int) Math.floor(distance - 1.5);
        int inside = (int) Math.ceil(distance + 1.5);
        assertColor(NONE, image, x, y);
        assertColor(NONE, image, x + outside * dx, y + outside * dy);
        assertColor(FILL, image, x + inside * dx, y + inside * dy);
        assertColor(FILL, image, x + (radius + 1) * dx, y);
        assertColor(FILL, image, x, y + (radius + 1) * dy);
    }

    private static void assertCorners(PixelReader image, int topLeft, int topRight, int bottomRight, int bottomLeft) {
        assertCorner(image, 0, 0, 1, 1, topLeft);
        assertCorner(image, WIDTH - 1, 0, -1, 1, topRight);
        assertCorner(image, WIDTH - 1, HEIGHT - 1, -1, -1, bottomRight);
        assertCorner(image, 0, HEIGHT - 1, 1, -1, bottomLeft);
        assertColor(FILL, image, WIDTH / 2, HEIGHT / 2);
    }

    @Test
    public void fillWithRoundedTopCorners() {
        PixelReader image = render("-fx-background-color: blue; -fx-background-radius: 20 20 0 0;");
        assertCorners(image, 20, 20, 0, 0);
    }

    @Test
    public void fillWithRoundedLeftCorners() {
        PixelReader image = render("-fx-background-color: blue; -fx-background-radius: 8 0 0 8;");
        assertCorners(image, 8, 0, 0, 8);
    }

    @Test
    public void fillWithFourDifferentCorners() {
        PixelReader image = render("-fx-background-color: blue; -fx-background-radius: 6 12 24 30;");
        assertCorners(image, 6, 12, 24, 30);
    }

    @Test
    public void fillWithDiagonallyOverlappingCorners() {
        // The arcs of the two rounded corners reach past each other, which is rendered as a path.
        PixelReader image = render("-fx-background-color: blue; -fx-background-radius: 100% 0 100% 0;");
        assertColor(NONE, image, 0, 0);
        assertColor(NONE, image, WIDTH - 1, HEIGHT - 1);
        assertColor(NONE, image, 10, 10);
        assertColor(NONE, image, WIDTH - 11, HEIGHT - 11);
        assertColor(FILL, image, WIDTH - 2, 1);
        assertColor(FILL, image, 1, HEIGHT - 2);
        assertColor(FILL, image, WIDTH / 2, HEIGHT / 2);
    }

    @Test
    public void fillWithGradient() {
        PixelReader image = render("-fx-background-color: linear-gradient(to right, red, blue); "
                + "-fx-background-radius: 20 0 20 0;");
        assertColor(NONE, image, 0, 0);
        assertColor(NONE, image, WIDTH - 1, HEIGHT - 1);
        assertColor(Color.RED, image, 1, HEIGHT - 2);
        assertColor(Color.BLUE, image, WIDTH - 2, 1);
        assertColor(Color.color(0.5, 0, 0.5), image, WIDTH / 2, HEIGHT / 2);
    }

    @Test
    public void fillWithScaleAndRotation() {
        // The region is rotated by 90 degrees around its top left corner and moved back into view,
        // so that its top left corner ends up in the top right corner of the image.
        Transform transform = Transform.translate(HEIGHT * 1.5, 0)
                .createConcatenation(Transform.scale(1.5, 1.5))
                .createConcatenation(Transform.rotate(90, 0, 0));
        PixelReader image = render("-fx-background-color: blue; -fx-background-radius: 20 0 0 0;", transform);
        int width = (int) (HEIGHT * 1.5);
        int height = (int) (WIDTH * 1.5);
        // top left corner of the region with a radius of 30 pixels
        assertColor(NONE, image, width - 1, 0);
        assertColor(NONE, image, width - 7, 6);
        assertColor(FILL, image, width - 12, 11);
        assertColor(FILL, image, 0, 0);
        assertColor(FILL, image, 0, height - 1);
        assertColor(FILL, image, width - 1, height - 1);
    }

    @Test
    public void fillWithRadiiThatSpanTheWidth() {
        // The left radii are scaled down to the width of the region, so that the arcs end at the right edge,
        // which is at x = 6.7 and therefore covers 70% of the last column of pixels.
        PixelReader image = render("-fx-background-color: blue; -fx-background-radius: 10 0 0 10;",
                Transform.translate(0.7, 0), 6, 40);
        for (int y = 8; y < 32; y += 4) {
            assertColor(FILL, image, 5, y);
            assertColor(Color.color(0, 0, 1, 0.7), image, 6, y);
        }
        assertColor(NONE, image, 0, 0);
        assertColor(NONE, image, 0, 39);
    }

    @Test
    public void fillWithRadiiThatSpanTheHeight() {
        // As above, but the arcs of the top corners end at the bottom edge, which is at y = 4.7.
        PixelReader image = render("-fx-background-color: blue; -fx-background-radius: 8 8 0 0;",
                Transform.translate(0, 0.7), 40, 4);
        for (int x = 6; x < 36; x += 4) {
            assertColor(FILL, image, x, 3);
            assertColor(Color.color(0, 0, 1, 0.7), image, x, 4);
        }
        assertColor(NONE, image, 0, 0);
        assertColor(NONE, image, 39, 0);
    }

    @Test
    public void borderWithRadiiThatSpanTheWidth() {
        // There is no right side, so the arcs of both the outer and the inner edge of the border end at
        // the right edge, which is at x = 7.7. That is where the top and the bottom side of the border end.
        PixelReader image = render("-fx-border-color: blue; -fx-border-width: 2 0 2 2; -fx-border-radius: 10 0 0 10;",
                Transform.translate(0.7, 0), 7, 40);
        for (int y : new int[] { 0, 1, 38, 39 }) {
            assertColor(Color.color(0, 0, 1, 0.7), image, 7, y);
        }
        assertColor(FILL, image, 6, 1);
        assertColor(FILL, image, 6, 38);
        for (int y = 8; y < 32; y += 4) {
            assertColor(NONE, image, 6, y);
            assertColor(NONE, image, 7, y);
        }
    }

    @Test
    public void borderGradientIsRelativeToTheCenterOfTheBorder() {
        // A proportional paint is relative to the rectangle that the border is centered on, which extends
        // from x = 12 to x = 88, as it is for a border whose corners all have the same radius.
        String style = "-fx-border-color: linear-gradient(to right, red, blue); -fx-border-width: 24; ";
        PixelReader image = render(style + "-fx-border-radius: 20 0 0 0;");
        PixelReader uniform = render(style + "-fx-border-radius: 20;");
        for (int x : new int[] { 2, 11, 30, 50, 70, 88, 97 }) {
            // The left and the right side are checked halfway down, where neither border is rounded.
            int y = (x < 24 || x >= WIDTH - 24) ? HEIGHT / 2 : 12;
            Color expected = Color.RED.interpolate(Color.BLUE, Math.clamp((x + 0.5 - 12) / 76, 0, 1));
            assertColor(expected, image, x, y);
            assertColor(uniform.getColor(x, y), image, x, y);
        }
    }

    @Test
    public void borderWithFlatArcHasTheSameWidthEverywhere() {
        // The top left arc is 80 pixels wide but only 20 pixels high.
        WritableImage[] image = new WritableImage[1];
        Util.runAndWait(() -> {
            Region region = new Region();
            region.setBorder(new Border(new BorderStroke(FILL, BorderStrokeStyle.SOLID,
                    new CornerRadii(40, 10, 0, 0, 20, 20, 0, 0, false, false, false, false, false, false, false, false),
                    new BorderWidths(8))));
            region.setMinSize(WIDTH, HEIGHT);
            region.setPrefSize(WIDTH, HEIGHT);
            region.setMaxSize(WIDTH, HEIGHT);
            new Scene(new Group(region));
            SnapshotParameters params = new SnapshotParameters();
            params.setFill(Color.TRANSPARENT);
            image[0] = region.snapshot(params, null);
        });

        // The path of the border is inset by 4 pixels, so the center of its top left arc is at 44, 14.
        // At the point of the path that is halfway along the arc (x = 44 - 40 * cos(45 deg) = 15.7), the
        // normal of the path is almost vertical (-0.24, -0.97), so a vertical line through that point
        // crosses about 8 / 0.97 = 8.25 pixels of the border.
        double covered = 0;
        for (int y = 0; y < HEIGHT / 2; y++) {
            covered += image[0].getPixelReader().getColor(15, y).getOpacity();
        }
        assertEquals(8.25, covered, 0.5, "height of the border at x = 15");
    }

    @Test
    public void borderWithRoundedCorners() {
        PixelReader image = render("-fx-border-color: blue; -fx-border-width: 4; -fx-border-radius: 20 0 20 0;");
        assertColor(NONE, image, 0, 0);
        assertColor(NONE, image, WIDTH - 1, HEIGHT - 1);
        assertColor(FILL, image, 8, 8);
        assertColor(NONE, image, 12, 12);
        assertColor(FILL, image, WIDTH - 9, HEIGHT - 9);
        assertColor(NONE, image, WIDTH - 13, HEIGHT - 13);
        assertColor(FILL, image, WIDTH - 1, 0);
        assertColor(FILL, image, WIDTH - 4, 3);
        assertColor(NONE, image, WIDTH - 6, 5);
        assertColor(FILL, image, 0, HEIGHT - 1);
        assertColor(FILL, image, 3, HEIGHT - 4);
        assertColor(NONE, image, 5, HEIGHT - 6);
        assertColor(FILL, image, WIDTH / 2, 1);
        assertColor(FILL, image, WIDTH / 2, HEIGHT - 2);
        assertColor(FILL, image, 1, HEIGHT / 2);
        assertColor(FILL, image, WIDTH - 2, HEIGHT / 2);
        assertColor(NONE, image, WIDTH / 2, 5);
        assertColor(NONE, image, WIDTH / 2, HEIGHT / 2);
    }

    @Test
    public void borderWithoutRightSide() {
        PixelReader image = render("-fx-border-color: blue; -fx-border-width: 4 0 4 4; -fx-border-radius: 12 0 0 12;");
        assertColor(NONE, image, 0, 0);
        assertColor(NONE, image, 0, HEIGHT - 1);
        assertColor(FILL, image, 5, 5);
        assertColor(FILL, image, 5, HEIGHT - 6);
        assertColor(FILL, image, WIDTH - 1, 0);
        assertColor(FILL, image, WIDTH - 1, 3);
        assertColor(FILL, image, WIDTH - 1, HEIGHT - 1);
        assertColor(FILL, image, WIDTH - 1, HEIGHT - 4);
        assertColor(NONE, image, WIDTH - 1, 5);
        assertColor(NONE, image, WIDTH - 1, HEIGHT / 2);
        assertColor(NONE, image, WIDTH - 1, HEIGHT - 6);
        assertColor(FILL, image, 1, HEIGHT / 2);
        assertColor(FILL, image, 3, HEIGHT / 2);
        assertColor(NONE, image, 5, HEIGHT / 2);
    }

    @Test
    public void borderWithDifferentWidths() {
        PixelReader image = render("-fx-border-color: blue; -fx-border-width: 2 6 10 14; -fx-border-radius: 20;");
        assertColor(NONE, image, 0, 0);
        assertColor(NONE, image, WIDTH - 1, 0);
        assertColor(NONE, image, WIDTH - 1, HEIGHT - 1);
        assertColor(NONE, image, 0, HEIGHT - 1);
        assertColor(FILL, image, WIDTH / 2, 1);
        assertColor(NONE, image, WIDTH / 2, 3);
        assertColor(FILL, image, WIDTH - 2, HEIGHT / 2);
        assertColor(FILL, image, WIDTH - 5, HEIGHT / 2);
        assertColor(NONE, image, WIDTH - 8, HEIGHT / 2);
        assertColor(FILL, image, WIDTH / 2, HEIGHT - 2);
        assertColor(FILL, image, WIDTH / 2, HEIGHT - 9);
        assertColor(NONE, image, WIDTH / 2, HEIGHT - 12);
        assertColor(FILL, image, 1, HEIGHT / 2);
        assertColor(FILL, image, 12, HEIGHT / 2);
        assertColor(NONE, image, 15, HEIGHT / 2);
        assertColor(FILL, image, 8, HEIGHT - 9);
        assertColor(NONE, image, WIDTH / 2, HEIGHT / 2);
    }
}
