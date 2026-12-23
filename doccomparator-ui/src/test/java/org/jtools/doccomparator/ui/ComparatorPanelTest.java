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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.formdev.flatlaf.FlatDarkLaf;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.event.MouseEvent;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.AbstractButton;
import javax.swing.Action;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JRadioButton;
import javax.swing.LookAndFeel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.jtools.doccomparator.compare.CompareOptions;
import org.jtools.doccomparator.compare.Comparison;
import org.jtools.doccomparator.compare.DocumentComparer;
import org.jtools.doccomparator.document.Document;
import org.jtools.doccomparator.docx.DocxReader;
import org.jtools.doccomparator.i18n.I18n;
import org.jtools.doccomparator.i18n.I18nLanguage;
import org.jtools.doccomparator.i18n.I18nTexts;
import org.jtools.doccomparator.text.TextReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The panel, made without a screen: what its buttons do. */
class ComparatorPanelTest {

    @Test
    void eachSidesOpenButtonOpensItsSide() {
        List<JButton> open = buttons(new ComparatorPanel()).stream()
                .filter(button -> "Open…".equals(button.getText())).toList();
        assertEquals(2, open.size(), "one on each side's head");
        assertNotNull(open.get(0).getAction(), "the left one does something");
        assertNotNull(open.get(1).getAction(), "the right one does something");
        assertEquals("Open left…", open.get(0).getAction().getValue(Action.NAME));
        assertEquals("Open right…", open.get(1).getAction().getValue(Action.NAME));
    }

