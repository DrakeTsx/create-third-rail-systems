package com.thirdrailsystems.bogey;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllBogeyStyles;
import com.simibubi.create.content.trains.bogey.BogeySizes;
import com.simibubi.create.content.trains.bogey.BogeyStyle;
import com.thirdrailsystems.ThirdRailSystems;
import com.thirdrailsystems.client.bogey.SBahnBogeyRenderer;
import com.thirdrailsystems.client.bogey.SBahnBogeyVisual;

import net.minecraft.network.chat.Component;

/**
 * Eigene Drehgestell-Stile.
 *
 * Wir hängen uns an das normale kleine Create-Drehgestell an: Mit dem Create-Schraubenschlüssel auf ein
 * Drehgestell klicken schaltet durch alle Stile. Mit Steam 'n' Rails stehen sie zusätzlich in dessen
 * Drehgestell-Menü (siehe compat/RailwaysCompat).
 * (Ein großes Drehgestell wird beim Umschalten automatisch zum kleinen, weil es unsere Stile nur klein gibt.)
 */
public class ModBogeyStyles {

    /** S-Bahn-Drehgestell mit Schleifschuhen auf beiden Seiten. */
    public static final BogeyStyle SBAHN = new BogeyStyle.Builder(ThirdRailSystems.id("sbahn"),
            AllBogeyStyles.STANDARD_CYCLE_GROUP)
        .displayName(Component.translatable(ThirdRailSystems.MOD_ID + ".bogey.style.sbahn"))
        .size(BogeySizes.SMALL, AllBlocks.SMALL_BOGEY,
            () -> () -> new BogeyStyle.SizeRenderer(new SBahnBogeyRenderer(true),
                (ctx, partialTick, inContraption) -> new SBahnBogeyVisual(ctx, partialTick, inContraption, true)))
        .build();

    /** Gleiches Drehgestell ohne Schleifschuhe (für Wagen ohne Stromabnehmer). */
    public static final BogeyStyle SBAHN_PLAIN = new BogeyStyle.Builder(ThirdRailSystems.id("sbahn_plain"),
            AllBogeyStyles.STANDARD_CYCLE_GROUP)
        .displayName(Component.translatable(ThirdRailSystems.MOD_ID + ".bogey.style.sbahn_plain"))
        .size(BogeySizes.SMALL, AllBlocks.SMALL_BOGEY,
            () -> () -> new BogeyStyle.SizeRenderer(new SBahnBogeyRenderer(false),
                (ctx, partialTick, inContraption) -> new SBahnBogeyVisual(ctx, partialTick, inContraption, false)))
        .build();

    /** Wird im Konstruktor der Mod aufgerufen, damit die Stile früh genug angemeldet sind. */
    public static void init() {}
}
