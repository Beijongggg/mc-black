package dev.beijong.mcblack;

import com.mojang.math.Transformation;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
        boolean unattended = distance > 100 && (scene == GateScene.NETHER || level.players().stream()
                .noneMatch(player -> center.closerToCenterThan(player.position(), 100)));
        if (unattended || !level.isLoaded(center)) {
            close();
            return;
        }
        int lit = opening.litSockets();
        double before = opening.progress();
        opening.tick(distance, pearls);
        double p = opening.progress();
        for (int i = lit; i < opening.litSockets(); i++) put(socket(i), Blocks.SEA_LANTERN);
        boolean eclipse = scene == GateScene.END && before < .25 && p >= .25;
        if (eclipse) {
            darken();
            close(); // Rebuild the local red light as a shadow, preserving the rocks' current progress.
        }
        if (props.isEmpty()) {
            if (scene == GateScene.NETHER) lavaCurtains();
            else {
                horizon(p >= .25);
                floatingRocks();
                if (p >= .25) nightSky();
            }
        }
        age++;
        for (var prop : props) prop.update(p, age);
        if (age % 2 == 0) {
            if (scene == GateScene.NETHER) vortex(p);
            else if (p > 0) stars(p);
        }
    }

    private void lavaCurtains() {
        add(Blocks.STAINED_GLASS.red(), 35, 29, .1f, 0, 0, 2.5, 0, 0, false);
        add(Blocks.STAINED_GLASS.purple(), 35, 29, .1f, 0, 0, 2.7, 0, 0, false);
        for (int side : new int[]{-1, 1}) {
            // Red outlines remain visible behind a ridge. No fluid ticks or fire spread into the flight path.
            add(Blocks.STAINED_GLASS.red(), 1, 36, 1, side * 19, 0, -3, 0, 0, true);
            for (int i = 0; i < 6; i++) {
                double x = side * (3 + 2.5 * i);
                int height = 22 + (i * 7 + side + 1) % 13;
                double shift = (16 + .5 * i) * side;
                add(Blocks.CONCRETE.red(), 2.55f, height, 1, x, 14 - height / 2., 1, shift, -12, false);
                add(Blocks.CONCRETE.orange(), 2.2f, height - 1, .5f, x, 14 - height / 2., .2, shift, -12, false);
                add(Blocks.SHROOMLIGHT, .7f, height - 6, .3f, x, 13 - height / 2., -.4, shift, -12, false);
            }
        }
    }

    private void vortex(double p) {
        for (int side : new int[]{-1, 1}) {
            double stream = (age / 2 % 6) * (2.5 + .5 * p) + 3 + 16 * p;
            level.sendParticles(ParticleTypes.FALLING_LAVA, true, true,
                    center.getX() + .5 + side * stream, center.getY() - 12 * p,
                    center.getZ() - .6, 12, .6, 7, .15, .06);
            level.sendParticles(ParticleTypes.FLAME, true, true,
                    center.getX() + .5 + side * stream, center.getY() - 9 - 12 * p,
                    center.getZ() - .6, 5, .5, 1, .25, .08);
        }
        if (p == 0) return;
        for (int i = 0; i < 10; i++) {
            double t = ((age + 7 * i) % 70) / 70.0;
            double angle = 8 * t + (i % 2) * Math.PI;
            double radius = 13 - 9 * t;
            level.sendParticles(ParticleTypes.LARGE_SMOKE, true, true,
                center.getX() + .5 + Math.cos(angle) * radius, center.getY() - 31 + t * 29,
                center.getZ() - 5 + Math.sin(angle) * radius * .35, 8, .8, .65, .8, .045);
        }
    }

    // Colour the far shore and the reflection beneath the platform, never the pilot's HUD or the player.
    private void horizon(boolean dark) {
        Block filter = dark ? Blocks.TINTED_GLASS : Blocks.STAINED_GLASS.red();
        for (int i = 0; i < 2; i++) {
            add(filter, 142, 100, .1f, 0, 12, 24 + i, 0, 0, false);
            add(filter, 94, .1f, 56, 0, -24.8 + .15 * i, 6, 0, 0, false);
        }
    }

    private void floatingRocks() {
        for (int i = 0; i < 16; i++) {
            double side = i % 2 == 0 ? 1 : -1;
            float size = 1 + i % 3 * .6f;
            add(i % 3 == 0 ? Blocks.GILDED_BLACKSTONE : Blocks.BASALT, size, size, size,
                side * (22 + i % 6 * 2), -22 - i % 4, 6 + i, -side * (i % 5), 22 + i * 1.7, false);
        }
    }

    // A dark disc just behind the frame keeps the stars readable against the Nether's lava.
    private void nightSky() {
        for (int row = -8; row <= 8; row++) {
            double inner = Math.max(0, Math.abs(row * 2) - 1);
            float width = (float) (2 * Math.sqrt(18 * 18 - inner * inner));
            add(Blocks.CONCRETE.black(), width, 2.02f, .2f, 0, row * 2, 1.25, 0, 0, false);
        }
    }

    private void stars(double p) {
        for (int i = 0; i < 8; i++) {
            double angle = age * .06 + i * Math.PI / 4;
            double r = (3 + (age / 2 + i * 7) % 14) * p;
            level.sendParticles(ParticleTypes.END_ROD, true, true,
                center.getX() + .5 + Math.cos(angle) * r, center.getY() + .5 + Math.sin(angle) * r,
                center.getZ() + .5, 2, .5, .5, .3, .003);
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
