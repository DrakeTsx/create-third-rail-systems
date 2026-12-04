package com.thirdrailsystems.client;

import java.util.List;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.TrackBlockOutline;
import com.simibubi.create.content.trains.track.TrackShape;
import com.thirdrailsystems.ModPartialModels;
import com.thirdrailsystems.RailGeometry;
import com.thirdrailsystems.RailType;
import com.thirdrailsystems.ThirdRailItem;
import com.thirdrailsystems.ThirdRailPath;
import com.thirdrailsystems.ThirdRailPath.CoverKey;
import com.thirdrailsystems.ThirdRailPath.CurveEntry;
import com.thirdrailsystems.ThirdRailPath.CurveKey;
import com.thirdrailsystems.network.CurveRailPacket;
import com.thirdrailsystems.network.SetCoverPacket;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.model.data.ModelData;

/** Zeichnet die verlegten ThirdRailSystems (gerade und in Kurven) und die Vorschau beim Verlegen. */
public class ThirdRailRenderer {

    /** Bis zu dieser Entfernung (in Blöcken) werden ThirdRailSystems gezeichnet. */
    private static final int RENDER_DISTANCE = 160;

    public static void renderRails(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || ClientThirdRailData.isEmpty())
            return;

        Vec3 cam = event.getCamera().getPosition();
        Frustum frustum = event.getFrustum();
        PoseStack ms = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(RenderType.cutoutMipped());
        ModelBlockRenderer renderer = mc.getBlockRenderer().getModelRenderer();
        double maxSq = (double) RENDER_DISTANCE * RENDER_DISTANCE;

