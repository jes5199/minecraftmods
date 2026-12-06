#!/bin/bash
# Reads the output of "gradlew runGameTestServer" and fails unless every registered game test ran
# and passed. The server's exit code alone can't tell "all passed" from "none were found".
#
#     tools/check_gametest_log.sh <log file>
set -u

log="${1:?Give the log file to check}"
if [ ! -s "$log" ]; then
    echo "::error title=Game tests::There is no game test output in $log"
    exit 1
fi

# "Registered 4 game tests" is logged by GameTests.java.
registered=$(grep -oE 'Registered [0-9]+ game tests' "$log" | tail -n 1 | grep -oE '[0-9]+')
# "========= 4 GAME TESTS COMPLETE IN 1.2 s ===" and "All 4 required tests passed :)" are the server's.
ran=$(grep -oE '[0-9]+ GAME TESTS COMPLETE' "$log" | tail -n 1 | grep -oE '^[0-9]+')
passed=$(grep -oE 'All [0-9]+ required tests passed' "$log" | tail -n 1 | grep -oE '[0-9]+')

echo "Game tests registered: ${registered:-none found}"
echo "Game tests run:        ${ran:-none found}"
echo "Game tests passed:     ${passed:-not all}"
grep -E 'required tests failed|^ *- |   - ' "$log" | grep -iE 'failed|luckyblockfight' | sed 's/^/  /'

if [ -z "${registered:-}" ] || [ "$registered" -eq 0 ]; then
    echo "::error title=Game tests::The mod registered no game tests"
    exit 1
fi
if [ -z "${ran:-}" ] || [ "$ran" -ne "$registered" ]; then
    echo "::error title=Game tests::$registered game tests are registered but ${ran:-0} ran"
    exit 1
fi
if [ -z "${passed:-}" ] || [ "$passed" -ne "$registered" ]; then
    echo "::error title=Game tests::$registered game tests ran but ${passed:-not all} passed"
    exit 1
fi
echo "All $registered game tests ran and passed."
