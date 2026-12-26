package dev.beijong.mcblack.mixin;

import com.mojang.math.Transformation;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Display.class)
public interface DisplayAccess {
    @Invoker("setTransformation") void mcblack$transform(Transformation value);
    @Invoker("setTransformationInterpolationDuration") void mcblack$duration(int ticks);
    @Invoker("setTransformationInterpolationDelay") void mcblack$delay(int ticks);
    @Invoker("setPosRotInterpolationDuration") void mcblack$travel(int ticks);
    @Invoker("setViewRange") void mcblack$view(float scale);
}
