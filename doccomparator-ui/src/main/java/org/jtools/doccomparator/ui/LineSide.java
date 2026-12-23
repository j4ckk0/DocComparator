package org.jtools.doccomparator.ui;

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

import java.awt.Color;
import java.awt.Font;
import java.awt.Point;
import java.awt.font.FontRenderContext;
import java.util.ArrayList;
import java.util.List;
import org.jtools.doccomparator.compare.Pairing;
import org.jtools.doccomparator.i18n.I18n;

/**
 * One side of a line of the view: a paragraph and how it compares, a row of a table, or a property of the document.
 * Laid out top to bottom: where it is (a table, a header…) when that is worth saying; its text, or for a row of a table
 * its cells side by side; what else differs about it; for a moved paragraph or table, the way to its match.
 */
final class LineSide {

    /** How the paragraph compares, the colour it is shown in. */
    enum Marking {
        SAME, OTHERWISE, MOVED, ORPHAN, CHANGED;

        /** The marking that says more of two: a line shows its stronger side. */
        Marking stronger(Marking other) {
            return other.ordinal() > ordinal() ? other : this;
        }
    }

    static final int PADDING = 5;
    static final int GAP = 2;
    /** The share of a table's width a column has on the side that has not got it. */
    static final float MISSING_COLUMN = 0.3f;

    final Marking marking;
    /** The pairing it shows (for a row of a table, the table's); null for a property of the document. */
    final Pairing pairing;
    /** A short sign in the margin: the heading level ("H2"), a list item's mark, a table row's number. */
    final String marker;
    final TextBlock caption;
    /** Its text; null for a row of a table. */
    final TextBlock text;
    /**
     * For a row of a table, its cell under each column the comparison has (a side of its own), null where it has none.
     */
    final List<LineSide> columns;
    final TextBlock notes;
    /** The line of its match, for a moved paragraph or table; -1 otherwise. */
    int counterpartLine = -1;
    /** A table cell's own shading, shown where nothing differs (the document view); null for none. */
    Color shading;
    /**
     * Where it is in its document, for the status line: its page, its number ("page 3 · § 2.1."), in the document view;
     * null when nothing says it.
     */
    String place;
    private TextBlock link;
    private int height;
    private float[] columnX = new float[0];
    private float[] columnWidth = new float[0];
    private int gridHeight;

    LineSide(Marking marking, Pairing pairing, String marker, TextBlock caption, TextBlock text, List<LineSide> columns,
             TextBlock notes) {
        this.marking = marking;
        this.pairing = pairing;
        this.marker = marker;
        this.caption = caption;
        this.text = text;
        this.columns = columns;
        this.notes = notes;
    }

    boolean differs() {
        return marking != Marking.SAME;
    }

    boolean moved() {
        return counterpartLine >= 0;
    }

    /** For a moved paragraph or table: its match is on that line, above or below; said, if said is given. */
    void linkTo(int line, boolean below, Font said, Palette palette) {
        counterpartLine = line;
        if (said != null) {
            link = TextBlock.plain(I18n.text(below ? "line.movedBelow" : "line.movedAbove"), said, palette.link,
                    palette);
        }
    }

    /** Lays the side out to this width, the document's points at this scale (the document view): its height. */
    int layout(FontRenderContext context, float width, float scale) {
        int h = PADDING;
        if (caption != null) {
            h += caption.layout(context, width) + GAP;
        }
        if (columns != null) {
            h += layoutGrid(context, width, scale);
        } else {
            h += text.layout(context, width, scale);
        }
        for (TextBlock block : new TextBlock[] {notes, link}) {
            if (block != null) {
                h += GAP + block.layout(context, width);
            }
        }
        height = h + PADDING;
        return height;
    }

    private int layoutGrid(FontRenderContext context, float width, float scale) {
        int n = columns.size();
        columnX = new float[n];
        columnWidth = new float[n];
        float weights = 0;
        for (LineSide column : columns) {
            weights += column == null ? MISSING_COLUMN : 1;
        }
        float x = 0;
        gridHeight = 18;
        for (int c = 0; c < n; c++) {
            LineSide column = columns.get(c);
            columnX[c] = x;
            columnWidth[c] = width * (column == null ? MISSING_COLUMN : 1) / Math.max(weights, 1);
            x += columnWidth[c];
            if (column != null) {
                gridHeight = Math.max(gridHeight,
                        column.layout(context, Math.max(10, columnWidth[c] - 2 * PADDING), scale));
            }
        }
        return gridHeight;
    }

    /**
     * Whether it shows the document's own text, a paragraph or a table's row; not a property of the document, nor the
     * line naming a table's columns, which has no row number.
     */
    boolean holdsDocumentText() {
        return columns == null ? pairing != null : marker != null;
    }

    /** The texts it shows: its own, or each cell's of a row, null under a column it has not got. */
    List<TextBlock> texts() {
        if (columns == null) {
            return List.of(text);
        }
        List<TextBlock> texts = new ArrayList<>();
        columns.forEach(cell -> texts.add(cell == null ? null : cell.text));
        return texts;
    }

    /** The document's own among its texts: all of them, or none (holdsDocumentText). */
    List<TextBlock> documentTexts() {
        return holdsDocumentText() ? texts() : List.of();
    }

    /** The column at this distance from where the side's text starts, or the nearest one. */
    int columnAt(int x) {
        for (int c = columns.size() - 1; c > 0; c--) {
            if (x >= columnX[c]) {
                return c;
            }
        }
        return 0;
    }

    /** Where its text is drawn, or that cell's of a row: from the side's top, and from where its text starts across. */
    Point textOrigin(int cell) {
        int top = PADDING + (caption == null ? 0 : caption.height() + GAP);
        if (columns == null) {
            return new Point(0, top);
        }
        LineSide column = columns.get(cell);
        Point inCell = column == null ? new Point() : column.textOrigin(0);
        return new Point(Math.round(columnX[cell]) + PADDING + inCell.x, top + inCell.y);
    }

    int height() {
        return height;
    }

    TextBlock link() {
        return link;
    }

    float columnX(int column) {
        return columnX[column];
    }

    float columnWidth(int column) {
        return columnWidth[column];
    }

    int gridHeight() {
        return gridHeight;
    }
}
