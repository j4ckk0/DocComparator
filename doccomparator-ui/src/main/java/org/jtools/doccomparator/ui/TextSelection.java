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

import java.awt.Point;
import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.jtools.doccomparator.document.Picture;
import org.jtools.doccomparator.i18n.I18n;

/**
 * The text selected in the view, on one side, as in a text editor: from the place first pressed to the one dragged to,
 * through the paragraphs and table cells between, in the order they are read. Only the document's own text is selected,
 * not what the view says of it (the parts' titles, the notes, a table's column letters).
 */
final class TextSelection {

    /** A place in a side's text: before that character, in that cell of the line (0 for a paragraph). */
    record Place(int line, int cell, int offset) implements Comparable<Place> {

        private static final Comparator<Place> READING_ORDER = Comparator.comparingInt(Place::line)
                .thenComparingInt(Place::cell).thenComparingInt(Place::offset);

        @Override
        public int compareTo(Place other) {
            return READING_ORDER.compare(this, other);
        }
    }

    private List<Line> lines = List.of();
    private Side side = Side.LEFT;
    private Place anchor;
    private Place caret;

    /** Other lines: nothing is selected in them. */
    void setLines(List<Line> lines) {
        this.lines = lines;
        anchor = null;
        caret = null;
    }

    boolean isEmpty() {
        return anchor == null || anchor.equals(caret);
    }

    /** Starts a selection there, empty until extended. */
    void start(Side side, Place place) {
        clear();
        this.side = side;
        anchor = place;
        caret = place;
    }

    /** Whether a selection was started on that side, which a Shift+click there extends. */
    boolean startedOn(Side side) {
        return anchor != null && this.side == side;
    }

    /** Selects up to there, from where the selection started. */
    void extendTo(Place place) {
        caret = place;
        show();
    }

    void clear() {
        anchor = null;
        caret = null;
        show();
    }

    void selectAll(Side side) {
        start(side, new Place(0, 0, 0));
        extendTo(new Place(lines.size(), 0, 0));
    }

    /** Selects the word at that place, or the blanks or the sign there. */
    void selectWord(Side side, Place place) {
        TextBlock block = block(side, place);
        if (block == null || block.text().isEmpty()) {
            return;
        }
        BreakIterator words = BreakIterator.getWordInstance();
        words.setText(block.text());
        int end = words.following(Math.min(place.offset(), block.text().length() - 1));
        start(side, new Place(place.line(), place.cell(), words.previous()));
        extendTo(new Place(place.line(), place.cell(), end));
    }

    /** Selects the whole paragraph, or cell, of that place. */
    void selectParagraph(Side side, Place place) {
        TextBlock block = block(side, place);
        if (block != null) {
            start(side, new Place(place.line(), place.cell(), 0));
            extendTo(new Place(place.line(), place.cell(), block.text().length()));
        }
    }

    /** The place nearest to this point, relative to its line's top and to where that side's text starts across. */
    Place placeAt(Side side, int line, Point at) {
        if (line < 0 || line >= lines.size()) {
            return new Place(line < 0 ? 0 : lines.size(), 0, 0);
        }
        LineSide shown = sideOf(lines.get(line), side);
        if (shown == null || !shown.holdsDocumentText()) {
            return new Place(line, 0, 0);
        }
        int cell = shown.columns == null ? 0 : shown.columnAt(at.x);
        TextBlock block = block(side, new Place(line, cell, 0));
        if (block == null) {
            return new Place(line, cell, 0);
        }
        Point origin = shown.textOrigin(cell);
        return new Place(line, cell, block.offsetAt(at.x - origin.x, at.y - origin.y));
    }

    /**
     * The text selected: a paragraph a line, a row's cells with a tab between them; a break within a paragraph as a new
     * line, a picture as its word. Empty when nothing is.
     */
    String text() {
        StringBuilder text = new StringBuilder();
        if (isEmpty()) {
            return "";
        }
        int lineBefore = -1;
        for (Part part : parts()) {
            if (lineBefore >= 0) {
                text.append(part.line() == lineBefore ? '\t' : '\n');
            }
            text.append(part.block().text(), part.start(), part.end());
            lineBefore = part.line();
        }
        return asCopied(text.toString());
    }

    /** A document's text as another program takes it. */
    static String asCopied(String text) {
        return text.replace("\r\n", "\n").replace('\r', '\n').replace('\u000B', '\n').replace('\f', '\n')
                .replace(String.valueOf(Picture.IN_TEXT), I18n.text("copy.picture"));
    }

    /** What is selected of one text: a paragraph's or a cell's, on that line. */
    private record Part(int line, TextBlock block, int start, int end) {
    }

    private List<Part> parts() {
        Place from = anchor.compareTo(caret) <= 0 ? anchor : caret;
        Place to = from == anchor ? caret : anchor;
        List<Part> parts = new ArrayList<>();
        for (int line = from.line(); line <= Math.min(to.line(), lines.size() - 1); line++) {
            List<TextBlock> blocks = blocks(sideOf(lines.get(line), side));
            for (int cell = 0; cell < blocks.size(); cell++) {
                TextBlock block = blocks.get(cell);
                boolean before = line == from.line() && cell < from.cell();
                boolean after = line == to.line() && cell > to.cell();
                if (block == null || before || after) {
                    continue;
                }
                parts.add(new Part(line, block, line == from.line() && cell == from.cell() ? from.offset() : 0,
                        line == to.line() && cell == to.cell() ? to.offset() : block.text().length()));
            }
        }
        return parts;
    }

    /** Shows what is selected in its texts, and nothing in the others. */
    private void show() {
        for (Line line : lines) {
            for (LineSide shown : new LineSide[] {line.left, line.right}) {
                for (TextBlock block : blocks(shown)) {
                    if (block != null) {
                        block.showSelected(0, 0);
                    }
                }
            }
        }
        if (!isEmpty()) {
            parts().forEach(part -> part.block().showSelected(part.start(), part.end()));
        }
    }

    private TextBlock block(Side side, Place place) {
        if (place.line() >= lines.size()) {
            return null;
        }
        List<TextBlock> blocks = blocks(sideOf(lines.get(place.line()), side));
        return place.cell() < blocks.size() ? blocks.get(place.cell()) : null;
    }

    private static LineSide sideOf(Line line, Side side) {
        return side == Side.LEFT ? line.left : line.right;
    }

    /** The document's texts on a side of a line: a paragraph's, or each cell's, null under a column it has not got. */
    private static List<TextBlock> blocks(LineSide side) {
        if (side == null || !side.holdsDocumentText()) {
            return List.of();
        }
        if (side.columns == null) {
            return List.of(side.text);
        }
        List<TextBlock> blocks = new ArrayList<>();
        side.columns.forEach(cell -> blocks.add(cell == null ? null : cell.text));
        return blocks;
    }
}