    /** A document read its own way by the program that shows the panel: compared, the comparison told. */
    @Test
    void aSourceOfAHostsOwnIsComparedAndTheComparisonTold() throws Exception {
        record Memory(String name, String text) implements DocumentSource {
            @Override
            public Document read() {
                return TextReader.read(name, text);
            }

            @Override
            public String readingNote() {
                return "from memory";
            }
        }
        ComparatorPanel[] panel = new ComparatorPanel[1];
        CompletableFuture<Comparison> told = new CompletableFuture<>();
        SwingUtilities.invokeAndWait(() -> {
            panel[0] = new ComparatorPanel();
            panel[0].onCompared(told::complete);
            panel[0].open(new Memory("a", "one\ntwo"), new Memory("b", "one\nthree"));
        });
        Comparison comparison = told.get(30, TimeUnit.SECONDS);
        assertFalse(comparison.same());
        assertEquals("a", comparison.left().fileName());
        SwingUtilities.invokeAndWait(() -> assertEquals(comparison, panel[0].comparison()));
        List<String> texts = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> labelTexts(panel[0], texts));
        assertTrue(texts.contains("from memory"), "its note in its side's head: " + texts);
    }

    /** A document that cannot be read, in place of one compared: the old differences are not left under its name. */
    @Test
    void aDocumentNotReadLeavesNoOldComparison() throws Exception {
        record Memory(String name, String text) implements DocumentSource {
            @Override
            public Document read() throws IOException {
                if (text == null) {
                    throw new IOException("damaged");
                }
                return TextReader.read(name, text);
            }
        }
        ComparatorPanel[] panel = new ComparatorPanel[1];
        CompletableFuture<Comparison> told = new CompletableFuture<>();
        SwingUtilities.invokeAndWait(() -> {
            panel[0] = new ComparatorPanel();
            panel[0].onCompared(told::complete);
            panel[0].open(new Memory("a", "one"), new Memory("b", "two"));
        });
        told.get(30, TimeUnit.SECONDS);
        CompletableFuture<Void> emptied = new CompletableFuture<>();
        SwingUtilities.invokeAndWait(() -> {
            assertFalse(view(panel[0]).lines().isEmpty());
            view(panel[0]).addPropertyChangeListener(ComparisonView.LINES, _ -> emptied.complete(null));
            panel[0].open(Side.LEFT, new Memory("bad", null));
            assertFalse(panel[0].compared(), "no longer the sides' documents, from the start of the reading");
        });
        emptied.get(30, TimeUnit.SECONDS);
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(List.of(), view(panel[0]).lines());
            assertFalse(panel[0].compared());
            for (Side side : Side.values()) {
                assertEquals(List.of(I18n.text("empty.notCompared")), view(panel[0]).emptySide(side).lines());
            }
        });
    }

    /** Every button of ours, each with its label (not the scroll bars' arrows, Swing's own), does something. */
    @Test
    void everyButtonDoesSomething() {
        for (JButton button : buttons(new ComparatorPanel())) {
            if (button.getText() == null || button.getText().isEmpty()) {
                continue;
            }
            assertNotNull(button.getAction() != null ? button.getAction()
                    : button.getActionListeners().length > 0 ? button : null, button.getText());
        }
    }

    /** Another look while a comparison is shown: the window takes it, the comparison laid out again in its fonts. */
    @Test
    void anotherLookIsTakenAtOnce() throws Exception {
        LookAndFeel before = UIManager.getLookAndFeel();
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.metal.MetalLookAndFeel");
            ComparatorPanel[] panel = new ComparatorPanel[1];
            SwingUtilities.invokeAndWait(() -> {
                panel[0] = new ComparatorPanel();
                try {
                    panel[0].show(DocumentComparer.compare(
                            new DocxReader().read(Path.of("..", "samples", "procedure-revA.docx")),
                            new DocxReader().read(Path.of("..", "samples", "procedure-revB.docx")), CompareOptions.DEFAULT));
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            });
            ComparisonView view = (ComparisonView) find(panel[0], ComparisonView.class);
            Font metal = view.fonts().text();
            SwingUtilities.invokeAndWait(() -> {
                try {
                    UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
                } catch (ReflectiveOperationException | UnsupportedLookAndFeelException e) {
                    throw new IllegalStateException(e);
                }
                SwingUtilities.updateComponentTreeUI(panel[0]);
            });
            SwingUtilities.invokeAndWait(() -> { });   // the comparison shown again, after
            assertNotEquals(metal, view.fonts().text(), "Nimbus's fonts");
            assertFalse(view.lines().isEmpty(), "the comparison still shown");
        } finally {
            UIManager.setLookAndFeel(before);
        }
    }

    /** A dark look: the document view, the one shown first, on its white page still; the diff view in dark colours. */
    @Test
    void aDarkLookDarkensTheDiffViewNotThePage() throws Exception {
        LookAndFeel before = UIManager.getLookAndFeel();
        System.setProperty("flatlaf.useNativeLibrary", "false");
        try {
            UIManager.setLookAndFeel(new FlatDarkLaf());
            SwingUtilities.invokeAndWait(() -> {
                ComparatorPanel panel = new ComparatorPanel();
                try {
                    panel.show(DocumentComparer.compare(new DocxReader().read(Path.of("..", "samples", "procedure-revA.docx")),
                            new DocxReader().read(Path.of("..", "samples", "procedure-revB.docx")), CompareOptions.DEFAULT));
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
                ComparisonView view = (ComparisonView) find(panel, ComparisonView.class);
                assertFalse(view.palette().dark, "the document view, shown first: a white page");
                for (Component radio : radios(panel)) {
                    if (radio instanceof JRadioButton button && button.getText().equals("Diff")) {
                        button.doClick();
                    }
                }
                assertTrue(view.palette().dark, "the diff view, dark");
            });
        } finally {
            UIManager.setLookAndFeel(before);
        }
    }

    /**
     * Another language: every label of the panel, its menus and tooltips included, in it at once — but those its
     * files write the same in both ("Document", "Styles").
     */
    @Test
    void anotherLanguageRelabelsEverything() throws Exception {
        Properties english = texts("en");
        Properties french = texts("fr");
        Set<String> same = new HashSet<>();
        english.stringPropertyNames().stream().filter(key -> english.getProperty(key).equals(french.getProperty(key)))
                .forEach(key -> same.add(english.getProperty(key)));
        SwingUtilities.invokeAndWait(() -> {
            ComparatorPanel panel = new ComparatorPanel();
            List<Component> parts = new ArrayList<>(List.of(panel, panel.viewMenu(), panel.compareMenu()));
            Map<Component, List<String>> before = new IdentityHashMap<>();
            parts.forEach(part -> labels(part, before));
            I18n.use(I18nLanguage.FRENCH);
            panel.languageChanged();
            Map<Component, List<String>> after = new IdentityHashMap<>();
            parts.forEach(part -> labels(part, after));
            assertTrue(before.size() > 60, "the labels found: " + before.size());
            before.forEach((component, labels) -> {
                for (int i = 0; i < labels.size(); i++) {
                    String was = labels.get(i);
                    if (!same.contains(was)) {
                        assertNotEquals(was, after.get(component).get(i), "still in English");
                    }
                }
            });
        });
    }

    /**
     * A comparison shown, another language: the comparison said in it at once — its parts' titles, its counts — without
     * being read or compared again, which would happen away from the window's thread, later.
     */
    @Test
    void aComparisonIsSaidAgainInAnotherLanguageAtOnce() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ComparatorPanel panel = new ComparatorPanel();
            try {
                panel.show(DocumentComparer.compare(new DocxReader().read(Path.of("..", "samples", "procedure-revA.docx")),
                        new DocxReader().read(Path.of("..", "samples", "procedure-revB.docx")), CompareOptions.DEFAULT));
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            assertTrue(view(panel).lines().getFirst().title.startsWith("Body — "), view(panel).lines().getFirst().title);
            I18n.use(I18nLanguage.FRENCH);
            panel.languageChanged();
            assertTrue(view(panel).lines().getFirst().title.startsWith("Corps — "), view(panel).lines().getFirst().title);
        });
    }

    /** Each label and tooltip of a component and of those it holds, menus' items included, " " for none. */
    private static void labels(Component component, Map<Component, List<String>> found) {
        List<String> labels = new ArrayList<>();
        if (component instanceof AbstractButton button && button.getText() != null && !button.getText().isBlank()) {
            labels.add(button.getText());
        }
        if (component instanceof JLabel label && label.getText() != null && !label.getText().isBlank()) {
            labels.add(label.getText());
        }
        if (component instanceof JComponent part && part.getToolTipText() != null && !part.getToolTipText().isBlank()) {
            labels.add(part.getToolTipText());
        }
        if (!labels.isEmpty()) {
            found.put(component, labels);
        }
        if (component instanceof JMenu menu) {
            for (Component item : menu.getMenuComponents()) {
                labels(item, found);
            }
        }
        if (component instanceof Container container) {
            for (Component inner : container.getComponents()) {
                labels(inner, found);
            }
        }
    }

    /** Every jar's texts in a language, the comparison's and the view's (I18nTexts). */
    private static Properties texts(String code) {
        Properties texts = new Properties();
        for (I18nTexts provider : I18n.providers()) {
            texts.putAll(I18n.texts(provider, I18nLanguage.ofCode(code)));
        }
        return texts;
    }

    /** Text pasted on each side: compared as two documents are, a paragraph a line; their names saying so. */
    @Test
    void pastedTextsAreCompared() throws Exception {
        ComparatorPanel[] panel = new ComparatorPanel[1];
        SwingUtilities.invokeAndWait(() -> {
            panel[0] = new ComparatorPanel();
            panel[0].paste(Side.LEFT, "one\ntwo\nthree");
            panel[0].paste(Side.RIGHT, "one\r\n2\r\nthree\r\n");
        });
        int[] differences = new int[1];
        for (int wait = 0; wait < 500 && differences[0] == 0; wait++) {   // compared away from the window's thread
            Thread.sleep(10);
            SwingUtilities.invokeAndWait(() -> differences[0] = view(panel[0]).differenceCount()[0]);
        }
        assertEquals(1, differences[0], "two → 2");
        assertEquals("Pasted text ↔ Pasted text", panel[0].documentNames());
    }

    /** Two text files opened: compared as pasted text is, named by their files, said to be text files. */
    @Test
    void textFilesAreCompared(@TempDir Path folder) throws Exception {
        Path left = folder.resolve("old.txt");
        Path right = folder.resolve("new.md");
        Files.writeString(left, "one\ntwo\nthree\n");
        Files.writeString(right, "one\n2\nthree\n");
        ComparatorPanel[] panel = new ComparatorPanel[1];
        SwingUtilities.invokeAndWait(() -> {
            panel[0] = new ComparatorPanel();
            panel[0].open(left, right);
        });
        int[] differences = new int[1];
        for (int wait = 0; wait < 500 && differences[0] == 0; wait++) {   // compared away from the window's thread
            Thread.sleep(10);
            SwingUtilities.invokeAndWait(() -> differences[0] = view(panel[0]).differenceCount()[0]);
        }
        assertEquals(1, differences[0], "two → 2");
        assertEquals("old.txt ↔ new.md", panel[0].documentNames());
    }

    /**
     * The ribbon collapses to its strip and opens again — its button, View ▸ Ribbon — the listener told, the menu item
     * kept in step; opened from outside (the settings), no one told.
     */
    @Test
    void theRibbonCollapsesAndOpens() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ComparatorPanel panel = new ComparatorPanel();
            List<Boolean> told = new ArrayList<>();
            panel.onRibbon(told::add);
            JButton previous = buttons(panel).stream().filter(b -> "▲ Previous".equals(b.getText())).findFirst()
                    .orElseThrow();
            JButton toggle = buttons(panel).stream()
                    .filter(b -> "Collapse the ribbon (Ctrl+F1)".equals(b.getToolTipText())).findFirst().orElseThrow();
            JMenuItem item = Arrays.stream(panel.viewMenu().getMenuComponents())
                    .filter(c -> c instanceof JMenuItem i && "Ribbon".equals(i.getText())).map(JMenuItem.class::cast)
                    .findFirst().orElseThrow();
            assertTrue(shown(previous, panel) && item.isSelected(), "open at first");

            toggle.doClick();
            assertFalse(shown(previous, panel), "collapsed");
            assertFalse(item.isSelected(), "its menu item, unticked");
            assertEquals("Show the ribbon (Ctrl+F1)", toggle.getToolTipText());

            panel.showRibbon(true);
            assertTrue(shown(previous, panel) && item.isSelected(), "opened from outside");
            item.doClick();
            assertFalse(shown(previous, panel), "collapsed from the menu");
            assertEquals(List.of(false, false), told, "told of the choices made, not of the setting");
        });
    }

    /**
     * Dark, in the ribbon and in the View menu: one choice, each kept in step with the other and the listener told;
     * shown from outside (the look of the time), no one told.
     */
    @Test
    void darkIsOneChoiceInTheRibbonAndTheMenu() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ComparatorPanel panel = new ComparatorPanel();
            List<Boolean> told = new ArrayList<>();
            panel.onDarkMode(told::add);
            JMenuItem item = Arrays.stream(panel.viewMenu().getMenuComponents())
                    .filter(c -> c instanceof JMenuItem i && "Dark mode".equals(i.getText())).map(JMenuItem.class::cast)
                    .findFirst().orElseThrow();
            AbstractButton box = checkBox(panel, "Dark");

            panel.showDarkMode(true);
            assertTrue(box.isSelected() && item.isSelected(), "both ticked by the look");
            item.doClick();
            assertFalse(box.isSelected(), "the box follows the menu");
            box.doClick();
            assertTrue(item.isSelected(), "the menu follows the box");
            assertEquals(List.of(false, true), told, "told of the choices made, not of the look shown");
        });
    }

    private static AbstractButton checkBox(Container container, String text) {
        for (Component component : container.getComponents()) {
            if (component instanceof JCheckBox box && text.equals(box.getText())) {
                return box;
            }
            if (component instanceof Container inner) {
                AbstractButton found = checkBox(inner, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /** Whether a component would be seen in this container: it and every container between them visible. */
    private static boolean shown(Component component, Container in) {
        for (Component c = component; c != null && c != in; c = c.getParent()) {
            if (!c.isVisible()) {
                return false;
            }
        }
        return true;
    }

    /** Text pasted goes to the side last clicked, left or right-clicked: the left until one is. */
    @Test
    void pastingGoesToTheSideClicked() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ComparisonView view = new ComparisonView();
            view.setSize(1000, 600);
            assertEquals(Side.LEFT, view.chosenSide(), "the left at first");
            press(view, 800, MouseEvent.BUTTON1);
            assertEquals(Side.RIGHT, view.chosenSide(), "the right, clicked");
            press(view, 100, MouseEvent.BUTTON3);
            assertEquals(Side.LEFT, view.chosenSide(), "the left, right-clicked");
        });
        List<String> menu = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> {
            for (Component item : view(new ComparatorPanel()).getComponentPopupMenu().getComponents()) {
                if (item instanceof AbstractButton button) {
                    menu.add(button.getText());
                }
            }
        });
        assertTrue(menu.contains("Paste here"), String.valueOf(menu));
    }

    /** The head of the side text pasted goes to shows it: the left's at first, the right's once the right is clicked. */
    @Test
    void theChosenSidesHeadShowsIt() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ComparatorPanel panel = new ComparatorPanel();
            panel.setSize(1000, 700);
            panel.doLayout();
            List<DocumentHeader> heads = headers(panel);
            assertEquals(2, heads.size());
            assertTrue(heads.get(0).chosen() && !heads.get(1).chosen(), "the left's at first");
            ComparisonView view = view(panel);
            view.setSize(1000, 600);
            press(view, 800, MouseEvent.BUTTON1);
            assertTrue(!heads.get(0).chosen() && heads.get(1).chosen(), "the right's, once clicked");
        });
    }

    /** One document shown, the other side waiting: a click there chooses it, and selects no line of the one shown. */
    @Test
    void aClickOnTheSideWaitingSelectsNoLine() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ComparisonView view = new ComparisonView();
            try {
                view.setLines(Lines.alone(new DocxReader().read(Path.of("..", "samples", "procedure-revA.docx")), Side.LEFT,
                        Lines.Shown.ALL, view.fonts(), Palette.LIGHT), -1, Palette.LIGHT);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            view.setWaitingSide(Side.RIGHT);
            view.setSize(1000, 600);
            press(view, 800, MouseEvent.BUTTON1);
            assertEquals(-1, view.current(), "no line selected from the side waiting");
            assertEquals(Side.RIGHT, view.chosenSide(), "the side waiting, chosen");
            press(view, 200, MouseEvent.BUTTON1);
            assertTrue(view.current() >= 0, "a line of the side shown, selected");
        });
    }

    private static List<DocumentHeader> headers(Container container) {
        List<DocumentHeader> found = new ArrayList<>();
        for (Component component : container.getComponents()) {
            if (component instanceof DocumentHeader head) {
                found.add(head);
            } else if (component instanceof Container inner) {
                found.addAll(headers(inner));
            }
        }
        return found;
    }

    private static void press(Component component, int x, int button) {
        component.dispatchEvent(new MouseEvent(component, MouseEvent.MOUSE_PRESSED, 0, 0, x, 10, 1,
                button == MouseEvent.BUTTON3, button));
    }

    /** No document open: the empty sides dark in a dark look, from the start and once the look turns dark. */
    @Test
    void theEmptyWindowTakesTheLooksColours() throws Exception {
        LookAndFeel before = UIManager.getLookAndFeel();
        System.setProperty("flatlaf.useNativeLibrary", "false");
        try {
            ComparatorPanel[] panel = new ComparatorPanel[1];
            SwingUtilities.invokeAndWait(() -> {
                try {
                    UIManager.setLookAndFeel(new FlatDarkLaf());
                } catch (UnsupportedLookAndFeelException e) {
                    throw new IllegalStateException(e);
                }
                panel[0] = new ComparatorPanel();
                assertTrue(view(panel[0]).palette().dark, "dark from the start");
                try {
                    UIManager.setLookAndFeel("javax.swing.plaf.metal.MetalLookAndFeel");
                } catch (ReflectiveOperationException | UnsupportedLookAndFeelException e) {
                    throw new IllegalStateException(e);
                }
                SwingUtilities.updateComponentTreeUI(panel[0]);
            });
            SwingUtilities.invokeAndWait(() -> { });   // the look taken, after
            SwingUtilities.invokeAndWait(() -> assertFalse(view(panel[0]).palette().dark, "light once the look is"));
        } finally {
            UIManager.setLookAndFeel(before);
        }
    }

    private static ComparisonView view(ComparatorPanel panel) {
        return (ComparisonView) find(panel, ComparisonView.class);
    }

    private static List<Component> radios(Container container) {
        List<Component> found = new ArrayList<>();
        for (Component component : container.getComponents()) {
            if (component instanceof JRadioButton) {
                found.add(component);
            }
            if (component instanceof Container inner) {
                found.addAll(radios(inner));
            }
        }
        return found;
    }

    private static void labelTexts(Container container, List<String> texts) {
        for (Component child : container.getComponents()) {
            if (child instanceof JLabel label) {
                texts.add(label.getText());
            }
            if (child instanceof Container inner) {
                labelTexts(inner, texts);
            }
        }
    }

    private static Component find(Container container, Class<?> type) {
        for (Component component : container.getComponents()) {
            if (type.isInstance(component)) {
                return component;
            }
            if (component instanceof Container inner && find(inner, type) != null) {
                return find(inner, type);
            }
        }
        return null;
    }

    private static List<JButton> buttons(Container container) {
        List<JButton> buttons = new ArrayList<>();
        for (Component component : container.getComponents()) {
            if (component instanceof JButton button) {
                buttons.add(button);
            }
            if (component instanceof Container inner) {
                buttons.addAll(buttons(inner));
            }
        }
        return buttons;
    }
}
