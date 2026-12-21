#!/bin/bash
# Checks that a dedicated server with the mod in it builds nothing from it.
#
#     tools/check_server_side.sh <client log> <server data run log>
#
# The client log (tools/smoke_client.sh) is the control: it must have the line the mod's class
# logs when it is built (ScarierSkies.CLIENT_LINE), which shows the line is spelled right here. The
# server data run ("gradlew runServerData") starts the dedicated server's side of the game with the
# mod: it must find the mod, and must never build its class or carve anything.
set -u

CLIENT_LINE='Scarier Skies: watching the clouds'
CARVE_LINE='Scarier Skies: carved'
client_log="${1:?Give the client log}"
server_log="${2:?Give the server data run log}"
fail=0

for f in "$client_log" "$server_log"; do
    if [ ! -s "$f" ]; then
        echo "::error title=Server side::There is no output in $f"
        exit 1
    fi
done
if grep -qF "$CLIENT_LINE" "$client_log"; then
    echo "Control: the client built the mod: $(grep -F "$CLIENT_LINE" "$client_log" | head -n 1)"
else
    echo "::error title=Server side::The client log hasn't '$CLIENT_LINE', so its absence on the server proves nothing"
    fail=1
fi
if ! grep -qF 'scarierskies' "$server_log"; then
    echo "::error title=Server side::$server_log never mentions scarierskies: the mod wasn't there"
    fail=1
fi
if ! grep -qiE 'dedicated_server|DEDICATED_SERVER|serverdata' "$server_log"; then
    echo "::error title=Server side::$server_log doesn't say it is the dedicated server's side"
    fail=1
fi
for line in "$CLIENT_LINE" "$CARVE_LINE"; do
    if grep -qF "$line" "$server_log"; then
        echo "::error title=Server side::The dedicated server side logged '$line'"
        fail=1
    fi
done
if grep -E 'CloudRenderer' "$server_log" | grep -qiE 'error|not found|exception'; then
    echo "::error title=Server side::The server tried to apply the cloud mixin: $(grep -E 'CloudRenderer' "$server_log" | head -n 1)"
    fail=1
fi
[ "$fail" -eq 0 ] && echo "The dedicated server side found the mod and built nothing from it."
exit $fail
