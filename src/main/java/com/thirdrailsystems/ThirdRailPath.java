package com.thirdrailsystems;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.content.trains.track.TrackMaterial;
import com.simibubi.create.content.trains.track.TrackShape;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Alles rund um "Wo darf eine Stromschiene liegen?" – wird von Server und Client gemeinsam benutzt.
 *
 * Seiten: Jede gerade Gleisform hat eine feste Richtung (z. B. Nord-Süd). Seite A liegt links davon,
 * Seite B rechts davon (fest in der Welt, unabhängig davon, wie man das Gleis gebaut hat).
 * Gespeichert wird pro Gleisblock (und pro Kurve) ein Byte:
 *   Bit 0 = Seite A belegt, Bit 1 = Seite B belegt (beide gleichzeitig ist erlaubt),
 *   Bits 2-3 = Bauart auf Seite A, Bits 4-5 = Bauart auf Seite B (siehe RailType; 0 = seitlich bestrichen).
 * Alte Welten kennen nur die Bits 0-1 und gelten damit automatisch als "seitlich bestrichen".
 */
public final class ThirdRailPath {

    public static final byte SIDE_A = 1;
    public static final byte SIDE_B = 2;

    /** Höchstens so viele Blöcke auf einmal verlegen. */
    public static final int MAX_LENGTH = 64;

    /** Abstand der Halterungen in Blöcken (gerade / diagonal). */
    public static final int BRACKET_SPACING_STRAIGHT = 4;
    public static final int BRACKET_SPACING_DIAGONAL = 3;

    /** Halterungen in Kurven: alle so viele Blöcke (entlang der Kurve gemessen), beginnend nach CURVE_BRACKET_START. */
    public static final double CURVE_BRACKET_SPACING = 4;
    public static final double CURVE_BRACKET_START = 2;

    /** Seitlicher Abstand der ThirdRailSystems-Mitte zur Gleismitte (passt zu den Modellen). */
    public static final double RAIL_CENTER_OFFSET = 1.49;

    private ThirdRailPath() {}

    // ---------------- Bauart im gespeicherten Byte ----------------

    private static int typeShift(byte side) {
        return side == SIDE_B ? 4 : 2;
    }

    /** Bauart der Stromschiene auf einer Seite. */
    public static RailType typeOf(byte state, byte side) {
        return RailType.byId(((state & 0xFF) >> typeShift(side)) & 3);
    }

    /** Setzt eine Seite (mit Bauart) im gespeicherten Byte. */
    public static byte withSide(byte state, byte side, RailType type) {
        int s = state & 0xFF;
        s &= ~(3 << typeShift(side));
        s |= side | (type.id << typeShift(side));
        return (byte) s;
    }

    /** Entfernt eine Seite (samt Bauart) aus dem gespeicherten Byte. */
    public static byte withoutSide(byte state, byte side) {
        int s = state & 0xFF;
        s &= ~side;
        s &= ~(3 << typeShift(side));
        return (byte) ((s & 3) == 0 ? 0 : s);
    }

    /** Wie viele Seiten belegt sind (0, 1 oder 2). */
    public static int sideCount(byte state) {
        return Integer.bitCount(state & 3);
    }

    public static final byte[] SIDES = { SIDE_A, SIDE_B };

    /**
     * Eine Kurve, eindeutig beschrieben durch ihre beiden Endblöcke (a ist immer der "kleinere", damit
     * dieselbe Kurve immer denselben Schlüssel bekommt). Seite A/B bezieht sich bei Kurven auf die Richtung von a nach b.
     */
    public record CurveKey(BlockPos a, BlockPos b) {
        public static CurveKey of(BlockPos x, BlockPos y) {
            return x.asLong() <= y.asLong() ? new CurveKey(x.immutable(), y.immutable())
                : new CurveKey(y.immutable(), x.immutable());
        }
    }

