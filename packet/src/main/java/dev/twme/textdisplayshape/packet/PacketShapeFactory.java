package dev.twme.textdisplayshape.packet;

import com.github.retrooper.packetevents.protocol.world.Location;
import io.github.twme.virtualentities.VirtualEntities;
import io.github.twme.virtualentities.VirtualEntityManager;
import org.joml.Vector3f;

import java.util.List;
import java.util.Objects;

/**
 * Factory class for packet-based shapes.
 * Uses VirtualEntities and PacketEvents to display shapes to selected viewers.
 */
public class PacketShapeFactory implements AutoCloseable {
    private final VirtualEntityManager entityManager;
    private final PacketViewerResolver viewerResolver;
    private final boolean ownsEntityManager;

    /** Creates a factory with a manager owned by this factory. */
    public PacketShapeFactory() {
        this(VirtualEntities.create(), PacketViewerResolver.unavailable(), true);
    }

    /**
     * Creates a factory backed by an application-managed entity manager.
     * The caller remains responsible for closing the supplied manager.
     *
     * @param entityManager application-owned manager
     */
    public PacketShapeFactory(VirtualEntityManager entityManager) {
        this(entityManager, PacketViewerResolver.unavailable(), false);
    }

    /**
     * Creates a factory with application-managed entities and UUID viewer resolution.
     *
     * @param entityManager application-owned manager
     * @param viewerResolver host-owned UUID resolver
     */
    public PacketShapeFactory(VirtualEntityManager entityManager, PacketViewerResolver viewerResolver) {
        this(entityManager, viewerResolver, false);
    }

    private PacketShapeFactory(
            VirtualEntityManager entityManager,
            PacketViewerResolver viewerResolver,
            boolean ownsEntityManager
    ) {
        this.entityManager = Objects.requireNonNull(entityManager, "entityManager");
        this.viewerResolver = Objects.requireNonNull(viewerResolver, "viewerResolver");
        this.ownsEntityManager = ownsEntityManager;
    }

    /** Returns the manager shared by shapes created through this factory. */
    public VirtualEntityManager entityManager() {
        return entityManager;
    }

    public PacketTriangle.Builder triangle(Location origin, Vector3f p1, Vector3f p2, Vector3f p3) {
        return new PacketTriangle.Builder(origin, p1, p2, p3)
                .withEntityManager(entityManager)
                .withViewerResolver(viewerResolver);
    }

    public PacketLine.Builder line(Location origin, Vector3f p1, Vector3f p2, float thickness) {
        return new PacketLine.Builder(origin, p1, p2, thickness)
                .withEntityManager(entityManager)
                .withViewerResolver(viewerResolver);
    }

    public PacketPolyline.Builder polyline(Location origin, List<Vector3f> points, float thickness) {
        return new PacketPolyline.Builder(origin, points, thickness)
                .withEntityManager(entityManager)
                .withViewerResolver(viewerResolver);
    }

    public PacketParallelogram.Builder parallelogram(Location origin, Vector3f p1, Vector3f p2, Vector3f p3) {
        return new PacketParallelogram.Builder(origin, p1, p2, p3)
                .withEntityManager(entityManager)
                .withViewerResolver(viewerResolver);
    }

    @Override
    public void close() {
        if (ownsEntityManager) {
            entityManager.close();
        }
    }
}
