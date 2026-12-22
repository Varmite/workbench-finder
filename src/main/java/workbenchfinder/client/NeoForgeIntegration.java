package workbenchfinder.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** NeoForge: the mod list's config button. */
@Mod(value = "workbenchfinder", dist = Dist.CLIENT)
public class NeoForgeIntegration {
	public NeoForgeIntegration(ModContainer container) {
		container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new ConfigScreen(parent));
	}
}
