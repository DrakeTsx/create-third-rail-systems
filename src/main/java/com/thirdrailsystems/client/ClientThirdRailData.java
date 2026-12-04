package com.thirdrailsystems.client;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.thirdrailsystems.ThirdRailPath.CoverKey;
import com.thirdrailsystems.ThirdRailPath.CurveEntry;
import com.thirdrailsystems.ThirdRailPath.CurveKey;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;

/** Was der Spieler über ThirdRailSystems weiß (vom Server geschickt), nach Chunks sortiert. */
public class ClientThirdRailData {

    private static final Map<Long, Map<BlockPos, Byte>> BY_CHUNK = new HashMap<>();
    private static final Map<Long, Map<CurveKey, CurveEntry>> CURVES_BY_CHUNK = new HashMap<>();
    private static final Map<Long, Map<CoverKey, BlockState>> COVERS_BY_CHUNK = new HashMap<>();

    private static int version;

    /** Zählt bei jeder Änderung hoch, damit z. B. die Enden-Erkennung weiß, wann sie neu rechnen muss. */
    public static int version() {
        return version;
    }

    public static void setChunk(ChunkPos chunk, Map<BlockPos, Byte> rails, Map<CurveKey, CurveEntry> curves,
                                Map<CoverKey, BlockState> covers) {
        version++;
        if (covers.isEmpty())
            COVERS_BY_CHUNK.remove(chunk.toLong());
        else
            COVERS_BY_CHUNK.put(chunk.toLong(), new HashMap<>(covers));
        if (rails.isEmpty())
            BY_CHUNK.remove(chunk.toLong());
        else
            BY_CHUNK.put(chunk.toLong(), new HashMap<>(rails));
        if (curves.isEmpty())
            CURVES_BY_CHUNK.remove(chunk.toLong());
        else
            CURVES_BY_CHUNK.put(chunk.toLong(), new HashMap<>(curves));
    }

    public static void removeChunk(ChunkPos chunk) {
        version++;
        BY_CHUNK.remove(chunk.toLong());
        CURVES_BY_CHUNK.remove(chunk.toLong());
        COVERS_BY_CHUNK.remove(chunk.toLong());
    }

    public static void clear() {
        version++;
        BY_CHUNK.clear();
        CURVES_BY_CHUNK.clear();
        COVERS_BY_CHUNK.clear();
        CurveGeometry.clearCache();
    }

    public static byte get(BlockPos pos) {
        Map<BlockPos, Byte> chunk = BY_CHUNK.get(ChunkPos.asLong(pos));
        return chunk == null ? 0 : chunk.getOrDefault(pos, (byte) 0);
    }

    public static byte getCurve(CurveKey key) {
        Map<CurveKey, CurveEntry> chunk = CURVES_BY_CHUNK.get(ChunkPos.asLong(key.a()));
        if (chunk == null)
            return 0;
        CurveEntry entry = chunk.get(key);
        return entry == null ? 0 : entry.sides();
    }

    /** Gewählte Abdeckung eines Stücks, oder null für die Standard-Abdeckung. */
    @Nullable
    public static BlockState getCover(CoverKey piece) {
        Map<CoverKey, BlockState> chunk = COVERS_BY_CHUNK.get(ChunkPos.asLong(piece.a()));
        return chunk == null ? null : chunk.get(piece);
    }

    public static Map<Long, Map<BlockPos, Byte>> all() {
        return Collections.unmodifiableMap(BY_CHUNK);
    }

    public static Map<Long, Map<CurveKey, CurveEntry>> allCurves() {
        return Collections.unmodifiableMap(CURVES_BY_CHUNK);
    }

    public static boolean isEmpty() {
        return BY_CHUNK.isEmpty() && CURVES_BY_CHUNK.isEmpty();
    }
}
