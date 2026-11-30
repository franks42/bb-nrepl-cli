# Handoff: verify browser routing on branch `eval-timeout-interrupt`

**For:** Claude Code on Frank's Mac
**From:** a Claude session in a cloud sandbox (no browser, no Scittle, so it couldn't test this)
**Repo:** `franks42/bb-nrepl-cli`, local clone at `~/Development/bb-nrepl-cli`
**Status of this file:** temporary. Delete it in the final commit before the branch is merged.

## Background

`bb-nrepl-cli` is the `bb nrepl-direct` CLI and client, extracted (with history) from
`franks42/bb-mcp-server`. Branch `eval-timeout-interrupt` fixes three bugs in
`src/bb_nrepl_cli/client.clj`:

1. **`--timeout` is now enforced** with a socket read timeout. Before, a silent eval blocked the client indefinitely.
2. **A timed-out eval now gets an nREPL `interrupt`**, sent over a fresh connection. The outcome is reported under `:interrupt` in the result.
3. **`clone-session` used to always return `nil`**, because `merge-responses` dropped `:new-session`.

**Why this check is needed:** because of bug 3, every eval used to be sent with **no `:session`**.
Now every eval carries a real cloned session id. Through bb-mcp-server's
**nrepl-proxy** (browser targets, `-t server/browser-N`), the "eval with a session"
code path has never been exercised by this CLI. The proxy has its own session
handling (`modules/nrepl-proxy-server/src/nrepl_proxy_server/session.clj`,
`switch-to-browser!`), so browser routing might behave differently now.

All of this was verified in the sandbox against a plain `bb nrepl-server`:
`bb test` gives 19 tests, 92 assertions, 0 failures. Nothing involving the browser was tested.

## Setup

1. Get the branch and run the tests:
   ```bash
   cd ~/Development/bb-nrepl-cli
   git fetch origin && git checkout eval-timeout-interrupt && git pull
   bb test        # expect: 19 tests, 92 assertions, 0 failures
   ```
2. Find Frank's local bb-mcp-server checkout. It's probably `~/Development/bb-mcp-server`; ask if it isn't there.
   Make sure it's up to date with its `main`, and don't modify it.
3. Start the demo Scittle environment **from the bb-mcp-server directory**:
   ```bash
   bb dev:demo-scittle start      # nickname demo-scittle, opens http://localhost:8191
   ```
   Wait until the page shows "Connected as browser-N" and note N (usually 1).
   If no browser opens or connects, ask Frank to open the URL.
4. Define the two CLIs. Run both **from the bb-mcp-server directory**, because `-t` reads
   `.ports/<nickname>.json` relative to the current directory:
   ```bash
   OLD="bb nrepl-direct"                                                   # bb-mcp-server's built-in copy (baseline)
   NEW="bb --config $HOME/Development/bb-nrepl-cli/bb.edn nrepl-direct"   # the branch
   T=demo-scittle/browser-1                                                # adjust browser-N
   ```

## Test matrix

Run each command with `$OLD` and with `$NEW`. Record stdout, stderr and the exit code (`echo $?`).
Apart from the differences listed below, the outputs should be identical.

| # | Command (append to `$OLD` / `$NEW`) | Expect |
|---|---|---|
| 1 | `list -t demo-scittle` | Table that includes browser-N |
| 2 | `eval '(+ 1 2)' -t $T --output edn` | `3`, exit 0 |
| 3 | `eval '(.-title js/document)' -t $T --output edn` | Page title string, exit 0 |
| 4 | `eval '(do (println "dbg") 42)' -t $T --output edn --stdout2stderr` | stderr `dbg`, stdout `42` |
| 5 | `eval '(throw (js/Error. "boom"))' -t $T --output edn` | Error map, exit 1 |
| 6 | `load-local-file demo/scittle-app/demo_app.cljs -t $T --output edn` | Loads without error; the demo app is visible in the page |
| 7 | `eval '(def probe 41)' -t $T` then `eval '(inc probe)' -t $T --output edn` | `42`: defs persist across calls in the browser |
| 8 | `load-local-js-file /tmp/hello.mjs -t $T` with `/tmp/hello.mjs` containing `export const hi = () => "hi";` | Returns a module/promise, no error |
| 9 | `eval '(+ 1 2)' -t demo-scittle --output edn` (server, not browser) | `3`, exit 0 |
| 10 | **NEW only:** `eval '(+ 1 2)' -t $T --timeout 1 --output edn` | Probably `{:status "timeout" ... :interrupt {...}}`, exit 1. Record what `:interrupt` contains. Then re-run row 2: the browser connection must still work. |

Do **not** test a busy loop like `(loop [] (recur))` in the browser. It freezes the tab.

Expected differences between OLD and NEW:
- **Timeout result shape:** with NEW, timeouts can carry `:interrupt`. A different `:session` value in error maps is also fine.
- **Log lines:** OLD may print info log lines from `load-local-file`, because it logged through trove. NEW doesn't.

Also check the bb-mcp-server/proxy logs during the run for errors or warnings about
sessions (unknown session, session not found, routing to the wrong browser).

## Pass / fail

- **Pass:** rows 1–9 give the same results for OLD and NEW, row 10 times out cleanly and leaves the connection usable, and the proxy logs show no new session errors.
  Then commit "chore: remove HANDOFF.md" (delete this file) on the branch, push it, and tell Frank
  it's ready to merge. **Don't merge it yourself.** Frank merges.
- **Fail** (a row differs, the proxy complains, or the wrong browser answers): **don't change
  bb-mcp-server's proxy, and don't work around it in the client yet.** Write up exactly which row failed,
  the OLD and NEW output, and the relevant proxy log lines, and give that to Frank. The likely fix
  options, for Frank to choose from:
  - (a) Don't send `:session` when `:connection` (browser routing) is set.
  - (b) Make the proxy accept per-request sessions.

## Manual check for Frank (interactive, so Claude Code can't drive it)

```bash
cd <bb-mcp-server>
bb --config ~/Development/bb-nrepl-cli/bb.edn nrepl-repl -t demo-scittle/browser-1
```
Try a few evals, tab completion, and Ctrl-D to exit. `nrepl-repl` uses the same client, so it's affected by the session change too.

## Cleanup

`bb dev:demo-scittle stop` in bb-mcp-server.
