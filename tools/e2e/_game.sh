#!/bin/bash
# Shared helpers for the e2e runners. Source it: . "$(dirname "$0")/_game.sh"
cd "$(dirname "${BASH_SOURCE[0]}")/../.." || exit 1
stop_game() {
  powershell -c "Get-CimInstance Win32_Process -Filter \"name='java.exe'\" | Where-Object { \$_.CommandLine -like '*Youkai-Homecoming*' -and \$_.CommandLine -match 'Knot|fabric' } | ForEach-Object { Stop-Process -Id \$_.ProcessId -Force }" 2>/dev/null
}
# wait_log <logfile> <seconds> : waits for the MCP HTTP server (or a build failure)
wait_started() {
  local log=$1 tries=$(( $2 / 4 ))
  for _ in $(seq 1 "$tries"); do
    grep -q 'HTTP MCP Server started\|BUILD FAILED\|FAILURE:\|Could not execute entrypoint\|Exception in server tick\|Crash report saved' "$log" && break
    sleep 4
  done
  grep -q 'HTTP MCP Server started' "$log"
}
