package dev.twme.textdisplayshape.packet;

import com.github.retrooper.packetevents.protocol.player.User;
import io.github.twme.virtualentities.VirtualViewer;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/** Resolves the UUID-based {@link dev.twme.textdisplayshape.shape.Shape} API without platform dependencies. */
@FunctionalInterface
public interface PacketViewerResolver {
    /**
     * Resolves a configured viewer UUID to a packet transport.
     *
     * @param viewerId viewer UUID
     * @return resolved viewer, or empty while the viewer is offline
     */
    Optional<VirtualViewer> resolve(UUID viewerId);

    /**
     * Returns a resolver that fails when the UUID-only API is used.
     * Applications using this resolver must add viewers through
     * {@link PacketShape#addViewer(VirtualViewer)} or {@link PacketShape#addViewer(User)}.
     *
     * @return strict unavailable resolver
     */
    static PacketViewerResolver unavailable() {
        return viewerId -> {
            throw new IllegalStateException(
                    "No PacketViewerResolver is configured; add a VirtualViewer/User directly or configure a resolver"
            );
        };
    }

    /**
     * Adapts a platform-owned PacketEvents user lookup. Null results are treated as offline viewers.
     *
     * @param userResolver host-owned user lookup
     * @return platform-neutral viewer resolver
     */
    static PacketViewerResolver fromUsers(Function<UUID, User> userResolver) {
        Objects.requireNonNull(userResolver, "userResolver");
        return viewerId -> Optional.ofNullable(userResolver.apply(viewerId)).map(VirtualViewer::of);
    }
}
