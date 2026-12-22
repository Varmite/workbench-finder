package workbenchfinder.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.screens.OptionsSubScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class ConfigScreen extends OptionsSubScreen {
	private OptionsList list;

	public ConfigScreen(Screen parent) {
		super(parent, Minecraft.getInstance().options, Component.literal("Workbench Finder"));
	}

	@Override
	protected void init() {
		list = new OptionsList(minecraft, width, height, 32, height - 32, 25);
		// Plain text as the translation keys: Fabric only loads mod language files when Fabric API is installed
		list.addBig(OptionInstance.createBoolean("Workbench name tags", ClientConfig.showTags, show -> ClientConfig.showTags = show));
		list.addBig(new OptionInstance<>(
			"Tag size",
			OptionInstance.noTooltip(),
			(caption, percent) -> Options.genericValueLabel(caption, Component.literal(percent + "%")),
			// Steps of 5%
			new OptionInstance.IntRange(ClientConfig.MIN_SCALE / 5, ClientConfig.MAX_SCALE / 5).xmap(step -> step * 5, percent -> percent / 5),
			ClientConfig.tagScale,
			percent -> ClientConfig.tagScale = percent
		));
		addWidget(list);
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).bounds(width / 2 - 100, height - 27, 200, 20).build());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		basicListRender(graphics, list, mouseX, mouseY, partialTick);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(lastScreen);
	}

	@Override
	public void removed() {
		super.removed();
		ClientConfig.save();
	}
}
