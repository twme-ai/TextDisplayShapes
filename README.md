# TextDisplayShapes

TextDisplayShapes renders geometric shapes with Minecraft Text Display entities. It provides direct Bukkit rendering for server-owned entities and a platform-neutral packet renderer powered by [VirtualEntities](https://github.com/twme-ai/VirtualEntities) and [PacketEvents](https://github.com/retrooper/packetevents).

Version 4.0.2 removes Bukkit and Paper from the packet artifact. The same packet renderer can now be hosted by PacketEvents integrations for Spigot/Paper, Velocity, BungeeCord, Sponge, or Fabric.

## Modules

| Module | Artifact | Java | Purpose |
| --- | --- | --- | --- |
| API | `textdisplayshape-api` | 17+ | Platform-neutral shape interfaces and JOML math utilities. |
| Packet | `textdisplayshape-packet` | 17+ | Per-viewer virtual rendering on any PacketEvents host. |
| Paper | `textdisplayshape-paper` | 21+ | Direct Paper entity rendering. |
| Spigot | `textdisplayshape-spigot` | 21+ | Direct Spigot-compatible entity rendering. |

## Requirements

- Minecraft client protocol 1.19.4+ for Text Display entities.
- PacketEvents 2.13.0+ initialized by the host when using packet rendering.
- VirtualEntities v0.7.0, pulled transitively by the packet module.
- JOML and Adventure supplied by the host application.

The packet artifact has no Bukkit, Paper, Velocity, BungeeCord, Sponge, or Fabric implementation dependency. The host chooses the matching PacketEvents platform module and owns player connection lifecycle, world/dimension context, and coordinates.

## Installation

Add JitPack:

```xml
<repository>
    <id>jitpack</id>
    <url>https://jitpack.io</url>
</repository>
```

Then add packet rendering:

```xml
<dependency>
    <groupId>com.github.twme-ai.TextDisplayShapes</groupId>
    <artifactId>textdisplayshape-packet</artifactId>
    <version>v4.0.2</version>
</dependency>
```

Also install the PacketEvents module for the host, such as `packetevents-spigot`, `packetevents-velocity`, `packetevents-bungeecord`, `packetevents-sponge`, or `packetevents-fabric`.

## Packet Rendering

Create one application-owned manager and use PacketEvents locations. A viewer may be supplied as a `VirtualViewer` or directly as a PacketEvents `User`:

```java
VirtualEntityManager entities = VirtualEntities.create();
PacketShapeFactory shapes = new PacketShapeFactory(entities);

Location origin = new Location(x, y, z, 0.0f, 0.0f);
PacketLine line = shapes.line(origin, first, second, 0.1f)
        .color(0xC8FF6464)
        .viewRange(64.0f)
        .rootAnchor(true)
        .build();

line.addViewer(packetEventsUser);
line.spawn();

// During host shutdown.
line.remove();
entities.close();
```

`VirtualViewer` is useful when the host owns a custom packet transport:

```java
VirtualViewer viewer = VirtualViewer.of(
        playerId,
        clientVersion,
        packetTransport::send
);
line.addViewer(viewer);
```

The inherited UUID API remains available for applications that configure a resolver:

```java
PacketViewerResolver resolver = PacketViewerResolver.fromUsers(userDirectory::findByUuid);
PacketShapeFactory shapes = new PacketShapeFactory(entities, resolver);
line.addViewer(playerId);
```

Calling `addViewer(UUID)` without a resolver fails explicitly. This avoids a shape silently disappearing on proxy or mod-loader platforms. Offline UUID resolutions return empty and are retried when the shape spawns.

The packet module never creates server-side entities. `teleportOrigin(x, y, z)` preserves world-space geometry by shifting Text Display translation metadata while relocating the virtual origin. Root-anchored updates use one VirtualEntities packet bundle on capable clients.

## Direct Paper or Spigot Rendering

```java
BukkitShapeFactory shapes = new BukkitShapeFactory();

Shape line = shapes.line(origin, first, second, 0.1f)
        .color(Color.fromARGB(150, 50, 100, 100))
        .doubleSided(true)
        .build();

line.spawn();
line.remove();
```

## Shape API

All shape implementations support lifecycle, entity UUID inspection, and origin relocation. Packet shapes additionally implement `PacketShape`, which provides `addViewer(VirtualViewer)`, `addViewer(User)`, and immutable resolved viewer snapshots through `getViewers()`.

Builders provide ARGB color, brightness, see-through, view range, double-sided, root-anchor, and line roll controls. Supported shapes are Line, Polyline, Triangle, and Parallelogram.

## Migrating From 3.x

- Replace Bukkit `Location` in packet builders with PacketEvents `Location`.
- Replace Bukkit `Color` with an ARGB integer.
- Prefer `addViewer(User)` or `addViewer(VirtualViewer)` on `PacketShape`.
- Configure `PacketViewerResolver` only when compatibility with `addViewer(UUID)` is required.
- Keep Bukkit/Paper conversion and player lookup inside the host adapter, not the packet renderer.
- The Paper and Spigot direct-rendering modules retain their existing Bukkit API.

## Verification

- Packet unit tests run with a custom `VirtualViewer` transport and no server-platform classes.
- CI inspects the packet JAR and bytecode for Bukkit, Paper, and PacketEvents platform implementation references.
- CI resolves the PacketEvents 2.13.0 Spigot, Velocity, BungeeCord, Sponge, and Fabric host artifacts.
- `integration/mineflayer/run-e2e.sh` launches Paper 1.21.11 with PacketEvents and verifies Text Display spawn, metadata rebase, root movement, and packet bundle ordering from a real client.

## Credits

- [TWME-TW/TextDisplayShapes](https://github.com/TWME-TW/TextDisplayShapes), the upstream project this repository extends.
- [VirtualEntities](https://github.com/twme-ai/VirtualEntities), virtual entity lifecycle and metadata.
- [PacketEvents](https://github.com/retrooper/packetevents), packet transport and protocol abstractions.
- [EntityLib](https://github.com/Tofaa2/EntityLib), the previous packet implementation and migration reference.
- [JOML](https://github.com/JOML-CI/JOML), shape transformation math.

## License

Apache License 2.0.
