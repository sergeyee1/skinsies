package com.skinsies.client.skin;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.player.PlayerSkinType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Сохраняет выбранный скин/плащ между запусками игры.
 * Файл: config/skinsies/config.json
 */
public final class SkinsiesConfig {
	private static final Logger LOGGER = LoggerFactory.getLogger("skinsies");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public String skin;
	public String skinModel = "wide";
	public String theme = "orange";
	public String cape;
	public List<String> favoriteSkins = new ArrayList<>();
	public List<String> favoriteCapes = new ArrayList<>();

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir()
			.resolve(CustomSkinManager.CONFIG_DIR)
			.resolve("config.json");
	}

	public static SkinsiesConfig load() {
		Path file = path();
		if (Files.isRegularFile(file)) {
			try (Reader reader = Files.newBufferedReader(file)) {
				SkinsiesConfig config = GSON.fromJson(reader, SkinsiesConfig.class);
				if (config != null) {
					return config;
				}
			} catch (Exception e) {
				LOGGER.error("Не удалось прочитать конфиг {}", file, e);
			}
		}
		return new SkinsiesConfig();
	}

	public void save() {
		Path file = path();
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, GSON.toJson(this));
		} catch (IOException e) {
			LOGGER.error("Не удалось сохранить конфиг {}", file, e);
		}
	}

	public PlayerSkinType model() {
		return "slim".equalsIgnoreCase(skinModel) ? PlayerSkinType.SLIM : PlayerSkinType.WIDE;
	}
}
