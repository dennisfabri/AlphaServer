# The raw-data backup is written to a relative path

## Problem

`Collector` (`alphaserver-server`, `de.dm.collector.Collector`) creates `~/.JAuswertungHome/AlphaServer/Data`
(line 31) but writes the backup zips with `new FileOutputStream("data/" + name + ...)` (line 60), relative to the
working directory, and `close()` creates `data` there (line 79). An `IOException` is only printed (lines 36, 83), every
second, while the buffer keeps growing. If the program runs in a directory without a writable `data/` (a read-only
install directory, for example), the recording that is the safety net of a timing session is not written, and nobody is
told.

Found by the architecture review of 2026-12-18.

## Proposal

Write into the home directory that is already created, and show a failed write in the window.

## Acceptance criteria

- The backup lands in `~/.JAuswertungHome/AlphaServer/Data` whatever the working directory is.
- A failing write is shown to the user.