    /**
     * Ein einzelnes Stück Stromschiene auf einer Seite: entweder ein gerader Gleisblock (b == null)
     * oder eine Kurve (a, b). Dient als Schlüssel für die gewählte Abdeckung.
     */
    public record CoverKey(BlockPos a, @Nullable BlockPos b, byte side) {
        public static CoverKey straight(BlockPos pos, byte side) {
            return new CoverKey(pos.immutable(), null, side);
        }

        public static CoverKey curve(CurveKey key, byte side) {
            return new CoverKey(key.a(), key.b(), side);
        }

        public boolean isCurve() {
            return b != null;
        }

        public CurveKey curve() {
            return new CurveKey(a, b);
        }
    }

    /** Was auf einer Kurve liegt: welche Seiten und wie viele Items pro Seite verbraucht wurden. */
    public record CurveEntry(byte sides, int cost) {}

    /** Gibt die Gleisform zurück, wenn hier ein gerades (oder diagonales) Gleis liegt, sonst null. */
    @Nullable
    public static TrackShape straightShape(BlockState state) {
        if (!(state.getBlock() instanceof TrackBlock track) || !state.hasProperty(TrackBlock.SHAPE))
            return null;
        if (!isSupported(track.getMaterial()))
            return null;
        TrackShape shape = state.getValue(TrackBlock.SHAPE);
        return switch (shape) {
            case ZO, XO, PD, ND -> shape;
            default -> null;
        };
    }

    /**
     * Gleisarten mit anderer Spurweite (z. B. aus Steam 'n' Rails), auf denen die Stromschiene nicht passt:
     * Bei Breitspur läge sie in den Fahrschienen, bei Schmalspur zu weit weg, Monorail hat keine Fahrschienen.
     * Erkannt wird das am Namen des Gleistyps, damit Steam 'n' Rails keine Pflicht-Abhängigkeit wird.
     */
    private static final java.util.Set<String> UNSUPPORTED_TRACK_TYPES = java.util.Set.of(
        "wide_gauge", "narrow_gauge", "monorail");

    public static boolean isSupported(TrackMaterial material) {
        return material == null || !UNSUPPORTED_TRACK_TYPES.contains(material.trackType.id.getPath());
    }

    /** Liegt hier ein Gleis, auf das die Stromschiene wegen der Spurweite nicht passt? */
    public static boolean isUnsupportedTrack(BlockState state) {
        return state.getBlock() instanceof TrackBlock track && !isSupported(track.getMaterial());
    }

    /** Richtung, in die das Gleis verläuft (ein Block weiter). */
    public static Vec3i direction(TrackShape shape) {
        return switch (shape) {
            case ZO -> new Vec3i(0, 0, 1);
            case XO -> new Vec3i(1, 0, 0);
            case PD -> new Vec3i(1, 0, 1);
            case ND -> new Vec3i(-1, 0, 1);
            default -> Vec3i.ZERO;
        };
    }

    /** Soll auf diesem Block eine Halterung gezeichnet werden? (gleichmäßig, nach Weltposition) */
    public static boolean hasBracket(BlockPos pos, TrackShape shape) {
        return switch (shape) {
            case ZO -> Math.floorMod(pos.getZ(), BRACKET_SPACING_STRAIGHT) == 0;
            case XO -> Math.floorMod(pos.getX(), BRACKET_SPACING_STRAIGHT) == 0;
            case PD, ND -> Math.floorMod(pos.getX(), BRACKET_SPACING_DIAGONAL) == 0;
            default -> false;
        };
    }

    public static String sideName(byte side) {
        return side == SIDE_B ? "B" : "A";
    }

    /**
     * Lage einer geraden Gleisform im Block: Mittelpunkt (ox, oz), Richtung (dx, dz) und Anfang/Ende entlang
     * dieser Richtung (w0, w1). Passt zu STRAIGHT_SHAPES in tools/generate_resources.py.
     */
    public record Straight(double ox, double oz, double dx, double dz, double w0, double w1) {
        /** Seitenrichtung (nach außen) für Seite A bzw. B. */
        public double nx(byte side) { return side == SIDE_B ? -dz : dz; }
        public double nz(byte side) { return side == SIDE_B ? dx : -dx; }
    }

