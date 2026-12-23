# Building and changing DocComparator

For whoever builds the program or changes its code. To use its libraries in a program of yours, see
[examples/](../examples/README.md).

- [Build and run](#build-and-run)
- [Externals](#externals)
- [Packaging](#packaging)
- [Publishing](#publishing)
- [Layout](#layout)
- [Languages](#languages)
- [Samples](#samples)

## Build and run

Nothing to install: `scripts/setup.sh` deploys the JDK and Maven the scripts use (see "Externals").

```bash
scripts/setup.sh    # once: deploys the externals (JDK, Maven…) into external/
scripts/run.sh      # builds doccomparator-app/target/doccomparator.jar if needed, then starts the program
scripts\setup.bat, scripts\run.bat    # same, on Windows
```

| Script | What it does |
|---|---|
| `scripts/setup.sh` / `.bat` | deploys the externals; `--force` downloads and deploys everything again |
| `scripts/build.sh` / `.bat` | builds the jar and runs the tests; what follows goes to Maven (`-DskipTests`) |
| `scripts/run.sh` / `.bat` | builds the jar if a source is newer, then runs it; `--rebuild` forces the build, the other arguments go to the program |
| `scripts/package.sh` / `.bat` | builds the distributions into `releases/` (see "Packaging") |
| `scripts/ci.sh` | a clean build with every test, run by `.githooks/pre-push` |
| `scripts/release.sh` | by hand, the GitHub release of a pushed tag (the release workflow does it on its own, see PUBLISHING.md); `scripts/changelog-section.py` gives it the version's notes |

On Linux, the scripts run one build at a time: `run.sh`, `build.sh`, `ci.sh`, `package.sh` and a push wait for a build in
progress and say so, as each starts by deleting what the other is using. A running program holds nothing up.

Every script uses the externals of `external/` and nothing installed on the machine. The coordinates and the version
live in `pom.xml`, the version once, as `<revision>`.

The pre-push hook is enabled once per clone with `git config core.hooksPath .githooks`.

## Externals

The software the build and the distributions need is not under source control. `externals.conf` names each one and its
version, and `scripts/setup.sh` deploys them under generic names into `external/`: `jdk` and `maven`. The
distributions' runtime is linked from that JDK. The archives stay in `external/downloads/`, so a second run downloads
nothing.

To fetch from a local mirror, set `MIRROR` in `externals.conf`. Keep its credentials in `externals.local.conf`, which
is not under source control, or in the environment: `externals.conf` documents them.

## Packaging

Each system builds its own self-contained distribution into `releases/`, so nothing needs installing where it is
unpacked: `scripts/package.sh` on Linux, `scripts\package.bat` on Windows. A release builds both, on GitHub.

| Archive | Built by | Start it with |
|---|---|---|
| `doccomparator-<version>-linux.tar.gz` | `scripts/package.sh` | `doccomparator.sh` |
| `doccomparator-<version>-windows.zip` | `scripts\package.bat` | `doccomparator.bat` (the signed `javaw.exe`, no console), or `DocComparator.exe` (not signed) |

Each holds the program's `LICENSE` and `NOTICE`, and, in `licenses/`, the licence of FlatLaf, whose classes it holds.
Previous versions' archives are removed from `releases/` once the new one is built.

- **Its runtime, `jre/`**, is linked by `jlink` from the JDK that builds: the program's three modules and FlatLaf
  (each `module-info.java`), and the JDK's modules they need — `java.desktop`, the French and English locale data, the
  screen readers' bridge, the less common charsets. About half the size of a full JRE. `jlink` links only for the
  system it runs on, hence one build per system. `doccomparator.jar` is still there: the launchers start it, and Java
  takes its classes from the runtime.
- **Its AOT cache, `doccomparator.aot`**, is Java's cache of the program: the classes it loads, already read and
  linked, so that its window opens sooner (here, in 0.35 s instead of 0.65 s). The build makes it by running the
  program once, on the two sample procedures, and checks it is used (it needs a display, or `xvfb-run` on Linux);
  should that fail, the archive goes without it, with a warning. The cache holds no jar: the program's classes come
  from the runtime, whose files' times it does not check, so it holds wherever the archive is unpacked, whatever the
  time zone (a zip keeps a file's time in local time only). It is only read, and the launchers pass it over silently
  should it not match.

## Publishing

The licence, how the three jars reach Maven Central (`org.jtools:doccomparator-core`, `doccomparator-ui`,
`doccomparator`, and their parent), and how a version becomes a release on GitHub (a pushed tag `vX.Y`):
[PUBLISHING.md](../PUBLISHING.md); what each version brought: [CHANGELOG.md](../CHANGELOG.md). In short,
`mvn -Ppublish deploy` uploads each jar — its own classes, the others and FlatLaf named by its pom —, its sources and
javadoc, signed, to the Central Portal, where they wait to be published; the distributions, with their runtimes, are
never uploaded there.

## Layout

Three Maven modules, each a jar and a Java module, built in this order by the parent `pom.xml` (which holds the
version, once, as `<revision>`):

| Module | Jar, Java module | What it is |
|---|---|---|
| `doccomparator-core/` | `doccomparator-core`, `org.jtools.doccomparator.core` | the comparison, with no window: the documents' model, their readers, the comparison, its words, the languages; the JDK alone (`java.xml`) |
| `doccomparator-ui/` | `doccomparator-ui`, `org.jtools.doccomparator.ui` | the comparison view, a Swing component another program can show (`ComparatorPanel`); core and `java.desktop`, no look of its own |
| `doccomparator-app/` | `doccomparator`, `org.jtools.doccomparator` | the program: its window, menus, settings and looks (FlatLaf); its distributions (`-Pdist`) |

A fourth module, `examples/` (`doccomparator-examples`, built last, never published), holds the programs showing a
developer how the libraries are used, so they compile and run with every build.

What each exports, and so offers another program: core `document`, `reader`, `compare`, `report`, `i18n` and each
format's reader (`docx`, `xlsx`, `pdf`, `text`); ui `ui`. What they share inside stays hidden: core's `ooxml`, each
module's texts.

| Path | What it holds |
|---|---|
| `doccomparator-core/…/document/` | what a document is to the comparison: `Document`, its `Story`s of `Block`s (`Paragraph` of `Run`s, `Table`, `TextBox`), `Formatting`, `WordProperties` (the property names a reader sets, each with its unit), `StyleSheet`, `Template` |
| `doccomparator-core/…/reader/` | what reads a file into a `Document`: `DocumentReader` (a format's reader; another format's is added as a service), `AbstractDocumentReader` (its extensions and order; its errors naming the file once), `DocumentReadException` (a file not read, and why), `DocumentReaders` (the readers there are, in their order; `forFile`, a file of no known extension read as Word's) |
| `doccomparator-core/…/text/` | `TextReader` (text pasted, or a text file, into a `Document`, a paragraph a line) |
| `doccomparator-core/…/ooxml/` | what Word's and Excel's files share: `OoxmlPackage` (the zip and its relationships), `XmlCursor` (the XML, fetching nothing), `Relationship`, `OoxmlException` (a file that cannot be read, and why) |
| `doccomparator-core/…/docx/` | `DocxReader` (a .docx into a `Document`), `StoryReader`, `DrawingReader` (a drawing's pictures and text boxes), `StylesReader`, `Numbering`, `FormattingReader`, `Pictures` (a part's pictures, through its relationships, nothing outside fetched) |
| `doccomparator-core/…/pdf/` | `PdfReader` (a .pdf into a `Document`), `PdfFile` (its objects, in the file or in object streams, decrypted), `StandardSecurity` (decryption, the empty password), `Lexer` (PDF's syntax) and `PdfObjects` (its values, as Java holds them), `Filters` (streams decoded, bounded), `CrossReferences` (where the objects are, read or rebuilt), `ContentReader` (a page's glyphs, where they are drawn) and `FillColors` (their colour), `PdfFont`, `CMap`, `Encodings` and `StandardWidths` (what a code is, and its width), `TextLayout` (the pages' text: `PdfLines`, glyphs into lines; `RunningLines`, the header and footer set apart; `PdfParagraphs`, lines into paragraphs, runs and list items), `PdfException` |
| `doccomparator-core/…/xlsx/` | `XlsxReader` (a .xlsx into a `Document`, a sheet a heading and a table), `SheetReader` (a worksheet's cells, merges, widths and heights), `Styles` (Excel's look as Word's properties), `NumberFormats` (a value as Excel shows it), `Formulas` (references, shared formulas shifted), `Colors` (theme, tint, palette) |
| `doccomparator-core/…/compare/` | `DocumentComparer` (two documents into a `Comparison` of `Pairing`s, each of two `ComparedBlock`s, which `ComparedBlocks` takes from the stories), `Pairer` (step one), `ParagraphComparer` (step two, a `ParagraphDifference`), `TableComparer` and `TableGrid` (tables), `Slot` (two sequences side by side), `EditScript` (Myers' algorithm), `Token` and `Vocabulary` (a text's words, and a number for each), `CompareOptions` (the switches), `Aspects` (which switch a property is on), `Differences`, `Phrase` (what a difference says, kept as data: `report` puts it into words) |
| `doccomparator-core/…/report/` | what a comparison says, in the language in use: `ComparisonWords` (a story's name, where a paragraph is, a difference, any `Phrase`), `PropertyNames` (Word's property names as a reader says them) |
| `doccomparator-core/…/i18n/` | the languages (see "Languages"): `I18nLanguage`, `I18n`, `I18nTexts` (a jar's texts, as a service); `texts/`, core's own |
| `doccomparator-ui/…/ui/` | `ComparatorPanel` (the documents, read and compared in the background by `BackgroundWork`; each `Side`'s `SideState`; the sides' heads laid out by `HeadsLayout`), `OptionControls` (the ribbon and the Compare and View menus, kept in step), `DocumentSource` (what a side compares: a file, read by the reader of its extension, text pasted, or a source of a host's own), `DocumentHeader` and `DropHandler` (a side's head, documents and text dropped or pasted), `RecentFiles` (each side's documents last opened), `SearchBar` and `Search` (the words found in both documents), `StatusLine`, `TextSelection` (the text selected on a side), `ClipboardMenu` (the right-click menu: copy the text selected or a line, paste on its side), `ComparisonView` (the two sides, line by line; `LinePainter` draws the lines, `EmptySide` a side waiting for its document), `Lines` (a comparison into lines), `DifferenceMap`, `TextBlock` (a text wrapped, its differences marked; laid out as Word does in the document view), `DocumentLook` (a paragraph's formatting as it applies), `PageMarks` (where pages begin, and each paragraph's page), `ListNumbers` (list items numbered as Word does), `ParagraphNumbers` (each side's numbers, counted over its whole document, and where each paragraph is by them), `PictureImages` (pictures decoded, bounded), `PictureGraphic`, `FontFamilies`, `FileUris` (files dropped from Linux), `I18nLabels` and `I18nLanguageBox` (labels set again when the language changes; the languages' drop list); the small ones: `Line` and `LineSide` (a line of the view, and each side of it), `Palette` (the colours), `Fonts`, `DocumentOpener`, `RibbonEdge`, `FaintLabel`, `LookLine` |
| `doccomparator-ui/…/ui/texts/` | the view's texts |
| `doccomparator-app/…/` | `Launcher` (the entry point, given two documents or none), `MainWindow` (the window, its menus, its look), `HelpMenu` (the licences and About, read offline), `Settings` (kept beside the program), `Looks` (FlatLaf's looks, light and dark, its native libraries off), `AppIcon` (the icon, drawn at each size; [logo.png](logo.png) is its `draw(512)`, for the sites that list the program: export it again if the icon changes), `NoNetworkResolver` (see [NO-NETWORK.md](NO-NETWORK.md)); `texts/`, the window's texts |
| `doccomparator-app/src/dist/`, `…/src/assembly/` | the launchers of the distributions, FlatLaf's licence, and what goes in them |
| `*/src/main/resources/META-INF/services/` | each module's services: its texts, core's readers, the program's `NoNetworkResolver` |
| `doccomparator-core/src/test/` | `docx/DocxReaderTest`, on documents `TestDocx` builds from the XML Word writes; `text/TextReaderTest`; `reader/DocumentReadersTest`; `report/`, the words of a comparison; `xlsx/`, on workbooks `TestXlsx` builds; `pdf/PdfReaderTest`, on PDFs `TestPdf` writes and encrypted ones `make_encrypted.py` made, and `PdfSamplesTest`; `compare/`: each step, tables, and `SamplesTest`; `i18n/I18nTest`; `testing/`, what the other modules' tests share (`I18nEnglishInTests`, `TextsCheck`) |
| `doccomparator-ui/src/test/` | `ui/LinesTest`, the view, drawn without a screen; `ComparatorPanelTest` and the rest of the view's |
| `doccomparator-app/src/test/` | `NoNetworkTest` (all three modules' classes and FlatLaf's), `NoNetworkResolverTest` (see [NO-NETWORK.md](NO-NETWORK.md)); the window's |
| `samples/` | the sample documents, and the scripts that write them (see "Samples") |
| `docs/` | the manual (`USING.md`), what keeps the program off the network (`NO-NETWORK.md`), and this page; in the distributions too |
| `examples/` | three programs using the libraries: comparing without a window, a format added, the view in a window of one's own; `ExamplesTest` runs the first two on the samples |
| `scripts/` | the scripts above, and `standard-widths.py` (the standard PDF fonts' widths, from their URW clones) and `annotate-screenshots.py` (the README's pictures: `screenshots/` with labels, into `screenshots/annotated/`; run it again after retaking one) and `social-preview.py` (`screenshots/social-preview.png`, the picture of a shared link, uploaded by hand in GitHub's settings) |
| `.github/workflows/` | `build.yml`, the build and the tests on every push; `release.yml`, the release on a tag `vX.Y` |

## Languages

Every text a user reads is in a `messages_<code>.properties` file of its module, one file per language — UTF-8, the
same keys in each: the comparison's in `doccomparator-core/…/i18n/texts/`, the view's in `doccomparator-ui/…/ui/texts/`,
the window's in `doccomparator-app/…/texts/`. Each module provides its own as a service (`I18nTexts`), which `I18n`
finds and speaks together; another jar adds its own the same way. A text's `{0}`, `{1}`… are replaced
by its arguments as they are (no `MessageFormat`: an apostrophe is written as it is). The classes are
`I18nLanguage` (the languages, French the default) and `I18n` (the texts of the language in use), in
`org.jtools.doccomparator.i18n`; `I18nLabels` (a part of the window's labels, set again when the language changes) and
`I18nLanguageBox` (the drop list), in `org.jtools.doccomparator.ui`. Each module's tests check its texts
(`TextsCheck`): the same keys in each language, none blank, none another module's; every key its sources name is
there, and every key there is named. Every test speaks English (`I18nEnglishInTests`, found by JUnit through core's
test resources, which the other modules' tests share).

To add a language: a constant in `I18nLanguage` with its ISO 639 code, and its file in each module,
`messages_<code>.properties`, with every key of the others (`TextsCheck` says which are missing); its name in itself
goes in core's (`language.<code>`).

## Samples

`samples/` holds three documents to try the program on, written by `samples/make_samples.py` (Python's standard library;
run it again after a change: it writes the same files), two workbooks, written by `samples/make_workbooks.py`, and
two PDFs, printed from the procedure's two revisions by `samples/make_pdfs.py` (both through LibreOffice, so that
they are an office suite's own):

| Document | What it is |
|---|---|
| `procedure-revA.docx` | the reference: a maintenance procedure, revision A, with page breaks, and Word's record of its pages |
| `procedure-revB.docx` | its next version: its figure redrawn, paragraphs added, sentences changed, two sections swapped, a table row added, formatting and heading levels changed, a paragraph indented, the table's header row shaded and taller, a cell's border, blanks added, tracked changes, another footer and template |
| `training-handbook.docx` | another document, on another template, with other headings and styles, that copied paragraphs from revision A, in another order, and changed pieces of them |
| `budget-revA.xlsx` | a workshop budget: a merged title, a shaded header, costs, their shares as formulas, order dates, a total, and a second sheet of planning steps |
| `budget-revB.xlsx` | its next version: a cost changed, a row inserted, the total by another formula with the same result, the header shaded otherwise, the total in italics, wider columns, two steps swapped |
| `procedure-revA.pdf` | `procedure-revA.docx` printed to PDF |
| `procedure-revB.pdf` | `procedure-revB.docx` printed to PDF: the same changes to find, its pages laid out again |

The scripts say what each change is; `SamplesTest`, `WorkbookSamplesTest` and `PdfSamplesTest` check that the
comparison finds them.
