# Architecture review — DocComparator

Review of 23 December 2026, after 3.4 (Find, the recent documents, the places in the status line, the text selected).
The previous review (6 November) is in the git history; its three findings were all done.

Measured: the 138 classes of `doccomparator-*/src/main/java` and `examples/src/main/java`, 20,234 lines — sizes, the
import edges between packages, inbound references within `ui`, repeated literals, long methods, and the names written
in comments that no code has. Read in full: `ui` and the program's classes but their texts' services, and what changed
in `docx` since the last review. Not read again: the bodies of core's `compare`, `pdf`, `xlsx` and `report`, reviewed
in November and changed since by renames and splits — but the classes those splits made (`PdfLines`, `PdfParagraphs`,
`RunningLines`, `FillColors`, `CrossReferences`), read in full; the tests, but some of the view's.

## Verdict

Yes: a newcomer finds their way. Every arrow between packages still points down, no cycle, the names say what they
do, the texts go through the `i18n` layer. What is most in the way is small and new: **the view has no one answer to
"what of a line is the document's own text"** — Find, the selection and Copy each work it out, and two of the three get
a case wrong. Four bugs, below, are worth fixing before calling the project finished.

## Bugs found on the way

Not structure, so not to be mixed with the changes below. The first three were reproduced by throwaway tests.

### A. A document that cannot be read leaves the old comparison under its name
**Status:** Done: the comparison is dropped as soon as a side has another document, the view emptied when the work fails.
**Where:** `ui/ComparatorPanel.java`, `compare()`; `ui/BackgroundWork.java`, `done()`.
**What happens:** compare `a` with `b`, then open `bad.docx`, unreadable, on the left. The message is shown, but the
title says `bad.docx ↔ b` and the head `bad.docx` over the differences of `a` and `b`; changing the view or the language
shows them again as a comparison, the failure no longer said. In a program whose answer is trusted, the worst of the
four.
**Proposed change:** the comparison dropped when its documents are no longer the sides' (null in `compare()` when a
side's source changed), the view emptied when the work fails.

### B. Find also finds a table's column titles
**Status:** Done, with finding 1.
**Where:** `ui/Search.java`, `in()`. Searching "removed" in the two sample budgets finds "C (removed)", which the view
says, not the documents; its doc promises the documents' own text only. `LineSide.holdsDocumentText()` tells them
apart, and the selection asks it; Find does not. The document's properties (the template's line) are found too.
**Proposed change:** finding 1 below fixes it.

### C. The 27th item of a lettered list is numbered "a" again
**Status:** Done: repeated thirty times at most.
**Where:** `ui/ListNumbers.java`, `number()`. Word goes on with aa, bb, cc; here the letters start over, so an item
and the place in the status line are named wrongly.
**Proposed change:** the letter repeated `(n - 1) / 26 + 1` times.

### D. Copying a table row's line loses its first empty cells
**Status:** Done, with finding 1.
**Where:** `ui/ClipboardMenu.java`, `copy()`: the tab is written only once some text is, so a row "", "x" is copied as
"x", a column to the left once pasted in a spreadsheet. Seen by reading; copying a selection does it right.
**Proposed change:** finding 1 below fixes it.

## What's working

- **Layering, one way, no cycle**, as in November: `document` depends on nothing, the readers on it, `compare` on
  `document` alone, `report` on `compare`, ui on core, the app on ui; the module descriptors enforce it.
- **What 3.1 to 3.4 added came as named objects**, not as lines in the panel: `Search` (finding) apart from
  `SearchBar` (typing), `TextSelection`, `RecentFiles`, `ParagraphNumbers`, each one responsibility and its own test.
- **States replaced, never changed in place** (`SideState`, `Lines.Shown`, `CompareOptions`): what runs away from the
  window's thread works on what it was given.
- **No text a user reads is inline**, one vocabulary (`i18n`), checked by a test in each module.
- **The comments** say why, in the present; no history, no dead code, no TODO.

## Findings

