package workbenchfinder.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import workbenchfinder.Label;

@Mixin(Villager.class)
public class VillagerMixin {
	@Inject(method = "tick", at = @At("TAIL"))
	private void workbenchfinder$label(CallbackInfo ci) {
		Villager villager = (Villager) (Object) this;
		if (villager.tickCount % 10 == 0 && villager.isAlive() && villager.level() instanceof ServerLevel level) {
			Label.update(villager, level);
		}
	}
}
