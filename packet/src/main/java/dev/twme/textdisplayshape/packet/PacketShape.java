package dev.twme.textdisplayshape.packet;

import com.github.retrooper.packetevents.protocol.player.User;
import dev.twme.textdisplayshape.shape.Shape;
import io.github.twme.virtualentities.VirtualViewer;

import java.util.Collection;

/** A packet-only shape whose viewers are independent of the host platform. */
public interface PacketShape extends Shape {
    /**
     * Adds an already resolved packet viewer.
     * Replacing an existing viewer with the same UUID refreshes the packet transport and replays the shape state.
     *
     * @param viewer viewer and packet transport
     */
    void addViewer(VirtualViewer viewer);

    /**
     * Adds a PacketEvents user from any supported host platform.
     *
     * @param user initialized PacketEvents user
     */
    default void addViewer(User user) {
        addViewer(VirtualViewer.of(user));
    }

    /**
     * Returns an immutable snapshot of currently resolved viewers.
     *
     * @return current viewer snapshot
     */
    Collection<VirtualViewer> getViewers();
}
