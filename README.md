# DocComparator

**See exactly what changed between two documents.** Word, Excel, PDF or text, side by side, down to the letter.

Free and open source, for Windows and Linux. Nothing to install, no account, and your documents never leave your
computer.

### [⬇ Download DocComparator](https://github.com/j4ckk0/DocComparator/releases/latest)

[![Latest release](https://img.shields.io/github/v/release/j4ckk0/DocComparator?label=latest)](https://github.com/j4ckk0/DocComparator/releases/latest)
[![Windows | Linux](https://img.shields.io/badge/runs%20on-Windows%20%7C%20Linux-lightgrey)](https://github.com/j4ckk0/DocComparator/releases/latest)
[![Licence: Apache 2.0](https://img.shields.io/badge/licence-Apache%202.0-blue)](LICENSE)
[![build](https://github.com/j4ckk0/DocComparator/actions/workflows/build.yml/badge.svg)](https://github.com/j4ckk0/DocComparator/actions/workflows/build.yml)

<!-- 810 is GitHub's README column (838) less a cell's padding and borders: one picture fills the strip. The <hr> holds
     that width; without it, the pictures all shrink to fit and nothing scrolls. -->
<table>
<tr>
<td><b>The document view</b>, each paragraph laid out much as in Word
<hr width="810">
<a href="screenshots/annotated/document-view.png"><img
src="screenshots/annotated/document-view.png" width="810" alt="Two versions of a procedure in the document view: changed words and a replaced picture marked"></a></td>
<td>&nbsp;&nbsp;&nbsp;</td>
<td><b>A workbook</b>: the row added, the costs changed, the total that follows
<hr width="810">
<a href="screenshots/annotated/excel.png"><img
src="screenshots/annotated/excel.png" width="810" alt="Two versions of an Excel workbook compared"></a></td>
<td>&nbsp;&nbsp;&nbsp;</td>
<td><b>The diff view</b>, compact, for the changes at a glance
<hr width="810">
<a href="screenshots/annotated/diff-view.png"><img
src="screenshots/annotated/diff-view.png" width="810" alt="The diff view"></a></td>
<td>&nbsp;&nbsp;&nbsp;</td>
<td><b>Find</b>: type a word, and see it in both documents at once
<hr width="810">
<a href="screenshots/annotated/find.png"><img
src="screenshots/annotated/find.png" width="810" alt="Finding words in both documents"></a></td>
<td>&nbsp;&nbsp;&nbsp;</td>
<td><b>The dark look</b>, here on the diff view
<hr width="810">
<a href="screenshots/annotated/diff-view-dark.png"><img
src="screenshots/annotated/diff-view-dark.png" width="810" alt="The diff view in a dark look"></a></td>
</tr>
</table>

*Scroll sideways for more; click a picture to enlarge it.*

## When it helps

- A contract comes back "with a few small changes", and you want to see every one of them.
- A procedure has a new revision, and you need to know what is different before you sign it.
- A budget was updated, and you are looking for the cells that moved the total.
- Someone reused parts of your document in another one, in another order.
- You only have the PDFs.

## Why you will like it

- **It finds what really changed.** Changed words and letters are marked inside their paragraph, and tables are
  compared row by row and column by column.
- **It recognises what moved.** A section put elsewhere is shown as moved, not as deleted here and added there. Click it
  to go to its match.
- **It looks like your document.** Fonts, headings, lists, tables and pictures are laid out much as in Word, with the
  differences on top. A compact view and a dark look are one click away.
- **You choose what counts.** Text only by default. Styles, spacing, indents, table layout and more each have their own
  switch, for when the layout matters too.
- **It is private.** The program never uses the network: no upload, no telemetry, no update check. Every build
  [checks it](docs/NO-NETWORK.md).
- **It is light.** One folder of your choice, no administrator rights. To remove it, delete the folder.

You can also find words in both documents at once, select and copy text, jump between differences with F7, and compare
two pieces of text you simply paste in. The window speaks English and French.

## Get started

1. [Download the latest release](https://github.com/j4ckk0/DocComparator/releases/latest), about 40 MB: the `.zip` for
   Windows, the `.tar.gz` for Linux.
2. Unpack it anywhere.
3. Start `doccomparator.bat` on Windows, or `doccomparator.sh` on Linux.
4. Drop your two documents on the window. That's it.

The window opens in French the first time: choose *English* at the top right, and it is remembered.

On Windows, `DocComparator.exe` does the same as the `.bat`. It is not signed, so Windows may ask you to confirm the
first time.

## What it compares

| Format | Files | Good to know |
|---|---|---|
| Word | `.docx`, `.docm`, `.dotx`, `.dotm` | Text, tables, pictures, headers, footers and notes. Tracked changes are read as accepted; comments are not read. |
| Excel | `.xlsx`, `.xlsm`, `.xltx`, `.xltm` | Values, formulas and formatting, sheet by sheet. Charts and pictures are not read. |
| PDF | `.pdf` | The text, its paragraphs rebuilt. Tables are read as lines; scanned pages have no text to compare. |
| Text | `.txt`, `.text`, `.md`, `.markdown` | Or paste text straight into the window. |

The two sides can be of different formats: a Word document and the PDF made from it, for instance. The older `.doc` and
`.xls` files are not read: save them as `.docx` or `.xlsx` first.

## No network

The program opens a window, reads the files you give it, and that is all: no server, no connection, no name lookup, and
nothing a document links to is ever fetched. Two checks run with every build, so a change that breaks this rule does not
build. The details, for your security team: [docs/NO-NETWORK.md](docs/NO-NETWORK.md).

## Learn more

| You want to | Read |
|---|---|
| know every feature, and how documents are compared | [Using DocComparator](docs/USING.md) |
| see what each version brought | [Changelog](CHANGELOG.md) |
| build the program or change its code | [Building and changing DocComparator](docs/DEVELOPING.md) |
| compare documents from your own Java program | [Examples](examples/README.md) |
| report a problem or suggest something | [Issues](https://github.com/j4ckk0/DocComparator/issues) |

## Licence

Apache License 2.0 — see [LICENSE](LICENSE); [NOTICE](NOTICE) records the third-party terms.
Copyright 2026 jtools.org. Every Java source carries the licence's header, written by `license-maven-plugin` as the
sources are built. `doccomparator.jar` in the distributions holds FlatLaf (Apache License 2.0, its licence in
`licenses/`). The self-contained distributions carry a runtime linked from Eclipse Temurin (GPLv2 with the Classpath
Exception), whose own licence and notices are in the distribution's `jre/legal/` directory; each archive carries
`LICENSE` and `NOTICE` at its root.

Microsoft, Word, Excel and Windows are trademarks of the Microsoft group of companies; Linux is a trademark of Linus
Torvalds; Java is a trademark of Oracle; Beyond Compare is a trademark of Scooter Software. They are named only to say
what DocComparator works with or resembles; DocComparator is not affiliated with or endorsed by any of them.
