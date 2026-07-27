package dev.twme.textdisplayshape.packet;

import io.github.twme.virtualentities.VirtualViewer;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

final class PacketViewers {
    record Resolution(VirtualViewer viewer, boolean replacement) {
    }

    private final PacketViewerResolver resolver;
    private final Set<UUID> configuredIds = new LinkedHashSet<>();
    private final Map<UUID, VirtualViewer> resolved = new LinkedHashMap<>();

    PacketViewers(PacketViewerResolver resolver) {
        this.resolver = Objects.requireNonNull(resolver, "resolver");
    }

    Optional<Resolution> add(UUID viewerId) {
        Objects.requireNonNull(viewerId, "viewerId");
        configuredIds.add(viewerId);
        Optional<VirtualViewer> viewer = Objects.requireNonNull(
                resolver.resolve(viewerId),
                "resolver result"
        );
        return viewer.map(value -> resolution(viewerId, value));
    }

    Resolution add(VirtualViewer viewer) {
        Objects.requireNonNull(viewer, "viewer");
        configuredIds.add(viewer.id());
        return resolution(viewer.id(), viewer);
    }

    void remove(UUID viewerId) {
        configuredIds.remove(Objects.requireNonNull(viewerId, "viewerId"));
        resolved.remove(viewerId);
    }

    Collection<VirtualViewer> resolveAll() {
        for (UUID viewerId : configuredIds) {
            if (!resolved.containsKey(viewerId)) {
                Optional<VirtualViewer> viewer = Objects.requireNonNull(
                        resolver.resolve(viewerId),
                        "resolver result"
                );
                viewer.ifPresent(value -> resolved.put(viewerId, value));
            }
        }
        return viewers();
    }

    Collection<VirtualViewer> viewers() {
        return List.copyOf(resolved.values());
    }

    Set<UUID> viewerIds() {
        return Set.copyOf(configuredIds);
    }

    private Resolution resolution(UUID viewerId, VirtualViewer viewer) {
        VirtualViewer previous = resolved.put(viewerId, viewer);
        return new Resolution(viewer, previous != null && previous != viewer);
    }
}
