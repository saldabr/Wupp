#!/usr/bin/env bash
set -euo pipefail

: "${WUPP_GATEWAY_TOKEN:?Defina WUPP_GATEWAY_TOKEN antes de iniciar}"
export PORT="${PORT:-8787}"
export BIND="${BIND:-0.0.0.0}"
export CLAUDE_WORKDIR="${CLAUDE_WORKDIR:-$HOME}"

command -v claude >/dev/null || { echo 'Claude Code não foi encontrado no PATH.' >&2; exit 1; }
claude --version
exec node server.mjs
