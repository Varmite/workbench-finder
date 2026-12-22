package workbenchfinder.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Forge: the mod list's config button. Forge also constructs this on servers, where there are no screens. */
@Mod("workbenchfinder")
public class ForgeIntegration {
	public ForgeIntegration(FMLJavaModLoadingContext context) {
		if (FMLEnvironment.dist == Dist.CLIENT) {
			Client.register(context);
		}
	}

	// Separate class: Forge reflects over the outer one, which fails on servers if it mentions Screen
	private static class Client {
		static void register(FMLJavaModLoadingContext context) {
			ConfigScreenHandler.ConfigScreenFactory.register(context, parent -> new ConfigScreen(parent));
		}
	}
}
