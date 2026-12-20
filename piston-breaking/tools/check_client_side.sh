#!/bin/bash
# Checks that the mod's client side (the expander preview, EXPANDERS.md D4) loads on the client and
# stays off the dedicated server.
#
#     tools/check_client_side.sh <client data run log> <game test server log>
#
# The client data run ("gradlew runData") starts the game as a client without a window: the
# loader builds the client-only @Mod class, which logs CLIENT_LINE. The game test server is a
# dedicated server, which must never build it: if it did, the line would be in its log (or the
# server would have crashed on the client classes, failing the game tests).
set -u

CLIENT_LINE='Piston Breaking client: the expander preview is listening'
client_log="${1:?Give the client data run log}"
server_log="${2:?Give the game test server log}"
fail=0

if [ ! -s "$client_log" ]; then
    echo "::error title=Client side::There is no client output in $client_log"
    exit 1
fi
if [ ! -s "$server_log" ]; then
    echo "::error title=Client side::There is no server output in $server_log"
    exit 1
fi
# Proof that each log is the one meant: the client run loaded the mod, the server ran the mod's tests.
if ! grep -qE 'pistonbreaking' "$client_log"; then
    echo "::error title=Client side::$client_log never mentions pistonbreaking: the mod wasn't loaded"
    fail=1
fi
if ! grep -qE 'Registered [0-9]+ game tests' "$server_log"; then
    echo "::error title=Client side::$server_log has no 'Registered N game tests': not the game test server's log"
    fail=1
fi

if grep -qF "$CLIENT_LINE" "$client_log"; then
    echo "The client loaded the preview: $(grep -F "$CLIENT_LINE" "$client_log" | head -n 1)"
else
    echo "::error title=Client side::The client never loaded the expander preview (no '$CLIENT_LINE')"
    fail=1
fi
if grep -qF "$CLIENT_LINE" "$server_log"; then
    echo "::error title=Client side::The dedicated server loaded the client side: $(grep -F "$CLIENT_LINE" "$server_log" | head -n 1)"
    fail=1
else
    echo "The dedicated server didn't load the client side."
fi
exit $fail
