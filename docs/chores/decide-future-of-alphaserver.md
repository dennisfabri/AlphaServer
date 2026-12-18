# Decide whether AlphaServer stays

## Finding

AlphaServer is a second implementation of the timekeeping connection that alphatimer has replaced: alphatimer reads
AlphaServer's XStream output (`LegacySerialization`) and has ported its `FileReader` (`AresResultFile`). AlphaServer has
33 classes, no tests and 121 `printStackTrace`/`System.out` calls (`MessageReader.process1stMessage` prints every
message). `alphaserver-api` is described in `AGENTS.md` as used by `jauswertung-io`, but JAuswertung imports exactly one
class from `de.dm.*` (`JCollector`, in `Launcher`). `JCollector.main` installs `FileChooserJFX` on every OS instead of
`PlatformFileChooser.initialize()`. Its dependency on `jutils-print` brings in the global print state for a handful of
utility classes.

Found by the architecture review of 2026-12-18.

## Decide

- **Freeze and retire:** record it in `AGENTS.md`, fix only
  [raw-data-backup-relative-path.md](../issues/raw-data-backup-relative-path.md), drop `alphaserver-api` from
  JAuswertung's `dependencyManagement`, and remove AlphaServer from the installer once alphatimer covers all events.
- **Keep:** characterization tests for `MessageReader` from hand-made fixtures before any other change, use
  `PlatformFileChooser`, reduce the dependency to jutils-swing/common, and correct `AGENTS.md`.
