#!/bin/bash
# Starts the real game client with the mod, under a virtual screen with software OpenGL, and waits
# for the mod to carve the clouds. The game reads its cloud map while it starts, so the line comes
# without opening a world.
#
#     tools/smoke_client.sh <log file> [seconds to wait, default 1200]
#
# Passes only if the client logged "Scarier Skies: carved N faces into the clouds" with N > 0, was
# still running SETTLE seconds later, and logged no crash. Then stops the client by the process
# group it was started in (never by matching a command line).
set -u

LINE_RE='Scarier Skies: carved ([0-9]+) faces into the clouds'
SETTLE=30
log="${1:?Give a log file}"
limit="${2:-1200}"

: > "$log"
# setsid puts the client and everything it starts (xvfb-run, Xvfb, Gradle, the game) in a new
# process group whose id is this PID, so the whole group can be stopped by that number.
LIBGL_ALWAYS_SOFTWARE=1 setsid xvfb-run -a -s '-screen 0 1280x720x24' \
    ./gradlew --no-daemon runClient > "$log" 2>&1 < /dev/null &
pid=$!
echo "Started the client in process group $pid"

stop() {
    if kill -0 "$pid" 2>/dev/null; then
        kill -TERM -- "-$pid" 2>/dev/null
        for _ in $(seq 30); do
            kill -0 "$pid" 2>/dev/null || break
            sleep 1
        done
        kill -KILL -- "-$pid" 2>/dev/null
    fi
    wait "$pid" 2>/dev/null
}

found=""
start=$(date +%s)
while :; do
    if grep -qE "$LINE_RE" "$log"; then
        found=$(grep -oE "$LINE_RE" "$log" | head -n 1)
        break
    fi
    if ! kill -0 "$pid" 2>/dev/null; then
        break
    fi
    # With no way to draw, the game logs both failures and then waits, so don't wait with it.
    if grep -qF 'Failed to create backend OpenGL' "$log" && grep -qF 'Failed to create backend Vulkan' "$log"; then
        echo "::error title=Client start::The game could make neither an OpenGL nor a Vulkan backend"
        break
    fi
    if [ $(( $(date +%s) - start )) -ge "$limit" ]; then
        echo "::error title=Client start::No carving line after ${limit}s"
        break
    fi
    sleep 5
done
echo "Waited $(( $(date +%s) - start ))s"

alive_after=0
if [ -n "$found" ]; then
    echo "The client logged: $found"
    sleep "$SETTLE"
    kill -0 "$pid" 2>/dev/null && alive_after=1
fi
stop

# Which way the game drew: it tries OpenGL, then Vulkan.
grep -E 'Failed to create backend|BackendCreationException|Backend library' "$log" | head -n 6

fail=0
if [ ! -s "$log" ]; then
    echo "::error title=Client start::The client wrote no output"
    exit 1
fi
if [ -z "$found" ]; then
    echo "::error title=Client start::The client never logged 'Scarier Skies: carved N faces into the clouds'"
    fail=1
else
    n=$(echo "$found" | grep -oE '[0-9]+')
    if [ "$n" -le 0 ]; then
        echo "::error title=Client start::The client carved $n faces: expected more than 0"
        fail=1
    fi
    if [ "$alive_after" -ne 1 ]; then
        echo "::error title=Client start::The client wasn't running ${SETTLE}s after carving"
        fail=1
    fi
fi
for crash in 'Minecraft Crash Report' 'Game crashed' 'Scarier Skies: left the clouds as they are' 'MixinApplyError' 'InvalidInjectionException'; do
    if grep -qF "$crash" "$log"; then
        echo "::error title=Client start::The client log has '$crash': $(grep -F "$crash" "$log" | head -n 1)"
        fail=1
    fi
done
[ "$fail" -eq 0 ] && echo "The client started, carved the clouds and kept running."
exit $fail
