package com.thirdrailsystems.client.bogey;

import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.trains.bogey.BogeyVisual;
import com.simibubi.create.foundation.render.SpecialModels;
import com.thirdrailsystems.ModPartialModels;
import com.thirdrailsystems.RailType;

import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import net.minecraft.nbt.CompoundTag;

/**
 * Zeichnet das S-Bahn-Drehgestell über Flywheel (Create's Grafik-Beschleunigung, Standard bei den meisten Spielern).
 * Gleicher Aufbau wie SBahnBogeyRenderer: fester Rahmen + zwei sich drehende Radsätze.
 */
public class SBahnBogeyVisual implements BogeyVisual {

    private final TransformedInstance frame;
    /** Nur beim Stil mit Stromabnehmer, sonst null. */
    @Nullable
    private final TransformedInstance shoes;
    private final TransformedInstance wheel1;
    private final TransformedInstance wheel2;

    public SBahnBogeyVisual(VisualizationContext ctx, float partialTick, boolean inContraption,
                            @Nullable RailType shoeType) {
        frame = ctx.instancerProvider()
            .instancer(InstanceTypes.TRANSFORMED, SpecialModels.smoothLit(ModPartialModels.SBAHN_BOGEY_FRAME))
            .createInstance();
        shoes = shoeType != null ? ctx.instancerProvider()
            .instancer(InstanceTypes.TRANSFORMED, SpecialModels.smoothLit(ModPartialModels.bogeyShoes(shoeType)))
            .createInstance() : null;
        var wheelInstancer = ctx.instancerProvider()
            .instancer(InstanceTypes.TRANSFORMED, SpecialModels.smoothLit(ModPartialModels.SBAHN_BOGEY_WHEELS));
        wheel1 = wheelInstancer.createInstance();
        wheel2 = wheelInstancer.createInstance();
    }

    @Override
    public void update(CompoundTag bogeyData, float wheelAngle, PoseStack poseStack) {
        frame.setTransform(poseStack)
            .scale(1 - 1 / 512f)
            .setChanged();
        if (shoes != null)
            shoes.setTransform(poseStack)
                .scale(1 - 1 / 512f)
                .setChanged();
        wheel1.setTransform(poseStack)
            .translate(0, SBahnBogeyRenderer.AXLE_HEIGHT, -SBahnBogeyRenderer.AXLE_OFFSET)
            .rotateXDegrees(wheelAngle)
            .setChanged();
        wheel2.setTransform(poseStack)
            .translate(0, SBahnBogeyRenderer.AXLE_HEIGHT, SBahnBogeyRenderer.AXLE_OFFSET)
            .rotateXDegrees(wheelAngle)
            .setChanged();
    }

    @Override
    public void hide() {
        frame.setZeroTransform().setChanged();
        if (shoes != null)
            shoes.setZeroTransform().setChanged();
        wheel1.setZeroTransform().setChanged();
        wheel2.setZeroTransform().setChanged();
    }

    @Override
    public void updateLight(int packedLight) {
        frame.light(packedLight).setChanged();
        if (shoes != null)
            shoes.light(packedLight).setChanged();
        wheel1.light(packedLight).setChanged();
        wheel2.light(packedLight).setChanged();
    }

    @Override
    public void collectCrumblingInstances(Consumer<@Nullable Instance> consumer) {
        consumer.accept(frame);
        if (shoes != null)
            consumer.accept(shoes);
        consumer.accept(wheel1);
        consumer.accept(wheel2);
    }

    @Override
    public void delete() {
        frame.delete();
        if (shoes != null)
            shoes.delete();
        wheel1.delete();
        wheel2.delete();
    }
}
