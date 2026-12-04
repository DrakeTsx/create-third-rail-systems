package com.thirdrailsystems;

import static com.thirdrailsystems.ThirdRailSystems.REGISTRATE;

import com.thirdrailsystems.deco.TallDecoBlock;
import com.thirdrailsystems.deco.StandingDecoBlock;
import com.thirdrailsystems.deco.WallDecoBlock;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

/** Unsere Blöcke. Aussehen (Modelle), Namen, Drops und Rezepte liegen als Dateien in src/main/resources. */
public class ModBlocks {

    public static final BlockEntry<CurrentCollectorBlock> CURRENT_COLLECTOR =
        REGISTRATE.block("current_collector", CurrentCollectorBlock::new)
            .properties(p -> p.mapColor(MapColor.METAL)
                .strength(1.5f)
                .sound(SoundType.METAL)
                .noOcclusion())
            .blockstate((ctx, prov) -> {})
            .item()
            .model((ctx, prov) -> {})
            .build()
            .register();

    // ---------------- Bahnhofs-Deko ----------------

    public static final BlockEntry<WallDecoBlock> WARNING_SIGN = REGISTRATE.block("warning_sign",
            p -> new WallDecoBlock(p, 2, 2, 15, 14, 14, 16))
        .properties(p -> p.mapColor(MapColor.COLOR_YELLOW).strength(1f).sound(SoundType.METAL).noOcclusion()
            .noCollission())
        .blockstate((ctx, prov) -> {})
        .item().model((ctx, prov) -> {}).build()
        .register();

    public static final BlockEntry<TallDecoBlock> TICKET_MACHINE = tall("ticket_machine", 12, 16);
    public static final BlockEntry<TallDecoBlock> SNACK_MACHINE = tall("snack_machine", 14, 16);
    public static final BlockEntry<TallDecoBlock> DRINK_MACHINE = tall("drink_machine", 14, 16);

    public static final BlockEntry<StandingDecoBlock> TRASH_BIN = standing("trash_bin", 2.5, 0, 1.5, 13.5, 15, 14);
    public static final BlockEntry<StandingDecoBlock> RECYCLING_STATION = standing("recycling_station", 0.5, 0, 3, 15.5, 15, 14);
    public static final BlockEntry<StandingDecoBlock> ASHTRAY = standing("ashtray", 5, 0, 5, 11, 14, 11);

    public static final BlockEntry<WallDecoBlock> WALL_ASHTRAY = REGISTRATE.block("wall_ashtray",
            p -> new WallDecoBlock(p, 4.5, 5, 12, 11.5, 12, 16))
        .properties(p -> p.mapColor(MapColor.METAL).strength(1.5f).sound(SoundType.METAL).noOcclusion())
        .blockstate((ctx, prov) -> {})
        .item().model((ctx, prov) -> {}).build()
        .register();

    private static BlockEntry<StandingDecoBlock> standing(String name, double x1, double y1, double z1,
                                                          double x2, double y2, double z2) {
        return REGISTRATE.block(name, p -> new StandingDecoBlock(p, x1, y1, z1, x2, y2, z2))
            .properties(p -> p.mapColor(MapColor.METAL).strength(1.5f).sound(SoundType.METAL).noOcclusion())
            .blockstate((ctx, prov) -> {})
            .item().model((ctx, prov) -> {}).build()
            .register();
    }

    private static BlockEntry<TallDecoBlock> tall(String name, double depth, double upperHeight) {
        return REGISTRATE.block(name, p -> new TallDecoBlock(p, depth, upperHeight))
            .properties(p -> p.mapColor(MapColor.METAL).strength(3f, 6f).sound(SoundType.METAL).noOcclusion()
                .requiresCorrectToolForDrops())
            .blockstate((ctx, prov) -> {})
            .item().model((ctx, prov) -> {}).build()
            .register();
    }

    public static void init() {}
}
