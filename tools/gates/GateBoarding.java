package dev.beijong.mcblack;

import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.Level;

/** The seventh crew member must get off the ring and off the rope before the pilot can cross. */
record GateBoarding(ClientGameTestContext client, TestServerContext server, Sortie aircraft,
                    UUID id, ScriptCrew pilot, Consumer<String> log) {
    static final Flight.Point PICKUP = new Flight.Point(3.5, 74, 544.5);

    static void fly(ScriptCrew pilot, boolean forward) {
        var input = new Input(forward, false, false, false, false, false, false);
        pilot.player().connection.handlePlayerInput(new ServerboundPlayerInputPacket(input));
    }

    private void blocked(boolean hanging) {
        server.runOnServer(s -> fly(pilot, true));
        client.waitTicks(25);
        server.runOnServer(s -> {
            fly(pilot, false);
            var f = aircraft.flight;
            log.accept("held hanging=" + hanging + " " + f.position() + " " + aircraft.status());
            check(aircraft.level.dimension() == Level.NETHER && f.position().z() >= 549.8 && f.position().z() < 550.5,
                    "six held at gate");
            check(aircraft.status().contains("还差1人") && f.aboard() == 6 && aircraft.climbing(id) == hanging,
                    "missing one");
            f.holdAt(PICKUP);
            // A discontinuous reset excites the old swing. Lower a fresh line after returning.
            if (!hanging) {
                pilot.command(s, "haul");
                pilot.command(s, "ladder");
            }
        });
        client.waitTicks(10);
    }

    void returnToDeck(float yaw, float pitch, Runnable capture) {
        blocked(false);
        server.runOnServer(s -> {
            var foot = aircraft.ladder.foot();
            log.accept("ladder foot " + foot);
            aircraft.player(id).teleportTo(foot.x(), 60, foot.z());
        });
        client.waitTicks(5);
        var input = client.getInput();
        input.lookAt(yaw, pitch);
        input.holdKeyFor(o -> o.keyJump, 16);
        client.waitTicks(5);
        check(server.computeOnServer(s -> aircraft.climbing(id)), "grabbed rope from frame");
        capture.run();
        blocked(true);
        input.holdKeyFor(o -> o.keyJump, 73);
        client.waitTicks(8);
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
