package com.thirdrailsystems;

import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.content.trains.track.TrackShape;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;

/**
 * 3D-Modelle der Stromschiene, die wir selbst entlang der Gleise zeichnen.
 * Diese Klasse wird nur auf dem Client geladen (siehe ThirdRailSystems.java).
 */
public class ModPartialModels {

    private static final Map<String, PartialModel> RAILS = new HashMap<>();
    private static final Map<String, PartialModel> BRACKETS = new HashMap<>();
    /** Abdeckungen (Schutzhaube) als eigene Modelle, damit sie umgestaltet werden können. */
    private static final Map<String, PartialModel> COVERS = new HashMap<>();
    public static final PartialModel CURVE_RAIL_COVER = PartialModel.of(ThirdRailSystems.id("block/third_rail/curve_rail_cover"));
    public static final PartialModel RAMP_COVER = PartialModel.of(ThirdRailSystems.id("block/third_rail/ramp_cover"));
    public static final PartialModel RAMP_MIRRORED_COVER = PartialModel.of(ThirdRailSystems.id("block/third_rail/ramp_mirrored_cover"));

    /** Ein Stück Stromschiene für Kurven (1 Block lang, wird passend gestreckt und gedreht). */
    public static final PartialModel CURVE_RAIL = PartialModel.of(ThirdRailSystems.id("block/third_rail/curve_rail"));
    /** Halterung für Kurven. */
    public static final PartialModel CURVE_BRACKET = PartialModel.of(ThirdRailSystems.id("block/third_rail/curve_bracket"));

    /** S-Bahn-Drehgestell: Rahmen (fest), Schleifschuhe (fest, nur beim Stil mit Stromabnehmer) und ein Radsatz (dreht sich). */
    public static final PartialModel SBAHN_BOGEY_FRAME = PartialModel.of(ThirdRailSystems.id("block/bogey/sbahn_frame"));
    public static final PartialModel SBAHN_BOGEY_SHOES = PartialModel.of(ThirdRailSystems.id("block/bogey/sbahn_shoes"));
    public static final PartialModel SBAHN_BOGEY_WHEELS = PartialModel.of(ThirdRailSystems.id("block/bogey/sbahn_wheels"));

    /** Auflaufschräge am Ende einer Stromschiene (und gespiegelte Variante). */
    public static final PartialModel RAMP = PartialModel.of(ThirdRailSystems.id("block/third_rail/ramp"));
    public static final PartialModel RAMP_MIRRORED = PartialModel.of(ThirdRailSystems.id("block/third_rail/ramp_mirrored"));

    static {
        for (String side : new String[] { "a", "b" })
            for (String shape : new String[] { "zo", "xo", "pd", "nd" }) {
                RAILS.put(side + "_" + shape,
                    PartialModel.of(ThirdRailSystems.id("block/third_rail/" + shape + "_" + side)));
                COVERS.put(side + "_" + shape,
                    PartialModel.of(ThirdRailSystems.id("block/third_rail/" + shape + "_" + side + "_cover")));
                BRACKETS.put(side + "_" + shape,
                    PartialModel.of(ThirdRailSystems.id("block/third_rail/bracket_" + shape + "_" + side)));
            }
    }

    @Nullable
    public static PartialModel rail(byte side, TrackShape shape) {
        return RAILS.get(key(side, shape));
    }

    @Nullable
    public static PartialModel bracket(byte side, TrackShape shape) {
        return BRACKETS.get(key(side, shape));
    }

    @Nullable
    public static PartialModel cover(byte side, TrackShape shape) {
        return COVERS.get(key(side, shape));
    }

    private static String key(byte side, TrackShape shape) {
        return (side == ThirdRailPath.SIDE_B ? "b" : "a") + "_" + shape.getSerializedName();
    }

    /** Sorgt dafür, dass die Modelle früh genug angemeldet werden (beim Start des Clients). */
    public static void init() {}
}
