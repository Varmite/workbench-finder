package workbenchfinder.mixin;

import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Display.class)
public interface DisplayInvoker {
	@Invoker("setPosRotInterpolationDuration")
	void workbenchfinder$setPosRotInterpolationDuration(int ticks);

	@Invoker("setBillboardConstraints")
	void workbenchfinder$setBillboardConstraints(Display.BillboardConstraints constraints);

	@Invoker("setViewRange")
	void workbenchfinder$setViewRange(float range);
}
