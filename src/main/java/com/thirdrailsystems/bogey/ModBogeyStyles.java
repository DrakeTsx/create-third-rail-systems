package com.thirdrailsystems.bogey;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllBogeyStyles;
import com.simibubi.create.content.trains.bogey.BogeySizes;
import com.simibubi.create.content.trains.bogey.BogeyStyle;
import org.jetbrains.annotations.Nullable;

import com.thirdrailsystems.RailType;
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

    /** S-Bahn-Drehgestell mit Schleifschuhen auf beiden Seiten, seitlich bestrichen (Hamburg). */
    public static final BogeyStyle SBAHN = style("sbahn", RailType.SIDE);
    /** Schleifschuhe drücken von unten gegen die Stromschiene (z. B. Berlin). */
    public static final BogeyStyle SBAHN_BOTTOM = style("sbahn_bottom", RailType.BOTTOM);
    /** Schleifschuhe gleiten oben auf der Stromschiene (z. B. London). */
    public static final BogeyStyle SBAHN_TOP = style("sbahn_top", RailType.TOP);
    /** Gleiches Drehgestell ohne Schleifschuhe (für Wagen ohne Stromabnehmer). */
    public static final BogeyStyle SBAHN_PLAIN = style("sbahn_plain", null);

    /** shoes = Bauart der Schleifschuhe, oder null für ein Drehgestell ohne Stromabnehmer. */
    private static BogeyStyle style(String name, @Nullable RailType shoes) {
        return new BogeyStyle.Builder(ThirdRailSystems.id(name), AllBogeyStyles.STANDARD_CYCLE_GROUP)
            .displayName(Component.translatable(ThirdRailSystems.MOD_ID + ".bogey.style." + name))
            .size(BogeySizes.SMALL, AllBlocks.SMALL_BOGEY,
                () -> () -> new BogeyStyle.SizeRenderer(new SBahnBogeyRenderer(shoes),
                    (ctx, partialTick, inContraption) -> new SBahnBogeyVisual(ctx, partialTick, inContraption, shoes)))
            .build();
    }

    /** Wird im Konstruktor der Mod aufgerufen, damit die Stile früh genug angemeldet sind. */
    public static void init() {}
}
