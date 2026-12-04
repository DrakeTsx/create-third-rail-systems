package com.thirdrailsystems.data;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import com.thirdrailsystems.ThirdRailPath;
import com.thirdrailsystems.ThirdRailPath.CoverKey;
import com.thirdrailsystems.ThirdRailPath.CurveEntry;
import com.thirdrailsystems.ThirdRailPath.CurveKey;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Speichert, wo ThirdRailSystems liegen (pro Dimension, im Weltordner unter data/).
 *  - gerade Gleise: pro Gleisblock
 *  - Kurven: pro Kurve (nach dem Chunk ihres Endblocks a sortiert)
 * Nach Chunks sortiert, damit man Spielern schnell genau die Chunks schicken kann, die sie sehen.
 */
public class ThirdRailSavedData extends SavedData {

    private static final String NAME = "create_third_rail_systems_third_rails";

    private final Map<Long, Map<BlockPos, Byte>> byChunk = new HashMap<>();
    private final Map<Long, Map<CurveKey, CurveEntry>> curvesByChunk = new HashMap<>();
    /** Gewählte Abdeckung (Copycat) pro Stück und Seite, nach dem Chunk von Block a sortiert. */
    private final Map<Long, Map<CoverKey, BlockState>> coversByChunk = new HashMap<>();

