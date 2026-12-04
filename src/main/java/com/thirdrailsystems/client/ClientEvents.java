package com.thirdrailsystems.client;

import com.simibubi.create.AllItems;
import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.content.trains.track.TrackBlockOutline;
import com.thirdrailsystems.RailType;
import com.thirdrailsystems.ThirdRailItem;
import com.thirdrailsystems.ThirdRailSystems;
import com.thirdrailsystems.ThirdRailPath;
import com.thirdrailsystems.ThirdRailPath.CoverKey;
import com.thirdrailsystems.ThirdRailPath.CurveKey;
import com.thirdrailsystems.network.CurveRailPacket;
import com.thirdrailsystems.network.ModNetwork;
import com.thirdrailsystems.network.SetCoverPacket;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Ereignisse nur beim Spieler (Client): Mausrad, Hinweise, Zeichnen, Aufräumen. */
@Mod.EventBusSubscriber(modid = ThirdRailSystems.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ClientEvents {

    private static boolean wasHolding;
    private static boolean wasOnCurve;
    private static boolean wasOnCover;

    /** Shift + Mausrad mit der Stromschiene in der Hand: Seite wechseln. */
    @SubscribeEvent
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || !Screen.hasShiftDown())
            return;
        if (ThirdRailItem.heldType(mc.player) == null)
            return;
        if (event.getScrollDelta() == 0)
            return;
        ClientSelection.toggleSide();
        event.setCanceled(true);
    }

    /**
     * Rechtsklick auf eine Kurve mit der Stromschiene in der Hand.
     * Läuft vor Create (das Kurven-Klicks sonst selbst abfängt) und schickt den Wunsch an den Server.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onClickInput(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem())
            return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null)
            return;
        if (RailType.of(mc.player.getItemInHand(event.getHand())) == null)
            return;
        TrackBlockOutline.BezierPointSelection curve = TrackBlockOutline.result;
        if (curve == null)
            return;

        CurveKey key = CurveKey.of(curve.blockEntity().getBlockPos(), curve.loc().curveTarget());
        ModNetwork.CHANNEL.sendToServer(
            new CurveRailPacket(key.a(), key.b(), ClientSelection.side(), mc.player.isShiftKeyDown()));
        event.setCanceled(true);
        event.setSwingHand(true);
    }

    /**
     * Rechtsklick mit einem Block (oder dem Create-Schraubenschlüssel) auf die Abdeckung einer Stromschiene:
     * Abdeckung im Aussehen des Blocks gestalten (wie bei Copycat-Blöcken). Shift = ganzer Abschnitt.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onClickCover(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() || event.getHand() != InteractionHand.MAIN_HAND)
            return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null)
            return;
        if (!SetCoverPacket.isCoverTool(mc.player.getMainHandItem()))
            return;
        CoverPicker.Hit hit = CoverPicker.pick();
        if (hit == null || blockedByRealBlock(mc, hit))
            return;

        CoverKey piece = hit.piece();
        ModNetwork.CHANNEL.sendToServer(new SetCoverPacket(piece.a(), piece.b(), piece.side(), mc.player.isShiftKeyDown()));
        event.setCanceled(true);
        event.setSwingHand(true);
    }

    /** Steht ein echter Block (außer dem Gleis selbst) näher vor dem Spieler als die Stromschiene? */
    static boolean blockedByRealBlock(Minecraft mc, CoverPicker.Hit hit) {
        if (!(mc.hitResult instanceof BlockHitResult bhr) || mc.hitResult.getType() != HitResult.Type.BLOCK)
            return false;
        if (mc.level.getBlockState(bhr.getBlockPos()).getBlock() instanceof TrackBlock)
            return false;
        return bhr.getLocation().distanceTo(mc.player.getEyePosition(mc.getFrameTime())) < hit.distance() - 0.05;
    }

    /** Hinweis über der Hotbar, solange man die Stromschiene hält. */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END)
            return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null)
            return;
        // Hinweis beim Gestalten der Abdeckung
        boolean coverTool = SetCoverPacket.isCoverTool(mc.player.getMainHandItem());
        CoverPicker.Hit coverHit = coverTool ? CoverPicker.pick() : null;
        boolean onCover = coverHit != null && !blockedByRealBlock(mc, coverHit);
        if (onCover && (!wasOnCover || mc.player.tickCount % 20 == 0)) {
            boolean reset = AllItems.WRENCH.isIn(mc.player.getMainHandItem());
            mc.player.displayClientMessage(Component.translatable(
                reset ? "create_third_rail_systems.hint.cover_reset" : "create_third_rail_systems.hint.cover"), true);
        }
        wasOnCover = onCover;

        boolean holding = ThirdRailItem.heldType(mc.player) != null;
        boolean onCurve = TrackBlockOutline.result != null;
        if (holding && (!wasHolding || onCurve != wasOnCurve || mc.player.tickCount % 40 == 0))
            showHint();
        wasHolding = holding;
        wasOnCurve = onCurve;
    }

    public static void showHint() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null)
            return;
        String side = ThirdRailPath.sideName(ClientSelection.side());
        String key = TrackBlockOutline.result != null ? "create_third_rail_systems.hint.curve"
            : ClientSelection.start() == null ? "create_third_rail_systems.hint.no_start" : "create_third_rail_systems.hint.has_start";
        mc.player.displayClientMessage(Component.translatable(key, side), true);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS)
            ThirdRailRenderer.renderRails(event);
        else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            ThirdRailRenderer.renderPreview(event);
            ThirdRailRenderer.renderCoverPreview(event);
        }
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getLevel().isClientSide())
            ClientThirdRailData.removeChunk(event.getChunk().getPos());
    }

    /** Welt/Dimension wird gewechselt: alte Daten verwerfen (der Server schickt die neuen). */
    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide())
            ClientThirdRailData.clear();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientThirdRailData.clear();
        ThirdRailEnds.reset();
        CoverRetexturer.clearCache();
        ClientSelection.reset();
    }
}
