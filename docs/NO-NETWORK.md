# No network

What the program does not do, and the checks that keep it so: for a security team, or anyone curious.

The program opens a window in its own process, and that is all: no server, no port, not even on `127.0.0.1`; no update
check, no browser, no mail client, no other program started.

**No name lookup either, not even the JDK's own.** On Linux, Swing's fonts look up the machine's name the first time
text is drawn, to name their cache file in `~/.java/fonts/`: a DNS query, which the search domain may carry beyond the
machine. `NoNetworkResolver` takes the place of Java's name service (through
`META-INF/services/java.net.spi.InetAddressResolverProvider`) and answers every lookup as an unknown host, which the JDK
expects: the font cache is then named after `localhost`. It covers every lookup Java would make, whoever makes it.

**A document cannot make it reach the network either.** XML can name a DTD or an entity elsewhere, which a parser
fetches unless told not to: `XmlCursor`, the program's only XML parser, supports no DTD, no external entity, no
protocol to fetch them with, and refuses a part that has a DOCTYPE, which Word never writes. The links a document
holds — the template it is attached to, often on a network share, a linked picture, a hyperlink — are read as text
and never followed: a picture whose relationship points outside the document, whether linked or said to be embedded,
is shown as a frame saying so, never fetched.

**Pictures are decoded as untrusted.** A document's pictures are decoded by the JDK's ImageIO, its size read first: one
saying it has more than 100 million pixels is not decoded, nor one the memory there is cannot hold; the others at most 1000 pixels on their longer side, a line
in so many skipped, whatever they hold; one larger than 32 MiB is not kept; an image used again is read and kept once; those of documents no longer shown
are let go. ImageIO's cache, which it keeps on disk in
the temporary directory unless told not to, is turned off as the program starts: decoding writes nothing.

Two checks run with every build, so a change that breaks the rule does not build:

- **`NoNetworkTest`** reads every compiled class of the program, in its three modules, and fails on any name of what the JDK reaches the network
  with: the packages `java.net`, `javax.net`, `jdk.net`, `sun.net`, `com.sun.net`, `java.rmi`, `javax.rmi`,
  `javax.naming` and `javax.management.remote`; `java.awt.Desktop`, whose `browse()` and `mail()` start other programs
  that do; `ProcessBuilder` and `Runtime.exec`, since another program would do what this one may not; the JDK's XML
  parsers' factories, as above, but in `XmlCursor`. It reads the
  class files, not the sources, so that a fully qualified name, a method reference or a class named for reflection is
  seen as well as an import. A second test checks that it does find each of these. The exemptions are two, each limited
  to what it names: `NoNetworkResolver` names the resolver types it implements, `XmlCursor` makes its parser.
- **The enforcer rule of `pom.xml`** fails the build when a library would ship with the program, but one, by name and
  version: **FlatLaf** (3.7.2, Apache License 2.0), the window's looks, a decision taken knowingly. Its classes are in
  `doccomparator.jar`, and `NoNetworkTest` reads every one of them, at each build, as it reads the program's, with two
  allowances, each the narrowest found to hold: java.net's `URL` and `URI` (FlatLaf reads its themes and fonts from
  its own jar by the addresses `Class.getResource` gives; no socket, no connection, no name looked up), and loading
  native code in its two classes that do it. FlatLaf is told to load none (`flatlaf.useNativeLibrary=false`, as the
  program starts), and none is shipped: its native libraries, which it would unpack in a temporary directory for the
  system's window decorations, are left out of the jar. Another version of it, or another library, is another decision:
  it does not build until `pom.xml` names it, and it does not pass until the test has read it.

What stays outside these checks:

- **The runtime.** The bundled Java runtime holds the JDK's networking code like any other; nothing in the program calls it.
  Traced on Linux (`strace`, 2026-11-04, reading, comparing and drawing the samples): no connection, no address bound,
  no packet. What the trace does show, all on the machine itself:
  - three sockets the runtime opens and closes as its networking library loads, to learn whether IPv6 is there — never
    bound, never connected, nothing sent. The library loads as soon as the JDK reads a font file, through file channels
    whose code loads it: in any Java program that draws text, whatever its fonts (tried: with fonts shipped in the JRE
    and a font configuration of our own, the probe is still there), and no option avoids it. On Windows the same
    library is likely to do the same (not traced);
  - a font cache, `~/.java/fonts/<version>/`, written once by the JDK's Linux font code, the only file written outside
    the program's folder. Naming it, that code asks for the machine's name: `NoNetworkResolver` answers, nothing is
    looked up. Shipping fonts of our own would avoid the cache, for some megabytes, and at the price of the system's
    fonts (a document in a script they lack would show empty boxes): not done;
  - the C library asking the local name service cache (`/var/run/nscd/socket`) for the user's name.

  The program's own settings — its look, its language, its ribbon, the paths of the documents last opened on each
  side — are kept beside it, in its folder (`doccomparator.properties`), when they are changed, and nowhere else.

  The JVM's performance counters are kept in memory (`-XX:-UsePerfData` in every launcher), not in a file of `/tmp` or
  `%TEMP%`.
  Every launcher also asks for Java 25's compact object headers (`-XX:+UseCompactObjectHeaders`): smaller objects,
  about a tenth less memory for a comparison.
- **What runs on Windows.** `doccomparator.bat` starts the program with the bundled `javaw.exe`, signed by the Eclipse
  Foundation, without a console: no executable of ours, unsigned, that a security policy (AppLocker, an antivirus'
  heuristics) might refuse. `DocComparator.exe`, the same without a script, is not signed; signing it takes a
  code-signing certificate, the company's own. Should its `jre\` folder be removed, it falls back to a message offering
  Java's download page; it stays out of the way while the distribution is whole.
- **The system.** Windows may check a program downloaded from the internet (SmartScreen) the first time it is opened;
  a distribution copied by other means is not marked so. The file dialog of *Open left…* and *Open right…* lists the drives
  the system has mapped, and reads those it is shown, network ones included: dropping the files on the window, or
  giving them at the start, opens no dialog at all. And a document chosen on a network drive
  is read over the network, by the system: the program reads only the files it is given.

The **build**, not the program, uses the network: `scripts/setup.sh` downloads the externals, and the first Maven build
downloads its plugins into `~/.m2`. After that, `mvn -o` builds offline.
