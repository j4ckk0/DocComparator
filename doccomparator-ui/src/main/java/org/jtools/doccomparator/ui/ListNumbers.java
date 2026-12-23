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

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.jtools.doccomparator.document.ListItem;

/**
 * The marks of a side's list items as Word shows them ("2.1.", "iv)", "•"): each number counted in the order of the
 * side's paragraphs, by the count its list goes on (ListItem.counter), from its level's start; a level begun again
 * under the one above it. The levels above a list item show in their own format, as their items did, or as plain
 * numbers in a legal list.
 */
final class ListNumbers {

    /** The most levels a list has, as Word allows them. */
    private static final int LEVELS = 9;
    /** The longest mark the diff view's margin shows: a longer one is cut. */
    private static final int LONGEST_MARK = 6;

    private static final int LETTERS = 26;
    /** How many times a letter is repeated at most, whatever number a document starts at. */
    private static final int MOST_REPEATED = 30;

    /** Where a count is, at each level: its number, whether it has begun, the format its items showed. */
    private static final class Count {
        final int[] numbers = new int[LEVELS];
        final boolean[] begun = new boolean[LEVELS];
        final String[] formats = new String[LEVELS];
    }

    /** By count (ListItem.counter), where it is. */
    private final Map<String, Count> counts = new HashMap<>();

    /**
     * The mark of a list item, the next of its count: its level's text ("%1.", "%1.%2") numbered; a bullet as such; a
     * level shown without a number (format "none") counted, its number left out of the text — which may be empty.
     */
    String next(ListItem list) {
        String format = list.numberFormat() == null ? "decimal" : list.numberFormat();
        if (format.equals("bullet")) {
            return bullet(list.levelText());
        }
        int level = Math.clamp(list.level(), 0, LEVELS - 1);
        Count count = counts.computeIfAbsent(list.counter() == null ? list.listId() : list.counter(),
                _ -> new Count());
        count.numbers[level] = count.begun[level] ? count.numbers[level] + 1 : list.start();
        count.begun[level] = true;
        count.formats[level] = format;
        for (int deeper = level + 1; deeper < LEVELS; deeper++) {
            count.begun[deeper] = false;
        }
        String text = list.levelText() == null ? "%" + (level + 1) + "." : list.levelText();
        for (int l = 0; l <= level; l++) {
            // a level above that has had no item yet: as Word, its first number
            int n = count.begun[l] ? count.numbers[l] : 1;
            String shown = l == level ? format
                    : list.legal() || count.formats[l] == null || count.formats[l].equals("bullet") ? "decimal"
                    : count.formats[l];
            text = text.replace("%" + (l + 1), number(n, shown));
        }
        return text;
    }

    /** A mark as the diff view's narrow margin shows it: cut past a few characters. */
    static String cut(String mark) {
        return mark.length() > LONGEST_MARK ? mark.substring(0, LONGEST_MARK) : mark;
    }

    /**
     * A bullet as it can be shown: Word's own bullets are often characters of the Symbol or Wingdings fonts, private
     * to them (U+F0B7…), which no other font has: those as the bullet they stand for; any other as it is ("o", "–").
     */
    static String bullet(String text) {
        if (text == null || text.isEmpty()) {
            return "•";
        }
        char c = text.charAt(0);
        if (c >= '' && c <= '') {
            return switch (c) {
                case '', '' -> "▪";
                case '' -> "➢";
                case '' -> "✓";
                default -> "•";
            };
        }
        return text;
    }

    private static String number(int n, String format) {
        if (format.equals("none")) {
            return "";
        }
        if (n < 1) {
            return String.valueOf(n);   // a count started at 0: no letter or Roman number for it
        }
        return switch (format) {
            case "lowerLetter" -> letters(n, 'a');
            case "upperLetter" -> letters(n, 'A');
            case "lowerRoman" -> roman(n).toLowerCase(Locale.ROOT);
            case "upperRoman" -> roman(n);
            default -> String.valueOf(n);
        };
    }

    /** A number in letters, from this first one: after z come aa, bb… to thirty z, then a again, as Word has it. */
    private static String letters(int n, char first) {
        int place = (n - 1) % (LETTERS * MOST_REPEATED);
        return String.valueOf((char) (first + place % LETTERS)).repeat(place / LETTERS + 1);
    }

    private static String roman(int n) {
        String[] symbols = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
        int[] values = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
        StringBuilder roman = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            for (; n >= values[i]; n -= values[i]) {
                roman.append(symbols[i]);
            }
        }
        return roman.toString();
    }
}
