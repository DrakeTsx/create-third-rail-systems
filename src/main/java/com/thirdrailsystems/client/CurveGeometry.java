package com.thirdrailsystems.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.joml.Matrix3f;
import org.joml.Matrix4f;

import com.simibubi.create.content.trains.track.BezierConnection;
import com.thirdrailsystems.RailType;
import com.thirdrailsystems.ThirdRailPath;
import com.thirdrailsystems.ThirdRailPath.CurveKey;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Rechnet aus, wo die Stromschiene entlang einer Create-Kurve liegt.
 *
 * Create teilt jede Kurve in kurze Stücke (Segmente). Für jedes Segment berechnen wir eine Lage
 * (Position + Drehung + Streckung), mit der unser gerades ThirdRailSystems-Stück genau dorthin gezeichnet wird.
 * Alle Angaben sind relativ zum Endblock a der Kurve.
 */
public class CurveGeometry {

    /** Ein Stück der Stromschiene: Lage-Matrix, Matrix für die Lichtberechnung und Block für die Helligkeit. */
    public record Piece(Matrix4f pose, Matrix3f normal, BlockPos lightOffset) {}

    /** Alles, was wir zu einer Kurve brauchen: Schienenstücke, Halterungen und Umrisslinien für die Vorschau. */
    public record Frames(List<Piece> rails, List<Piece> brackets, List<List<Vec3>> outline) {}

    private record CacheKey(CurveKey curve, byte side, RailType type) {}
    private record CacheEntry(BezierConnection connection, Frames frames) {}

    private static final Map<CacheKey, CacheEntry> CACHE = new HashMap<>();

    /** Höhe von Create's Kurvenpunkten über der Blockunterkante (3/16). */
    private static final double V_BASE = 3 / 16.0;

    /** Holt die Lage aus dem Zwischenspeicher oder berechnet sie neu, wenn sich die Kurve geändert hat. */
    public static Frames get(CurveKey key, byte side, RailType type, BezierConnection bc) {
        CacheKey cacheKey = new CacheKey(key, side, type);
        CacheEntry cached = CACHE.get(cacheKey);
        if (cached != null && cached.connection() == bc)
            return cached.frames();
        Frames frames = compute(bc, side, type);
        CACHE.put(cacheKey, new CacheEntry(bc, frames));
        return frames;
    }

    public static void clearCache() {
        CACHE.clear();
    }

    public static Frames compute(BezierConnection bc, byte side, RailType type) {
        double sign = side == ThirdRailPath.SIDE_B ? -1 : 1;
        double uc = ThirdRailPath.RAIL_CENTER_OFFSET;

        // Segment-Punkte einsammeln (Create benutzt dabei immer dasselbe Segment-Objekt, deshalb kopieren)
        List<Vec3> centers = new ArrayList<>();
        List<Vec3> outward = new ArrayList<>();
        List<Vec3> tangents = new ArrayList<>();
        for (BezierConnection.Segment seg : bc) {
            centers.add(seg.position);
            outward.add(seg.normal.scale(sign));
            tangents.add(seg.derivative);
        }

        List<Piece> rails = new ArrayList<>();
        List<Piece> brackets = new ArrayList<>();
        List<List<Vec3>> outline = new ArrayList<>();
        for (int i = 0; i < 4; i++)
            outline.add(new ArrayList<>());

        double length = 0;
        for (int i = 0; i < centers.size(); i++) {
            Vec3 anchor = centers.get(i).add(outward.get(i).scale(uc));

            // Umrisslinien (4 Kanten der Stromschiene) für die Vorschau
            Vec3 up = up(tangents.get(i), outward.get(i), sign);
            int k = 0;
            for (double u : new double[] { type.uMin, type.uMax })
                for (double v : new double[] { type.vMin, type.vMax })
                    outline.get(k++).add(anchor.add(outward.get(i).scale(u - uc)).add(up.scale(v - V_BASE)));

            if (i == 0)
                continue;

            Vec3 prevAnchor = centers.get(i - 1).add(outward.get(i - 1).scale(uc));
            Vec3 o = outward.get(i - 1).add(outward.get(i)).normalize();

            // Schienenstück vom vorigen zum aktuellen Punkt. Bei Seite B andersherum, damit das Modell nicht gespiegelt wird.
            Vec3 origin = sign > 0 ? prevAnchor : anchor;
            Vec3 f = sign > 0 ? anchor.subtract(prevAnchor) : prevAnchor.subtract(anchor);
            rails.add(piece(origin, f, o, centers.get(i)));

            // Halterungen gleichmäßig entlang der Kurve
            double before = length;
            length += centers.get(i).distanceTo(centers.get(i - 1));
            double spacing = ThirdRailPath.CURVE_BRACKET_SPACING, start = ThirdRailPath.CURVE_BRACKET_START;
            if (Math.floor((length - start) / spacing) > Math.floor((before - start) / spacing) && length >= start) {
                Vec3 t = tangents.get(i).normalize().scale(sign);
                brackets.add(piece(anchor, t, outward.get(i), centers.get(i)));
            }
        }
        return new Frames(rails, brackets, outline);
    }

    /** "Oben" passend zur Kurve: senkrecht zu Fahrtrichtung und Seitenrichtung. */
    private static Vec3 up(Vec3 tangent, Vec3 outward, double sign) {
        Vec3 f = tangent.normalize().scale(sign);
        return f.cross(outward).normalize();
    }

    /**
     * Baut die Lage für ein Modellstück:
     *   Modell-X = nach außen (weg vom Gleis), Modell-Y = nach oben, Modell-Z = entlang f (Länge von f).
     */
    private static Piece piece(Vec3 origin, Vec3 f, Vec3 outwardApprox, Vec3 lightPoint) {
        Vec3 fh = f.normalize();
        Vec3 up = fh.cross(outwardApprox).normalize();
        Vec3 o = up.cross(fh).normalize();

        Matrix4f pose = new Matrix4f(
            (float) o.x, (float) o.y, (float) o.z, 0,
            (float) up.x, (float) up.y, (float) up.z, 0,
            (float) f.x, (float) f.y, (float) f.z, 0,
            (float) origin.x, (float) origin.y, (float) origin.z, 1);
        Matrix3f normal = new Matrix3f(
            (float) o.x, (float) o.y, (float) o.z,
            (float) up.x, (float) up.y, (float) up.z,
            (float) fh.x, (float) fh.y, (float) fh.z);
        return new Piece(pose, normal, BlockPos.containing(lightPoint.add(0, 0.5, 0)));
    }
}
