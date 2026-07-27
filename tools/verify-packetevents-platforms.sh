#!/usr/bin/env bash
set -euo pipefail

readonly PACKETEVENTS_VERSION="${PACKETEVENTS_VERSION:-2.13.0}"
readonly PLATFORMS=(spigot velocity bungeecord sponge fabric)

for platform in "${PLATFORMS[@]}"; do
    mvn -B -ntp dependency:get \
        -Dartifact="com.github.retrooper:packetevents-${platform}:${PACKETEVENTS_VERSION}" \
        -Dtransitive=false
done

echo "Verified PacketEvents ${PACKETEVENTS_VERSION} host artifacts: ${PLATFORMS[*]}"