### 1. No object answers "the document's texts on this side of a line"
**Status:** Done: `LineSide.texts()` and `documentTexts()`, `Line.sides()`.
**Where:** `ui/Search.java:62-72` and `:114-128`, `ui/TextSelection.java` (`blocks`), `ui/ClipboardMenu.java:75-87`:
four walks over `side.text` or `side.columns` and their null cells; and `new LineSide[] {line.left, line.right}` four
times in `Search`, `TextSelection` and `Lines`.
**Why it costs:** whoever adds a feature on the text (an export, a replace) writes a fifth walk, and must know by
themselves that a table's first line is not the document's, that a cell may be missing, that a property has a text but
no pairing. Bugs B and D are two of these walks missing one of these cases.
**Proposed change:** `LineSide.documentTexts()` (`TextSelection.blocks` moved there: empty when the side does not hold
the document's text) and `Line.sides()` (those there are); `Search`, `TextSelection` and `ClipboardMenu` use them, and
Copy joins a row's cells as the selection does.
**Effort / risk:** small · Find stops finding column titles and properties (bug B), as its doc says.

### 2. `ComparatorPanel`, 708 lines: the recent documents are a second subject in it
**Where:** `ui/ComparatorPanel.java`: `recent`, `toRemember`, `recentMenus`, `recentListener`, `recentMenu()`,
`rememberWhenRead()`, `remember()`, `recentChanged()`, `showRecent()`, `recentItems()`, `openRecent()`, and half of
`swap()`. It had 535 lines in November.
**Why it costs:** the panel's story is "documents opened, read, compared, shown"; a reader of `compare()` and `swap()`
now also follows which sides owe their file to a list. That bookkeeping is the panel's subtlest part, and is not about
comparing.
**Proposed change:** a package-private `RecentDocuments` holding `RecentFiles`, what waits to be read, and the menus
(about 130 lines): `given(side, source)`, `read(side, source)`, `swapped()`, `menu(side)`, `showUnder(side, button)`.
The panel keeps its public methods, each handing off, as it does to its other parts.
**Effort / risk:** medium · the public API does not change; `RecentFilesTest` covers it.

### 3. `TextBlock.layout()`: 120 lines, five steps in one method
**Where:** `ui/TextBlock.java:136`. In turn: the runs' attributes, the list item's number, the pictures, the breaks
before, the wrapping with alignment and breaks.
**Why it costs:** the hardest code of the view, and the one method there that does not fit on a screen; the diff view
and the document view are told apart by `laidOut` in a dozen places.
**Proposed change:** within the class, `styled(...)` (attributes and pictures), `layOutNumber(...)`, and one
`addBreaks(...)` for the three loops writing page marks. The class itself, 554 lines, is one subject — a text laid
out and drawn —: no split.
**Effort / risk:** small · drawing only; `LinesTest` covers part, the screenshots the rest by eye.

## Patterns

- **Pairs of numbers without a name**: `differenceCount()` returns `{count, index}` read as `count[0]`, `count[1]`;
  `SearchBar.position()` and `TextBlock.found()` do the same; `CrossReferences` keeps `{1, offset, generation}`. A
  small record each (`Position(int current, int count)`) would say it. The first is worth it, the others with a
  change made there.
- **`"bullet"` and `"decimal"`**, the list formats, steer `ListNumbers`, `ParagraphNumbers`, `PdfParagraphs` and
  `ParagraphComparer` (8 places). A `ListItem.isBullet()` would take the four that ask the same question. `"chart"` and
  `"diagram"`, the program's own words, are written by `DrawingReader` and tested by `PictureGraphic`: two constants of
  `Picture`. Most other literals tested are names of Word's, Excel's and PDF's vocabularies: no change, as decided in
  November; nor for the texts' keys, which a test checks.
- **`PictureImages.noCacheOnDisk()`** repeats what the class does as it loads, and only `PictureImagesTest` calls it, in
  two places. To remove, the test calling `PictureImages.of()` first, or `ImageIO.setUseCache(false)` itself.
- **A method name that says less than the others**: `ComparisonView.clicked()`, called when the mouse is pressed
  (`pressedOnLine`).
- **Fields among the methods**: `ComparisonView.waitingSide`, `DocumentHeader.UNDERLINE`, `TextBlock.Break`: with the
  others, at the top.
- **`docs/DEVELOPING.md`**: its Layout has no `AppIcon`, `WordProperties`, `Vocabulary`, `Token` or `PdfObjects`, nor
  `scripts/annotate-screenshots.py`; its two 'see "No network"' name no section of that page. Three messages in code
  send to the README's "No network", now a summary: `docs/NO-NETWORK.md` has the detail (`pom.xml`'s dependency check,
  two assertions of `NoNetworkTest`). Done, all of it.
- **`NOTICE`** does not record Noto Sans, which the README's labels are drawn in (SIL Open Font License 1.1; no font file
  is in the project): an entry beside the samples' Noto Serif. Done.
- **Seen and left**: `ComparisonView` (598 lines) is the view and its mouse, which share its layout;
  `ContentReader.operate()` (142 lines) is one switch over PDF's operators; `OptionControls`, `Lines` one subject each.

## Suggested order

1. **Bug A**, on its own: it is what a user could be misled by.
2. **Finding 1**, with a test for bugs **B** and **D**; then **bug C**, one line and its test.
3. `docs/DEVELOPING.md` and the small patterns.
4. **Finding 2**, then **3**: worth it if the program goes on growing; if this is its final step, both can stay.
