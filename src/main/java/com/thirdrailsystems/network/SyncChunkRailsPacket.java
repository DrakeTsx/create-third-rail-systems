package com.thirdrailsystems.network;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import com.thirdrailsystems.ThirdRailPath.CoverKey;
import com.thirdrailsystems.ThirdRailPath.CurveEntry;
import com.thirdrailsystems.ThirdRailPath.CurveKey;
import com.thirdrailsystems.client.ClientThirdRailData;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Server -> Spieler: alle ThirdRailSystems in einem Chunk, gerade und in Kurven (ersetzt den bisherigen Stand). */
public record SyncChunkRailsPacket(ChunkPos chunk, Map<BlockPos, Byte> rails, Map<CurveKey, CurveEntry> curves,
                                   Map<CoverKey, BlockState> covers) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeLong(chunk.toLong());
        buf.writeVarInt(rails.size());
        rails.forEach((pos, sides) -> {
            buf.writeBlockPos(pos);
            buf.writeByte(sides);
        });
        buf.writeVarInt(curves.size());
        curves.forEach((key, entry) -> {
            buf.writeBlockPos(key.a());
            buf.writeBlockPos(key.b());
            buf.writeByte(entry.sides());
            buf.writeVarInt(entry.cost());
        });
        buf.writeVarInt(covers.size());
        covers.forEach((key, state) -> {
            buf.writeBlockPos(key.a());
            buf.writeBoolean(key.b() != null);
            if (key.b() != null)
                buf.writeBlockPos(key.b());
            buf.writeByte(key.side());
            buf.writeVarInt(Block.getId(state));
        });
    }

    public static SyncChunkRailsPacket decode(FriendlyByteBuf buf) {
        ChunkPos chunk = new ChunkPos(buf.readLong());
        int size = buf.readVarInt();
        Map<BlockPos, Byte> rails = new HashMap<>();
        for (int i = 0; i < size; i++)
            rails.put(buf.readBlockPos(), buf.readByte());
        int curveCount = buf.readVarInt();
        Map<CurveKey, CurveEntry> curves = new HashMap<>();
        for (int i = 0; i < curveCount; i++) {
            CurveKey key = CurveKey.of(buf.readBlockPos(), buf.readBlockPos());
            curves.put(key, new CurveEntry(buf.readByte(), buf.readVarInt()));
        }
        int coverCount = buf.readVarInt();
        Map<CoverKey, BlockState> covers = new HashMap<>();
        for (int i = 0; i < coverCount; i++) {
            BlockPos a = buf.readBlockPos();
            BlockPos b = buf.readBoolean() ? buf.readBlockPos() : null;
            CoverKey key = new CoverKey(a, b, buf.readByte());
            covers.put(key, Block.stateById(buf.readVarInt()));
        }
        return new SyncChunkRailsPacket(chunk, rails, curves, covers);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientThirdRailData.setChunk(chunk, rails, curves, covers));
        ctx.get().setPacketHandled(true);
    }
}
