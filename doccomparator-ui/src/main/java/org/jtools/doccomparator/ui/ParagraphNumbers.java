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

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.jtools.doccomparator.i18n.I18n;
import org.jtools.doccomparator.document.Block;
import org.jtools.doccomparator.document.Document;
import org.jtools.doccomparator.document.ListItem;
import org.jtools.doccomparator.document.Paragraph;
import org.jtools.doccomparator.document.Story;
import org.jtools.doccomparator.document.Table;
import org.jtools.doccomparator.document.TextBox;

/**
 * The numbers Word shows before a document's numbered paragraphs ("2.1.", "b)", "•"), counted over the whole of each
 * of its stories in order — table cells and text boxes included, every paragraph whether shown or not, so that a
 * number does not hang on what the view leaves out — each story counted on its own; and where each paragraph and
 * table is in the document by those numbers: the number of the heading it is under, and its own.
 */
final class ParagraphNumbers {

    /** Between the parts of where a block is: "§ 2.1. · b)". */
    static final String BETWEEN = " · ";

    private final Map<Paragraph, String> marks = new IdentityHashMap<>();
    private final Map<Block, String> places = new IdentityHashMap<>();
    private ListNumbers numbers;
    /** The number of the last numbered heading, while walking a story; null when none applies. */
    private String section;
    /** The level of that heading: a heading not numbered at that level or above ends its section. */
    private int sectionLevel;

    private ParagraphNumbers() {
    }

    static ParagraphNumbers of(Document document) {
        ParagraphNumbers numbers = new ParagraphNumbers();
        numbers.story(document.body());
        document.headersAndFooters().forEach(numbers::story);
        document.notes().forEach(numbers::story);
        return numbers;
    }

    /** A paragraph's mark as Word shows it, a number or a bullet; null when it is no list item. */
    String mark(Paragraph paragraph) {
        return marks.get(paragraph);
    }

    /**
     * Where a paragraph or a table is by the document's numbers: the heading it is under, then its own number if it
     * is a list item numbered ("§ 2.1. · b)"); null when there is none.
     */
    String place(Block block) {
        return places.get(block);
    }

    private void story(Story story) {
        numbers = new ListNumbers();
        section = null;
        sectionLevel = 0;
        walk(story.blocks());
    }

    private void walk(List<Block> blocks) {
        for (Block block : blocks) {
            switch (block) {
                case Paragraph paragraph -> paragraph(paragraph);
                case Table table -> {
                    place(table, null);
                    for (Table.Row row : table.rows()) {
                        for (Table.Cell cell : row.cells()) {
                            walk(cell.blocks());
                        }
                    }
                }
                case TextBox box -> walk(box.blocks());
            }
        }
    }

    private void paragraph(Paragraph paragraph) {
        ListItem list = paragraph.listItem();
        String mark = list == null ? null : numbers.next(list);
        if (mark != null && mark.isBlank()) {
            mark = null;   // a level that shows no number: nothing to show, nor to say
        }
        boolean numbered = mark != null && !"bullet".equals(list.numberFormat());
        if (mark != null) {
            marks.put(paragraph, mark);
        }
        int level = paragraph.headingLevel();
        if (level > 0) {
            if (numbered) {
                section = I18n.text("place.section", mark);
                sectionLevel = level;
            } else if (level <= sectionLevel) {
                section = null;   // a heading not numbered, not under the last numbered one: its section ends
            }
            place(paragraph, null);
        } else {
            place(paragraph, numbered ? mark : null);
        }
    }

    private void place(Block block, String own) {
        String place = section == null ? own : own == null ? section : section + BETWEEN + own;
        if (place != null) {
            places.put(block, place);
        }
    }
}
