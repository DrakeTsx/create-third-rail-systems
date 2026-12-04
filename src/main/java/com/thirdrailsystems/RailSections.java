package com.thirdrailsystems;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.simibubi.create.content.trains.track.BezierConnection;
import com.thirdrailsystems.RailGeometry.RailEnd;
import com.thirdrailsystems.ThirdRailPath.CoverKey;
import com.thirdrailsystems.ThirdRailPath.CurveEntry;
import com.thirdrailsystems.ThirdRailPath.CurveKey;
import com.thirdrailsystems.data.ThirdRailSavedData;
import com.thirdrailsystems.network.CurveRailPacket;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/**
 * Findet alle Stücke, die mit einem Startstück durchgehend verbunden sind (gleiche Seite, ohne Lücke) –
 * also einen "Abschnitt" zwischen zwei Auflaufschrägen. Läuft auf dem Server.
 */
public final class RailSections {

    /** Höchstens so viele Stücke auf einmal. */
    public static final int MAX_PIECES = 512;

    private RailSections() {}

    public static Set<CoverKey> section(ServerLevel level, ThirdRailSavedData data, CoverKey start) {
        // Kurven nach ihren Endblöcken nachschlagen können
        Map<BlockPos, List<CurveKey>> curvesByEnd = new HashMap<>();
        for (long chunkKey : data.curveChunkKeys())
            for (CurveKey key : data.curves(new ChunkPos(chunkKey)).keySet()) {
                curvesByEnd.computeIfAbsent(key.a(), k -> new ArrayList<>()).add(key);
                curvesByEnd.computeIfAbsent(key.b(), k -> new ArrayList<>()).add(key);
            }

        Set<CoverKey> found = new LinkedHashSet<>();
        ArrayDeque<CoverKey> queue = new ArrayDeque<>();
        found.add(start);
        queue.add(start);

        while (!queue.isEmpty() && found.size() < MAX_PIECES) {
            CoverKey piece = queue.poll();
            for (RailEnd end : ends(level, data, piece)) {
                for (CoverKey candidate : candidates(level, data, curvesByEnd, end)) {
                    if (found.contains(candidate))
                        continue;
                    for (RailEnd other : ends(level, data, candidate))
                        if (other.connectsTo(end)) {
                            found.add(candidate);
                            queue.add(candidate);
                            break;
                        }
                }
            }
        }
        return found;
    }

    private static List<RailEnd> ends(ServerLevel level, ThirdRailSavedData data, CoverKey piece) {
        BezierConnection bc = piece.isCurve() ? CurveRailPacket.connection(level, piece.curve()) : null;
        byte state;
        if (piece.isCurve()) {
            CurveEntry entry = data.getCurve(piece.curve());
            state = entry == null ? 0 : entry.sides();
        } else {
            state = data.get(piece.a());
        }
        return RailGeometry.ends(level, piece, bc, ThirdRailPath.typeOf(state, piece.side()));
    }

    /** Alle belegten Stücke in der Nähe eines Endpunkts. */
    private static Set<CoverKey> candidates(ServerLevel level, ThirdRailSavedData data,
                                            Map<BlockPos, List<CurveKey>> curvesByEnd, RailEnd end) {
        Set<CoverKey> result = new HashSet<>();
        BlockPos center = BlockPos.containing(end.point());
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, 1, 2))) {
            byte sides = data.get(pos);
            for (byte side : new byte[] { ThirdRailPath.SIDE_A, ThirdRailPath.SIDE_B })
                if ((sides & side) != 0)
                    result.add(CoverKey.straight(pos.immutable(), side));
            List<CurveKey> curves = curvesByEnd.get(pos);
            if (curves != null)
                for (CurveKey key : curves) {
                    CurveEntry entry = data.getCurve(key);
                    if (entry == null)
                        continue;
                    for (byte side : new byte[] { ThirdRailPath.SIDE_A, ThirdRailPath.SIDE_B })
                        if ((entry.sides() & side) != 0)
                            result.add(CoverKey.curve(key, side));
                }
        }
        return result;
    }
}
