package io.github.basmulder03.villagesim.client;

import io.github.basmulder03.villagesim.debug.DebugShape;
import io.github.basmulder03.villagesim.debug.ReceivedShapes;
import net.minecraft.world.phys.AABB;
//? if >=26.1 {
/*import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.neoforged.neoforge.client.event.ClientTickEvent;
*///?} else {
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
//?}

/** Draws the received shapes: 26.3 has a built-in shape collector, 1.21.1 needs a render-stage hook. */
final class DebugDrawer {
    private DebugDrawer() {
    }

    //? if >=26.1 {
    /*static void draw(ClientTickEvent.Post event) {
        ReceivedShapes.all().forEach(DebugDrawer::draw);
    }

    private static void draw(DebugShape shape) {
        switch (shape.kind()) {
            case BOX -> Gizmos.cuboid(new AABB(shape.from(), shape.to()), GizmoStyle.stroke(shape.argb()));
            case LINE -> Gizmos.line(shape.from(), shape.to(), shape.argb());
            case LABEL -> Gizmos.billboardText(shape.text(), shape.from(),
                    TextGizmo.Style.forColorAndCentered(shape.argb()).withScale(1.0F)).setAlwaysOnTop();
        }
    }
    *///?} else {
    static void draw(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        PoseStack lines = event.getPoseStack();
        lines.pushPose();
        lines.translate(-camera.x, -camera.y, -camera.z);
        ReceivedShapes.all().filter(shape -> shape.kind() != DebugShape.Kind.LABEL)
                .forEach(shape -> drawLines(lines, buffers.getBuffer(RenderType.lines()), shape));
        lines.popPose();
        buffers.endBatch(RenderType.lines());
        // Labels offset themselves by the camera position.
        ReceivedShapes.all().filter(shape -> shape.kind() == DebugShape.Kind.LABEL)
                .forEach(shape -> DebugRenderer.renderFloatingText(event.getPoseStack(), buffers, shape.text(),
                        shape.from().x, shape.from().y, shape.from().z, shape.argb(), 0.06F, true, 0, true));
        buffers.endBatch();
    }

    private static void drawLines(PoseStack pose, VertexConsumer buffer, DebugShape shape) {
        int argb = shape.argb();
        if (shape.kind() == DebugShape.Kind.BOX) {
            LevelRenderer.renderLineBox(pose, buffer, new AABB(shape.from(), shape.to()),
                    (argb >> 16 & 255) / 255F, (argb >> 8 & 255) / 255F, (argb & 255) / 255F, (argb >>> 24) / 255F);
            return;
        }
        Vec3 direction = shape.to().subtract(shape.from()).normalize();
        for (Vec3 point : new Vec3[] {shape.from(), shape.to()}) {
            buffer.addVertex(pose.last(), (float) point.x, (float) point.y, (float) point.z)
                    .setColor(argb)
                    .setNormal(pose.last(), (float) direction.x, (float) direction.y, (float) direction.z);
        }
    }
    //?}
}
