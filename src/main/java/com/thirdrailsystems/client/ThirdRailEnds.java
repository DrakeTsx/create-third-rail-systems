package com.thirdrailsystems.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.TrackShape;
import com.thirdrailsystems.RailGeometry;
import com.thirdrailsystems.RailGeometry.RailEnd;
import com.thirdrailsystems.ThirdRailPath;
import com.thirdrailsystems.ThirdRailPath.CurveEntry;
import com.thirdrailsystems.ThirdRailPath.CurveKey;
import com.thirdrailsystems.network.CurveRailPacket;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;

/**
 * Findet die "offenen" Enden aller ThirdRailSystems: Stellen, an denen eine Stromschiene aufhört und auf derselben
 * Seite nicht weitergeht. Dort zeichnet der Renderer eine Auflaufschräge.
 *
 * Idee: Jedes gerade Stück und jede Kurve hat zwei Enden. Liegt an derselben Stelle ein anderes Ende, das in die
 * Gegenrichtung zeigt, geht die Schiene dort weiter. Sonst ist das Ende offen.
 * Weil die Enden seitlich neben dem Gleis liegen, werden Seite A und B automatisch richtig auseinandergehalten.
 */
public class ThirdRailEnds {

    private static List<RailEnd> open = List.of();
    private static int builtVersion = -1;
    private static long builtTime = Long.MIN_VALUE;

    /** Liefert die offenen Enden. Wird neu berechnet, wenn sich Daten ändern, sonst höchstens alle 2 Sekunden. */
    public static List<RailEnd> get(ClientLevel level) {
        long time = level.getGameTime();
        if (builtVersion != ClientThirdRailData.version() || time - builtTime > 40 || time < builtTime) {
            open = compute(level);
            builtVersion = ClientThirdRailData.version();
            builtTime = time;
        }
        return open;
    }

    public static void reset() {
        open = List.of();
        builtVersion = -1;
    }

    private static List<RailEnd> compute(ClientLevel level) {
        List<RailEnd> all = new ArrayList<>();

        for (Map<BlockPos, Byte> chunk : ClientThirdRailData.all().values())
            for (Map.Entry<BlockPos, Byte> e : chunk.entrySet()) {
                TrackShape shape = ThirdRailPath.straightShape(level.getBlockState(e.getKey()));
                if (shape == null)
                    continue;
                for (byte side : new byte[] { ThirdRailPath.SIDE_A, ThirdRailPath.SIDE_B })
                    if ((e.getValue() & side) != 0)
                        all.addAll(RailGeometry.straightEnds(e.getKey(), shape, side, ThirdRailPath.typeOf(e.getValue(), side)));
            }

        for (Map<CurveKey, CurveEntry> chunk : ClientThirdRailData.allCurves().values())
            for (Map.Entry<CurveKey, CurveEntry> e : chunk.entrySet()) {
                BezierConnection bc = CurveRailPacket.connection(level, e.getKey());
                if (bc == null)
                    continue;
                for (byte side : new byte[] { ThirdRailPath.SIDE_A, ThirdRailPath.SIDE_B })
                    if ((e.getValue().sides() & side) != 0)
                        all.addAll(RailGeometry.curveEnds(e.getKey(), bc, side,
                            ThirdRailPath.typeOf(e.getValue().sides(), side)));
            }

        // Nach Block-Spalten sortieren, damit das Suchen schnell geht
        Map<Long, List<RailEnd>> grid = new HashMap<>();
        for (RailEnd end : all)
            grid.computeIfAbsent(cell(Math.floor(end.point().x), Math.floor(end.point().z)), k -> new ArrayList<>()).add(end);

        List<RailEnd> result = new ArrayList<>();
        for (RailEnd end : all)
            if (!hasPartner(end, grid))
                result.add(end);
        return result;
    }

    private static boolean hasPartner(RailEnd end, Map<Long, List<RailEnd>> grid) {
        double cx = Math.floor(end.point().x), cz = Math.floor(end.point().z);
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                List<RailEnd> list = grid.get(cell(cx + dx, cz + dz));
                if (list == null)
                    continue;
                for (RailEnd other : list)
                    if (other.connectsTo(end))
                        return true;
            }
        return false;
    }

    private static long cell(double x, double z) {
        return ((long) (int) x << 32) ^ ((long) (int) z & 0xffffffffL);
    }
}
