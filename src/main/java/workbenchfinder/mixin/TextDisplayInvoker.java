package workbenchfinder.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Display.TextDisplay.class)
public interface TextDisplayInvoker {
	@Invoker("getText")
	Component workbenchfinder$getText();

	@Invoker("setText")
	void workbenchfinder$setText(Component text);

	@Invoker("setFlags")
	void workbenchfinder$setFlags(byte flags);
}
