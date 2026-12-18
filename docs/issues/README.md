# Issues

Open findings from code work: defects and risks in the current code. Each issue is a self-contained file listed in the
table below; once it is fixed and verified, delete its file and its row here — the commit that fixes it is the record.
Keep this README with its table even when no issues are open.

Every row has a severity and a size; keep the table ordered by severity (High, Medium, Low), then by size (S, M, L).

- **Severity:** High = data or settings are lost, or a function cannot be used; Medium = wrong behaviour that users notice
  or that has a workaround; Low = cosmetic or only a risk for future changes.
- **Size:** S = a local change of a few lines with a test; M = several classes or a migration; L = spread over many
  modules or needs a design decision.

| Issue | Severity | Size | Summary |
| --- | --- | --- | --- |
| [The raw-data backup is written to a relative path](raw-data-backup-relative-path.md) | High | S | `Collector` creates the home data folder but writes to `data/` in the working directory; failures are only printed |
| [Stopping the HTTP server connects to the wrong port](http-server-cancel-wrong-port.md) | Low | S | `HttpServerThread.cancel()` connects to port 80, so the accept loop of another port never ends |
| [JCollector.run() swallows every start failure](collector-start-fails-silently.md) | Low | S | An empty `catch (Exception)` hides why AlphaServer did not start from JAuswertung |
