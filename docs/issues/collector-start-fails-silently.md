# JCollector.run() swallows every start failure

## Problem

`JCollector.run()` (`alphaserver-server`, line 193) calls `main(null)` inside `catch (Exception ex) {}`. JAuswertung
starts AlphaServer this way (`Launcher -as`), so a serial port in use, a missing port or any other failure at start
ends without a message.

Found by the architecture review of 2026-12-18.

## Proposal

Log the exception and tell the user (or let it propagate to the launcher).

## Acceptance criteria

- A failing start is logged and visible to the user.
