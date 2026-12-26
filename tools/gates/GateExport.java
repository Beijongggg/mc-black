import dev.beijong.mcblack.GateScene;
class GateExport {
    public static void main(String[] args) {
        for (var scene : GateScene.values()) scene.frame().forEach((cell, id) ->
            System.out.println(scene.name().toLowerCase() + "\t" + cell.x() + "\t" + cell.y() + "\t" + cell.z() + "\t" + id));
    }
}
