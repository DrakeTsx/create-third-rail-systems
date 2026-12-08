package com.thirdrailsystems.client;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;

/**
 * Schreibt Modellflächen Eckpunkt für Eckpunkt in den Puffer.
 *
 * Warum nicht einfach putBulkData / renderModel? Mit Shadern (Oculus) und Embeddium nimmt putBulkData eine
 * Abkürzung, die das erweiterte Vertexformat der Shader nicht kennt. Dann verrutschen die Daten und es entstehen
 * lange "Spieße", die quer durch die Landschaft oder in den Himmel ragen. Einzelne vertex(...)-Aufrufe
 * verstehen alle diese Mods richtig (so macht es Create auch).
 */
public final class QuadWriter {

    private static final int STRIDE = 8; // Ganzzahlen pro Eckpunkt im Block-Vertexformat
    private static final Direction[] DIRECTIONS_AND_NULL = { Direction.DOWN, Direction.UP, Direction.NORTH,
        Direction.SOUTH, Direction.WEST, Direction.EAST, null };

    private QuadWriter() {}

    /** Ganzes Modell zeichnen (Ersatz für ModelBlockRenderer.renderModel). */
    public static void model(PoseStack.Pose pose, VertexConsumer vc, BlockState state, BakedModel model, int light) {
        RandomSource random = RandomSource.create();
        for (Direction dir : DIRECTIONS_AND_NULL) {
            random.setSeed(42L);
            for (BakedQuad quad : model.getQuads(state, dir, random, ModelData.EMPTY, RenderType.cutoutMipped()))
                quad(pose, vc, quad, 1f, 1f, 1f, light);
        }
    }

    /** Eine Fläche zeichnen (Ersatz für VertexConsumer.putBulkData). */
    public static void quad(PoseStack.Pose pose, VertexConsumer vc, BakedQuad quad, float r, float g, float b, int light) {
        int[] data = quad.getVertices();
        int count = data.length / STRIDE;
        Matrix4f matrix = pose.pose();
        Matrix3f normalMatrix = pose.normal();

        Vec3i faceNormal = Vec3i.of(quad.getDirection());
        Vector4f pos = new Vector4f();
        Vector3f normal = new Vector3f();

        for (int i = 0; i < count; i++) {
            int o = i * STRIDE;
            float x = Float.intBitsToFloat(data[o]);
            float y = Float.intBitsToFloat(data[o + 1]);
            float z = Float.intBitsToFloat(data[o + 2]);
            float u = Float.intBitsToFloat(data[o + 4]);
            float v = Float.intBitsToFloat(data[o + 5]);

            // Eigene Normale des Eckpunkts (vom OBJ-Loader gesetzt), sonst die der Fläche
            int packed = data[o + 7];
            float nx = (byte) (packed & 0xFF) / 127f;
            float ny = (byte) (packed >> 8 & 0xFF) / 127f;
            float nz = (byte) (packed >> 16 & 0xFF) / 127f;
            if (nx == 0 && ny == 0 && nz == 0) {
                nx = faceNormal.x;
                ny = faceNormal.y;
                nz = faceNormal.z;
            }

            pos.set(x, y, z, 1f).mul(matrix);
            normal.set(nx, ny, nz).mul(normalMatrix);
            if (normal.lengthSquared() > 1e-8f)
                normal.normalize();

            vc.vertex(pos.x(), pos.y(), pos.z())
                .color(r, g, b, 1f)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(normal.x(), normal.y(), normal.z())
                .endVertex();
        }
    }

    private record Vec3i(int x, int y, int z) {
        static Vec3i of(Direction d) {
            return d == null ? new Vec3i(0, 1, 0) : new Vec3i(d.getStepX(), d.getStepY(), d.getStepZ());
        }
    }
}
