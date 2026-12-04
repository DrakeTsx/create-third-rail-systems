package com.thirdrailsystems;

import com.simibubi.create.foundation.data.CreateRegistrate;
import com.thirdrailsystems.bogey.ModBogeyStyles;
import com.thirdrailsystems.compat.RailwaysCompat;
import com.thirdrailsystems.network.ModNetwork;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Hauptklasse der Mod. Forge ruft den Konstruktor beim Start von Minecraft auf.
 */
@Mod(ThirdRailSystems.MOD_ID)
public class ThirdRailSystems {

    /** Die ID der Mod. Muss mit "mod_id" in gradle.properties übereinstimmen. */
    public static final String MOD_ID = "create_third_rail_systems";

    /** Registrate ist ein Hilfswerkzeug (das auch Create benutzt), um Blöcke und Items anzumelden. */
    public static final CreateRegistrate REGISTRATE = CreateRegistrate.create(MOD_ID);

    public ThirdRailSystems() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        REGISTRATE.registerEventListeners(modEventBus);
        ModItems.init();
        ModBlocks.init();
        ModCreativeTab.register(modEventBus);
        ModBogeyStyles.init();
        // Steam 'n' Rails (optional): unsere Drehgestelle in dessen Menü eintragen, wenn alle Mods geladen sind
        modEventBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(RailwaysCompat::register));
        ModNetwork.init();
        // Modelle der Stromschiene nur auf dem Client anmelden
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ModPartialModels::init);
    }

    /** Kurzform für eine ID in unserem Namensraum, z. B. id("abc") = "create_third_rail_systems:abc". */
    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
