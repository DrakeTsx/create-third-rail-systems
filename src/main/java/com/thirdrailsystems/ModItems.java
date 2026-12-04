package com.thirdrailsystems;

import static com.thirdrailsystems.ThirdRailSystems.REGISTRATE;

import com.tterrag.registrate.util.entry.ItemEntry;

/** Unsere Items. Aussehen (Modell/Textur), Namen und Rezepte liegen in src/main/resources. */
public class ModItems {

    public static final ItemEntry<ThirdRailItem> THIRD_RAIL = REGISTRATE.item("third_rail", ThirdRailItem::new)
        .model((ctx, prov) -> {})
        .register();

    public static void init() {}
}
