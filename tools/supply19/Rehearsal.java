import dev.beijong.mcblack.Airframe;
import dev.beijong.mcblack.BlackTide;
import dev.beijong.mcblack.Flight;
import dev.beijong.mcblack.SupplySite;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Replay the game's block writes. Keep positions local to the center block, with floor top at y=1. */
public final class Rehearsal {
    record Cell(int x, int y, int z) {}
    private static final Map<Cell, String> world = new LinkedHashMap<>();
    private static final Set<String> materials = new TreeSet<>();
    private static final StringBuilder tape = new StringBuilder();

    private static void put(int x, int y, int z, String material) {
        var key = new Cell(x,y,z);
        if (material.equals("air")) world.remove(key);
        else world.put(key, material);
    }

    private static void frame() {
        materials.addAll(world.values());
        tape.append('[');
        world.forEach((c, m) -> tape.append('[').append(c.x).append(',').append(c.y).append(',')
                .append(c.z).append(",'").append(m).append("'],"));
        tape.append("],\n");
    }

    public static void main(String[] args) throws IOException {
        tape.append("const scenes={");
        for (var kind : SupplySite.Kind.values()) {
            world.clear();
            SupplySite.build(Rehearsal::put, kind);
            tape.append(kind.name()).append(":");
            frame();
        }
        world.clear();
        tape.append("airframe:");
        for (var p : Airframe.parts()) put(p.x(),p.y(),p.z(),p.block());
        frame();
        world.clear();
        SupplySite.build(Rehearsal::put, SupplySite.Kind.YARD);
        for (boolean rising : new boolean[]{false,true}) {
            tape.append(rising ? "uplift:[" : "rift:[");
            for (int i = 1; i <= 8; i++) {
                SupplySite.quake(Rehearsal::put, (x,y,z) ->
                    put(x,y+1,z,world.getOrDefault(new Cell(x,y,z),"air")), rising, i);
                frame();
            }
            tape.append("],");
        }
        var pilot = Flight.PILOT_SEAT;
        tape.append("};\nconst pilotEye=[").append(pilot.x()).append(',').append(pilot.y()+1.62)
                .append(',').append(pilot.z()).append("];\nconst waves=[");
        for (int i = 0; i <= 100; i++) {
            var tide = new BlackTide(i, -13 + .17*i, 1 + .035*i);
            tape.append('[');
            for (int x = -19; x <= 19; x++) for (int z = -16; z <= 10; z++)
                tape.append(Math.round(tide.height(x,z) * 100)).append(',');
            tape.append("],");
        }
        var html = Files.readString(Path.of("tools/supply19/index.html"));
        var palette = Pattern.compile("(\\w+):'[0-9a-fA-F]{6}'").matcher(html);
        while (palette.find()) materials.remove(palette.group(1));
        if (!materials.isEmpty()) throw new IllegalStateException("Missing block colors: " + materials);
        var destination = Path.of("build/supply19/index.html");
        Files.createDirectories(destination.getParent());
        Files.writeString(destination, html.replace("<script src=\"data.js\"></script>",
                "<script>" + tape.append("];") + "</script>"));
        System.out.println(destination.toAbsolutePath());
    }
}
