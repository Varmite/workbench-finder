package workbenchfinder.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;

public class ConfigScreen extends OptionsSubScreen {
	public ConfigScreen(Screen parent) {
		super(parent, Minecraft.getInstance().options, Component.literal("Workbench Finder"));
	}

	@Override
	protected void addOptions() {
		// Plain text as the translation keys: Fabric only loads mod language files when Fabric API is installed
		list.addBig(OptionInstance.createBoolean("Workbench name tags", ClientConfig.showTags, show -> ClientConfig.showTags = show));
		list.addBig(new OptionInstance<>(
			"Tag size",
			OptionInstance.noTooltip(),
			(caption, percent) -> Options.genericValueLabel(caption, Component.literal(percent + "%")),
			// Steps of 5%
			new OptionInstance.IntRange(ClientConfig.MIN_SCALE / 5, ClientConfig.MAX_SCALE / 5).xmap(step -> step * 5, percent -> percent / 5, true),
			ClientConfig.tagScale,
			percent -> ClientConfig.tagScale = percent
		));
	}

	@Override
	public void removed() {
		super.removed();
		ClientConfig.save();
	}
}
