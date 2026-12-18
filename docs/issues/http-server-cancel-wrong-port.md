# Stopping the HTTP server connects to the wrong port

## Problem

`HttpServerThread.cancel()` (`alphaserver-server`, `de.dm.collector.http`) wakes the accept loop by connecting to
`http://127.0.0.1/index.html`, which is port 80, not the port the server listens on; failures are ignored. With any
other port the loop does not wake and the thread keeps running. The server also starts one thread per request, throttled
by `Thread.activeCount()`.

Found by the architecture review of 2026-12-18.

## Proposal

Close the `ServerSocket` in `cancel()` so `accept()` ends, instead of connecting to it.

## Acceptance criteria

- `cancel()` ends the server thread on a non-default port (test).
