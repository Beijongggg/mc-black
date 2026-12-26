package dev.beijong.mcblack;

import com.mojang.math.Transformation;
import dev.beijong.mcblack.mixin.BlockDisplayAccess;
import dev.beijong.mcblack.mixin.DisplayAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Transient projections and invisible passenger anchors, never the source of assembled blocks. */
public class FlightPiece extends Display.BlockDisplay {
    private final DisplayAccess display = (DisplayAccess) this;
    private Quaternionf lastRotation;

    FlightPiece(ServerLevel level) {
        super(EntityTypes.BLOCK_DISPLAY, level);
        display.mcblack$travel(1);
        display.mcblack$duration(1);
        display.mcblack$view(2.5f);
    }

    @Override public boolean shouldBeSaved() { return false; }

    void block(BlockState state) {
        ((BlockDisplayAccess) this).mcblack$block(state);
    }

    void show(Flight.Point origin, BlockPos offset, Quaternionf rotation) {
        setPos(origin.x(), origin.y(), origin.z());
        if (rotation.equals(lastRotation)) return;
        lastRotation = rotation;
        var corner = new Vector3f(offset.getX() - 0.5f, offset.getY(), offset.getZ() - 0.5f);
        display.mcblack$transform(new Transformation(rotation.transform(corner), rotation, null, null));
        display.mcblack$delay(0);
    }

    void shape(Flight.Point origin, Quaternionf rotation, Vector3f corner, Vector3f scale) {
        setPos(origin.x(), origin.y(), origin.z());
        display.mcblack$transform(new Transformation(rotation.transform(corner), rotation, scale, null));
        display.mcblack$delay(0);
    }

    void carry(ServerPlayer player, Flight.Point feet) {
        var attachment = player.getVehicleAttachmentPoint(this);
        setPos(feet.x() + attachment.x, feet.y() + attachment.y, feet.z() + attachment.z);
        if (player.getVehicle() == this) positionRider(player);
        player.fallDistance = 0;
    }
}
