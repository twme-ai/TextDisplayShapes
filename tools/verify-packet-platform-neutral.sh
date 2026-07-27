#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
PACKET_JAR=${1:-"$ROOT_DIR/packet/target/textdisplayshape-packet-4.0.0.jar"}

if [[ ! -f "$PACKET_JAR" ]]; then
    echo "Packet artifact not found: $PACKET_JAR" >&2
    exit 1
fi

FORBIDDEN='org/bukkit|io/papermc|packetevents/(spigot|velocity|bungeecord|sponge|fabric)'
if jar tf "$PACKET_JAR" | grep -Eq "$FORBIDDEN"; then
    echo "Packet artifact contains platform implementation classes" >&2
    jar tf "$PACKET_JAR" | grep -E "$FORBIDDEN" >&2
    exit 1
fi

if jdeps --multi-release 17 --ignore-missing-deps -q -recursive "$PACKET_JAR" 2>&1 \
        | grep -Eq 'org\.bukkit|io\.papermc|packetevents\.(spigot|velocity|bungeecord|sponge|fabric)'; then
    echo "Packet artifact references a platform-specific API" >&2
    exit 1
fi

if grep -R -E 'org\.bukkit|io\.papermc|SpigotConversionUtil' \
        "$ROOT_DIR/packet/src/main/java" >/dev/null; then
    echo "Packet sources reference a server-platform API" >&2
    exit 1
fi

echo "Verified platform-neutral packet artifact: $PACKET_JAR"
