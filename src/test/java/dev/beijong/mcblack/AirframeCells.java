package dev.beijong.mcblack;

final class AirframeCells {
    // X/Z are centered on whole coordinates, Y starts at the bottom face.
    // The lower face is included and the upper face belongs to the next block.
    static boolean occupied(double x, double y, double z) {
        double bx = Math.floor(x + .5), by = Math.floor(y), bz = Math.floor(z + .5);
        return Airframe.parts().stream().anyMatch(p -> p.x() == bx && p.y() == by && p.z() == bz);
    }
}
