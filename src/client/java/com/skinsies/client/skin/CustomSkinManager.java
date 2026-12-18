package com.skinsies.client.skin;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Управляет кастомными скинами и плащами.
 * Файлы ищутся в config/skinsies/skins/ и config/skinsies/capes/ соответственно.
 *
 * Текстуры регистрируются в TextureManager, а подмена происходит в
 * {@link com.skinsies.client.mixin.AbstractClientPlayerEntityMixin} через
 * {@code getSkin()} (в 1.21.11 скины и плащи описываются SkinTextures).
 */
public class CustomSkinManager {
	private static final Logger LOGGER = LoggerFactory.getLogger("skinsies");

	public static final String CONFIG_DIR = "skinsies";
	public static final String SKINS_DIR = "skins";
	public static final String CAPES_DIR = "capes";

	private static CustomSkinManager instance;

	public static CustomSkinManager getInstance() {
		if (instance == null) {
			instance = new CustomSkinManager();
		}
		return instance;
	}

	/**
	 * Создаёт папки config/skinsies/skins и config/skinsies/capes, если их нет.
	 */
	public static void ensureDirectories() {
		directory(SKINS_DIR);
		directory(CAPES_DIR);
	}

	private static Path directory(String subdir) {
		Path dir = FabricLoader.getInstance().getConfigDir().resolve(CONFIG_DIR).resolve(subdir);
		try {
			Files.createDirectories(dir);
		} catch (IOException e) {
			LOGGER.error("Не удалось создать папку {}", dir, e);
		}
		return dir;
	}

	private static Path resolve(String subdir, String filename) {
		Path dir = directory(subdir);
		Path file = dir.resolve(filename).normalize();
		if (!file.startsWith(dir)) {
			LOGGER.warn("Некорректное имя файла: {}", filename);
			return null;
		}
		return file;
	}

	private final Map<UUID, Identifier> customSkins = new HashMap<>();
	private final Map<UUID, Identifier> customCapes = new HashMap<>();
	private final Map<UUID, PlayerSkinType> skinTypes = new HashMap<>();

	private final Map<String, PreviewTexture> previews = new HashMap<>();
	private final Map<String, Long> previewTimestamps = new HashMap<>();

	/**
	 * Текстура-превью из папки скинов/плащей и её размеры в пикселях.
	 */
	public record PreviewTexture(Identifier id, int width, int height) {
	}

	private SkinsiesConfig config;

	/**
	 * Загруженный конфиг с сохранённым выбором.
	 */
	public SkinsiesConfig config() {
		if (config == null) {
			config = SkinsiesConfig.load();
		}
		return config;
	}

	public String getSavedSkin() {
		return config().skin;
	}

	public String getSavedCape() {
		return config().cape;
	}

	public PlayerSkinType getSavedSkinType() {
		return config().model();
	}

	/**
	 * Все PNG-файлы из папки со скинами.
	 */
	public List<String> listSkins() {
		return listPngFiles(SKINS_DIR);
	}

	/**
	 * Все PNG-файлы из папки с плащами.
	 */
	public List<String> listCapes() {
		return listPngFiles(CAPES_DIR);
	}

