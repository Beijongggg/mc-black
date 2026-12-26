package dev.beijong.mcblack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/** Session state. Only first assembly starts the clock. Landing or disassembly cannot pause it. */
final class Pursuit {
    private final List<YardQuake> yards = List.of(new YardQuake(false), new YardQuake(true));
    private final Map<UUID, Exposure> survivors = new HashMap<>();
    private final Horde horde = new Horde();
    private Chase route;
    private BlackTide tide;

    void revive(UUID id) { survivors.remove(id); }

    void reset() {
        tide = null;
        survivors.clear();
        horde.clear();
    }

    void advance(Chase destination, boolean assembled) {
        if (destination != route) {
            reset();
            route = destination;
        }
        if (assembled || tide != null) tide = route.after(tide == null ? 1 : tide.tick() + 1);
    }

    boolean inFog(Flight.Point position) {
        return tide != null && tide.height(position.x(), position.z()) >= position.y();
    }

    String warning(ServerLevel level, BlackTide.Beam lamp) {
        ServerPlayer worst = null;
        Exposure danger = null;
        for (var player : level.players()) {
            var risk = survivors.get(player.getUUID());
            if (risk != null && (danger == null || risk.ticks() > danger.ticks())) {
                worst = player;
                danger = risk;
            }
        }
        if (worst == null) return "";
        return danger.warning(worst.getName().getString(),
                FogSync.lit(level, lamp, worst.getX(), worst.getY()+1, worst.getZ()));
    }

    void tick(Sortie sortie, BlackTide.Beam lamp) {
        tick(sortie.level, sortie.flight.position(), !sortie.blocks.isEmpty(), lamp);
    }

    void tick(ServerLevel level, Flight.Point aircraft, boolean assembled, BlackTide.Beam lamp) {
        advance(level.dimension() == Level.END ? Chase.END :
                level.dimension() == Level.NETHER ? Chase.NETHER : Chase.OVERWORLD, assembled);
        if (tide == null) return;
        FogSync.show(level, tide, lamp);
        if (route == Chase.OVERWORLD) {
            for (var yard : yards) {
                int step = yard.advance(aircraft);
                if (step == 0) {
                    level.playSound(null, yard.center().below(3), SoundEvents.WARDEN_DIG,
                            SoundSource.BLOCKS, 6, .65f);
                } else if (step > 0) SupplySite.quake(level, yard.center(), yard.rising, step);
            }
        }
        if (route != Chase.END) horde.tick(level, tide, route == Chase.OVERWORLD ? yards : List.of());
        for (var player : List.copyOf(level.players())) expose(player, level, lamp);
    }

    static boolean vulnerable(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isCreative();
    }

    private void expose(ServerPlayer player, ServerLevel level, BlackTide.Beam lamp) {
        UUID id = player.getUUID();
        if (!vulnerable(player)) {
            survivors.remove(id);
            return;
        }
        double x = player.getX(), y = player.getY() + 1, z = player.getZ();
        var exposure = survivors.computeIfAbsent(id, ignored -> new Exposure());
        boolean immersed = tide.height(x, z) >= y;
        switch (exposure.step(immersed, immersed && FogSync.lit(level, lamp, x, y, z))) {
            case NONE -> {}
            case BREATH -> level.playSound(null, x, y, z, SoundEvents.PLAYER_BREATH,
                    SoundSource.PLAYERS, .8f, exposure.ticks() < 60 ? 1 : 1.3f);
            case HURT -> player.hurtServer(level, level.damageSources().magic(), 2);
            case DIE -> player.kill(level);
        }
        if (!player.isAlive()) survivors.remove(id);
    }
}
