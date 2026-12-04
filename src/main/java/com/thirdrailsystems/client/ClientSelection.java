package com.thirdrailsystems.client;

import org.jetbrains.annotations.Nullable;

import com.thirdrailsystems.ThirdRailPath;
import com.thirdrailsystems.network.ModNetwork;
import com.thirdrailsystems.network.PlaceThirdRailPacket;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * Die aktuelle Auswahl des Spielers: gewählte Seite (Shift+Mausrad) und ggf. der gesetzte Anfang.
 */
public class ClientSelection {

    private static byte side = ThirdRailPath.SIDE_A;
    @Nullable
    private static BlockPos start;

    public static byte side() {
        return side;
    }

    @Nullable
    public static BlockPos start() {
        return start;
    }

    public static void toggleSide() {
        side = side == ThirdRailPath.SIDE_A ? ThirdRailPath.SIDE_B : ThirdRailPath.SIDE_A;
        ClientEvents.showHint();
    }

    /** Rechtsklick auf ein Gleis: erst Anfang setzen, beim zweiten Klick verlegen. */
    public static void onClickTrack(BlockPos pos) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null)
            return;

        if (start == null) {
            if (ThirdRailPath.isUnsupportedTrack(mc.level.getBlockState(pos))) {
                mc.player.displayClientMessage(
                    Component.translatable("create_third_rail_systems.error.unsupported_gauge"), true);
                return;
            }
            if (ThirdRailPath.straightShape(mc.level.getBlockState(pos)) == null) {
                mc.player.displayClientMessage(Component.translatable("create_third_rail_systems.error.not_straight"), true);
                return;
            }
            start = pos.immutable();
            mc.player.displayClientMessage(Component.translatable("create_third_rail_systems.msg.start_set"), true);
            return;
        }

        ThirdRailPath.Result result = ThirdRailPath.compute(mc.level, start, pos);
        if (!result.valid()) {
            // Fehler anzeigen, Anfang bleibt gesetzt – so kann man es direkt nochmal versuchen
            if (result.error() != null)
                mc.player.displayClientMessage(result.error(), true);
            return;
        }
        ModNetwork.CHANNEL.sendToServer(new PlaceThirdRailPacket(start, pos.immutable(), side));
        start = null;
    }

    public static void cancel() {
        if (start == null)
            return;
        start = null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null)
            mc.player.displayClientMessage(Component.translatable("create_third_rail_systems.msg.cancelled"), true);
    }

    public static void reset() {
        start = null;
    }
}
