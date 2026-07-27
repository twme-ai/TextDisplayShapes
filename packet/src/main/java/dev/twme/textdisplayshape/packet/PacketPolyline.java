package dev.twme.textdisplayshape.packet;

import com.github.retrooper.packetevents.protocol.world.Location;
import io.github.twme.virtualentities.VirtualEntity;
import io.github.twme.virtualentities.VirtualEntityManager;
import io.github.twme.virtualentities.VirtualViewer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import dev.twme.textdisplayshape.shape.ShapeBuilder;
import dev.twme.textdisplayshape.util.TextDisplayUtil;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Polyline implementation using VirtualEntities and PacketEvents. */
public class PacketPolyline implements PacketShape {
    private Location origin;
    private final List<Vector3f> points;
    private final float thickness;
    private final float roll;
    private final int argbColor;
    private final boolean doubleSided;
    private final boolean closed;
    private final int blockLight;
    private final int skyLight;
    private final boolean seeThrough;
    private final float viewRange;
    private final boolean rootAnchorEnabled;
    private final VirtualEntityManager entityManager;

    private final List<VirtualEntity> entities = new ArrayList<>();
    private final PacketViewers viewers;
    private VirtualEntity rootAnchor;
    private boolean spawned;

    private PacketPolyline(Builder builder) {
        this.origin = builder.origin.clone();
        this.points = new ArrayList<>(builder.points);
        this.thickness = builder.thickness;
        this.roll = builder.roll;
        this.argbColor = builder.argbColor;
        this.doubleSided = builder.doubleSided;
        this.closed = builder.closed;
        this.blockLight = builder.blockLight;
        this.skyLight = builder.skyLight;
        this.seeThrough = builder.seeThrough;
        this.viewRange = builder.viewRange;
        this.rootAnchorEnabled = builder.rootAnchorEnabled;
        this.entityManager = builder.entityManager;
        this.viewers = new PacketViewers(builder.viewerResolver);
    }

    @Override
    public void spawn() {
        if (spawned) {
            return;
        }
        viewers.resolveAll();
        if (points.size() < 2) {
            spawned = true;
            return;
        }
        if (rootAnchorEnabled) {
            rootAnchor = PacketRootAnchorSupport.createRootAnchor(entityManager, origin, viewRange, List.of());
        }
        for (int index = 0; index < points.size() - 1; index++) {
            spawnLineSegment(points.get(index), points.get(index + 1));
        }
        if (closed && points.size() > 2) {
            spawnLineSegment(points.get(points.size() - 1), points.get(0));
        }
        if (rootAnchor != null) {
            VirtualTextDisplaySupport.addViewers(rootAnchor, viewers.viewers());
        }
        spawned = true;
    }

    private void spawnLineSegment(Vector3f first, Vector3f second) {
        createVirtualEntity(TextDisplayUtil.textDisplayLine(first, second, thickness, roll));
        if (doubleSided) {
            createVirtualEntity(TextDisplayUtil.textDisplayLine(second, first, thickness, roll + (float) Math.PI));
        }
    }

    private void createVirtualEntity(Matrix4f matrix) {
        Matrix4f adjusted = new Matrix4f()
                .translate((float) -origin.getX(), (float) -origin.getY(), (float) -origin.getZ())
                .mul(matrix);
        VirtualEntity entity = VirtualTextDisplaySupport.createTextDisplay(
                entityManager,
                origin,
                viewers.viewers(),
                virtualEntity -> {
                    VirtualTextDisplaySupport.configureTextDisplay(
                            virtualEntity,
                            argbColor,
                            seeThrough,
                            blockLight,
                            skyLight,
                            viewRange
                    );
                    VirtualTextDisplaySupport.setTransformFromMatrix(virtualEntity, adjusted);
                }
        );
        entities.add(entity);
        if (rootAnchorEnabled) {
            PacketRootAnchorSupport.attachPassenger(rootAnchor, entity);
        }
    }

    @Override
    public void remove() {
        for (VirtualEntity entity : entities) {
            entity.remove();
        }
        entities.clear();
        if (rootAnchor != null) {
            rootAnchor.remove();
            rootAnchor = null;
        }
        spawned = false;
    }

    @Override
    public boolean isSpawned() {
        return spawned;
    }

    @Override
    public void addViewer(UUID playerUUID) {
        viewers.add(playerUUID).ifPresent(this::addResolvedViewer);
    }

    @Override
    public void addViewer(VirtualViewer viewer) {
        addResolvedViewer(viewers.add(viewer));
    }