    public static ThirdRailSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(ThirdRailSavedData::load, ThirdRailSavedData::new, NAME);
    }

    // ---------------- Gerade Gleise ----------------

    public byte get(BlockPos pos) {
        Map<BlockPos, Byte> chunk = byChunk.get(ChunkPos.asLong(pos));
        if (chunk == null)
            return 0;
        return chunk.getOrDefault(pos, (byte) 0);
    }

    public void set(BlockPos pos, byte sides) {
        pruneCovers(CoverKey.straight(pos, ThirdRailPath.SIDE_A), sides);
        pruneCovers(CoverKey.straight(pos, ThirdRailPath.SIDE_B), sides);
        long key = ChunkPos.asLong(pos);
        if (sides == 0) {
            Map<BlockPos, Byte> chunk = byChunk.get(key);
            if (chunk != null && chunk.remove(pos) != null) {
                if (chunk.isEmpty())
                    byChunk.remove(key);
                setDirty();
            }
            return;
        }
        byChunk.computeIfAbsent(key, k -> new HashMap<>()).put(pos.immutable(), sides);
        setDirty();
    }

    public Map<BlockPos, Byte> chunk(ChunkPos pos) {
        Map<BlockPos, Byte> chunk = byChunk.get(pos.toLong());
        return chunk == null ? Collections.emptyMap() : Collections.unmodifiableMap(chunk);
    }

    public Set<Long> chunkKeys() {
        return Collections.unmodifiableSet(byChunk.keySet());
    }

    // ---------------- Kurven ----------------

    @Nullable
    public CurveEntry getCurve(CurveKey key) {
        Map<CurveKey, CurveEntry> chunk = curvesByChunk.get(ChunkPos.asLong(key.a()));
        return chunk == null ? null : chunk.get(key);
    }

    public void setCurve(CurveKey key, @Nullable CurveEntry entry) {
        byte sides = entry == null ? 0 : entry.sides();
        pruneCovers(CoverKey.curve(key, ThirdRailPath.SIDE_A), sides);
        pruneCovers(CoverKey.curve(key, ThirdRailPath.SIDE_B), sides);
        long chunkKey = ChunkPos.asLong(key.a());
        if (entry == null || entry.sides() == 0) {
            Map<CurveKey, CurveEntry> chunk = curvesByChunk.get(chunkKey);
            if (chunk != null && chunk.remove(key) != null) {
                if (chunk.isEmpty())
                    curvesByChunk.remove(chunkKey);
                setDirty();
            }
            return;
        }
        curvesByChunk.computeIfAbsent(chunkKey, k -> new HashMap<>()).put(key, entry);
        setDirty();
    }

    public Map<CurveKey, CurveEntry> curves(ChunkPos pos) {
        Map<CurveKey, CurveEntry> chunk = curvesByChunk.get(pos.toLong());
        return chunk == null ? Collections.emptyMap() : Collections.unmodifiableMap(chunk);
    }

    public Set<Long> curveChunkKeys() {
        return Collections.unmodifiableSet(curvesByChunk.keySet());
    }

    // ---------------- Abdeckungen ----------------

    /** Ob auf diesem Stück (Seite) überhaupt eine Stromschiene liegt. */
    public boolean exists(CoverKey piece) {
        if (piece.isCurve()) {
            CurveEntry entry = getCurve(piece.curve());
            return entry != null && (entry.sides() & piece.side()) != 0;
        }
        return (get(piece.a()) & piece.side()) != 0;
    }

    @Nullable
    public BlockState getCover(CoverKey piece) {
        Map<CoverKey, BlockState> chunk = coversByChunk.get(ChunkPos.asLong(piece.a()));
        return chunk == null ? null : chunk.get(piece);
    }

    /** Abdeckung setzen (null = Standard-Abdeckung). */
    public void setCover(CoverKey piece, @Nullable BlockState state) {
        long chunkKey = ChunkPos.asLong(piece.a());
        if (state == null) {
            Map<CoverKey, BlockState> chunk = coversByChunk.get(chunkKey);
            if (chunk != null && chunk.remove(piece) != null) {
                if (chunk.isEmpty())
                    coversByChunk.remove(chunkKey);
                setDirty();
            }
            return;
        }
        coversByChunk.computeIfAbsent(chunkKey, k -> new HashMap<>()).put(piece, state);
        setDirty();
    }

    public Map<CoverKey, BlockState> covers(ChunkPos pos) {
        Map<CoverKey, BlockState> chunk = coversByChunk.get(pos.toLong());
        return chunk == null ? Collections.emptyMap() : Collections.unmodifiableMap(chunk);
    }

    /** Entfernt die Abdeckung, wenn die zugehörige Seite nicht mehr belegt ist. */
    private void pruneCovers(CoverKey piece, byte remainingSides) {
        if ((remainingSides & piece.side()) == 0)
            setCover(piece, null);
    }

    // ---------------- Speichern / Laden ----------------

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        byChunk.values().forEach(chunk -> chunk.forEach((pos, sides) -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("Pos", pos.asLong());
            entry.putByte("Sides", sides);
            list.add(entry);
        }));
        tag.put("Rails", list);

        ListTag curves = new ListTag();
        curvesByChunk.values().forEach(chunk -> chunk.forEach((key, value) -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("A", key.a().asLong());
            entry.putLong("B", key.b().asLong());
            entry.putByte("Sides", value.sides());
            entry.putInt("Cost", value.cost());
            curves.add(entry);
        }));
        tag.put("Curves", curves);

        ListTag covers = new ListTag();
        coversByChunk.values().forEach(chunk -> chunk.forEach((key, state) -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("A", key.a().asLong());
            if (key.b() != null)
                entry.putLong("B", key.b().asLong());
            entry.putByte("Side", key.side());
            entry.put("State", NbtUtils.writeBlockState(state));
            covers.add(entry);
        }));
        tag.put("Covers", covers);
        return tag;
    }

    public static ThirdRailSavedData load(CompoundTag tag) {
        ThirdRailSavedData data = new ThirdRailSavedData();
        ListTag list = tag.getList("Rails", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            BlockPos pos = BlockPos.of(entry.getLong("Pos"));
            data.byChunk.computeIfAbsent(ChunkPos.asLong(pos), k -> new HashMap<>()).put(pos, entry.getByte("Sides"));
        }
        ListTag curves = tag.getList("Curves", Tag.TAG_COMPOUND);
        for (int i = 0; i < curves.size(); i++) {
            CompoundTag entry = curves.getCompound(i);
            CurveKey key = CurveKey.of(BlockPos.of(entry.getLong("A")), BlockPos.of(entry.getLong("B")));
            data.curvesByChunk.computeIfAbsent(ChunkPos.asLong(key.a()), k -> new HashMap<>())
                .put(key, new CurveEntry(entry.getByte("Sides"), entry.getInt("Cost")));
        }
        ListTag covers = tag.getList("Covers", Tag.TAG_COMPOUND);
        for (int i = 0; i < covers.size(); i++) {
            CompoundTag entry = covers.getCompound(i);
            BlockPos a = BlockPos.of(entry.getLong("A"));
            BlockPos b = entry.contains("B") ? BlockPos.of(entry.getLong("B")) : null;
            CoverKey key = new CoverKey(a, b, entry.getByte("Side"));
            BlockState state = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), entry.getCompound("State"));
            if (!state.isAir())
                data.coversByChunk.computeIfAbsent(ChunkPos.asLong(a), k -> new HashMap<>()).put(key, state);
        }
        return data;
    }
}