	/**
	 * Добавлен ли файл в избранное (для скинов или плащей).
	 */
	public boolean isFavorite(boolean cape, String filename) {
		if (filename == null || filename.isEmpty()) {
			return false;
		}
		for (String favorite : favorites(cape)) {
			if (favorite.equalsIgnoreCase(filename)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Переключает избранное для файла.
	 *
	 * @return true, если файл теперь в избранном
	 */
	public boolean toggleFavorite(boolean cape, String filename) {
		if (filename == null || filename.isEmpty()) {
			return false;
		}
		List<String> favorites = favorites(cape);
		boolean removed = favorites.removeIf(favorite -> favorite.equalsIgnoreCase(filename));
		if (!removed) {
			favorites.add(filename);
		}
		config().save();
		return !removed;
	}

	private List<String> favorites(boolean cape) {
		SkinsiesConfig saved = config();
		if (cape) {
			if (saved.favoriteCapes == null) {
				saved.favoriteCapes = new ArrayList<>();
			}
			return saved.favoriteCapes;
		}
		if (saved.favoriteSkins == null) {
			saved.favoriteSkins = new ArrayList<>();
		}
		return saved.favoriteSkins;
	}

	/**
	 * Текстура для превью скина (регистрируется лениво и обновляется при изменении файла).
	 */
	public PreviewTexture previewSkinTexture(String filename) {
		return previewTexture(SKINS_DIR, "skin", filename);
	}

	/**
	 * Текстура для превью плаща.
	 */
	public PreviewTexture previewCapeTexture(String filename) {
		return previewTexture(CAPES_DIR, "cape", filename);
	}

	private PreviewTexture previewTexture(String subdir, String kind, String filename) {
		Path path = resolve(subdir, filename);
		if (path == null || !Files.isRegularFile(path)) {
			return null;
		}

		String key = subdir + "/" + filename;
		long modified;
		try {
			modified = Files.getLastModifiedTime(path).toMillis();
		} catch (IOException e) {
			return previews.get(key);
		}

		PreviewTexture cached = previews.get(key);
		if (cached != null && previewTimestamps.getOrDefault(key, -1L) == modified) {
			return cached;
		}

		try (InputStream stream = Files.newInputStream(path)) {
			NativeImage image = NativeImage.read(stream);
			int width = image.getWidth();
			int height = image.getHeight();

			TextureManager tm = MinecraftClient.getInstance().getTextureManager();
			if (cached != null) {
				tm.destroyTexture(cached.id());
			}

			String safe = filename.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_")
				+ "_" + Integer.toUnsignedString(filename.hashCode(), 36);
			Identifier id = Identifier.of("skinsies", "previews/" + kind + "/" + safe);
			tm.registerTexture(id, new NativeImageBackedTexture(() -> id.toString(), image));

			PreviewTexture preview = new PreviewTexture(id, width, height);
			previews.put(key, preview);
			previewTimestamps.put(key, modified);
			return preview;
		} catch (IOException e) {
			LOGGER.error("Не удалось загрузить превью: {}", filename, e);
			return cached;
		}
	}

	private static List<String> listPngFiles(String subdir) {
		Path dir = directory(subdir);
		try (Stream<Path> stream = Files.list(dir)) {
			return stream
				.filter(Files::isRegularFile)
				.map(path -> path.getFileName().toString())
				.filter(name -> name.toLowerCase(Locale.ROOT).endsWith(".png"))
				.sorted(String.CASE_INSENSITIVE_ORDER)
				.collect(Collectors.toList());
		} catch (IOException e) {
			LOGGER.error("Не удалось прочитать список файлов в {}", dir, e);
			return List.of();
		}
	}

	/**
	 * Устанавливает кастомный скин для игрока. Загружает PNG из config/skinsies/skins/.
	 *
	 * @return true, если текстура успешно загружена и зарегистрирована
	 */
	public boolean setSkin(UUID uuid, String filename) {
		return setSkin(uuid, filename, PlayerSkinType.WIDE);
	}

	public boolean setSkin(UUID uuid, String filename, PlayerSkinType model) {
		Path file = resolve(SKINS_DIR, filename);
		if (file == null || !Files.isRegularFile(file)) {
			LOGGER.warn("Файл скина не найден: {}", filename);
			return false;
		}

		try (InputStream stream = Files.newInputStream(file)) {
			NativeImage image = NativeImage.read(stream);
			int width = image.getWidth();
			int height = image.getHeight();
			if (width % 64 != 0 || height % 32 != 0) {
				LOGGER.warn("Нестандартный размер скина {}x{} у {}. Рекомендуется 64x64.", width, height, filename);
			}

			Identifier id = registerTexture(uuid, "skin_", image, customSkins.get(uuid));
			customSkins.put(uuid, id);
			skinTypes.put(uuid, model);
			LOGGER.info("Кастомный скин установлен для {}: {} ({}x{}, модель {})",
				uuid, filename, width, height, model.asString());
			return true;
		} catch (IOException e) {
			LOGGER.error("Не удалось загрузить кастомный скин: {}", filename, e);
			return false;
		}
	}

	/**
	 * Устанавливает кастомный плащ для игрока. Загружает PNG из config/skinsies/capes/.
	 *
	 * @return true, если текстура успешно загружена и зарегистрирована
	 */
	public boolean setCape(UUID uuid, String filename) {
		Path file = resolve(CAPES_DIR, filename);
		if (file == null || !Files.isRegularFile(file)) {
			LOGGER.warn("Файл плаща не найден: {}", filename);
			return false;
		}

		try (InputStream stream = Files.newInputStream(file)) {
			NativeImage image = NativeImage.read(stream);
			Identifier id = registerTexture(uuid, "cape_", image, customCapes.get(uuid));
			customCapes.put(uuid, id);
			LOGGER.info("Кастомный плащ установлен для {}: {}", uuid, filename);
			return true;
		} catch (IOException e) {
			LOGGER.error("Не удалось загрузить кастомный плащ: {}", filename, e);
			return false;
		}
	}

	/**
	 * Устанавливает скин и запоминает выбор в конфиге.
	 */
	public boolean selectSkin(UUID uuid, String filename, PlayerSkinType model) {
		if (!setSkin(uuid, filename, model)) {
			return false;
		}
		SkinsiesConfig saved = config();
		saved.skin = filename;
		saved.skinModel = model.asString();
		saved.save();
		return true;
	}

	/**
	 * Устанавливает плащ и запоминает выбор в конфиге.
	 */
	public boolean selectCape(UUID uuid, String filename) {
		if (!setCape(uuid, filename)) {
			return false;
		}
		SkinsiesConfig saved = config();
		saved.cape = filename;
		saved.save();
		return true;
	}

	/**
	 * Применяет сохранённый в конфиге скин/плащ к игроку (вызывается при входе в мир).
	 */
	public void applySaved(UUID uuid) {
		SkinsiesConfig saved = config();
		if (saved.skin != null && !saved.skin.isEmpty()) {
			setSkin(uuid, saved.skin, saved.model());
		}
		if (saved.cape != null && !saved.cape.isEmpty()) {
			setCape(uuid, saved.cape);
		}
	}

	private Identifier registerTexture(UUID uuid, String prefix, NativeImage image, Identifier previous) {
		TextureManager tm = MinecraftClient.getInstance().getTextureManager();
		if (previous != null) {
			tm.destroyTexture(previous);
		}

		String safeName = uuid.toString().replace("-", "");
		Identifier id = Identifier.of("skinsies", prefix + safeName);
		tm.registerTexture(id, new NativeImageBackedTexture(() -> id.toString(), image));
		return id;
	}

	public void resetSkin(UUID uuid) {
		Identifier previous = customSkins.remove(uuid);
		skinTypes.remove(uuid);
		if (previous != null) {
			MinecraftClient.getInstance().getTextureManager().destroyTexture(previous);
		}
		SkinsiesConfig saved = config();
		saved.skin = null;
		saved.save();
		LOGGER.info("Скин сброшен для {}", uuid);
	}

	public void resetCape(UUID uuid) {
		Identifier previous = customCapes.remove(uuid);
		if (previous != null) {
			MinecraftClient.getInstance().getTextureManager().destroyTexture(previous);
		}
		SkinsiesConfig saved = config();
		saved.cape = null;
		saved.save();
		LOGGER.info("Плащ сброшен для {}", uuid);
	}

	public Identifier getSkin(UUID uuid) {
		return customSkins.get(uuid);
	}

	public Identifier getCape(UUID uuid) {
		return customCapes.get(uuid);
	}

	public PlayerSkinType getSkinType(UUID uuid) {
		return skinTypes.getOrDefault(uuid, PlayerSkinType.WIDE);
	}

	public boolean hasSkin(UUID uuid) {
		return customSkins.containsKey(uuid);
	}

	public boolean hasCape(UUID uuid) {
		return customCapes.containsKey(uuid);
	}
}
