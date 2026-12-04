package com.thirdrailsystems;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.TrackShape;
import com.thirdrailsystems.ThirdRailPath.CoverKey;
import com.thirdrailsystems.ThirdRailPath.CurveKey;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Wo die Enden einer Stromschiene liegen – für gerade Stücke und Kurven, auf Server und Client gleich.
 * Damit erkennen wir, welche Stücke zusammenhängen (für Auflaufschrägen und "ganzen Abschnitt gestalten").
 */
public final class RailGeometry {

    /** Höhe der Gleispunkte über der Blockunterkante (wie bei Create-Kurven). */
    public static final double V_BASE = 3 / 16.0;
    /** Wie nah zwei Enden beieinander liegen müssen, um als verbunden zu gelten (in Blöcken). */
    public static final double MATCH_DISTANCE = 0.3;

    private RailGeometry() {}

    /**
     * Ein Ende: Punkt (Mitte der Stromschiene, in Weltkoordinaten), Richtung aus der Schiene heraus,
     * Richtung nach außen (weg vom Gleis) und zu welchem Stück es gehört.
     */
    public record RailEnd(Vec3 point, Vec3 dirOut, Vec3 outward, CoverKey owner, RailType type) {
        /** Zwei Enden gehören zusammen, wenn sie aufeinanderliegen, gegeneinander zeigen und gleich gebaut sind. */
        public boolean connectsTo(RailEnd other) {
            return other != this && other.type == type
                && other.point.distanceToSqr(point) <= MATCH_DISTANCE * MATCH_DISTANCE
                && other.dirOut.dot(dirOut) < -0.5;
        }
    }

    public static List<RailEnd> straightEnds(BlockPos pos, TrackShape shape, byte side, RailType type) {
        ThirdRailPath.Straight g = ThirdRailPath.straight(shape);
        Vec3 dir = new Vec3(g.dx(), 0, g.dz());
        Vec3 outward = new Vec3(g.nx(side), 0, g.nz(side));
        Vec3 center = new Vec3(pos.getX() + g.ox(), pos.getY() + V_BASE, pos.getZ() + g.oz())
            .add(outward.scale(ThirdRailPath.RAIL_CENTER_OFFSET));
        CoverKey owner = CoverKey.straight(pos, side);
        return List.of(
            new RailEnd(center.add(dir.scale(g.w1())), dir, outward, owner, type),
            new RailEnd(center.add(dir.scale(g.w0())), dir.scale(-1), outward, owner, type));
    }

    /** Die beiden Enden einer Kurve auf einer Seite (Seite bezogen auf die Richtung von a nach b). */
    public static List<RailEnd> curveEnds(CurveKey key, BezierConnection bc, byte side, RailType type) {
        double sign = side == ThirdRailPath.SIDE_B ? -1 : 1;
        Vec3 base = Vec3.atLowerCornerOf(key.a());
        Vec3 firstPos = null, firstNormal = null, firstTangent = null;
        Vec3 lastPos = null, lastNormal = null, lastTangent = null;
        for (BezierConnection.Segment seg : bc) {
            if (firstPos == null) {
                firstPos = seg.position;
                firstNormal = seg.normal;
                firstTangent = seg.derivative;
            }
            lastPos = seg.position;
            lastNormal = seg.normal;
            lastTangent = seg.derivative;
        }
        List<RailEnd> ends = new ArrayList<>();
        if (firstPos == null)
            return ends;
        CoverKey owner = CoverKey.curve(key, side);
        double uc = ThirdRailPath.RAIL_CENTER_OFFSET;
        Vec3 o1 = firstNormal.scale(sign), o2 = lastNormal.scale(sign);
        ends.add(new RailEnd(base.add(firstPos).add(o1.scale(uc)), firstTangent.normalize().scale(-1), o1, owner, type));
        ends.add(new RailEnd(base.add(lastPos).add(o2.scale(uc)), lastTangent.normalize(), o2, owner, type));
        return ends;
    }

    /** Enden eines beliebigen Stücks, oder eine leere Liste wenn es das Stück nicht (mehr) gibt. */
    public static List<RailEnd> ends(net.minecraft.world.level.BlockGetter level, CoverKey piece,
                                     @Nullable BezierConnection curve, RailType type) {
        if (piece.isCurve())
            return curve == null ? List.of() : curveEnds(piece.curve(), curve, piece.side(), type);
        TrackShape shape = ThirdRailPath.straightShape(level.getBlockState(piece.a()));
        return shape == null ? List.of() : straightEnds(piece.a(), shape, piece.side(), type);
    }
}
