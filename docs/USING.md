# Using DocComparator

Every feature in detail: the window, what is read of each format, and how two documents are compared. For a first look,
see the [README](../README.md).

- [The window](#the-window)
- [What is read](#what-is-read): Word, [Excel](#excel-workbooks), [PDF](#pdfs)
- [How it compares](#how-it-compares)

## The window

```bash
scripts/run.sh                                   # then open the two documents
scripts/run.sh old.docx new.docx                 # or compare them at once
doccomparator.sh old.docx new.docx               # the same, from a distribution (DocComparator.exe old.docx new.docx)
```

![The window before the documents](../screenshots/empty.png)

Until both are open, the window shows the two sides, each a place framed with dashes saying which document goes there
and how to open it; one document opened, it is shown on its side as it is, nothing compared, the other side waiting. Each side has its head, as in Beyond Compare: the path of its document — type one and press Enter — and *Open…* to
choose it (Ctrl+O on the left, Ctrl+Shift+O on the right, or the File menu), and ▾ beside it to open again one of the
documents last opened on that side; under them, its template and whether it
had tracked changes. Documents dropped on the window open too: two at once, left and right; one, on the side it is
dropped on, its head included. Dropping works from Windows' Explorer and from Linux desktops (which drop files as
`file://` URIs, decoded by `FileUris` without the JDK's networking classes). The two sides scroll as one, each
paragraph beside its match, as high as the taller.

Text can be compared too, without a document: copy it anywhere, click the side it goes to and paste it (Ctrl+V, or
*Paste here* in the right-click menu, on the side right-clicked; the left until a side is clicked), or choose the side
in the File menu (*Paste left*, *Paste right*), or drop it there. The side clicked shows in blue: its head tinted and
underlined, as a tab chosen, and, while it has no document, its frame. The gutter between the sides runs down to the
bottom of the view, in its own shade, keeping them apart where they have no lines. Each line is a paragraph, without style or
formatting, so text pasted against a Word document is best compared with *Text only*: the other switches would show
the document's styles and template as differences. A pasted side can face another pasted text or a document; a
document copied in Explorer opens as if dropped.

Text files compare the same way: a `.txt`, `.text`, `.md` or `.markdown` file, opened, dropped or given at the start,
is read as text, a paragraph a line, and can face another text file, pasted text or a Word document. Its encoding is
the one its byte order mark names; without one, UTF-8, or Windows-1252 when it is not valid UTF-8 (a file an older
Windows program wrote). Markdown is compared as the text it is: its marks (`#`, `*`, `-`…) are words like the others.

- **Two views**, in the ribbon's *View* or the *View* menu. *Diff*, the text plain and compact, the differences at a
  glance, as Beyond Compare shows them. *Document*, each paragraph as Word lays it out, through its styles: fonts,
  sizes, bold, italic, underline, colours and highlighting; alignment, justified lines included, indents, space before
  and after, line spacing; a paragraph's and a cell's shading — at a scale that fits a page's width in each side. A
  font the machine has not got is shown in one made to take its place (Carlito for Calibri, Liberation for Arial and
  Times New Roman, on Linux), else in Java's own. Paragraphs stay side by side, paired, their differences marked over
  their formatting. List items and numbered headings show their numbers and bullets at the start of their line, whole,
  the text at the list's indent; a heading keeps its level (H1) in the margin. The numbers are counted as Word counts
  them, over the whole document, whatever the view leaves out: from each level's start, a list started again on its
  own, lists of one abstract list on one count, a list linked to a list style through it, a legal level's upper levels
  as plain numbers; a level without number shows none; another format than numbers, letters and Roman numbers is
  shown as numbers. Where each
  page begins is drawn across the page, dashed, numbered on each side: the pages the document asks for ("Page break —
  page 3": a page break in the text, a paragraph's "page break before") and those Word's layout gave it when Word last
  saved it ("Page 3": Word keeps a record of them in the file, `w:lastRenderedPageBreak`; a document Word never laid out
  has none); and where sections end. The program does not lay pages out itself: its lines are not quite Word's, so a
  page Word began within a paragraph is shown before the line holding where it began; one begun in a table counts but is
  not shown. What begins in an empty paragraph, left out with the blanks, is shown before the paragraph after it. Word's
  record of its pages is not compared: it is no part of the content, and changes with the printer.
  The status line says where the current line is on each side ("left: page 3 · § 2.1. · b)"): the page it begins on,
  when the document has a record of its pages — Word's, or a PDF's: a document Word never laid out, or a text file,
  has none —, a table's row its own page; the numbered heading it is under, and its own number in a numbered list.
  Pictures are drawn in their line, at the size the document gives them, scaled as the text, no wider than the page;
  one that differs, framed in red; what cannot be drawn — a linked picture, a chart, a diagram, an EMF or WMF picture
  (Word's own vector formats, which the JDK cannot read) — as a frame saying what it is. A picture floating beside the
  text is drawn in the line it is anchored in; cropping and rotation are not applied. The diff view shows a picture as a
  small sign, framed in red when it differs.
- **Colours**, after Beyond Compare's: red, the text differs, the very words or letters marked darker; purple, on one
  side only; teal, moved; amber, the same text but its structure or style differs. A red bar marks where the other side has text this one has not; a dotted line, text formatted otherwise (its
  tooltip says how). A sign between the sides says the same at a glance.
- **Moved paragraphs** are shown where they are on each side; a click on one goes to its match.
- **Tables** take a line for their columns, lettered A, B, C… on each side, a column added, removed or moved said so,
  then a line for each row, its cells under their columns, an empty narrow place where a side has not got a column.
- **The map** at the right shows every difference at its height in the documents; a click goes there.
- **The look**, in *View ▸ Look*: FlatLaf's — Light, the default, Dark, IntelliJ, Darcula, macOS Light and Dark —, and
  those Java has (the system's: Windows, GTK on Linux; Nimbus; Metal…), the window shown in it at once. *Dark*, in the
  ribbon's *View* and the *View* menu, turns the look dark or light: FlatLaf's other self of it. In a dark look the
  diff view is dark too; the document view keeps its white page, as a document printed. The one chosen is kept for the
  next time in
  `doccomparator.properties`, beside the program: in its folder, never in the registry or the user's folder; written
  only when the look, the language or the ribbon is changed, or a document is opened on a side, and not at all where
  the folder cannot be written in.
- **The language**, in the drop list on the right of the menus: *Français*, the default, or *English*. The whole window
  takes it at once — menus, ribbon, tooltips, messages — and so does what the comparison says: the parts' names, the
  properties' ("trame", "shading"), where a paragraph is: the comparison holds no words of its own, the view says it
  as it shows it, so nothing is read or compared again. Swing's own dialogs
  (the file chooser's buttons) follow. The language chosen is kept for the next time, as the look is. What the
  documents say stays as they say it: their text, their styles' names, Word's own values ("clear", "fill D9E2F3").
- **The ribbon**, as Word has it: groups side by side, each its name under its buttons — *Go*, *Text*, *Structure*,
  *Formatting*, *Document*, *Show*, *Presets* (named here as in English) —, a marked edge setting it apart from the
  documents (`RibbonEdge`). The chevron in its top right corner collapses it to a strip, and opens it again; so do
  *View ▸ Ribbon* and Ctrl+F1, as in Word. Collapsed, its options are still in the *Compare* and *View* menus; the
  ribbon is kept open or collapsed for the next time, as the look is.
- **Help**: *Licence…* (DocComparator's, Apache 2.0, read from inside the program), *Embedded Java runtime…* (the
  runtime's terms, GPLv2 with the Classpath Exception, its licence read from the runtime itself, where its sources
  are), *About DocComparator…* (the version, the home page as an address to copy — the program opens no browser —,
  the Java it runs on).
- **Recent documents**: each side keeps the ten documents last opened on it, the latest first — under ▾ in its head,
  and in *File ▸ Recent documents on the left* (*on the right*). A document goes in its side's list once it is read,
  whichever way it was opened: chosen, typed, dropped, given at the start, or from the list itself; text pasted does
  not. The list holds only the paths, kept with the settings: a document moved or deleted since is said so when it is
  chosen, and taken out of the list.
- **Find**: the field under the documents (Ctrl+F) finds words in the text of both — paragraphs and table cells,
  not the view's own words —, as they are typed: every place in yellow, the one gone to in orange, its line made the
  current one, so that F7 goes on from there. Enter or ▼ (F3) goes to the next, Shift+Enter or ▲ (Shift+F3) to the
  previous, round from the last to the first; *Match case* keeps the capitals as typed; Escape gives the keys back to
  the documents. The places stay shown when the comparison is shown again — another option, view, look or language;
  lines hidden by *Only differences* are not searched. Also in the *Go* menu.
- **Previous and next difference**: F7 and Shift+F7, or *Go*. *Only differences* hides the lines that are the
  same; *Only what is comparable* hides what has nothing in common with the other side — paragraphs, tables, rows and
  columns of tables on one side only — and shows the rest: the same paragraphs as they are, the close ones with their
  differences. To see two different documents by what they share.
- **What is compared**: a check box for each kind of difference, in the ribbon's groups *Text*, *Structure*,
  *Formatting* and *Document*; *Presets* sets them all at once (*Text only*, *Layout only*, *All*); the same in the
  *Compare* menu, with *None*. Each change compares again at once; the documents are not read again.
- What is said under a paragraph, a cell or a row: what else differs (heading, style, indent, shading…), on each side
  its own value.
- **Selecting and copying text**, as in a text editor, in either view: drag over a side's text, through paragraphs and
  table cells; double click for a word, triple click for the paragraph or the cell, Shift+click to go on to there,
  Ctrl+A for all the text shown on the side clicked. Ctrl+C, or *Copy* in the right-click menu, copies it as plain
  text: a paragraph a line, a row's cells with a tab between them. Only the documents' own text is taken: not the notes
  under a paragraph, a table's column letters, nor a list's numbers. The right-click menu also copies a side's whole
  text on the line clicked.

## What is read

`DocxReader` reads a `.docx` (and `.docm`, `.dotx`, `.dotm`, built alike) into a `Document`, with the JDK alone:

- **The stories:** the body, each header and footer the sections refer to ("Header (first page), section 2"), each
  footnote and endnote. Each is a list of blocks — paragraphs, tables whose cells hold blocks of their own, text boxes
  right after the paragraph they are anchored in.
- **The text as Word shows it:** tracked changes accepted (inserted text in, deleted text out; the document is marked as
  having had some), a field's result rather than its code, the text of links, content controls and equations, tabs,
  line and page breaks. What Word writes twice for older versions of itself, text boxes for one, is read once.
- **The structure:** a paragraph's heading level and list item (its numbering's format and text), through its own
  properties or its style's, and the style it is based on; the ends of sections.
- **The formatting:** the styles and the document's defaults; each paragraph's, run's, table's and cell's own properties,
  every one of them under Word's name (`b`, `sz`, `rFonts.ascii`, `pBdr.top.sz`), so that all can be compared. Runs that
  look the same are joined: Word splits them for reasons of its own.
- **The template:** the one the settings attach, as linked, and the one the properties name.
- **The pictures:** each a run of its own, standing in its paragraph's text as one character (U+FFFC): its image (its
  file's bytes, and their SHA-256), the size it is shown at, its description. Through the relationships of the part it
  is in: a header's logo, the header's own. A chart, a diagram (SmartArt): a picture saying so. A picture is compared by
  its image: one added or removed, or replaced by another at the same place, is a difference of the text.
- **Where Word's pages began** when Word last laid the document out (`w:lastRenderedPageBreak`), for the document view.

Not read yet: comments, what an abstract list borrows from a numbering style.

### Excel workbooks

`XlsxReader` reads a `.xlsx` (and `.xlsm`, `.xltx`, `.xltm`, built alike; not Excel 97's `.xls`) into a `Document`
too, so that it compares as a document does: each sheet, in the workbook's order, a heading with its name, then the
table of its cells. Rows and columns are then compared as a Word table's are: added, removed, moved, each cell's text
word by word.

- **The table** is the rectangle of the cells that hold a value or a formula, every row and column of it, empty cells
  included. Row numbers and column letters are not cells of it: one row inserted would make every row after it differ.
  Merged cells span as Word's do. A workbook is compared up to 250,000 cells, all its sheets together (10,000 rows of
  25 columns): a comparison takes about 3.5 KB of memory a cell on each side, and Java a quarter of the machine's, 2 GB
  of 8. The sheet that goes beyond is named, and the workbook refused.
- **A cell's text** is its value as Excel shows it, through its number format: `1,234.50`, `12.5%`, `€ 1,234.50`,
  `(1,234.50)`, dates and times. Excel shows them in the machine's conventions; here they are the same on every
  machine, so that a comparison does not depend on where it runs: a point for decimals, a comma between thousands,
  English month and day names, the machine's short date as `2026-11-05`. *General* shows the 15 digits Excel keeps.
  What this subset does not render (fractions, conditions) shows as *General*. `TRUE`, `FALSE` and errors (`#DIV/0!`)
  as Excel writes them.
- **A cell's formula** (`SUM(B3:B5)`) is one of its properties, compared with *Cells*: a formula changed with the same
  result is found. A shared formula, which Excel writes once for a whole range, is given to each cell, shifted.
- **Its formatting**, as Word's properties, so that the switches apply as for a document: the font as characters'
  (*Characters*: font, size, bold, italic, underline, colour), the fill and borders as a cell's (*Cells*), the
  horizontal alignment (*Alignment*) and the vertical one, the number format and text wrapping (*Cells*), the
  columns' widths and the rows' custom heights (*Table layout*), hidden rows. Colours given by the workbook's theme,
  lightened or darkened, or by Excel's legacy palette, are resolved. The document view draws them.

Not read: charts, pictures, comments, conditional formatting, data validation, hidden columns, protection.

### PDFs

`PdfReader` reads a `.pdf` into a `Document` too, with the JDK alone: no PDF library. A PDF holds no words,
lines or paragraphs, only characters placed on pages. The reader rebuilds them, so that a PDF compares as a document
does.

- **The text:** each page's characters in the order they are drawn, known through their font's table of characters
  (ToUnicode) or its encoding, those of form XObjects included. A gap wider than a fifth of the size between two
  characters is a space. Characters on one baseline make a line, and lines a paragraph until one of these comes: a
  wider gap than the document's own line spacing, a change of size or of boldness, an indent, a list item's mark, a
  short line that ends a sentence. A paragraph goes on across a page break while its sentence does. Where its pages
  began is kept, as Word's are, for the document view. A word a hyphen cuts at a line's end is joined again when the
  document writes it whole elsewhere.
- **Lists:** a paragraph that starts with a bullet, a number or a letter (`•`, `1.`, `a)`) is a list item, its mark
  apart from its text, so that an item only renumbered is no difference.
- **The running header and footer:** the lines repeated near the top or the bottom of at least half the pages (their
  page numbers aside), or marked so by a tagged PDF. They are read once, from the first page they are on, apart from
  the body.
- **The formatting:** each character's font family, size, bold, italic, colour, superscript or subscript, as Word's
  properties (*Characters*). Bold and italic come from the font's name and description, or from how it is drawn.
- **The files:** compressed ones, with cross-reference and object streams (PDF 1.5 and later); damaged ones, read
  again by looking for their objects; encrypted ones that open without a password (RC4, AES-128, AES-256). A PDF that
  asks a password is refused. When a PDF does not give the widths of a standard font's characters (Helvetica, Times,
  Courier), they are those of the URW fonts made to its metrics (`scripts/standard-widths.py`). A file is read up to
  2,000,000 characters, about 500 pages: two of 570 pages are read and compared in 5 seconds, within 1 GB.

Not read: pictures, and so the text of scanned pages (a PDF without text is refused, saying so); annotations and form
fields; links, compared as their text and never followed; tables as tables (their rows are read as lines); heading
levels; vertical writing. A file mostly written in fonts that do not say which characters they draw is refused, the
font named.

## How it compares

`DocumentComparer` compares two `Document`s, with the JDK alone, in two steps, then lays out the rows of a
side-by-side view (`Comparison`): the body, the headers and footers, the footnotes and endnotes, each on its own. Text
boxes are opened into their paragraphs and tables; a table is compared as a whole (see "Tables").

**Step one, pairing the paragraphs** (`Pairer`). Two paragraphs go together when their text is the same, or close: their
*similarity* is the share of their words they keep in order, from 0 to 1.

- Pairs that keep the order of both documents come first: of all such sequences, the one that pairs the most text, which
  favours a long paragraph over a short one and the same text over a close one (similarity 0.5 at least).
- Paragraphs left over may have their match elsewhere: **moved**, each shown where it is on its side, its row naming the
  other's. A moved pair needs more: the same text, found once on each side, or a similarity of 0.6 and three words at
  least — so that a "Yes." or a "1" in a table is not linked across the document by chance.
- Last, between two pairs in order, paragraphs left over on both sides are paired with less in common (0.4): in place,
  a paragraph rewritten in good part is still the one that was there.

This covers both cases the program is for: two versions of a document, mostly in order, and two documents of which one
took paragraphs from the other, in any order, and changed pieces of them.

**Step two, what differs within a pair** (`ParagraphComparer`). Word by word first: the fewest words removed and added.
Then, where a word was replaced by one close to it (`colour` → `color`, `bench` → `benches`), character by character;
numbers stay whole (`2025` → `2026`). Each side gets its spans: the same, changed, only on this side, absent here
(where the other side has text), unimportant (blanks, when they are left out).

**Tables** (`TableComparer`): their layout, then their content, whatever their styles.

1. Tables are paired as paragraphs are, by the text of their cells, a table with a table only: added, removed, moved,
   changed.
2. Their **columns** are paired, each as the text of its cells top to bottom: added, removed, moved. Columns left over
   whose header (first cell) is alike are paired in place: a column whose values were all rewritten under the same
   header is still that column.
3. Their **rows** are paired the same way, each as the text of its cells: added, removed, moved, changed.
4. Where a row meets a column, the two **cells** are compared as two paragraphs; a cell of a moved row or column with
   its match.

Cells are placed on the table's grid, as Word lays it out: a cell spanning columns (`gridSpan`) at the first of them, a
cell merged with the one above (`vMerge`) at the top one. A cell's paragraphs are one text, a line break between them;
a table within a cell is read as text. Rows and columns moved count with the table layout only; added or removed, they
hold text, which counts with the text. The tables', rows' and cells' own properties count each with its switch.

**What is compared** (`CompareOptions`): each kind of difference on its own switch. By default, the text and the
headers and footers: the content; the layout is there to switch on when it matters.

| Switch | Compared |
|---|---|
| Text | the words of paragraphs and cells; paragraphs added, removed, moved. Off: paragraphs are still paired by their text, the only way to compare their layout, but nothing of their text is shown as differing |
| Blanks | spaces, tabs and breaks as they are, and empty paragraphs; off, a difference of blanks alone is none |
| Headings | heading levels: a title's depth |
| Lists | list items, their level and numbering |
| Sections | section breaks and their number; paragraphs in text boxes |
| Table layout | rows and columns added, removed or moved, their numbers; tables', columns' and rows' widths and heights, a table's place |
| Styles | paragraph, character and table styles by name (the same in every language: "heading 1"); the documents' style definitions |
| Characters | the formatting set on the text: bold, italic, underline, font, size, colour, highlight… |
| Indentation, Spacing, Alignment | paragraphs' indents, space before and after, line spacing, alignment — as they apply, through the paragraph's style and those it is based on |
| Paragraphs | the rest of a paragraph's own formatting: borders, shading, tabs, keep with next… |
| Cells | cells' and tables' shading, borders, margins, vertical alignment; header rows, rows kept on one page |
| Template | the template attached, the one named |
| Headers and footers | their text, as a part of its own |

Which switch a property is on depends on where it is set: `jc` aligns a paragraph's text (Alignment) but places a table
(Table layout); `shd` shades text (Characters), a paragraph (Paragraphs) or a cell (Cells) — `Aspects` says
which. A property and its attributes are one difference, named as a reader says it: "cell shading: clear, color auto,
fill D9E2F3". Word's `cnfStyle`, the table style's banding flags it writes on rows, cells and paragraphs, is never
compared: Word rewrites it on every row below one inserted.

Not compared yet: the formatting text takes from its styles (Characters compares what is set on the text itself, Styles
the styles). The indentation a list gives its items is compared with the rest, as Word applies it: over the
paragraph's style, under the paragraph's own.
