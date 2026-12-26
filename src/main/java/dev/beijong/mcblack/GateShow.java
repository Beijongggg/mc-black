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
        boolean unattended = distance > GateSync.RANGE && level.players().stream()
                .noneMatch(player -> center.closerToCenterThan(player.position(), GateSync.RANGE));
        if (unattended || !level.isLoaded(center)) {
            close();
            return;
        }
        int lit = opening.litSockets();
        double before = opening.progress();
        opening.tick(distance, pearls);
        double p = opening.progress();
        for (int i = lit; i < opening.litSockets(); i++) put(socket(i), Blocks.SEA_LANTERN);
        if (scene == GateScene.END && before < .25 && p >= .25) darken();
        if (props.isEmpty()) {
            if (scene == GateScene.NETHER) beacons();
            else floatingRocks();
        }
        age++;
        for (var prop : props) prop.update(p, age);
        GateSync.send(level, center, scene, p, age);
    }

    private void beacons() {
        for (int side : new int[]{-1, 1}) {
            add(Blocks.STAINED_GLASS.red(), 1, 36, 1, side * 19, 0, -3, 0, 0, true);
        }
    }

    // Keep small satellites attached to each broken chunk as it rises past the cliffs.
    private void floatingRocks() {
        for (int i = 0; i < 22; i++) {
            int side = i % 2 == 0 ? 1 : -1;
            float size = 1 + i % 4 * .62f;
            double x = side * (22 + i % 5 * 4.2);
            double y = -23 - i % 3;
            double z = 9 + i % 7 * 3.8;
            double rise = 23 + (i * 13) % 37;
            double pull = -side * (i % 5) * .8;
            add(i % 3 == 0 ? Blocks.GILDED_BLACKSTONE : Blocks.BASALT, size, size, size, x, y, z, pull, rise, false);
            if (size < 2) continue;
            add(Blocks.BLACKSTONE, size*.6f, size*.74f, size*.6f,
                    x + side*size*.62, y + size*.35, z-.5, pull, rise, false);
            add(Blocks.CRYING_OBSIDIAN, .78f, .78f, .78f,
                    x + side*.67, y - size, z+.2, pull, rise-1.5, false);
        }
    }

    private void add(Block block, float width, float height, float depth, double x, double y, double z,
                     double dx, double dy, boolean beacon) {
        var corner = Vec3.atCenterOf(center).add(x - width / 2, y - height / 2, z - depth / 2);
        var prop = new Prop(level, block, new Vector3f(width, height, depth), corner, new Vec3(dx, dy, 0), beacon);
        prop.update(opening.progress(), age);
        level.addFreshEntity(prop);
        props.add(prop);
    }

    @Override
    public void close() {
        if (!props.isEmpty()) GateSync.send(level, center, scene, 0, -1);
        for (var prop : props) prop.discard();
        props.clear();
    }

    /** Transient, non-colliding models. Use the built-in display codecs without a mixin. */
    private static final class Prop extends Display.BlockDisplay {
        private final Vec3 corner, motion;

        Prop(ServerLevel level, Block block, Vector3f size, Vec3 corner, Vec3 motion, boolean beacon) {
            super(EntityTypes.BLOCK_DISPLAY, level);
            this.corner = corner;
            this.motion = motion;
            var data = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            data.store(TAG_BLOCK_STATE, BlockState.CODEC, block.defaultBlockState());
            data.store(TAG_TRANSFORMATION, Transformation.CODEC, new Transformation(null, null, size, null));
            data.store(TAG_BRIGHTNESS, Brightness.CODEC, Brightness.FULL_BRIGHT);
            data.putInt(TAG_POS_ROT_INTERPOLATION_DURATION, 2);
            data.putFloat(TAG_VIEW_RANGE, 3);
            if (beacon) data.putInt(TAG_GLOW_COLOR_OVERRIDE, 0xff3010);
            readAdditionalSaveData(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data.buildResult()));
            setGlowingTag(beacon);
        }

        @Override
        public boolean shouldBeSaved() { return false; }

        void update(double p, int age) {
            double bob = motion.y > 0 ? p * .7 * Math.sin(.06 * age + corner.x)
                    : motion.y < 0 ? 1.35 * Math.sin(.135 * age + corner.x) : 0;
            setPos(corner.x + p * motion.x, corner.y + p * motion.y + bob, corner.z);
        }
    }
}
