package dev.beijong.mcblack;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** Nothing is drawn in worlds without a live sortie. No level references cross the render boundary. */
public final class FogClient implements ClientModInitializer {
    private static final RenderStateDataKey<List<FogMesh.Quad>> FOG = RenderStateDataKey.create();
    private FogField field;
    private Identifier dimension;
    private int silence;
    private List<FogMesh.Quad> mesh;

    @Override public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(FogSync.Frame.TYPE, (frame, context) -> {
            if (!frame.dimension().equals(dimension) || field == null) field = new FogField();
            dimension = frame.dimension();
            field.receive(frame.tide(), frame.beam());
            silence = 0;
            mesh = null;
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clear());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (field != null && ++silence > 15) clear();
        });

        LevelExtractionEvents.END_EXTRACTION.register(context -> {
            if (field == null || !context.level().dimension().identifier().equals(dimension)) return;
            var state = context.levelState();
            if (mesh == null) {
                var eye = context.camera().position();
                var quads = new ArrayList<>(FogMesh.capture(field, FogSync.scene(context.level()), eye.x, eye.y, eye.z));
                for (var entity : state.entityRenderStates) {
                    if (entity instanceof ZombieRenderState z && !z.isInvisibleToPlayer && z.isAggressive) {
                        quads.addAll(FogMesh.wake(field, z.x, z.y, z.z, z.walkAnimationPos));
                    }
                }
                mesh = List.copyOf(quads);
            }
            state.setData(FOG, mesh);
        });

        LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
            var quads = context.levelState().getData(FOG);
            if (quads == null || quads.isEmpty()) return;
            Vec3 eye = context.levelState().cameraRenderState.pos;
            context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.debugQuads(),
                    (pose, buffer) -> {
                        for (var quad : quads) {
                            vertex(pose, buffer, eye, quad.a());
                            vertex(pose, buffer, eye, quad.b());
                            vertex(pose, buffer, eye, quad.c());
                            vertex(pose, buffer, eye, quad.d());
                        }
                    });
        });
    }

    private void clear() {
        field = null;
        mesh = null;
        dimension = null;
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, Vec3 eye, FogMesh.Vertex v) {
        buffer.addVertex(pose, (float)(v.x()-eye.x), (float)(v.y()-eye.y), (float)(v.z()-eye.z))
                .setColor(v.argb());
    }
}
