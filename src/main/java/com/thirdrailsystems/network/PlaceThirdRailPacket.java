package com.thirdrailsystems.network;

import java.util.function.Supplier;

import com.thirdrailsystems.ModItems;
import com.thirdrailsystems.ThirdRailItem;
import com.thirdrailsystems.ThirdRailPath;
import com.thirdrailsystems.data.ThirdRailSavedData;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashSet;
import java.util.Set;

/** Spieler -> Server: "Bitte Stromschiene von start bis end auf Seite side verlegen." Der Server prüft alles nach. */
public record PlaceThirdRailPacket(BlockPos start, BlockPos end, byte side) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(start);
        buf.writeBlockPos(end);
        buf.writeByte(side);
    }

    public static PlaceThirdRailPacket decode(FriendlyByteBuf buf) {
        return new PlaceThirdRailPacket(buf.readBlockPos(), buf.readBlockPos(), buf.readByte());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        ctx.get().setPacketHandled(true);
        if (player == null)
            return;
        if (side != ThirdRailPath.SIDE_A && side != ThirdRailPath.SIDE_B)
            return;
        if (!player.isHolding(ModItems.THIRD_RAIL.get()))
            return;
        if (player.distanceToSqr(Vec3.atCenterOf(end)) > 16 * 16) {
            player.displayClientMessage(Component.translatable("create_third_rail_systems.error.too_far"), true);
            return;
        }

        ServerLevel level = player.serverLevel();
        ThirdRailPath.Result result = ThirdRailPath.compute(level, start, end);
        if (!result.valid()) {
            player.displayClientMessage(result.error() != null ? result.error()
                : Component.translatable("create_third_rail_systems.error.not_straight"), true);
            return;
        }

        ThirdRailSavedData data = ThirdRailSavedData.get(level);
        int needed = 0;
        for (BlockPos pos : result.blocks())
            if ((data.get(pos) & side) == 0)
                needed++;
        if (needed == 0)
            return;

        if (!ThirdRailItem.consume(player, needed))
            return;

        Set<ChunkPos> changed = new HashSet<>();
        for (BlockPos pos : result.blocks()) {
            data.set(pos, (byte) (data.get(pos) | side));
            changed.add(new ChunkPos(pos));
        }
        changed.forEach(c -> ModNetwork.syncChunk(level, c));

        level.playSound(null, end, SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, 0.8f, 1.2f);
        player.displayClientMessage(Component.translatable("create_third_rail_systems.msg.placed", needed), true);
    }
}