        for (Map.Entry<Long, Map<BlockPos, Byte>> chunkEntry : ClientThirdRailData.all().entrySet()) {
            ChunkPos chunk = new ChunkPos(chunkEntry.getKey());
            double cx = chunk.getMiddleBlockX() - cam.x, cz = chunk.getMiddleBlockZ() - cam.z;
            if (cx * cx + cz * cz > maxSq + 4096)
                continue;

            for (Map.Entry<BlockPos, Byte> e : chunkEntry.getValue().entrySet()) {
                BlockPos pos = e.getKey();
                if (pos.distToCenterSqr(cam) > maxSq)
                    continue;
                if (frustum != null && !frustum.isVisible(new AABB(pos).inflate(2)))
                    continue;
                BlockState state = level.getBlockState(pos);
                TrackShape shape = ThirdRailPath.straightShape(state);
                if (shape == null)
                    continue;

                int light = LevelRenderer.getLightColor(level, pos);
                boolean bracket = ThirdRailPath.hasBracket(pos, shape);

                ms.pushPose();
                ms.translate(pos.getX() - cam.x, pos.getY() - cam.y, pos.getZ() - cam.z);
                for (byte side : ThirdRailPath.SIDES) {
                    if ((e.getValue() & side) == 0)
                        continue;
                    ModPartialModels.RailModels models = ModPartialModels.of(ThirdRailPath.typeOf(e.getValue(), side));
                    draw(renderer, ms, vc, state, models.rail(side, shape), light);
                    PartialModel cover = models.cover(side, shape);
                    BlockState coverState = ClientThirdRailData.getCover(CoverKey.straight(pos, side));
                    if (coverState == null)
                        draw(renderer, ms, vc, state, cover, light);
                    else if (cover != null && cover.get() != null)
                        CoverRetexturer.render(ms.last(), vc, cover.get(), coverState, level, pos, light);
                    if (bracket)
                        draw(renderer, ms, vc, state, models.bracket(side, shape), light);
                }
                ms.popPose();
            }
        }
        renderCurves(level, cam, frustum, ms, vc, renderer, maxSq);
        renderRamps(level, cam, ms, vc, renderer, maxSq);
        buffers.endBatch(RenderType.cutoutMipped());
    }

    private static void renderCurves(ClientLevel level, Vec3 cam, Frustum frustum, PoseStack ms, VertexConsumer vc,
                                     ModelBlockRenderer renderer, double maxSq) {
        for (Map<CurveKey, CurveEntry> chunk : ClientThirdRailData.allCurves().values()) {
            for (Map.Entry<CurveKey, CurveEntry> e : chunk.entrySet()) {
                CurveKey key = e.getKey();
                BlockPos a = key.a();
                if (a.distToCenterSqr(cam) > maxSq && key.b().distToCenterSqr(cam) > maxSq)
                    continue;
                if (frustum != null && !frustum.isVisible(new AABB(a, key.b()).inflate(4)))
                    continue;
                BezierConnection bc = CurveRailPacket.connection(level, key);
                if (bc == null)
                    continue;
                BlockState state = level.getBlockState(a);

                for (byte side : ThirdRailPath.SIDES) {
                    if ((e.getValue().sides() & side) == 0)
                        continue;
                    RailType type = ThirdRailPath.typeOf(e.getValue().sides(), side);
                    ModPartialModels.RailModels models = ModPartialModels.of(type);
                    BakedModel railModel = models.curveRail.get();
                    BakedModel coverModel = models.curveCover.get();
                    BakedModel bracketModel = models.curveBracket.get();
                    if (railModel == null || coverModel == null || bracketModel == null)
                        continue;
                    CurveGeometry.Frames frames = CurveGeometry.get(key, side, type, bc);
                    BlockState coverState = ClientThirdRailData.getCover(CoverKey.curve(key, side));
                    ms.pushPose();
                    ms.translate(a.getX() - cam.x, a.getY() - cam.y, a.getZ() - cam.z);
                    for (CurveGeometry.Piece piece : frames.rails()) {
                        BlockPos lightPos = a.offset(piece.lightOffset());
                        int light = LevelRenderer.getLightColor(level, lightPos);
                        drawPiece(renderer, ms, vc, state, railModel, piece, light);
                        drawCoverPiece(ms, vc, renderer, state, coverModel, coverState, piece, light, level, lightPos);
                    }
                    for (CurveGeometry.Piece piece : frames.brackets())
                        drawPiece(renderer, ms, vc, state, bracketModel, piece, LevelRenderer.getLightColor(level, a.offset(piece.lightOffset())));
                    ms.popPose();
                }
            }
        }
    }

    /** Auflaufschrägen an allen offenen Enden (siehe ThirdRailEnds). */
    private static void renderRamps(ClientLevel level, Vec3 cam, PoseStack ms, VertexConsumer vc,
                                    ModelBlockRenderer renderer, double maxSq) {
        BlockState state = net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState();

        for (RailGeometry.RailEnd end : ThirdRailEnds.get(level)) {
            if (end.point().distanceToSqr(cam) > maxSq)
                continue;
            ModPartialModels.RailModels models = ModPartialModels.of(end.type());
            BakedModel ramp = models.ramp.get(), rampMirrored = models.rampMirrored.get();
            BakedModel rampCover = models.rampCover.get(), rampMirroredCover = models.rampMirroredCover.get();
            if (ramp == null || rampMirrored == null || rampCover == null || rampMirroredCover == null)
                continue;
            Vec3 o = end.outward().normalize();
            Vec3 f = end.dirOut().normalize();
            Vec3 up = f.cross(o);
            // Das Modell darf nicht gespiegelt gezeichnet werden. Zeigt "oben" nach unten, nehmen wir das gespiegelte
            // Modell und drehen die Längsrichtung um, dann zeigt es wieder in die richtige Richtung.
            BakedModel model = ramp;
            BakedModel coverModel = rampCover;
            if (up.y < 0) {
                model = rampMirrored;
                coverModel = rampMirroredCover;
                f = f.scale(-1);
                up = f.cross(o);
            }
            up = up.normalize();
            Vec3 o2 = up.cross(f).normalize();
            Vec3 p = end.point().subtract(cam);
            Matrix4f pose = new Matrix4f(
                (float) o2.x, (float) o2.y, (float) o2.z, 0,
                (float) up.x, (float) up.y, (float) up.z, 0,
                (float) f.x, (float) f.y, (float) f.z, 0,
                (float) p.x, (float) p.y, (float) p.z, 1);
            Matrix3f normal = new Matrix3f(
                (float) o2.x, (float) o2.y, (float) o2.z,
                (float) up.x, (float) up.y, (float) up.z,
                (float) f.x, (float) f.y, (float) f.z);
            BlockPos lightPos = BlockPos.containing(end.point().add(0, 0.5, 0));
            int light = LevelRenderer.getLightColor(level, lightPos);
            CurveGeometry.Piece piece = new CurveGeometry.Piece(pose, normal, BlockPos.ZERO);
            drawPiece(renderer, ms, vc, state, model, piece, light);
            drawCoverPiece(ms, vc, renderer, state, coverModel, ClientThirdRailData.getCover(end.owner()), piece, light,
                level, lightPos);
        }
    }

    private static void drawPiece(ModelBlockRenderer renderer, PoseStack ms, VertexConsumer vc, BlockState state,
                                  BakedModel model, CurveGeometry.Piece piece, int light) {
        ms.pushPose();
        ms.last().pose().mul(piece.pose());
        ms.last().normal().mul(piece.normal());
        renderer.renderModel(ms.last(), vc, state, model, 1f, 1f, 1f, light, OverlayTexture.NO_OVERLAY,
            ModelData.EMPTY, RenderType.cutoutMipped());
        ms.popPose();
    }

    /** Abdeckung eines Stücks: Standard-Haube oder im Aussehen des gewählten Blocks (Copycat). */
    private static void drawCoverPiece(PoseStack ms, VertexConsumer vc, ModelBlockRenderer renderer, BlockState state,
                                       BakedModel coverModel, BlockState coverState, CurveGeometry.Piece piece,
                                       int light, ClientLevel level, BlockPos tintPos) {
        if (coverState == null) {
            drawPiece(renderer, ms, vc, state, coverModel, piece, light);
            return;
        }
        ms.pushPose();
        ms.last().pose().mul(piece.pose());
        ms.last().normal().mul(piece.normal());
        CoverRetexturer.render(ms.last(), vc, coverModel, coverState, level, tintPos, light);
        ms.popPose();
    }

    private static void draw(ModelBlockRenderer renderer, PoseStack ms, VertexConsumer vc, BlockState state,
                             PartialModel model, int light) {
        if (model == null || model.get() == null)
            return;
        renderer.renderModel(ms.last(), vc, state, model.get(), 1f, 1f, 1f, light, OverlayTexture.NO_OVERLAY,
            ModelData.EMPTY, RenderType.cutoutMipped());
    }

    /**
     * Umrisse als Vorschau: gelb = Gleis/Kurve unter dem Mauszeiger, grün = gültiger Abschnitt, rot = ungültig
     * bzw. Kurve wird entfernt (Shift), grau = auf dieser Seite liegt schon eine Stromschiene.
     */
    public static void renderPreview(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null)
            return;
        RailType type = ThirdRailItem.heldType(mc.player);
        if (type == null)
            return;

        Vec3 cam = event.getCamera().getPosition();
        PoseStack ms = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        byte side = ClientSelection.side();

        // Zielt der Spieler auf eine Kurve? Dann zeigen wir, wo die Stromschiene auf der ganzen Kurve liegen würde.
        TrackBlockOutline.BezierPointSelection curve = TrackBlockOutline.result;
        if (curve != null) {
            CurveKey key = CurveKey.of(curve.blockEntity().getBlockPos(), curve.loc().curveTarget());
            BezierConnection bc = CurveRailPacket.connection(level, key);
            if (bc != null) {
                byte existing = ClientThirdRailData.getCurve(key);
                boolean taken = (existing & side) != 0 && ThirdRailPath.typeOf(existing, side) == type;
                // Rot auch bei Gleisen mit anderer Spurweite (dort geht keine Stromschiene)
                boolean removing = Screen.hasShiftDown() || !ThirdRailPath.isSupported(bc.getMaterial());
                float r = removing ? 1f : taken ? 0.6f : 1f, g = removing ? 0.3f : taken ? 0.6f : 0.85f,
                    b = removing ? 0.3f : taken ? 0.6f : 0.2f;
                VertexConsumer lines = buffers.getBuffer(RenderType.lines());
                ms.pushPose();
                ms.translate(key.a().getX() - cam.x, key.a().getY() - cam.y, key.a().getZ() - cam.z);
                for (List<Vec3> edge : CurveGeometry.get(key, side, type, bc).outline())
                    polyline(ms, lines, edge, r, g, b);
                ms.popPose();
                buffers.endBatch(RenderType.lines());
            }
            return;
        }

        BlockPos target = null;
        HitResult hit = mc.hitResult;
        if (hit instanceof BlockHitResult bhr && hit.getType() == HitResult.Type.BLOCK
            && ThirdRailPath.straightShape(level.getBlockState(bhr.getBlockPos())) != null)
            target = bhr.getBlockPos();

        BlockPos start = ClientSelection.start();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());

        if (start == null) {
            if (target != null)
                outline(ms, lines, level, target, side, type, cam, 1f, 0.85f, 0.2f);
        } else {
            ThirdRailPath.Result result = ThirdRailPath.compute(level, start, target != null ? target : start);
            boolean ok = result.valid();
            for (BlockPos pos : result.blocks())
                outline(ms, lines, level, pos, side, type, cam, ok ? 0.3f : 1f, ok ? 1f : 0.25f, ok ? 0.3f : 0.25f);
            if (!ok && result.blocks().isEmpty())
                outline(ms, lines, level, start, side, type, cam, 1f, 0.25f, 0.25f);
        }
        buffers.endBatch(RenderType.lines());
    }

    /** Hellblauer Umriss um das Stück, dessen Abdeckung man gerade gestalten würde. */
    public static void renderCoverPreview(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || !SetCoverPacket.isCoverTool(mc.player.getMainHandItem()))
            return;
        CoverPicker.Hit hit = CoverPicker.pick();
        if (hit == null || ClientEvents.blockedByRealBlock(mc, hit))
            return;

        Vec3 cam = event.getCamera().getPosition();
        PoseStack ms = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        CoverKey piece = hit.piece();
        float r = 0.35f, g = 0.8f, b = 1f;
        if (piece.isCurve()) {
            BezierConnection bc = CurveRailPacket.connection(level, piece.curve());
            if (bc != null) {
                ms.pushPose();
                ms.translate(piece.a().getX() - cam.x, piece.a().getY() - cam.y, piece.a().getZ() - cam.z);
                RailType pieceType = ThirdRailPath.typeOf(ClientThirdRailData.getCurve(piece.curve()), piece.side());
                for (List<Vec3> edge : CurveGeometry.get(piece.curve(), piece.side(), pieceType, bc).outline())
                    polyline(ms, lines, edge, r, g, b);
                ms.popPose();
            }
        } else {
            outline(ms, lines, level, piece.a(), piece.side(),
                ThirdRailPath.typeOf(ClientThirdRailData.get(piece.a()), piece.side()), cam, r, g, b);
        }
        buffers.endBatch(RenderType.lines());
    }

    private static void polyline(PoseStack ms, VertexConsumer lines, List<Vec3> points, float r, float g, float b) {
        PoseStack.Pose pose = ms.last();
        for (int i = 1; i < points.size(); i++) {
            Vec3 p0 = points.get(i - 1), p1 = points.get(i);
            Vec3 d = p1.subtract(p0);
            if (d.lengthSqr() < 1e-8)
                continue;
            d = d.normalize();
            lines.vertex(pose.pose(), (float) p0.x, (float) p0.y, (float) p0.z).color(r, g, b, 1f)
                .normal(pose.normal(), (float) d.x, (float) d.y, (float) d.z).endVertex();
            lines.vertex(pose.pose(), (float) p1.x, (float) p1.y, (float) p1.z).color(r, g, b, 1f)
                .normal(pose.normal(), (float) d.x, (float) d.y, (float) d.z).endVertex();
        }
    }

    private static void outline(PoseStack ms, VertexConsumer lines, ClientLevel level, BlockPos pos, byte side,
                                RailType type, Vec3 cam, float r, float g, float b) {
        TrackShape shape = ThirdRailPath.straightShape(level.getBlockState(pos));
        if (shape == null)
            return;
        AABB box = ThirdRailPath.railBox(shape, side, type)
            .move(pos.getX() - cam.x, pos.getY() - cam.y, pos.getZ() - cam.z);
        LevelRenderer.renderLineBox(ms, lines, box, r, g, b, 1f);
    }
}
