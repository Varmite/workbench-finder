package workbenchfinder.mixin;

import com.mojang.math.Transformation;
import net.minecraft.world.entity.Display;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import workbenchfinder.Label;
import workbenchfinder.client.ClientConfig;

/** Applies this player's settings. Only the renderer calls these methods, so ClientConfig never loads on a dedicated server. */
@Mixin(Display.class)
public class DisplayMixin {
	@Inject(method = "shouldRenderAtSqrDistance", at = @At("HEAD"), cancellable = true)
	private void workbenchfinder$hide(double distance, CallbackInfoReturnable<Boolean> cir) {
		if (workbenchfinder$isLabel() && !ClientConfig.showTags) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "renderState", at = @At("RETURN"), cancellable = true)
	private void workbenchfinder$scale(CallbackInfoReturnable<Display.RenderState> cir) {
		Display.RenderState state = cir.getReturnValue();
		if (state != null && workbenchfinder$isLabel() && ClientConfig.tagScale != 100) {
			// Labels have no transformation of their own to preserve
			Transformation scale = new Transformation(null, null, new Vector3f(ClientConfig.tagScale / 100F), null);
			cir.setReturnValue(new Display.RenderState(Display.GenericInterpolator.constant(scale), state.billboardConstraints(),
				state.brightnessOverride(), state.shadowRadius(), state.shadowStrength(), state.glowColorOverride()));
		}
	}

	@Unique
	private boolean workbenchfinder$isLabel() {
		return (Object) this instanceof TextDisplayInvoker display
			&& Label.MARKER.equals(display.workbenchfinder$getText().getStyle().getInsertion());
	}
}
