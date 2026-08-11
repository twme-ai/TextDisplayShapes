package dev.twme.textdisplayshape.packet;

import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.world.Location;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerBundle;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDestroyEntities;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityPositionSync;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnEntity;
import io.github.twme.virtualentities.VirtualEntities;
import io.github.twme.virtualentities.VirtualEntityManager;
import io.github.twme.virtualentities.VirtualViewer;
import org.joml.Vector3f;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PacketShapeTest {
    @BeforeAll
    static void initializePacketEvents() {
        PacketEventsTestSupport.initialize();
    }

    @AfterAll
    static void clearPacketEvents() {
        PacketEventsTestSupport.clear();
    }

    @Test
    void rendersAndRelocatesThroughAPlatformNeutralViewer() {
        VirtualEntityManager manager = VirtualEntities.create();
        List<PacketWrapper<?>> packets = new ArrayList<>();
        VirtualViewer viewer = viewer(packets);
        PacketLine line = new PacketShapeFactory(manager)
                .line(
                        new Location(0, 64, 0, 0, 0),
                        new Vector3f(1, 64, 0),
                        new Vector3f(4, 64, 0),
                        0.1f
                )
                .color(0xC8FF6464)
                .rootAnchor(true)
                .build();

        line.addViewer(viewer);
        line.spawn();

        assertEquals(List.of(viewer), line.getViewers());
        assertEquals(1, line.getEntities().size());
        assertTrue(packets.stream().anyMatch(WrapperPlayServerSpawnEntity.class::isInstance));
        assertTrue(packets.stream().anyMatch(WrapperPlayServerEntityMetadata.class::isInstance));

        packets.clear();
        line.teleportOrigin(1, 64, 0);

        assertInstanceOf(WrapperPlayServerBundle.class, packets.get(0));
        assertTrue(packets.stream().anyMatch(WrapperPlayServerEntityMetadata.class::isInstance));
        assertTrue(packets.stream().anyMatch(WrapperPlayServerEntityPositionSync.class::isInstance));
        assertInstanceOf(WrapperPlayServerBundle.class, packets.get(packets.size() - 1));

        packets.clear();
        line.removeViewer(viewer.id());
        assertEquals(List.of(), line.getViewers());
        assertTrue(packets.stream().anyMatch(WrapperPlayServerDestroyEntities.class::isInstance));
        manager.close();
    }

    @Test
    void usesLegacyDisplayInterpolationMetadataBefore1202() {
        PacketEventsTestSupport.useServerVersion(ServerVersion.V_1_19_4);
        VirtualEntityManager manager = VirtualEntities.create();
        try {
            List<PacketWrapper<?>> packets = new ArrayList<>();
            VirtualViewer viewer = VirtualViewer.of(
                    UUID.randomUUID(),
                    ClientVersion.V_1_19_4,
                    packets::add
            );
            PacketLine line = new PacketShapeFactory(manager)
                    .line(
                            new Location(0, 64, 0, 0, 0),
                            new Vector3f(1, 64, 0),
                            new Vector3f(4, 64, 0),
                            0.1f
                    )
                    .rootAnchor(true)
                    .build();

            line.addViewer(viewer);
            line.spawn();

            WrapperPlayServerEntityMetadata metadata = packets.stream()
                    .filter(WrapperPlayServerEntityMetadata.class::isInstance)
                    .map(WrapperPlayServerEntityMetadata.class::cast)
                    .filter(packet -> packet.getEntityMetadata().stream().anyMatch(value -> value.getIndex() == 8))
                    .findFirst()
                    .orElseThrow();
            assertEquals(0, metadata.getEntityMetadata().stream()
                    .filter(value -> value.getIndex() == 8)
                    .findFirst()
                    .orElseThrow()
                    .getValue());
            assertEquals(0, metadata.getEntityMetadata().stream()
                    .filter(value -> value.getIndex() == 9)
                    .findFirst()
                    .orElseThrow()
                    .getValue());
        } finally {
            manager.close();
            PacketEventsTestSupport.useServerVersion(ServerVersion.V_1_21_11);
        }
    }

    @Test
    void resolvesTheLegacyUuidApiWithoutAPlatformDependency() {
        VirtualEntityManager manager = VirtualEntities.create();
        List<PacketWrapper<?>> packets = new ArrayList<>();
        VirtualViewer viewer = viewer(packets);
        PacketViewerResolver resolver = viewerId -> viewer.id().equals(viewerId)
                ? Optional.of(viewer)
                : Optional.empty();
        PacketLine line = new PacketShapeFactory(manager, resolver)
                .line(
                        new Location(0, 64, 0, 0, 0),
                        new Vector3f(0, 64, 0),
                        new Vector3f(2, 64, 0),
                        0.1f
                )
                .build();

        line.addViewer(viewer.id());
        line.spawn();

        assertEquals(List.of(viewer), line.getViewers());
        assertTrue(packets.stream().anyMatch(WrapperPlayServerSpawnEntity.class::isInstance));
        manager.close();
    }

    @Test
    void rejectsUuidViewerCallsWhenNoResolverWasConfigured() {
        VirtualEntityManager manager = VirtualEntities.create();
        PacketLine line = new PacketShapeFactory(manager)
                .line(
                        new Location(0, 64, 0, 0, 0),
                        new Vector3f(0, 64, 0),
                        new Vector3f(1, 64, 0),
                        0.1f
                )
                .build();

        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> line.addViewer(UUID.randomUUID())
        );
        assertTrue(error.getMessage().contains("PacketViewerResolver"));
        manager.close();
    }

    @Test
    void replaysStateWhenAViewerReconnectsWithTheSameUuid() {
        VirtualEntityManager manager = VirtualEntities.create();
        UUID viewerId = UUID.randomUUID();
        List<PacketWrapper<?>> oldPackets = new ArrayList<>();
        List<PacketWrapper<?>> newPackets = new ArrayList<>();
        VirtualViewer oldViewer = VirtualViewer.of(
                viewerId,
                ClientVersion.V_1_21_11,
                oldPackets::add
        );
        VirtualViewer newViewer = VirtualViewer.of(
                viewerId,
                ClientVersion.V_1_21_11,
                newPackets::add
        );
        PacketLine line = new PacketShapeFactory(manager)
                .line(
                        new Location(0, 64, 0, 0, 0),
                        new Vector3f(0, 64, 0),
                        new Vector3f(2, 64, 0),
                        0.1f
                )
                .build();
        line.addViewer(oldViewer);
        line.spawn();
        oldPackets.clear();

        line.addViewer(newViewer);

        assertTrue(oldPackets.stream().anyMatch(WrapperPlayServerDestroyEntities.class::isInstance));
        assertTrue(newPackets.stream().anyMatch(WrapperPlayServerSpawnEntity.class::isInstance));
        assertEquals(List.of(newViewer), line.getViewers());
        manager.close();
    }

    @Test
    void rendersEveryShapeTypeThroughTheCommonViewerContract() {
        VirtualEntityManager manager = VirtualEntities.create();
        PacketShapeFactory factory = new PacketShapeFactory(manager);
        VirtualViewer viewer = viewer(new ArrayList<>());
        Location origin = new Location(0, 64, 0, 0, 0);
        List<PacketShape> shapes = List.of(
                factory.line(origin, point(0, 64, 0), point(2, 64, 0), 0.1f).build(),
                factory.polyline(
                        origin,
                        List.of(point(0, 64, 0), point(1, 65, 0), point(2, 64, 0)),
                        0.1f
                ).build(),
                factory.triangle(
                        origin,
                        point(0, 64, 0),
                        point(2, 64, 0),
                        point(1, 66, 0)
                ).build(),
                factory.parallelogram(
                        origin,
                        point(0, 64, 0),
                        point(2, 64, 0),
                        point(0, 66, 0)
                ).build()
        );

        for (PacketShape shape : shapes) {
            shape.addViewer(viewer);
            shape.spawn();
            assertTrue(shape.isSpawned());
            assertTrue(!shape.getEntityUUIDs().isEmpty());
            shape.remove();
        }
        manager.close();
    }

    private static VirtualViewer viewer(List<PacketWrapper<?>> packets) {
        return VirtualViewer.of(UUID.randomUUID(), ClientVersion.V_1_21_11, packets::add);
    }

    private static Vector3f point(float x, float y, float z) {
        return new Vector3f(x, y, z);
    }
}
