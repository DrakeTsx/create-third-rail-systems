package com.thirdrailsystems.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;

/**
 * Das "Copycat"-Prinzip für die Schutzhaube: Wir nehmen die Flächen unseres Abdeckungs-Modells
 * und legen die Textur des gewählten Blocks darauf (oben = Oberseite des Blocks, sonst = Seite des Blocks).
 * Die Textur wird dabei passend zur Größe der Fläche aufgelegt, wie bei einem echten Block.
 */
public class CoverRetexturer {

    private record Key(BakedModel model, BlockState state) {}
    /** Fertig umtexturierte Flächen + ob sie eingefärbt werden müssen (Gras, Laub ...). */
    private record Result(List<BakedQuad> quads, int[] tints) {}

    private static final Map<Key, Result> CACHE = new HashMap<>();
    private static final int STRIDE = 8; // Ganzzahlen pro Eckpunkt im Block-Vertexformat

    public static void clearCache() {
        CACHE.clear();
    }

    /** Zeichnet das Abdeckungs-Modell im Aussehen von state. */
    public static void render(PoseStack.Pose pose, VertexConsumer vc, BakedModel coverModel, BlockState state,
                              BlockAndTintGetter level, BlockPos tintPos, int light) {
        if (CACHE.size() > 1024)
            CACHE.clear();
        Result result = CACHE.computeIfAbsent(new Key(coverModel, state), k -> build(coverModel, state));
        for (int i = 0; i < result.quads().size(); i++) {
            BakedQuad quad = result.quads().get(i);
            float r = 1, g = 1, b = 1;
            int tint = result.tints()[i];
            if (tint >= 0) {
                int color = Minecraft.getInstance().getBlockColors().getColor(state, level, tintPos, tint);
                r = (color >> 16 & 255) / 255f;
                g = (color >> 8 & 255) / 255f;
                b = (color & 255) / 255f;
            }
            vc.putBulkData(pose, quad, r, g, b, light, OverlayTexture.NO_OVERLAY);
        }
    }

    private static Result build(BakedModel coverModel, BlockState state) {
        BakedModel target = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        Face top = face(target, state, Direction.UP);
        Face bottom = face(target, state, Direction.DOWN);
        Face side = face(target, state, Direction.NORTH);

        List<BakedQuad> out = new ArrayList<>();
        List<Integer> tints = new ArrayList<>();
        List<BakedQuad> source = new ArrayList<>(coverModel.getQuads(null, null, RandomSource.create(42),
            ModelData.EMPTY, RenderType.cutoutMipped()));
        for (Direction d : Direction.values())
            source.addAll(coverModel.getQuads(null, d, RandomSource.create(42), ModelData.EMPTY, RenderType.cutoutMipped()));
        for (BakedQuad quad : source) {
            int[] data = quad.getVertices().clone();
            float[][] p = new float[4][3];
            for (int v = 0; v < 4; v++)
                for (int c = 0; c < 3; c++)
                    p[v][c] = Float.intBitsToFloat(data[v * STRIDE + c]);

            // Flächennormale -> Hauptachse bestimmen
            float ax = p[1][0] - p[0][0], ay = p[1][1] - p[0][1], az = p[1][2] - p[0][2];
            float bx = p[2][0] - p[0][0], by = p[2][1] - p[0][1], bz = p[2][2] - p[0][2];
            float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
            int axis = Math.abs(ny) >= Math.abs(nx) && Math.abs(ny) >= Math.abs(nz) ? 1
                : Math.abs(nx) >= Math.abs(nz) ? 0 : 2;
            Face face = axis == 1 ? (ny >= 0 ? top : bottom) : side;

            // Welche zwei Koordinaten werden zu u und v?
            int ui = axis == 0 ? 2 : 0;
            int vi = axis == 1 ? 2 : 1;
            float[] us = new float[4], vs = new float[4];
            for (int v = 0; v < 4; v++) {
                us[v] = p[v][ui];
                vs[v] = p[v][vi];
            }
            float[] uMapped = map(us, false), vMapped = map(vs, axis != 1);
            for (int v = 0; v < 4; v++) {
                data[v * STRIDE + 4] = Float.floatToRawIntBits(face.sprite().getU(uMapped[v]));
                data[v * STRIDE + 5] = Float.floatToRawIntBits(face.sprite().getV(vMapped[v]));
            }
            out.add(new BakedQuad(data, face.tint(), quad.getDirection(), face.sprite(), quad.isShade()));
            tints.add(face.tint());
        }
        return new Result(out, tints.stream().mapToInt(Integer::intValue).toArray());
    }

    /**
     * Rechnet Modell-Koordinaten in Texturkoordinaten (0..16) um.
     * Flächen bis 1 Block Größe bekommen den passenden Ausschnitt, größere werden auf die ganze Textur gestaucht.
     * flip: für senkrechte Flächen, damit die Textur nicht auf dem Kopf steht.
     */
    private static float[] map(float[] values, boolean flip) {
        float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;
        for (float f : values) {
            min = Math.min(min, f);
            max = Math.max(max, f);
        }
        float span = max - min;
        float floor = (float) Math.floor(min);
        boolean fitsInBlock = span <= 1 && Math.floor(max - 1e-4f) == floor;
        float start = fitsInBlock ? min - floor : 0;
        float scale = span > 1 ? 1 / span : 1;
        float[] out = new float[values.length];
        for (int i = 0; i < values.length; i++) {
            float t = start + (values[i] - min) * scale;
            out[i] = Math.max(0, Math.min(16, (flip ? 1 - t : t) * 16));
        }
        return out;
    }

    private record Face(TextureAtlasSprite sprite, int tint) {}

    /** Textur (und Einfärbung) einer Seite des gewählten Blocks. */
    @SuppressWarnings("deprecation")
    private static Face face(BakedModel model, BlockState state, Direction dir) {
        List<BakedQuad> quads = model.getQuads(state, dir, RandomSource.create(42), ModelData.EMPTY, null);
        if (quads.isEmpty())
            quads = model.getQuads(state, null, RandomSource.create(42), ModelData.EMPTY, null);
        for (BakedQuad q : quads)
            if (q.getDirection() == dir || quads.size() == 1)
                return new Face(q.getSprite(), q.isTinted() ? q.getTintIndex() : -1);
        if (!quads.isEmpty())
            return new Face(quads.get(0).getSprite(), quads.get(0).isTinted() ? quads.get(0).getTintIndex() : -1);
        return new Face(model.getParticleIcon(ModelData.EMPTY), -1);
    }
}
