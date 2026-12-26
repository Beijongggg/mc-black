package dev.beijong.mcblack;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.DebugPrimitiveRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public final class GateClient implements ClientModInitializer {
    // Emit back to front. Distance sorting tears a broad translucent veil into individually sorted facets.
    private static final RenderType VISTA = RenderType.create("mcblack_gate", RenderSetup.builder(stage ->
            RenderPipelines.debugPrimitive(new RenderPipelines.DebugPrimitiveParameters(
                    DebugPrimitiveRenderPipelineVariant.QUADS, stage))).createRenderSetup());

    private record Anchor(Identifier dimension, BlockPos center) {}
    private record Sample(GateSync.Frame frame, int received) {}
    private static final RenderStateDataKey<List<GateSync.Frame>> GATES = RenderStateDataKey.create();
    private final Map<Anchor, Sample> active = new HashMap<>();
    private int tick;

    @Override public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(GateSync.Frame.TYPE, (frame, context) -> {
            var key = new Anchor(frame.dimension(), frame.center());
            if (frame.stopped()) active.remove(key);
            else active.put(key, new Sample(frame, tick));
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> active.clear());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            tick++;
            active.values().removeIf(sample -> tick - sample.received() > 12);
        });
        LevelExtractionEvents.END_EXTRACTION.register(context -> {
            if (active.isEmpty()) return;
            var dimension = context.level().dimension().identifier();
            var frames = active.values().stream().map(Sample::frame)
                    .filter(frame -> frame.dimension().equals(dimension))
                    // The flight line runs along +Z. Submit whole gates from the far end first.
                    .sorted(Comparator.comparingInt((GateSync.Frame f) -> f.center().getZ()).reversed())
                    .toList();
            context.levelState().setData(GATES, frames);
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
            var frames = context.levelState().getData(GATES);
            if (frames == null) return;
            var eye = context.levelState().cameraRenderState.pos;
            for (var frame : frames) {
                var offset = Vec3.atCenterOf(frame.center()).subtract(eye);
                if (offset.z < -3) continue;
                context.submitNodeCollector().submitCustomGeometry(context.poseStack(), VISTA,
                        (pose, buffer) -> GateVista.draw(frame.gate(), frame.progress(), frame.age(),
                                (x, y, z, color) -> buffer.addVertex(pose, (float)(x + offset.x),
                                    (float)(y + offset.y), (float)(z + offset.z)).setColor(color)));
            }
        });
    }
}
