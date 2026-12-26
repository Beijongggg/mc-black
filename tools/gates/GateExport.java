import dev.beijong.mcblack.GateScene;
import java.util.Locale;

class GateExport {
    public static void main(String[] args) {
        for (var scene : GateScene.values()) {
            scene.frame().forEach((cell, id) ->
                System.out.println(scene.name().toLowerCase(Locale.ROOT) + "\t" + cell.x() + "\t"
                        + cell.y() + "\t" + cell.z() + "\t" + id));
        }
        for (var cell : GateScene.SOCKETS) {
            System.out.println("socket\t" + cell.x() + "\t" + cell.y() + "\t" + cell.z() + "\tpoint");
        }
    }
}
