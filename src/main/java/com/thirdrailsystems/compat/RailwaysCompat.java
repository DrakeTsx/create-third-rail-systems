package com.thirdrailsystems.compat;

import java.lang.reflect.Method;

import com.simibubi.create.content.trains.bogey.BogeyStyle;
import com.thirdrailsystems.ThirdRailSystems;
import com.thirdrailsystems.bogey.ModBogeyStyles;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModList;

/**
 * Optionale Anbindung an Steam 'n' Rails: Unsere Drehgestelle erscheinen in dessen Drehgestell-Menü
 * in einer eigenen Kategorie "Third-Rail-Systems".
 *
 * Steam 'n' Rails ist KEINE Pflicht. Deshalb rufen wir dessen Schnittstelle (BogeyMenuManager) über
 * "Reflection" auf: Wir suchen die Klassen erst zur Laufzeit. Ist Steam 'n' Rails nicht installiert,
 * passiert einfach nichts.
 */
public final class RailwaysCompat {

    private static final String RAILWAYS_MOD_ID = "railways";
    private static final String API = "com.railwayteam.railways.api.bogeymenu.v0.";
    /** Darstellungsgröße im Menü (Standardwert von Steam 'n' Rails). */
    private static final float MENU_SCALE = 23f;

    private RailwaysCompat() {}

    public static void register() {
        if (!ModList.get().isLoaded(RAILWAYS_MOD_ID))
            return;
        try {
            Class<?> managerClass = Class.forName(API + "BogeyMenuManager");
            Class<?> categoryClass = Class.forName(API + "entry.CategoryEntry");
            Object manager = managerClass.getField("INSTANCE").get(null);
            Method registerCategory = managerClass.getMethod("registerCategory", Component.class, ResourceLocation.class);
            Method addToCategory = managerClass.getMethod("addToCategory", categoryClass, BogeyStyle.class,
                ResourceLocation.class, float.class);

            Object category = registerCategory.invoke(manager,
                Component.translatable(ThirdRailSystems.MOD_ID + ".gui.bogey_menu.category.sbahn"),
                ThirdRailSystems.id("bogey_menu/category/sbahn"));

            addToCategory.invoke(manager, category, ModBogeyStyles.SBAHN, icon("sbahn"), MENU_SCALE);
            addToCategory.invoke(manager, category, ModBogeyStyles.SBAHN_BOTTOM, icon("sbahn_bottom"), MENU_SCALE);
            addToCategory.invoke(manager, category, ModBogeyStyles.SBAHN_TOP, icon("sbahn_top"), MENU_SCALE);
            addToCategory.invoke(manager, category, ModBogeyStyles.SBAHN_PLAIN, icon("sbahn_plain"), MENU_SCALE);
            org.slf4j.LoggerFactory.getLogger(ThirdRailSystems.MOD_ID)
                .info("S-Bahn-Drehgestelle im Drehgestell-Menü von Steam 'n' Rails eingetragen");
        } catch (ReflectiveOperationException | RuntimeException e) {
            // Andere Version von Steam 'n' Rails mit geänderter Schnittstelle: Menü-Eintrag einfach weglassen.
            org.slf4j.LoggerFactory.getLogger(ThirdRailSystems.MOD_ID)
                .warn("Steam 'n' Rails gefunden, aber Drehgestell-Menü konnte nicht ergänzt werden", e);
        }
    }

    private static ResourceLocation icon(String name) {
        return ThirdRailSystems.id("textures/gui/bogey_icons/" + name + "_icon.png");
    }
}
