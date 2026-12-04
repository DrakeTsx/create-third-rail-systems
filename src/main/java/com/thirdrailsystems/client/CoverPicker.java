package com.thirdrailsystems.client;

import java.util.Map;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.TrackShape;
import com.thirdrailsystems.RailType;
import com.thirdrailsystems.ThirdRailPath;
import com.thirdrailsystems.ThirdRailPath.CoverKey;
import com.thirdrailsystems.ThirdRailPath.CurveEntry;
import com.thirdrailsystems.ThirdRailPath.CurveKey;
import com.thirdrailsystems.network.CurveRailPacket;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Findet heraus, auf welche Stromschiene (genauer: welche Abdeckung) der Spieler gerade schaut.
 * Die Stromschiene ist kein echter Block, deshalb prüfen wir den Blickstrahl selbst gegen ihre Form.
 */
public class CoverPicker {

    public record Hit(CoverKey piece, double distance) {}

    /** Form eines Kurvenstücks im Modell (passt zu curve_rail in tools/generate_resources.py), je nach Bauart. */
    private static AABB curvePiece(RailType type) {
        return new AABB(
            type.uMin - ThirdRailPath.RAIL_CENTER_OFFSET, type.vMin - 3 / 16.0, -0.03,
            type.uMax - ThirdRailPath.RAIL_CENTER_OFFSET, type.vMax - 3 / 16.0, 1.03);
    }

    @Nullable
    public static Hit pick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        Player player = mc.player;
        if (level == null || player == null || ClientThirdRailData.isEmpty())
            return null;

        float partial = mc.getFrameTime();
        Vec3 eye = player.getEyePosition(partial);
        double reach = mc.gameMode != null ? mc.gameMode.getPickRange() : 5;
        Vec3 end = eye.add(player.getViewVector(partial).scale(reach));

        Hit best = null;

        // Gerade Stücke in den Chunks rund um den Spieler
        ChunkPos center = new ChunkPos(player.blockPosition());
        for (int cx = -1; cx <= 1; cx++)
            for (int cz = -1; cz <= 1; cz++) {
                Map<BlockPos, Byte> chunk = ClientThirdRailData.all().get(ChunkPos.asLong(center.x + cx, center.z + cz));
                if (chunk == null)
                    continue;
                for (Map.Entry<BlockPos, Byte> e : chunk.entrySet()) {
                    BlockPos pos = e.getKey();
                    if (pos.distToCenterSqr(eye) > (reach + 3) * (reach + 3))
                        continue;
                    TrackShape shape = ThirdRailPath.straightShape(level.getBlockState(pos));
                    if (shape == null)
                        continue;
                    for (byte side : new byte[] { ThirdRailPath.SIDE_A, ThirdRailPath.SIDE_B }) {
                        if ((e.getValue() & side) == 0)
                            continue;
                        AABB box = ThirdRailPath.railBox(shape, side, ThirdRailPath.typeOf(e.getValue(), side)).move(pos);
                        Optional<Vec3> hit = box.clip(eye, end);
                        if (hit.isPresent()) {
                            double d = hit.get().distanceTo(eye);
                            if (best == null || d < best.distance())
                                best = new Hit(CoverKey.straight(pos, side), d);
                        }
                    }
                }
            }

        // Kurven
        for (Map<CurveKey, CurveEntry> chunk : ClientThirdRailData.allCurves().values())
            for (Map.Entry<CurveKey, CurveEntry> e : chunk.entrySet()) {
                CurveKey key = e.getKey();
                AABB bounds = new AABB(key.a(), key.b()).inflate(3);
                if (!bounds.contains(eye) && bounds.clip(eye, end).isEmpty())
                    continue;
                BezierConnection bc = CurveRailPacket.connection(level, key);
                if (bc == null)
                    continue;
                Vec3 base = Vec3.atLowerCornerOf(key.a());
                for (byte side : new byte[] { ThirdRailPath.SIDE_A, ThirdRailPath.SIDE_B }) {
                    if ((e.getValue().sides() & side) == 0)
                        continue;
                    RailType type = ThirdRailPath.typeOf(e.getValue().sides(), side);
                    for (CurveGeometry.Piece piece : CurveGeometry.get(key, side, type, bc).rails()) {
                        Double d = clipPiece(piece.pose(), type, eye.subtract(base), end.subtract(base));
                        if (d != null && (best == null || d < best.distance()))
                            best = new Hit(CoverKey.curve(key, side), d);
                    }
                }
            }
        return best;
    }

    /** Prüft den Strahl gegen ein (gedrehtes, gestrecktes) Kurvenstück. Gibt die Entfernung zurück oder null. */
    @Nullable
    private static Double clipPiece(Matrix4f pose, RailType type, Vec3 from, Vec3 to) {
        Matrix4f inverse = new Matrix4f(pose).invert();
        Vector3f a = inverse.transformPosition(new Vector3f((float) from.x, (float) from.y, (float) from.z));
        Vector3f b = inverse.transformPosition(new Vector3f((float) to.x, (float) to.y, (float) to.z));
        Optional<Vec3> hit = curvePiece(type).clip(new Vec3(a.x, a.y, a.z), new Vec3(b.x, b.y, b.z));
        if (hit.isEmpty())
            return null;
        Vector3f world = pose.transformPosition(new Vector3f((float) hit.get().x, (float) hit.get().y, (float) hit.get().z));
        return new Vec3(world.x, world.y, world.z).distanceTo(from);
    }
}
