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

# "Registered 4 game tests" and "Game test luckyblockfight:name started" are logged by GameTests.java.
registered=$(grep -oE 'Registered [0-9]+ game tests' "$log" | tail -n 1 | grep -oE '[0-9]+')
started=$(grep -oE 'Game test luckyblockfight:[a-z0-9_/]+ started' "$log" | sort -u)
started_count=$(printf '%s' "$started" | grep -c .)
# "========= 5 GAME TESTS COMPLETE IN 1.2 s ===" and "All 5 required tests passed :)" are the
# server's. Its count is one higher than ours: vanilla's own minecraft:always_pass test runs too.
ran=$(grep -oE '[0-9]+ GAME TESTS COMPLETE' "$log" | tail -n 1 | grep -oE '^[0-9]+')
passed=$(grep -oE 'All [0-9]+ required tests passed' "$log" | tail -n 1 | grep -oE '[0-9]+')

echo "Game tests registered by the mod: ${registered:-none found}"
echo "Game tests of the mod's that started: $started_count"
printf '%s\n' "$started" | sed -n 's/^Game test \(.*\) started$/  \1/p'
echo "Game tests the server ran, vanilla's included: ${ran:-none found}"
echo "Game tests the server says passed: ${passed:-not all}"
# The server lists each failed test as "   - luckyblockfight:name: what went wrong".
grep -E 'required tests failed|   - [a-z0-9_]+:[a-z0-9_/]+' "$log" | sed 's/^/  /'

if [ -z "${registered:-}" ] || [ "$registered" -eq 0 ]; then
    echo "::error title=Game tests::The mod registered no game tests"
    exit 1
fi
if [ "$started_count" -ne "$registered" ]; then
    echo "::error title=Game tests::$registered game tests are registered but $started_count started"
    exit 1
fi
if [ -z "${ran:-}" ] || [ "$ran" -lt "$registered" ]; then
    echo "::error title=Game tests::$registered game tests are registered but the server ran ${ran:-none}"
    exit 1
fi
if [ -z "${passed:-}" ] || [ "$passed" -ne "$ran" ]; then
    echo "::error title=Game tests::The server ran $ran game tests and did not report that all of them passed"
    exit 1
fi
echo "All $registered of the mod's game tests ran and passed."
