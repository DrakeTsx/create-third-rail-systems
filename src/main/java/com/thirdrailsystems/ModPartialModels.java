package com.thirdrailsystems;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.content.trains.track.TrackShape;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;

/**
 * 3D-Modelle der Stromschiene, die wir selbst entlang der Gleise zeichnen – für jede Bauart (RailType) ein Satz.
 * Diese Klasse wird nur auf dem Client geladen (siehe ThirdRailSystems.java).
 */
public class ModPartialModels {

    /** Alle Modelle einer Bauart. Die Dateinamen haben die Vorsilbe der Bauart (seitlich: keine). */
    public static final class RailModels {
        private final Map<String, PartialModel> rails = new HashMap<>();
        private final Map<String, PartialModel> covers = new HashMap<>();
        private final Map<String, PartialModel> brackets = new HashMap<>();
        /** Ein Stück Stromschiene für Kurven (1 Block lang, wird passend gestreckt und gedreht) + Abdeckung + Halterung. */
        public final PartialModel curveRail, curveCover, curveBracket;
        /** Auflaufschräge am Ende einer Stromschiene (und gespiegelte Variante), jeweils mit Abdeckung. */
        public final PartialModel ramp, rampMirrored, rampCover, rampMirroredCover;

        private RailModels(RailType type) {
            String p = type.modelPrefix;
            for (String side : new String[] { "a", "b" })
                for (String shape : new String[] { "zo", "xo", "pd", "nd" }) {
                    rails.put(side + "_" + shape, model(p + shape + "_" + side));
                    covers.put(side + "_" + shape, model(p + shape + "_" + side + "_cover"));
                    brackets.put(side + "_" + shape, model(p + "bracket_" + shape + "_" + side));
                }
            curveRail = model(p + "curve_rail");
            curveCover = model(p + "curve_rail_cover");
            curveBracket = model(p + "curve_bracket");
            ramp = model(p + "ramp");
            rampMirrored = model(p + "ramp_mirrored");
            rampCover = model(p + "ramp_cover");
            rampMirroredCover = model(p + "ramp_mirrored_cover");
        }

        private static PartialModel model(String name) {
            return PartialModel.of(ThirdRailSystems.id("block/third_rail/" + name));
        }

        @Nullable
        public PartialModel rail(byte side, TrackShape shape) {
            return rails.get(key(side, shape));
        }

        @Nullable
        public PartialModel cover(byte side, TrackShape shape) {
            return covers.get(key(side, shape));
        }

        @Nullable
        public PartialModel bracket(byte side, TrackShape shape) {
            return brackets.get(key(side, shape));
        }

        private static String key(byte side, TrackShape shape) {
            return (side == ThirdRailPath.SIDE_B ? "b" : "a") + "_" + shape.getSerializedName();
        }
    }

    private static final Map<RailType, RailModels> BY_TYPE = new EnumMap<>(RailType.class);

    static {
        for (RailType type : RailType.values())
            BY_TYPE.put(type, new RailModels(type));
    }

    public static RailModels of(RailType type) {
        return BY_TYPE.get(type);
    }

    /** S-Bahn-Drehgestell: Rahmen (fest), Schleifschuhe je Bauart (fest) und ein Radsatz (dreht sich). */
    public static final PartialModel SBAHN_BOGEY_FRAME = PartialModel.of(ThirdRailSystems.id("block/bogey/sbahn_frame"));
    public static final PartialModel SBAHN_BOGEY_WHEELS = PartialModel.of(ThirdRailSystems.id("block/bogey/sbahn_wheels"));
    private static final Map<RailType, PartialModel> SBAHN_BOGEY_SHOES = new EnumMap<>(RailType.class);

    static {
        for (RailType type : RailType.values())
            SBAHN_BOGEY_SHOES.put(type, PartialModel.of(ThirdRailSystems.id("block/bogey/" + type.modelPrefix + "sbahn_shoes")));
    }

    public static PartialModel bogeyShoes(RailType type) {
        return SBAHN_BOGEY_SHOES.get(type);
    }

    /** Sorgt dafür, dass die Modelle früh genug angemeldet werden (beim Start des Clients). */
    public static void init() {}
}
