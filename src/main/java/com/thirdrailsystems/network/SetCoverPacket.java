package com.thirdrailsystems.network;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.AllItems;
import com.thirdrailsystems.RailSections;
import com.thirdrailsystems.ThirdRailPath;
import com.thirdrailsystems.ThirdRailPath.CoverKey;
import com.thirdrailsystems.data.ThirdRailSavedData;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

/**
 * Spieler -> Server: Abdeckung eines Stücks (oder des ganzen Abschnitts) gestalten.
 * Was es wird, entscheidet der Server anhand des Gegenstands in der Hand:
 * ein Block = dessen Aussehen, der Create-Schraubenschlüssel = zurück zur Standard-Abdeckung.
 */
public record SetCoverPacket(BlockPos a, @Nullable BlockPos b, byte side, boolean wholeSection) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(a);
        buf.writeBoolean(b != null);
        if (b != null)
            buf.writeBlockPos(b);
        buf.writeByte(side);
        buf.writeBoolean(wholeSection);
    }

    public static SetCoverPacket decode(FriendlyByteBuf buf) {
        BlockPos a = buf.readBlockPos();
        BlockPos b = buf.readBoolean() ? buf.readBlockPos() : null;
        return new SetCoverPacket(a, b, buf.readByte(), buf.readBoolean());
    }

    /** Welche Blöcke als Abdeckung erlaubt sind: volle, einfache Blöcke ohne Block-Entity (wie bei Copycats). */
    public static boolean isValidCover(BlockState state) {
        if (state.isAir() || state.hasBlockEntity() || state.getRenderShape() != RenderShape.MODEL)
            return false;
        return Block.isShapeFullBlock(state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
    }

    public static boolean isCoverTool(ItemStack stack) {
        if (AllItems.WRENCH.isIn(stack))
            return true;
        return stack.getItem() instanceof BlockItem bi && isValidCover(bi.getBlock().defaultBlockState());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        ctx.get().setPacketHandled(true);
        if (player == null || (side != ThirdRailPath.SIDE_A && side != ThirdRailPath.SIDE_B))
            return;
        if (player.distanceToSqr(Vec3.atCenterOf(a)) > 48 * 48)
            return;

        ItemStack stack = player.getItemInHand(InteractionHand.MAIN_HAND);
        BlockState state;
        if (AllItems.WRENCH.isIn(stack))
            state = null;
        else if (stack.getItem() instanceof BlockItem bi && isValidCover(bi.getBlock().defaultBlockState()))
            state = bi.getBlock().defaultBlockState();
        else
            return;

        ServerLevel level = player.serverLevel();
        ThirdRailSavedData data = ThirdRailSavedData.get(level);
        CoverKey start = new CoverKey(a, b, side);
        if (start.isCurve())
            start = CoverKey.curve(ThirdRailPath.CurveKey.of(a, b), side);
        if (!data.exists(start))
            return;

        Set<CoverKey> pieces = wholeSection ? RailSections.section(level, data, start) : Set.of(start);
        Set<ChunkPos> changed = new HashSet<>();
        for (CoverKey piece : pieces) {
            data.setCover(piece, state);
            changed.add(new ChunkPos(piece.a()));
        }
        changed.forEach(c -> ModNetwork.syncChunk(level, c));

        BlockState soundState = state != null ? state : net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState();
        level.playSound(null, player.blockPosition(), soundState.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 0.8f, 1f);
        player.displayClientMessage(state == null
            ? Component.translatable("create_third_rail_systems.msg.cover_reset", pieces.size())
            : Component.translatable("create_third_rail_systems.msg.cover_set", state.getBlock().getName(), pieces.size()), true);
    }
}
