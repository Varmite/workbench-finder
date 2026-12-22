package workbenchfinder.client;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import org.slf4j.Logger;

/** This player's own settings for how the name tags are drawn. */
public final class ClientConfig {
	static final int MIN_SCALE = 50;
	static final int MAX_SCALE = 300;

	private static final Logger LOGGER = LogUtils.getLogger();
	private static final Path FILE = Minecraft.getInstance().gameDirectory.toPath().resolve("config/workbenchfinder.properties");

	public static boolean showTags = true;
	/** Percent of the normal size. */
	public static int tagScale = 100;

	static {
		if (Files.exists(FILE)) {
			try (Reader reader = Files.newBufferedReader(FILE)) {
				Properties properties = new Properties();
				properties.load(reader);
				showTags = !"false".equalsIgnoreCase(properties.getProperty("showTags", "true").trim());
				tagScale = Mth.clamp(Integer.parseInt(properties.getProperty("tagScale", "100").trim()), MIN_SCALE, MAX_SCALE);
			} catch (IOException | IllegalArgumentException e) {
				LOGGER.error("Could not read {}", FILE, e);
			}
		}
	}

	private ClientConfig() {}

	static void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, "showTags=" + showTags + "\ntagScale=" + tagScale + "\n");
		} catch (IOException e) {
			LOGGER.error("Could not save {}", FILE, e);
		}
	}
}
