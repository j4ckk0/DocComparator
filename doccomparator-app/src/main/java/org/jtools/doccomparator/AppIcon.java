package org.jtools.doccomparator;

/*-
 * #%L
 * DocComparator
 * %%
 * Copyright (C) 2026 jtools.org
 * %%
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 * #L%
 */

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * The program's icon, in the taskbar and the window's title bar in place of Java's cup: two pages side by side on a teal
 * tile, a line taken out of the left one (red) and one put into the right one (green), as the comparison shows them.
 * Drawn here, the program's own, at each size a desktop asks for (16 for a title bar to 256 for a large taskbar), so
 * that none is a blurred scaling of another; no picture file to ship or license.
 */
final class AppIcon {

    /** The sizes Windows and Linux desktops pick among, title bars to large taskbars. */
    static final List<Integer> SIZES = List.of(16, 20, 24, 32, 40, 48, 64, 128, 256);
    /** The drawing's own units: every shape below is placed on a 256 × 256 square, then scaled. */
    private static final double UNITS = 256;
    private static final Color TILE_TOP = new Color(0x179A8E);
    private static final Color TILE_BOTTOM = new Color(0x0D6B63);
    private static final Color PAGE = new Color(0xF7FAFA);
    private static final Color SHADOW = new Color(0, 0, 0, 60);
    private static final Color TEXT = new Color(0x9AA8AD);
    private static final Color REMOVED = new Color(0xE0533D);
    private static final Color ADDED = new Color(0x2E9E4F);

    private AppIcon() {
    }

    /** The icon at every size of SIZES, for Window.setIconImages. */
    static List<Image> images() {
        return SIZES.stream().<Image>map(AppIcon::draw).toList();
    }

    /** The icon drawn on a size × size transparent square. */
    static BufferedImage draw(int size) {
        var image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.scale(size / UNITS, size / UNITS);
            g.setPaint(new GradientPaint(0, 0, TILE_TOP, 0, (float) UNITS, TILE_BOTTOM));
            g.fill(new RoundRectangle2D.Double(8, 8, 240, 240, 56, 56));
            page(g, 36, 56, REMOVED, 1);
            page(g, 134, 40, ADDED, 2);
        } finally {
            g.dispose();
        }
        return image;
    }

    /** A page at (x, y), its lines of text, the changed line at index changed drawn in colour. */
    private static void page(Graphics2D g, double x, double y, Color colour, int changed) {
        double width = 86;
        double height = 160;
        g.setColor(SHADOW);
        g.fill(new RoundRectangle2D.Double(x + 4, y + 6, width, height, 14, 14));
        g.setColor(PAGE);
        g.fill(new RoundRectangle2D.Double(x, y, width, height, 14, 14));
        g.setStroke(new BasicStroke(12, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int line = 0; line < 5; line++) {
            double lineY = y + 28 + line * 26;
            double end = line == 4 ? x + 46 : x + width - 18;
            g.setColor(line == changed ? colour : TEXT);
            g.setStroke(new BasicStroke(line == changed ? 16 : 12, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(x + 18, lineY, end, lineY));
        }
    }
}
