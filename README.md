# bb-nrepl-cli

A small [babashka](https://babashka.org) client and CLI for talking to nREPL servers
directly over bencode — built for scripting and AI-agent use, with clean EDN output
and proper exit codes.

Extracted (with history) from [bb-mcp-server](https://github.com/franks42/bb-mcp-server),
where it was `bb nrepl-direct`.

## What's in here

| Namespace | Purpose |
|---|---|
| `bb-nrepl-cli.client` | Stateless bencode nREPL client library (`eval!`, `load-local-file!`, `describe`, …). No dependencies beyond babashka. |
| `bb-nrepl-cli.main` | The `nrepl-direct` CLI: `eval`, `load-file`, `load-local-file`, `load-local-js-file`, `list`, `describe`. |
| `bb-nrepl-cli.repl` | `nrepl-repl`: interactive JLine REPL with history and completion. |

## Install / run

```bash
# As standalone commands (bbin installs one command per install)
bbin install io.github.franks42/bb-nrepl-cli
bbin install io.github.franks42/bb-nrepl-cli --as nrepl-repl --main-opts '["-m" "bb-nrepl-cli.repl"]'
nrepl-direct eval '(+ 1 2)' --port 7888 --output edn

# Or from a checkout, as bb tasks
bb nrepl-direct eval '(+ 1 2)' --port 7888 --output edn
bb nrepl-repl --port 7888
```

As a library, add a git dep and require `bb-nrepl-cli.client`:

```clojure
{:deps {io.github.franks42/bb-nrepl-cli {:git/sha "<sha>"}}}
```

Requirements: babashka; `nrepl-repl` needs a JLine-capable babashka (tested with 1.13.230).

## Documentation

- [User guide](docs/bb-nrepl-direct-user-guide.md) — commands, output modes, port discovery, browser/Scittle targets
- [Shell `!` escaping notes](docs/exclamation-escaping.md)

## Port discovery and browser targets

`--nickname NAME` / `-t NAME` read ports from `.ports/NAME.json` (the format written by
bb-mcp-server). `-t server/browser-1` and `list` use protocol extensions understood by
bb-mcp-server's nrepl-proxy, for evaluating inside connected Scittle browsers. Plain
`--port` works against any nREPL server.

## Tests

```bash
bb test   # starts a temporary `bb --nrepl-server 0`, runs unit + integration tests
```

## License

EPL-2.0, same as bb-mcp-server.
