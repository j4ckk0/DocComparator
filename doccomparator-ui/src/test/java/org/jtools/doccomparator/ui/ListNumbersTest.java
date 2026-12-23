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
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.jtools.doccomparator.document.Formatting;
import org.jtools.doccomparator.document.ListItem;
import org.junit.jupiter.api.Test;

/** List items numbered as Word numbers them, in the order of the paragraphs. */
class ListNumbersTest {

    @Test
    void levelsCountUnderTheOneAboveAndBeginAgainUnderTheNext() {
        ListNumbers numbers = new ListNumbers();
        assertEquals("1.", numbers.next(new ListItem("1", 0, "decimal", "%1.")));
        assertEquals("1.1.", numbers.next(new ListItem("1", 1, "decimal", "%1.%2.")));
        assertEquals("1.2.", numbers.next(new ListItem("1", 1, "decimal", "%1.%2.")));
        assertEquals("2.", numbers.next(new ListItem("1", 0, "decimal", "%1.")));
        assertEquals("2.1.", numbers.next(new ListItem("1", 1, "decimal", "%1.%2.")));
    }

    @Test
    void eachListCountsOnItsOwn() {
        ListNumbers numbers = new ListNumbers();
        assertEquals("1.", numbers.next(new ListItem("1", 0, "decimal", "%1.")));
        assertEquals("a)", numbers.next(new ListItem("2", 0, "lowerLetter", "%1)")));
        assertEquals("2.", numbers.next(new ListItem("1", 0, "decimal", "%1.")));
        assertEquals("b)", numbers.next(new ListItem("2", 0, "lowerLetter", "%1)")));
    }

    @Test
    void romanNumbersAndBullets() {
        ListNumbers numbers = new ListNumbers();
        for (int i = 1; i < 4; i++) {
            numbers.next(new ListItem("1", 0, "upperRoman", "%1."));
        }
        assertEquals("IV.", numbers.next(new ListItem("1", 0, "upperRoman", "%1.")));
        assertEquals("•", numbers.next(new ListItem("3", 0, "bullet", "")), "Symbol's bullet, as such");
        assertEquals("▪", numbers.next(new ListItem("3", 0, "bullet", "")), "Wingdings' square");
        assertEquals("o", numbers.next(new ListItem("3", 1, "bullet", "o")), "any other as it is");
    }

    @Test
    void aLevelWithoutTextIsNumberedAsWordDoesByDefault() {
        assertEquals("1.", new ListNumbers().next(new ListItem("1", 0, null, null)));
    }

    /** After z, the letter doubled (aa, bb), then tripled; a number however large stays short. */
    @Test
    void lettersAreRepeatedAfterZ() {
        assertEquals("z", lettered("lowerLetter", 26));
        assertEquals("aa", lettered("lowerLetter", 27));
        assertEquals("BB", lettered("upperLetter", 28));
        assertEquals("aaa", lettered("lowerLetter", 53));
        assertTrue(lettered("lowerLetter", Integer.MAX_VALUE).length() <= 30);
    }

    private static String lettered(String format, int number) {
        return new ListNumbers().next(new ListItem("1", 0, format, "%1", Formatting.NONE, "a", number, false));
    }

    @Test
    void wordsCountingStartsCountsAndLegalLevels() {
        ListNumbers numbers = new ListNumbers();
        assertEquals("III.", numbers.next(new ListItem("1", 0, "upperRoman", "%1.", Formatting.NONE, "a", 3, false)),
                "from its level's start");
        assertEquals("III.a", numbers.next(new ListItem("1", 1, "lowerLetter", "%1.%2", Formatting.NONE, "a", 1,
                false)), "the level above in its own format");
        assertEquals("IV.", numbers.next(new ListItem("2", 0, "upperRoman", "%1.", Formatting.NONE, "a", 1, false)),
                "another list on the same count goes on");
        assertEquals("4.1", numbers.next(new ListItem("2", 1, "decimal", "%1.%2", Formatting.NONE, "a", 1, true)),
                "legal: the level above as a plain number");
        assertEquals("7.", numbers.next(new ListItem("3", 0, "decimal", "%1.", Formatting.NONE, "b", 7, false)),
                "a count started again");
        assertEquals("Article 12", new ListNumbers().next(new ListItem("4", 0, "decimal", "Article %1",
                Formatting.NONE, "c", 12, false)), "whole");
        assertEquals("Articl", ListNumbers.cut("Article 12"), "cut, for the diff view's margin");
        ListNumbers outline = new ListNumbers();
        assertEquals("", outline.next(new ListItem("5", 0, "none", "%1", Formatting.NONE, "d", 1, false)),
                "a level without number");
        assertEquals("1", outline.next(new ListItem("5", 1, "decimal", "%2", Formatting.NONE, "d", 1, false)),
                "counted under it");
    }
}
