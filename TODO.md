# TODO

## Later consideration

- [ ] Richer REPL UX in Rex terminal panes — `nrepl-repl` is plain JLine3; explore what Rex panes can offer (e.g. side panes for results/docs, block metadata, opening a REPL pane via `rex split` from the CLI)
- [ ] Kitty graphics protocol output — render images/charts/rich values inline in `nrepl-repl` / `eval` output on terminals that support it
- [ ] Tab completion for browser targets — nrepl-proxy rejects `completions` (`::unknown-op`); needs proxy forwarding + Scittle-side support in bb-mcp-server, or a client-side fallback
