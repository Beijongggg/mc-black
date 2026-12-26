package dev.beijong.mcblack;

import com.mojang.math.Transformation;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Brightness;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Server-side scenery for a reserved approach. Never teleports a passenger or draws over the HUD. */
public final class GateShow implements AutoCloseable {
    private final ServerLevel level;
    private final BlockPos center;
    private final GateScene scene;
    private final GateScene.Opening opening;
    private final List<BlockPos> lamps = new ArrayList<>();
    private final List<Prop> props = new ArrayList<>();
    private int age;
    private boolean active;

    public static GateShow nether(ServerLevel level, BlockPos center) {
        return new GateShow(level, center, GateScene.NETHER, 0);
    }

    public static GateShow end(ServerLevel level, BlockPos center, int pearls) {
        return new GateShow(level, center, GateScene.END, pearls);
    }

    private GateShow(ServerLevel level, BlockPos center, GateScene scene, int pearls) {
        this.level = level;
        this.center = center.immutable();
        this.scene = scene;
        opening = new GateScene.Opening(scene, pearls);
        scene.frame().forEach((cell, id) -> {
            BlockPos pos = center.offset(cell.x(), cell.y(), cell.z());
            put(pos, BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(id)));
            if (scene == GateScene.END && id.equals("shroomlight")) lamps.add(pos);
        });
        if (scene == GateScene.END) {
            for (int i = 0; i < opening.litSockets(); i++) put(socket(i), Blocks.SEA_LANTERN);
            if (opening.progress() == 1) darken();
        } else {
            // Two broken basalt shelves. Their descending inner faces leave a fissure beneath the gate.
            for (int z = -14; z <= 10; z++) {
                int rim = 9 + (int) (2 * Math.sin(z * .51));
                for (int side : new int[]{-1, 1}) {
                    for (int i = 0; i < 12; i++) {
                        int y = -33 + Math.min(i, 7) + (int) Math.cos(z * .7 + i);
                        put(center.offset(side * (rim + i), y, z), i < 2 ? Blocks.MAGMA_BLOCK : Blocks.BASALT);
                        put(center.offset(side * (rim + i), y - 1, z), Blocks.BLACKSTONE);
                    }
                }
            }
        }
    }

    private void put(BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    public BlockPos socket(int index) {
        if (scene != GateScene.END) throw new IllegalStateException("The Nether gate has no sockets");
        var cell = GateScene.SOCKETS.get(index);
        return center.offset(cell.x(), cell.y(), cell.z());
    }

    private void darken() {
        for (var lamp : lamps) put(lamp, Blocks.SCULK);
    }

    /** Call once per server tick, including while the pilot waits for the last player. */
    public void tick(double distance, int pearls) {
        tick(distance, pearls, this::socket);
    }

    /** The live players choose the order, while demo scenes illuminate left to right. */
    void tick(double distance, int pearls, java.util.function.IntFunction<BlockPos> installed) {
        boolean unattended = distance > GateSync.RANGE && level.players().stream()
                .noneMatch(player -> GateSync.inRange(center, player));
        if (unattended || !level.isLoaded(center)) {
            close();
            return;
        }
        int lit = opening.litSockets();
        double before = opening.progress();
        opening.tick(distance, pearls);
        double p = opening.progress();
        for (int i = lit; i < opening.litSockets(); i++) put(installed.apply(i), Blocks.SEA_LANTERN);
        if (scene == GateScene.END && before < .25 && p >= .25) darken();
        if (!active && scene == GateScene.END) floatingRocks();
        active = true;
        age++;
        for (var prop : props) prop.update(p, age);
        GateSync.send(level, center, scene, p, age);
    }

    // Keep small satellites attached to each broken chunk as it rises past the cliffs.
    private void floatingRocks() {
        for (int i = 0; i < 22; i++) {
            int side = i % 2 == 0 ? 1 : -1;
            float size = i % 5 == 1 ? 4.6f : 1.2f + i % 4 * .76f;
            double x = side * (23 + i % 5 * 3.3);
            double y = -23 - i % 3;
            double z = i % 5 == 1 ? 8 + i % 7 : 11 + i % 7 * 3.5;
            double rise = 17 + (i * 13) % 37;
            double pull = -side * (i % 5) * .55;
            add(i % 3 == 0 ? Blocks.GILDED_BLACKSTONE : Blocks.BASALT, size, size, size, x, y, z, pull, rise);
            if (size < 2) continue;
            add(Blocks.BLACKSTONE, size*.6f, size*.74f, size*.6f,
                    x + side*size*.62, y + size*.35, z-.5, pull, rise);
            add(size > 3 ? Blocks.MAGMA_BLOCK : Blocks.CRYING_OBSIDIAN, size*.41f, size*.5f, size*.46f,
                    x + side*.67, y - size*.56, z-.47*size, pull, rise-.4);
        }
    }

    private void add(Block block, float width, float height, float depth, double x, double y, double z,
                     double dx, double dy) {
        var corner = Vec3.atCenterOf(center).add(x - width / 2, y - height / 2, z - depth / 2);
        var prop = new Prop(level, block, new Vector3f(width, height, depth), corner, new Vec3(dx, dy, 0));
        prop.update(opening.progress(), age);
        level.addFreshEntity(prop);
        props.add(prop);
    }

    @Override
    public void close() {
        if (active) GateSync.stop(level, center, scene);
        active = false;
        for (var prop : props) prop.discard();
        props.clear();
    }

    /** Transient, non-colliding models. Use the built-in display codecs without a mixin. */
    private static final class Prop extends Display.BlockDisplay {
        private final Vec3 corner, motion;

        Prop(ServerLevel level, Block block, Vector3f size, Vec3 corner, Vec3 motion) {
            super(EntityTypes.BLOCK_DISPLAY, level);
            this.corner = corner;
            this.motion = motion;
            var data = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            data.store(TAG_BLOCK_STATE, BlockState.CODEC, block.defaultBlockState());
            data.store(TAG_TRANSFORMATION, Transformation.CODEC, new Transformation(null, null, size, null));
            data.store(TAG_BRIGHTNESS, Brightness.CODEC, Brightness.FULL_BRIGHT);
            data.putInt(TAG_POS_ROT_INTERPOLATION_DURATION, 2);
            data.putFloat(TAG_VIEW_RANGE, 3);
            readAdditionalSaveData(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data.buildResult()));
        }

        @Override
        public boolean shouldBeSaved() { return false; }

        void update(double p, int age) {
            double bob = p * .7 * Math.sin(.06 * age + corner.x);
            setPos(corner.x + p * motion.x, corner.y + p * motion.y + bob, corner.z);
        }
    }
}
