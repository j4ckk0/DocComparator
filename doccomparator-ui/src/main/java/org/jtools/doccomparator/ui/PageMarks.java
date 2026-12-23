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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.jtools.doccomparator.document.Block;
import org.jtools.doccomparator.document.Paragraph;
import org.jtools.doccomparator.document.StyleSheet;
import org.jtools.doccomparator.document.Table;
import org.jtools.doccomparator.document.Document;
import org.jtools.doccomparator.ui.DocumentLook.PageMark;
import org.jtools.doccomparator.i18n.I18n;

/**
 * Where a document's pages begin and its sections end, for the document view: the pages it asks for (a page break, a
 * paragraph's "page break before") and those Word recorded when it last saved it (Paragraph.pageStarts). By paragraph,
 * in the order of their offsets; and the page each paragraph and table begins on, for the status line.
 */
final class PageMarks {

    private final StyleSheet styles;
    private final boolean blanks;
    private final Map<Paragraph, List<PageMark>> marks = new IdentityHashMap<>();
    private final Map<Block, Integer> pages = new IdentityHashMap<>();
    /** What begins in empty paragraphs left out of the view, said before the next one shown. */
    private final List<PageMark> pending = new ArrayList<>();
    private int page = 1;
    /** Whether any text came before: a break before the first paragraph begins no other page. */
    private boolean begun;
    /**
     * Whether the document has a record of its pages, Word's or a PDF's: without one, a block's page is not known, the
     * breaks asked for not saying where the other pages begin.
     */
    private boolean recorded;

    private PageMarks(StyleSheet styles, boolean blanks) {
        this.styles = styles;
        this.blanks = blanks;
    }

    /** The pages of a document's body; with the blanks compared or not (empty paragraphs shown or not). */
    static PageMarks of(Document document, boolean blanks) {
        PageMarks pages = new PageMarks(document.styles(), blanks);
        pages.walk(document.body().blocks(), true);
        return pages;
    }

    /** The marks, by paragraph. */
    List<PageMark> marks(Paragraph paragraph) {
        return marks.get(paragraph);
    }

    /** The page a paragraph or a table of the body begins on; 0 when not known. */
    int page(Block block) {
        return recorded ? pages.getOrDefault(block, 0) : 0;
    }

    /** The page a row of a table of the body begins on, its first paragraph's; 0 when not known. */
    int page(Table.Row row) {
        for (Table.Cell cell : row.cells()) {
            for (Block block : cell.blocks()) {
                if (block instanceof Paragraph paragraph) {
                    return page(paragraph);
                }
            }
        }
        return 0;
    }

    private void walk(List<Block> blocks, boolean shown) {
        for (Block block : blocks) {
            switch (block) {
                case Paragraph paragraph -> paragraph(paragraph, shown);
                case Table table -> {
                    pages.put(table, page);
                    for (Table.Row row : table.rows()) {
                        for (Table.Cell cell : row.cells()) {
                            walk(cell.blocks(), false);
                        }
                    }
                }
                default -> {
                    // a text box is beside the text: no page begins in it
                }
            }
        }
    }

    private void paragraph(Paragraph paragraph, boolean shown) {
        String text = paragraph.text();
        record Start(int offset, boolean asked) {
        }
        List<Start> starts = new ArrayList<>();
        boolean breakBefore = begun && "true".equals(styles.effectiveParagraph(paragraph).get("pageBreakBefore"));
        if (breakBefore) {
            starts.add(new Start(0, true));
        }
        for (int offset : paragraph.pageStarts()) {
            if (!(offset == 0 && breakBefore)) {   // else the same page, asked for and recorded
                starts.add(new Start(offset, false));
            }
        }
        for (int i = text.indexOf('\f'); i >= 0; i = text.indexOf('\f', i + 1)) {
            starts.add(new Start(i + 1, true));
        }
        starts.sort(Comparator.comparingInt(Start::offset));
        recorded |= !paragraph.pageStarts().isEmpty();
        pages.put(paragraph, page + (int) starts.stream().filter(start -> start.offset() == 0).count());
        List<PageMark> own = new ArrayList<>();
        for (Start start : starts) {
            page++;
            own.add(new PageMark(start.offset(), I18n.text(start.asked() ? "page.break" : "page.number", page)));
        }
        if (paragraph.endsSection()) {   // no page counted: the next section may go on on this one
            own.add(new PageMark(text.length(), I18n.text("page.sectionBreak")));
        }
        if (!text.isBlank()) {
            begun = true;
        }
        if (!shown) {   // in a table: counted, but its cells are not laid out as paragraphs
            return;
        }
        boolean leftOut = !blanks
                && text.codePoints().allMatch(c -> Character.isWhitespace(c) || Character.isSpaceChar(c));
        if (leftOut) {
            own.forEach(mark -> pending.add(new PageMark(0, mark.label())));
            return;
        }
        List<PageMark> all = new ArrayList<>(pending);
        all.addAll(own);
        pending.clear();
        if (!all.isEmpty()) {
            marks.put(paragraph, all);
        }
    }
}
