package com.thirdrailsystems;

import static com.thirdrailsystems.ThirdRailSystems.REGISTRATE;

import com.tterrag.registrate.util.entry.ItemEntry;

/** Unsere Items. Aussehen (Modell/Textur), Namen und Rezepte liegen in src/main/resources. */
public class ModItems {

    /** Seitlich bestrichen (die ursprüngliche Stromschiene, daher der kurze Name). */
    public static final ItemEntry<ThirdRailItem> THIRD_RAIL = REGISTRATE.item("third_rail",
            p -> new ThirdRailItem(p, RailType.SIDE))
        .model((ctx, prov) -> {})
        .register();

    /** Von unten bestrichen. */
    public static final ItemEntry<ThirdRailItem> THIRD_RAIL_BOTTOM = REGISTRATE.item("third_rail_bottom",
            p -> new ThirdRailItem(p, RailType.BOTTOM))
        .model((ctx, prov) -> {})
        .register();

    /** Von oben bestrichen. */
    public static final ItemEntry<ThirdRailItem> THIRD_RAIL_TOP = REGISTRATE.item("third_rail_top",
            p -> new ThirdRailItem(p, RailType.TOP))
        .model((ctx, prov) -> {})
        .register();

    public static void init() {}
}
