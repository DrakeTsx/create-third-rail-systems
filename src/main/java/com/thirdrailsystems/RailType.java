package com.thirdrailsystems;

import org.jetbrains.annotations.Nullable;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Die drei Bauarten der Stromschiene.
 *
 *  - SIDE:   seitlich bestrichen (z. B. S-Bahn Hamburg) – Schuh drückt von der Gleisseite gegen die Schiene
 *  - BOTTOM: von unten bestrichen (z. B. S-Bahn Berlin, U-Bahn Hamburg) – Schiene hängt kopfüber, oben abgedeckt
 *  - TOP:    von oben bestrichen (z. B. London, New York) – Schiene steht auf Isolatoren, darüber ein Schutzbrett
 *
 * Die Maße (u = seitlich ab Gleismitte, v = Höhe ab Unterkante des Gleisblocks) passen zu den Modellen
 * aus tools/generate_resources.py und werden für Vorschau-Umrisse und das Anklicken der Abdeckung gebraucht.
 */
public enum RailType {
    SIDE(0, "", 1.32, 1.66, 0.56, 0.90),
    BOTTOM(1, "bottom_", 1.34, 1.68, 0.62, 0.84),
    TOP(2, "top_", 1.30, 1.72, 0.32, 0.68);

    /** Nummer, wie sie gespeichert wird (2 Bit). */
    public final int id;
    /** Vorsilbe der Modellnamen (seitlich hat keine, damit alte Modelle gleich heißen). */
    public final String modelPrefix;
    public final double uMin, uMax, vMin, vMax;

    RailType(int id, String modelPrefix, double uMin, double uMax, double vMin, double vMax) {
        this.id = id;
        this.modelPrefix = modelPrefix;
        this.uMin = uMin;
        this.uMax = uMax;
        this.vMin = vMin;
        this.vMax = vMax;
    }

    public static RailType byId(int id) {
        return switch (id) {
            case 1 -> BOTTOM;
            case 2 -> TOP;
            default -> SIDE;
        };
    }

    /** Das Item dieser Bauart. */
    public Item item() {
        return switch (this) {
            case BOTTOM -> ModItems.THIRD_RAIL_BOTTOM.get();
            case TOP -> ModItems.THIRD_RAIL_TOP.get();
            default -> ModItems.THIRD_RAIL.get();
        };
    }

    /** Bauart des Gegenstands, oder null wenn es keine Stromschiene ist. */
    @Nullable
    public static RailType of(ItemStack stack) {
        return stack.getItem() instanceof ThirdRailItem item ? item.type() : null;
    }
}
