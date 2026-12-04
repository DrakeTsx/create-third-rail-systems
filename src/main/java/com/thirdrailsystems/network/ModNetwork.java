package com.thirdrailsystems.network;

import com.thirdrailsystems.ThirdRailSystems;
import com.thirdrailsystems.data.ThirdRailSavedData;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Nachrichten zwischen Spieler (Client) und Server. */
public class ModNetwork {

    private static final String VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        ThirdRailSystems.id("main"), () -> VERSION, VERSION::equals, VERSION::equals);

    public static void init() {
        int id = 0;
        CHANNEL.messageBuilder(PlaceThirdRailPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(PlaceThirdRailPacket::encode)
            .decoder(PlaceThirdRailPacket::decode)
            .consumerMainThread(PlaceThirdRailPacket::handle)
            .add();
        CHANNEL.messageBuilder(SyncChunkRailsPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(SyncChunkRailsPacket::encode)
            .decoder(SyncChunkRailsPacket::decode)
            .consumerMainThread(SyncChunkRailsPacket::handle)
            .add();
        CHANNEL.messageBuilder(CurveRailPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(CurveRailPacket::encode)
            .decoder(CurveRailPacket::decode)
            .consumerMainThread(CurveRailPacket::handle)
            .add();
        CHANNEL.messageBuilder(SetCoverPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(SetCoverPacket::encode)
            .decoder(SetCoverPacket::decode)
            .consumerMainThread(SetCoverPacket::handle)
            .add();
    }

    /** Schickt den aktuellen Stand eines Chunks an alle Spieler, die ihn gerade sehen. */
    public static void syncChunk(ServerLevel level, ChunkPos pos) {
        if (!level.hasChunk(pos.x, pos.z))
            return;
        ThirdRailSavedData data = ThirdRailSavedData.get(level);
        SyncChunkRailsPacket packet = new SyncChunkRailsPacket(pos, data.chunk(pos), data.curves(pos), data.covers(pos));
        CHANNEL.send(PacketDistributor.TRACKING_CHUNK.with(() -> level.getChunk(pos.x, pos.z)), packet);
    }

    /** Schickt einem einzelnen Spieler den Stand eines Chunks (wenn er ihn neu lädt). */
    public static void syncChunkTo(ServerPlayer player, ServerLevel level, ChunkPos pos) {
        ThirdRailSavedData data = ThirdRailSavedData.get(level);
        var rails = data.chunk(pos);
        var curves = data.curves(pos);
        var covers = data.covers(pos);
        if (rails.isEmpty() && curves.isEmpty())
            return;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncChunkRailsPacket(pos, rails, curves, covers));
    }
}
