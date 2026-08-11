package dev.twme.textdisplayshape.packet;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.PacketEventsAPI;
import com.github.retrooper.packetevents.manager.server.ServerManager;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.settings.PacketEventsSettings;
import io.github.retrooper.packetevents.impl.netty.NettyManagerImpl;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

final class PacketEventsTestSupport {
    private PacketEventsTestSupport() {
    }

    static void initialize() {
        PacketEventsAPI<?> api = mock(PacketEventsAPI.class);
        ServerManager serverManager = mock(ServerManager.class);
        when(api.getServerManager()).thenReturn(serverManager);
        when(api.getNettyManager()).thenReturn(new NettyManagerImpl());
        when(api.getSettings()).thenReturn(new PacketEventsSettings());
        when(serverManager.getVersion()).thenReturn(ServerVersion.V_1_21_11);
        PacketEvents.setAPI(api);
    }

    static void useServerVersion(ServerVersion version) {
        when(PacketEvents.getAPI().getServerManager().getVersion()).thenReturn(version);
    }

    static void clear() {
        PacketEvents.setAPI(null);
    }
}
