package org.jtools.doccomparator.docx;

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
import java.util.Map;
import java.util.function.UnaryOperator;
import org.jtools.doccomparator.document.Formatting;
import org.jtools.doccomparator.document.ListItem;
import org.jtools.doccomparator.ooxml.OoxmlException;
import org.jtools.doccomparator.ooxml.XmlCursor;

/**
 * The document's lists (numbering.xml): for a list (numId) and a level, the numbering it shows and how Word counts it.
 * A list is an instance of an abstract list, which may change some of its levels (w:lvlOverride) or start their count
 * again (w:startOverride). An abstract list may also take its levels from a list style (w:numStyleLink): those of the
 * abstract list that style's list is an instance of.
 */
final class Numbering {

    /**
     * A level: its number's format and text, the paragraph properties it gives its items (their indent), the number it
     * starts at, and whether the levels above show as plain numbers in its text (w:isLgl).
     */
    record Level(String format, String text, Formatting paragraph, int start, boolean legal) {
    }

    static final Numbering NONE = new Numbering();

    /** Where a count starts when the level does not say: Word writes w:start on every level it makes. */
    private static final int DEFAULT_START = 1;

    private final Map<String, Map<Integer, Level>> abstractLevels = new HashMap<>();   // by abstractNumId, then level
    private final Map<String, String> styleOfAbstract = new HashMap<>();               // abstractNumId → numStyleLink
    private final Map<String, String> abstractOfList = new HashMap<>();                // numId → abstractNumId
    private final Map<String, Map<Integer, Level>> overriddenLevels = new HashMap<>(); // by numId, then level
    private final Map<String, Map<Integer, Integer>> startOverrides = new HashMap<>(); // by numId, then level

    /**
     * This level of this list as a paragraph's list item; listOfStyle gives the list (numId) a list style is, for an
     * abstract list linked to one.
     */
    ListItem item(String listId, int level, UnaryOperator<String> listOfStyle) {
        String abstractId = abstractOf(listId, listOfStyle);
        Level shown = overriddenLevels.getOrDefault(listId, Map.of()).get(level);
        if (shown == null) {
            shown = abstractLevels.getOrDefault(abstractId, Map.of()).get(level);
        }
        Map<Integer, Integer> restarts = startOverrides.getOrDefault(listId, Map.of());
        // a list that starts its count again counts on its own; else it goes on its abstract list's count
        String counter = !restarts.isEmpty() || abstractId == null ? "list " + listId : "abstract " + abstractId;
        int start = restarts.getOrDefault(level, shown == null ? DEFAULT_START : shown.start());
        return shown == null ? new ListItem(listId, level, null, null, Formatting.NONE, counter, start, false)
                : new ListItem(listId, level, shown.format(), shown.text(), shown.paragraph(), counter, start,
                shown.legal());
    }

    /** The abstract list of a list: through a list style, the one that style's list is of. */
    private String abstractOf(String listId, UnaryOperator<String> listOfStyle) {
        String abstractId = abstractOfList.get(listId);
        String style = styleOfAbstract.get(abstractId);
        if (style != null) {
            String linked = abstractOfList.get(listOfStyle.apply(style));
            if (linked != null && !styleOfAbstract.containsKey(linked)) {
                return linked;
            }
        }
        return abstractId;
    }

    static Numbering read(XmlCursor xml) throws OoxmlException {
        Numbering numbering = new Numbering();
        xml.root("numbering");
        while (xml.nextChild()) {
            if (xml.isWord("abstractNum")) {
                String id = xml.wordAttribute("abstractNumId");
                Map<Integer, Level> levels = new HashMap<>();
                while (xml.nextChild()) {
                    if (xml.isWord("lvl")) {
                        readLevel(xml, levels);
                        continue;
                    }
                    if (xml.isWord("numStyleLink")) {
                        numbering.styleOfAbstract.put(id, xml.wordAttribute("val"));
                    }
                    xml.skip();
                }
                numbering.abstractLevels.put(id, levels);
            } else if (xml.isWord("num")) {
                String listId = xml.wordAttribute("numId");
                Map<Integer, Level> overridden = new HashMap<>();
                Map<Integer, Integer> restarts = new HashMap<>();
                while (xml.nextChild()) {
                    if (xml.isWord("abstractNumId")) {
                        numbering.abstractOfList.put(listId, xml.wordAttribute("val"));
                        xml.skip();
                    } else if (xml.isWord("lvlOverride")) {
                        int level = parseLevel(xml.wordAttribute("ilvl"));
                        while (xml.nextChild()) {
                            if (xml.isWord("lvl")) {
                                readLevel(xml, overridden);
                                continue;
                            }
                            if (xml.isWord("startOverride")) {
                                restarts.put(level, parseStart(xml.wordAttribute("val")));
                            }
                            xml.skip();
                        }
                    } else {
                        xml.skip();
                    }
                }
                numbering.overriddenLevels.put(listId, overridden);
                numbering.startOverrides.put(listId, restarts);
            } else {
                xml.skip();
            }
        }
        return numbering;
    }

    private static void readLevel(XmlCursor xml, Map<Integer, Level> levels) throws OoxmlException {
        int level = parseLevel(xml.wordAttribute("ilvl"));
        String format = null;
        String text = null;
        Formatting paragraph = Formatting.NONE;
        int start = DEFAULT_START;
        boolean legal = false;
        while (xml.nextChild()) {
            if (xml.isWord("numFmt")) {
                format = xml.wordAttribute("val");
            } else if (xml.isWord("lvlText")) {
                text = xml.wordAttribute("val");
            } else if (xml.isWord("start")) {
                start = parseStart(xml.wordAttribute("val"));
            } else if (xml.isWord("isLgl")) {
                String on = xml.wordAttribute("val");
                legal = on == null || on.equals("1") || on.equals("true") || on.equals("on");
            } else if (xml.isWord("pPr")) {
                paragraph = FormattingReader.read(xml, () -> { });   // consumed
                continue;
            }
            xml.skip();
        }
        levels.put(level, new Level(format, text, paragraph, start, legal));
    }

    /** A count's start as Word writes it; the default when unreadable. */
    private static int parseStart(String start) {
        try {
            return start == null ? DEFAULT_START : Math.max(0, Integer.parseInt(start.trim()));
        } catch (NumberFormatException _) {
            return DEFAULT_START;
        }
    }

    /** A list level as Word writes it, from 0; 0 when unreadable. */
    static int parseLevel(String level) {
        try {
            return level == null ? 0 : Integer.parseInt(level.trim());
        } catch (NumberFormatException _) {
            return 0;
        }
    }
}
