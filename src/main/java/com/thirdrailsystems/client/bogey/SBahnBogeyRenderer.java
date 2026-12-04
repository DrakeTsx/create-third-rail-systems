package com.thirdrailsystems.client.bogey;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.trains.bogey.BogeyRenderer;
import org.jetbrains.annotations.Nullable;

import com.thirdrailsystems.ModPartialModels;
import com.thirdrailsystems.RailType;

import net.createmod.catnip.data.Iterate;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;

/**
 * Zeichnet das S-Bahn-Drehgestell, wenn Flywheel (die Grafik-Beschleunigung von Create) nicht aktiv ist.
 * Ursprung: Gleismitte auf Höhe der Unterkante des Gleisblocks (wie bei Create).
 */
public class SBahnBogeyRenderer implements BogeyRenderer {

    /** Bauart der Schleifschuhe, oder null für ein Drehgestell ohne Stromabnehmer. */
    @Nullable
    private final RailType shoes;

    public SBahnBogeyRenderer(@Nullable RailType shoes) {
        this.shoes = shoes;
    }

    /** Höhe der Radachsen über der Unterkante des Gleisblocks und Abstand der Radsätze zur Mitte. */
    public static final float AXLE_HEIGHT = 0.75f;
    public static final float AXLE_OFFSET = 1f;

    @Override
    public void render(CompoundTag bogeyData, float wheelAngle, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int light, int overlay, boolean inContraption) {
        VertexConsumer buffer = bufferSource.getBuffer(RenderType.cutoutMipped());

        CachedBuffers.partial(ModPartialModels.SBAHN_BOGEY_FRAME, Blocks.AIR.defaultBlockState())
            .scale(1 - 1 / 512f)
            .light(light)
            .overlay(overlay)
            .renderInto(poseStack, buffer);

        if (shoes != null)
            CachedBuffers.partial(ModPartialModels.bogeyShoes(shoes), Blocks.AIR.defaultBlockState())
                .scale(1 - 1 / 512f)
                .light(light)
                .overlay(overlay)
                .renderInto(poseStack, buffer);

        SuperByteBuffer wheels = CachedBuffers.partial(ModPartialModels.SBAHN_BOGEY_WHEELS, Blocks.AIR.defaultBlockState());
        for (int side : Iterate.positiveAndNegative) {
            wheels.translate(0, AXLE_HEIGHT, side * AXLE_OFFSET)
                .rotateXDegrees(wheelAngle)
                .light(light)
                .overlay(overlay)
                .renderInto(poseStack, buffer);
        }
    }
}
