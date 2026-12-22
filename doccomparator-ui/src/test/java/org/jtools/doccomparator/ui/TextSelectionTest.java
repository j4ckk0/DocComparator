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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Font;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.awt.font.FontRenderContext;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.jtools.doccomparator.compare.CompareOptions;
import org.jtools.doccomparator.compare.Comparison;
import org.jtools.doccomparator.compare.DocumentComparer;
import org.jtools.doccomparator.docx.DocxReader;
import org.jtools.doccomparator.text.TextReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The text selected with the mouse, in the diff view and in the document view, made without a screen. */
class TextSelectionTest {

    private static final int WIDTH = 1000;
    private static final int RIGHT = (WIDTH - ComparisonView.GUTTER) / 2 + ComparisonView.GUTTER;

    /** Dragged down then up, over the side pressed only, even when the mouse ends on the other one. */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void aDragSelectsThroughTheParagraphsOfItsSide(boolean documentView) {
        ComparisonView view = view(texts("one\ntwo\nthree", "one\n2\nthree"), documentView);
        drag(view, 5, middle(view, 1), WIDTH - 5, middle(view, 2));
        assertEquals("one\ntwo", view.selectedText());
        drag(view, WIDTH - 5, middle(view, 3), RIGHT + 2, middle(view, 2));
        assertEquals("2\nthree", view.selectedText(), "upwards, on the right");
        mouse(view, MouseEvent.MOUSE_PRESSED, 5, middle(view, 1), 1, 0, MouseEvent.BUTTON3);
        assertEquals("2\nthree", view.selectedText(), "a right click keeps it, to copy it");
        click(view, 5, middle(view, 1), 1, 0);
        assertEquals("", view.selectedText(), "a click selects nothing");
        click(view, 480, middle(view, 3), 1, InputEvent.SHIFT_DOWN_MASK);
        assertEquals("one\ntwo\nthree", view.selectedText(), "Shift+click goes on to there");
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void clicksSelectAWordThenTheParagraph(boolean documentView) {
        ComparisonView view = view(texts("alpha beta", "alpha beta"), documentView);
        int x = ComparisonView.MARGIN + 8;
        click(view, x, middle(view, 1), 1, 0);
        click(view, x, middle(view, 1), 2, 0);
        assertEquals("alpha", view.selectedText());
        click(view, x, middle(view, 1), 3, 0);
        assertEquals("alpha beta", view.selectedText());
        view.setLines(view.lines(), -1, Palette.LIGHT);
        assertEquals("", view.selectedText(), "lines shown again: nothing selected");
    }

    /** A line broken within its paragraph: past its end is before the break. */
    @Test
    void theEndOfALineIsBeforeItsBreak() {
        TextBlock block = new TextBlock("one\u000Btwo", new Font(Font.SANS_SERIF, Font.PLAIN, 12), Color.BLACK,
                Palette.LIGHT, List.of(), List.of(), " ");
        block.layout(new FontRenderContext(null, true, true), 400);
        assertEquals(3, block.offsetAt(390, 5));
        assertEquals(4, block.offsetAt(-10, block.height() - 5));
        assertEquals(7, block.offsetAt(0, block.height() + 50), "below the text: its end");
        assertEquals("one\ntwo", TextSelection.asCopied(block.text()));
    }

    /** A table: its cells with a tab between them, each found where it is drawn; its column letters left out. */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void aTablesCellsAreSelectedNotItsColumnLetters(boolean documentView) throws IOException {
        ComparisonView view = view(samples(), documentView);
        int row = 0;
        while (view.lines().get(row).left == null || view.lines().get(row).left.columns == null
                || !view.lines().get(row).left.holdsDocumentText()) {
            row++;
        }
        Line line = view.lines().get(row);
        List<String> cells = line.left.columns.stream().filter(cell -> cell != null).map(cell -> cell.text.text())
                .toList();
        drag(view, 5, view.lines().get(row - 1).top + 3, 480, line.top + line.height - 2);
        assertEquals(TextSelection.asCopied(String.join("\t", cells)), view.selectedText());
        int second = ComparisonView.MARGIN + Math.round(line.left.columnX(1));
        for (int clicks = 1; clicks <= 3; clicks++) {
            click(view, second + LineSide.PADDING + 3, line.top + 14, clicks, 0);
        }
        assertEquals(line.left.columns.get(1).text.text(), view.selectedText(), "the second cell alone");
    }

    /** A moved paragraph: a click goes to its match once released, a drag selects its text. */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void aMovedParagraphIsSelectedOrFollowed(boolean documentView) throws IOException {
        ComparisonView view = view(samples(), documentView);
        int moved = 0;
        while (view.lines().get(moved).left == null || !view.lines().get(moved).left.moved()
                || view.lines().get(moved).left.columns != null) {
            moved++;
        }
        LineSide side = view.lines().get(moved).left;
        Line line = view.lines().get(moved);
        drag(view, 5, line.top + 1, 480, line.top + line.height - 2);
        assertEquals(moved, view.current(), "stays there");
        assertEquals(TextSelection.asCopied(side.text.text()), view.selectedText());
        click(view, 100, middle(view, moved), 1, 0);
        assertEquals(side.counterpartLine, view.current(), "a click: its match");
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void allIsTheTextOfTheSideClicked(boolean documentView) {
        ComparisonView view = view(texts("one\ntwo", "one\n2\nmore"), documentView);
        boolean[] told = new boolean[1];
        view.addPropertyChangeListener(ComparisonView.TEXT_SELECTED, e -> told[0] = (boolean) e.getNewValue());
        click(view, RIGHT + 40, middle(view, 1), 1, 0);
        assertFalse(told[0]);
        view.selectAll();
        assertEquals("one\n2\nmore", view.selectedText());
        assertTrue(told[0], "Copy can be chosen");
    }

    private static Comparison texts(String left, String right) {
        return DocumentComparer.compare(TextReader.read("a", left), TextReader.read("b", right),
                CompareOptions.DEFAULT);
    }

    private static Comparison samples() throws IOException {
        return DocumentComparer.compare(new DocxReader().read(Path.of("..", "samples", "procedure-revA.docx")),
                new DocxReader().read(Path.of("..", "samples", "procedure-revB.docx")), CompareOptions.DEFAULT);
    }

    private static ComparisonView view(Comparison comparison, boolean documentView) {
        ComparisonView view = new ComparisonView();
        view.setLines(Lines.of(comparison, Lines.Shown.ALL.withDocumentView(documentView), view.fonts(), Palette.LIGHT),
                -1, Palette.LIGHT);
        view.setSize(WIDTH, 5000);
        return view;
    }

    private static int middle(ComparisonView view, int line) {
        return view.lines().get(line).top + view.lines().get(line).height / 2;
    }

    private static void drag(ComparisonView view, int fromX, int fromY, int toX, int toY) {
        mouse(view, MouseEvent.MOUSE_PRESSED, fromX, fromY, 1, 0, MouseEvent.BUTTON1);
        mouse(view, MouseEvent.MOUSE_DRAGGED, toX, toY, 0, InputEvent.BUTTON1_DOWN_MASK, MouseEvent.NOBUTTON);
        mouse(view, MouseEvent.MOUSE_RELEASED, toX, toY, 1, 0, MouseEvent.BUTTON1);
    }

    private static void click(ComparisonView view, int x, int y, int clicks, int modifiers) {
        mouse(view, MouseEvent.MOUSE_PRESSED, x, y, clicks, modifiers, MouseEvent.BUTTON1);
        mouse(view, MouseEvent.MOUSE_RELEASED, x, y, clicks, modifiers, MouseEvent.BUTTON1);
    }

    private static void mouse(ComparisonView view, int id, int x, int y, int clicks, int modifiers, int button) {
        view.dispatchEvent(new MouseEvent(view, id, 0, modifiers, x, y, clicks, false, button));
    }
}