    public static Straight straight(TrackShape shape) {
        double s2 = 1 / Math.sqrt(2);
        return switch (shape) {
            case XO -> new Straight(0, 0.5, 1, 0, 0, 1);
            case PD -> new Straight(0.5, 0.5, s2, s2, -s2, s2);
            case ND -> new Straight(0.5, 0.5, -s2, s2, -s2, s2);
            default -> new Straight(0.5, 0, 0, 1, 0, 1);
        };
    }

    /** Ergebnis einer Pfadberechnung: die Blöcke und ggf. eine Fehlermeldung. */
    public record Result(List<BlockPos> blocks, @Nullable Component error) {
        public boolean valid() {
            return error == null && !blocks.isEmpty();
        }
    }

    /** Berechnet alle Gleisblöcke zwischen start und end (beide eingeschlossen). */
    public static Result compute(BlockGetter level, BlockPos start, BlockPos end) {
        List<BlockPos> blocks = new ArrayList<>();
        if (isUnsupportedTrack(level.getBlockState(start)) || isUnsupportedTrack(level.getBlockState(end)))
            return new Result(blocks, Component.translatable("create_third_rail_systems.error.unsupported_gauge"));
        TrackShape shape = straightShape(level.getBlockState(start));
        if (shape == null)
            return new Result(blocks, Component.translatable("create_third_rail_systems.error.not_straight"));
        TrackShape endShape = straightShape(level.getBlockState(end));
        if (endShape == null)
            return new Result(blocks, Component.translatable("create_third_rail_systems.error.not_straight"));
        if (endShape != shape)
            return new Result(blocks, Component.translatable("create_third_rail_systems.error.different_track"));

        Vec3i d = direction(shape);
        BlockPos diff = end.subtract(start);
        int k = d.getX() != 0 ? diff.getX() / d.getX() : diff.getZ() / d.getZ();
        if (diff.getY() != 0 || diff.getX() != d.getX() * k || diff.getZ() != d.getZ() * k)
            return new Result(blocks, Component.translatable("create_third_rail_systems.error.not_in_line"));
        if (Math.abs(k) + 1 > MAX_LENGTH)
            return new Result(blocks, Component.translatable("create_third_rail_systems.error.too_long", MAX_LENGTH));

        int sign = Integer.signum(k);
        for (int i = 0; i <= Math.abs(k); i++) {
            BlockPos pos = start.offset(d.getX() * i * sign, 0, d.getZ() * i * sign);
            if (straightShape(level.getBlockState(pos)) != shape)
                return new Result(blocks, Component.translatable("create_third_rail_systems.error.gap", pos.getX(), pos.getY(), pos.getZ()));
            blocks.add(pos);
        }
        return new Result(blocks, null);
    }

    /**
     * Grobe Box um die Stromschiene in einem Gleisblock (relativ zum Block), für die Vorschau-Umrisse.
     * Die Maße passen zu den Modellen aus tools/generate_resources.py.
     */
    public static AABB railBox(TrackShape shape, byte side, RailType type) {
        Straight g = straight(shape);
        double[] origin = { g.ox(), g.oz() }, dir = { g.dx(), g.dz() };
        double w0 = g.w0(), w1 = g.w1();
        double nx = g.nx(side), nz = g.nz(side);
        double minX = Double.MAX_VALUE, minZ = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
        for (double u : new double[] { type.uMin, type.uMax })
            for (double w : new double[] { w0, w1 }) {
                double x = origin[0] + nx * u + dir[0] * w;
                double z = origin[1] + nz * u + dir[1] * w;
                minX = Math.min(minX, x); maxX = Math.max(maxX, x);
                minZ = Math.min(minZ, z); maxZ = Math.max(maxZ, z);
            }
        return new AABB(minX, type.vMin, minZ, maxX, type.vMax, maxZ);
    }
}