    private void addResolvedViewer(PacketViewers.Resolution resolution) {
        if (!spawned) return;
        VirtualViewer viewer = resolution.viewer();
        if (resolution.replacement()) {
            removeResolvedViewer(viewer.id());
        }
        for (VirtualEntity entity : entities) {
            VirtualTextDisplaySupport.addViewer(entity, viewer);
        }
        if (rootAnchor != null) {
            VirtualTextDisplaySupport.addViewer(rootAnchor, viewer);
        }
    }

    @Override
    public void removeViewer(UUID playerUUID) {
        viewers.remove(playerUUID);
        if (spawned) {
            removeResolvedViewer(playerUUID);
        }
    }

    private void removeResolvedViewer(UUID viewerId) {
        if (rootAnchor != null) {
            rootAnchor.removeViewer(viewerId);
        }
        for (VirtualEntity entity : entities) {
            entity.removeViewer(viewerId);
        }
    }

    @Override
    public Set<UUID> getViewerUUIDs() {
        return viewers.viewerIds();
    }

    @Override
    public Collection<VirtualViewer> getViewers() {
        return viewers.viewers();
    }

    @Override
    public List<UUID> getEntityUUIDs() {
        List<UUID> uuids = new ArrayList<>();
        for (VirtualEntity entity : entities) {
            uuids.add(entity.uuid());
        }
        return uuids;
    }

    public List<VirtualEntity> getEntities() {
        return new ArrayList<>(entities);
    }

    @Override
    public void teleportOrigin(double x, double y, double z) {
        if (!spawned) {
            return;
        }
        Location newOrigin = new Location(x, y, z, origin.getYaw(), origin.getPitch());
        if (rootAnchorEnabled && rootAnchor != null) {
            PacketRootAnchorSupport.teleportRootAnchor(entityManager, rootAnchor, entities, origin, newOrigin);
        } else {
            VirtualTextDisplaySupport.rebaseEntities(entityManager, entities, origin, newOrigin);
        }
        origin = newOrigin.clone();
    }

    public int getSegmentCount() {
        if (points.size() < 2) {
            return 0;
        }
        return closed ? points.size() : points.size() - 1;
    }

    public static class Builder implements ShapeBuilder<PacketPolyline> {
        private final Location origin;
        private final List<Vector3f> points;
        private final float thickness;
        private float roll;
        private int argbColor = 0xC8FF6464;
        private boolean doubleSided;
        private boolean closed;
        private int blockLight = 15;
        private int skyLight = 15;
        private boolean seeThrough = true;
        private float viewRange = 1.0f;
        private boolean rootAnchorEnabled;
        private VirtualEntityManager entityManager = PacketEntityManagers.defaultManager();
        private PacketViewerResolver viewerResolver = PacketViewerResolver.unavailable();

        public Builder(Location origin, List<Vector3f> points, float thickness) {
            this.origin = Objects.requireNonNull(origin, "origin").clone();
            this.points = new ArrayList<>(points);
            this.thickness = thickness;
        }

        Builder withEntityManager(VirtualEntityManager entityManager) {
            this.entityManager = Objects.requireNonNull(entityManager, "entityManager");
            return this;
        }

        Builder withViewerResolver(PacketViewerResolver viewerResolver) {
            this.viewerResolver = Objects.requireNonNull(viewerResolver, "viewerResolver");
            return this;
        }

        public Builder closed(boolean value) {
            this.closed = value;
            return this;
        }

        public Builder roll(float value) {
            this.roll = value;
            return this;
        }

        public Builder rollDegrees(float degrees) {
            this.roll = (float) Math.toRadians(degrees);
            return this;
        }

        @Override
        public Builder color(int argb) {
            this.argbColor = argb;
            return this;
        }

        @Override
        public Builder doubleSided(boolean value) {
            this.doubleSided = value;
            return this;
        }

        @Override
        public Builder brightness(int blockLight, int skyLight) {
            this.blockLight = blockLight;
            this.skyLight = skyLight;
            return this;
        }

        @Override
        public Builder seeThrough(boolean value) {
            this.seeThrough = value;
            return this;
        }

        @Override
        public Builder viewRange(float value) {
            this.viewRange = value;
            return this;
        }

        @Override
        public Builder rootAnchor(boolean value) {
            this.rootAnchorEnabled = value;
            return this;
        }

        @Override
        public PacketPolyline build() {
            return new PacketPolyline(this);
        }
    }
}
