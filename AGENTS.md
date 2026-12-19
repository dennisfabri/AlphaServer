# AGENTS Guide

**Deprecated:** AlphaServer is replaced by AlphaTiming (`../alphatimer`). Change it only where JAuswertung needs it until
it is removed; findings in its code are not tracked and not reviewed.

AlphaServer reads data from Omega timekeeping devices (Ares) at swimming events and passes it on. It is a Maven
multi-module project (Java 25, root `pom.xml`, groupId `de.dennisfabri.alphaserver`). The workspace guide
(`../AGENTS.md`) describes how it relates to the other projects.

## Modules

| Module | Purpose |
| --- | --- |
| `alphaserver-api` | Data types and events for the Ares protocol (`de.dm.ares.data`, `.data.util`, `.data.event`). Used by `jauswertung-io`. |
| `alphaserver-server` | The collector application: serial communication (`de.dm.comm`), message reading and data sending (`de.dm.collector`, `.http`), file replay (`de.dm.ares.file`). Used by `jauswertung-plugins-input` and bundled into JAuswertung's installer. Depends on `alphaserver-api` and `jutils-print`. |

- Both modules are consumed by JAuswertung: do not rename, move or remove public classes without searching
  `../JAuswertung-Project` for their use, and prefer adding over changing. A breaking change needs a matching commit there (one commit per repository, see the workspace guide).
- `alphaserver-api` must not depend on the server module.

## Entry Points and Running

- Main classes in `alphaserver-server`: `de.dm.collector.JCollector` (GUI), `CollectorCmd` (command line),
  `FileCollector` / `FileCollectorCmd` (replay a recorded file instead of a serial port).
- Start scripts: `alphaserver-server/src/main/files/alphaserver.sh` / `alphaserver-cmd.sh` (serial ports are set
  there via `gnu.io.rxtx.SerialPorts`; serial access uses nrjavaserial).
- `data/` (not tracked by Git) holds recorded `.serial` files of real events; use them with the file collector for
  manual testing instead of hardware. They contain event data: do not commit them or paste their content elsewhere.

## Validation and Robustness

- The device and the network are untrusted input: every message read from the serial port or a file is validated at the
  reader (`MessageReader`) and invalid data is reported or rejected, never passed on. The server runs unattended
  at events, so a bad message must not stop the collector.
- Threads: serial reading, file replay and sending run off the UI thread. Swing components are only accessed on the EDT.

## Exceptions and Logging

- Throw specific exceptions named after the concept and the problem rather than generic `RuntimeException`.
- Do not swallow exceptions or end with `printStackTrace()`; handle the failure — and tell the operator when a
  connection or device problem stops data from flowing — or propagate it.
- Log with SLF4J (`private static final Logger log = LoggerFactory.getLogger(…)`; `logger` in `JCollector`, whose `log`
  is the text pane). Inside JAuswertung its Logback configuration applies; standalone, `alphaserver-server` brings
  Logback (optional, so it does not reach JAuswertung) and logs to the console with Logback's default configuration.
- `System.out`/`System.err` and `printStackTrace()` remain only in the command-line tools (`CollectorCmd`,
  `FileCollectorCmd`, `FileCollector`, `DataSender`), where the console output is their result. Do not add them elsewhere.
- Do not log complete event data (names, clubs, results); log message types, counts and ids instead.

## Build, Test, Run

- Compile check: `mvn clean compile -DskipTests`; full build with tests: `mvn clean verify`. When finishing a branch,
  a call to `mvn verify` is required.
- JAuswertung resolves this project only through `~/.m2`: install with `mvn clean install` (or `../build-dependencies.sh`)
  after every change it relies on. The version is shared with `jutils-legacy` (`alphaserver.version` in JAuswertung).
- Single module / class: `mvn -pl <module> -am test` / `-Dtest=ClassName` (add
  `-Dsurefire.failIfNoSpecifiedTests=false` when `-am` pulls in modules without that test).
- Version updates: `versions-maven-plugin` with `version-rules.xml`.

## Tests

- JUnit 6 (Jupiter) is configured; there are no tests yet. New code comes with tests, named `*Test`. Parsing and
  protocol handling belong in plain classes that run without hardware or a display; use recorded data from `data/` only
  for manual checks, and small hand-made fixtures under `src/test/resources` for tests.

## Coding Standards

- **Comments**: do not write a comment unless it provides benefit on its own — standing alone, with no other context,
  it must tell the reader something they could not already get from the code around it (names, types, structure, a
  nearby signature). A comment that restates what the code does, restates a parameter's name/type/default in prose, or
  explains something inferable in a few seconds of reading does not clear this bar — do not write it. The only comments
  that clear it: a hidden constraint, a subtle invariant, or a workaround for a specific bug that isn't obvious from the
  code itself. When in doubt, don't add the comment. This is a hard rule, not a default that yields to convenience or to
  matching a file's existing style — a comment already present in a file is not evidence it belongs there. Whenever you
  touch a file or area of code, also remove any existing comment in that area that fails this test; do not leave it in
  place because it predates this rule or because removing it feels out of scope.
- **PTDD (Predictive TDD)**: follow Red-Green-Refactor, but make two predictions explicit. Before writing a test, state
  precisely what the code should do and how you'll observe it (e.g. Given-When-Then). Before running a newly written or
  adjusted test, predict exactly how it will fail; if the actual failure differs, or the test passes unexpectedly, stop
  and investigate before writing any implementation — the mismatch means a wrong assumption, a broken test setup, or a
  missing dependency. Once the failure matches the prediction, implement the minimal change that turns it green, then
  tighten assertions in small increments across further red-green cycles. Source: https://ted.dev/tag/ptdd/.
- **Working approach**: keep changes localized to the requested feature or defect — no unrelated refactorings in the
  same change. Follow the dominant pattern already present in the code being touched. Preserve public APIs used by
  other modules or sibling projects unless the task explicitly requires changing them. When in doubt, make the
  smallest change that satisfies the requirement.
- **Language**: code, identifiers and documentation are English here; JAuswertung's German domain vocabulary does not
  belong in this project.

## Git Workflow

- While developing a feature, work on a feature branch and stay on it until the feature is finished. Do not merge into
  `main` in between, not even to hand a library change to another project early; build and install from the branch
  instead (`mvn install`).
- Start a branch before the first commit when `main` is checked out. Follow-up work goes on the branch that is checked
  out; do not create further branches unasked.
- Merge into `main` only when the feature is finished and the user asks for it, with a real merge commit
  (`git merge --no-ff`), never a fast-forward.
- **Commit messages**: write them in German, matching the existing history. The body is a brief bullet list of at most
  3–4 one-line bullets. Focus on intention — why the change was made and what behavior it affects — not mechanics
  visible in the diff. Don't mention tests that accompany a code change; do state it when a commit only adds or changes
  tests.

