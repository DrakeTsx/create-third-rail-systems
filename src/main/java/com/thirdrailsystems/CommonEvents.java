package com.thirdrailsystems;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.simibubi.create.content.trains.track.TrackBlock;
import com.thirdrailsystems.ThirdRailPath.CurveEntry;
import com.thirdrailsystems.ThirdRailPath.CurveKey;
import com.thirdrailsystems.data.ThirdRailSavedData;
import com.thirdrailsystems.network.CurveRailPacket;
import com.thirdrailsystems.network.ModNetwork;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ChunkWatchEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Ereignisse auf dem Server: Klicks auf Gleise, Abbauen, Chunks an Spieler schicken, Aufräumen. */
@Mod.EventBusSubscriber(modid = ThirdRailSystems.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class CommonEvents {

    /**
     * Rechtsklick mit der Stromschiene auf ein Gleis.
     * Normaler Klick: macht der Spieler-Client (Anfang/Ende wählen) – hier nur abfangen, damit Create nichts tut.
     * Shift+Rechtsklick: Stromschiene an diesem Gleisblock entfernen.
     */
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(ModItems.THIRD_RAIL.get()))
            return;
        BlockPos pos = event.getPos();
        if (!(event.getLevel().getBlockState(pos).getBlock() instanceof TrackBlock))
            return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);

        if (event.getLevel().isClientSide) {
            if (!event.getEntity().isShiftKeyDown())
                net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.thirdrailsystems.client.ClientSelection.onClickTrack(pos));
            return;
        }

        if (!event.getEntity().isShiftKeyDown() || !(event.getEntity() instanceof ServerPlayer player))
            return;
        ServerLevel level = player.serverLevel();
        ThirdRailSavedData data = ThirdRailSavedData.get(level);
        byte sides = data.get(pos);
        if (sides == 0)
            return;
        data.set(pos, (byte) 0);
        ModNetwork.syncChunk(level, new ChunkPos(pos));
        if (!player.getAbilities().instabuild)
            player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.THIRD_RAIL.get(), Integer.bitCount(sides)));
        level.playSound(null, pos, SoundEvents.NETHERITE_BLOCK_BREAK, SoundSource.BLOCKS, 0.8f, 1.2f);
        player.displayClientMessage(Component.translatable("create_third_rail_systems.msg.removed"), true);
    }

    /** Wird ein Gleis abgebaut, verschwindet auch die Stromschiene darauf (und fällt als Item heraus). */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level))
            return;
        ThirdRailSavedData data = ThirdRailSavedData.get(level);
        BlockPos pos = event.getPos();
        byte sides = data.get(pos);
        if (sides == 0)
            return;
        data.set(pos, (byte) 0);
        ModNetwork.syncChunk(level, new ChunkPos(pos));
        if (event.getPlayer() == null || !event.getPlayer().getAbilities().instabuild)
            Block.popResource(level, pos, new ItemStack(ModItems.THIRD_RAIL.get(), Integer.bitCount(sides)));
    }

    /** Ein Spieler bekommt einen Chunk zu sehen: ThirdRailSystems darin mitschicken. */
    @SubscribeEvent
    public static void onChunkWatch(ChunkWatchEvent.Watch event) {
        ModNetwork.syncChunkTo(event.getPlayer(), event.getLevel(), event.getPos());
    }

    /**
     * Alle 5 Sekunden: ThirdRailSystems entfernen, deren Gleis nicht mehr da ist
     * (z. B. durch Explosionen oder wenn Create Gleise selbst umbaut).
     */
    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level))
            return;
        if (level.getGameTime() % 100 != 0)
            return;
        ThirdRailSavedData data = ThirdRailSavedData.get(level);
        Map<ChunkPos, List<BlockPos>> invalid = new HashMap<>();
        for (long key : List.copyOf(data.chunkKeys())) {
            ChunkPos chunk = new ChunkPos(key);
            if (!level.hasChunk(chunk.x, chunk.z))
                continue;
            for (BlockPos pos : data.chunk(chunk).keySet())
                if (ThirdRailPath.straightShape(level.getBlockState(pos)) == null)
                    invalid.computeIfAbsent(chunk, c -> new ArrayList<>()).add(pos);
        }
        invalid.forEach((chunk, list) -> {
            for (BlockPos pos : list) {
                int count = Integer.bitCount(data.get(pos));
                data.set(pos, (byte) 0);
                Block.popResource(level, pos, new ItemStack(ModItems.THIRD_RAIL.get(), count));
            }
            ModNetwork.syncChunk(level, chunk);
        });

        // Kurven, die es nicht mehr gibt (Kurve abgebaut oder umgebaut)
        Map<ChunkPos, List<CurveKey>> invalidCurves = new HashMap<>();
        for (long key : List.copyOf(data.curveChunkKeys())) {
            ChunkPos chunk = new ChunkPos(key);
            if (!level.hasChunk(chunk.x, chunk.z))
                continue;
            for (CurveKey curve : data.curves(chunk).keySet())
                if (CurveRailPacket.connection(level, curve) == null
                    || !ThirdRailPath.isSupported(CurveRailPacket.connection(level, curve).getMaterial()))
                    invalidCurves.computeIfAbsent(chunk, c -> new ArrayList<>()).add(curve);
        }
        invalidCurves.forEach((chunk, list) -> {
            for (CurveKey curve : list) {
                CurveEntry entry = data.getCurve(curve);
                data.setCurve(curve, null);
                if (entry != null)
                    Block.popResource(level, curve.a(),
                        new ItemStack(ModItems.THIRD_RAIL.get(), entry.cost() * Integer.bitCount(entry.sides())));
            }
            ModNetwork.syncChunk(level, chunk);
        });
    }
}
