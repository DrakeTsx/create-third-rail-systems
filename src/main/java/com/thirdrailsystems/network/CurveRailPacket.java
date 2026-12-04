package com.thirdrailsystems.network;

import java.util.function.Supplier;

import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.TrackBlockEntity;
import com.thirdrailsystems.RailType;
import com.thirdrailsystems.ThirdRailItem;
import com.thirdrailsystems.ThirdRailPath;
import com.thirdrailsystems.ThirdRailPath.CurveEntry;
import com.thirdrailsystems.ThirdRailPath.CurveKey;
import com.thirdrailsystems.data.ThirdRailSavedData;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.network.NetworkEvent;

/** Spieler -> Server: Stromschiene auf eine ganze Kurve legen (oder mit remove=true von ihr entfernen). */
public record CurveRailPacket(BlockPos a, BlockPos b, byte side, boolean remove) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(a);
        buf.writeBlockPos(b);
        buf.writeByte(side);
        buf.writeBoolean(remove);
    }

    public static CurveRailPacket decode(FriendlyByteBuf buf) {
        return new CurveRailPacket(buf.readBlockPos(), buf.readBlockPos(), buf.readByte(), buf.readBoolean());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        ctx.get().setPacketHandled(true);
        RailType type = player == null ? null : ThirdRailItem.heldType(player);
        if (type == null)
            return;
        if (side != ThirdRailPath.SIDE_A && side != ThirdRailPath.SIDE_B)
            return;

        ServerLevel level = player.serverLevel();
        CurveKey key = CurveKey.of(a, b);
        BezierConnection bc = connection(level, key);
        if (bc == null)
            return;
        if (!remove && !ThirdRailPath.isSupported(bc.getMaterial())) {
            player.displayClientMessage(Component.translatable("create_third_rail_systems.error.unsupported_gauge"), true);
            return;
        }
        if (!bc.getBounds().inflate(10).contains(player.position())) {
            player.displayClientMessage(Component.translatable("create_third_rail_systems.error.too_far"), true);
            return;
        }

        ThirdRailSavedData data = ThirdRailSavedData.get(level);
        CurveEntry entry = data.getCurve(key);

        if (remove) {
            if (entry == null)
                return;
            data.setCurve(key, null);
            ThirdRailItem.refundAll(player, entry.sides(), entry.cost());
            ModNetwork.syncChunk(level, new ChunkPos(key.a()));
            level.playSound(null, player.blockPosition(), SoundEvents.NETHERITE_BLOCK_BREAK, SoundSource.BLOCKS, 0.8f, 1.2f);
            player.displayClientMessage(Component.translatable("create_third_rail_systems.msg.removed"), true);
            return;
        }

        byte old = entry == null ? 0 : entry.sides();
        if ((old & side) != 0 && ThirdRailPath.typeOf(old, side) == type) {
            player.displayClientMessage(Component.translatable("create_third_rail_systems.msg.already"), true);
            return;
        }
        int cost = entry != null ? entry.cost() : Math.max(1, (int) Math.round(bc.getLength()));
        if (!ThirdRailItem.consume(player, type, cost))
            return;
        // Andere Bauart auf dieser Seite wird ersetzt, der Spieler bekommt sie zurück
        if ((old & side) != 0)
            ThirdRailItem.refund(player, ThirdRailPath.typeOf(old, side), cost);

        byte sides = ThirdRailPath.withSide(old, side, type);
        data.setCurve(key, new CurveEntry(sides, cost));
        ModNetwork.syncChunk(level, new ChunkPos(key.a()));
        level.playSound(null, player.blockPosition(), SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, 0.8f, 1.2f);
        player.displayClientMessage(Component.translatable("create_third_rail_systems.msg.placed_curve", cost), true);
    }

    /** Die Kurve von a nach b, aus Sicht von a (oder null, wenn es sie nicht gibt). */
    public static BezierConnection connection(net.minecraft.world.level.BlockGetter level, CurveKey key) {
        if (!(level.getBlockEntity(key.a()) instanceof TrackBlockEntity be))
            return null;
        return be.getConnections().get(key.b());
    }
}
