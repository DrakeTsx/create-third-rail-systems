package com.thirdrailsystems;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** Eigener Reiter im Kreativ-Inventar mit allen Sachen der Mod. Die Reihenfolge hier ist die im Spiel. */
public class ModCreativeTab {

    private static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ThirdRailSystems.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup." + ThirdRailSystems.MOD_ID))
        .icon(() -> new ItemStack(ModItems.THIRD_RAIL.get()))
        .displayItems((params, output) -> {
            // Stromschiene und Zug
            output.accept(ModItems.THIRD_RAIL.get());
            output.accept(ModItems.THIRD_RAIL_BOTTOM.get());
            output.accept(ModItems.THIRD_RAIL_TOP.get());
            output.accept(ModBlocks.CURRENT_COLLECTOR.get());
            output.accept(ModBlocks.WARNING_SIGN.get());
            // Bahnhof
            output.accept(ModBlocks.TICKET_MACHINE.get());
            output.accept(ModBlocks.SNACK_MACHINE.get());
            output.accept(ModBlocks.DRINK_MACHINE.get());
            output.accept(ModBlocks.TRASH_BIN.get());
            output.accept(ModBlocks.RECYCLING_STATION.get());
            output.accept(ModBlocks.ASHTRAY.get());
            output.accept(ModBlocks.WALL_ASHTRAY.get());
        })
        .build());

    public static void register(IEventBus modEventBus) {
        TABS.register(modEventBus);
    }
}
