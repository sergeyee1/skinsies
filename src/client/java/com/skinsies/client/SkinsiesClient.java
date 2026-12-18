package com.skinsies.client;

import com.skinsies.client.command.CapeCommand;
import com.skinsies.client.command.SkinCommand;
import com.skinsies.client.gui.SkinsiesScreen;
import com.skinsies.client.skin.CustomSkinManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Supplier;

public class SkinsiesClient implements ClientModInitializer {
	public static final String MOD_ID = "skinsies";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static KeyBinding openKey;
	private static Supplier<Screen> pendingScreen;
	private static boolean appliedSavedSkin;

	/**
	 * Открывает экран на следующем тике. Нужно, чтобы команда из чата успела
	 * закрыть ChatScreen и не перезаписала наш экран.
	 */
	public static void openScreen(Supplier<Screen> supplier) {
		pendingScreen = supplier;
	}

	@Override
	public void onInitializeClient() {
		// Создаём папки для скинов и плащей, чтобы пользователь сразу их видел
		CustomSkinManager.ensureDirectories();

		// Регистрируем клиентские команды /skin и /cape
		SkinCommand.register();
		CapeCommand.register();

		// Горячая клавиша для открытия меню (по умолчанию F7)
		openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
			"key.skinsies.open",
			InputUtil.Type.KEYSYM,
			GLFW.GLFW_KEY_F7,
			KeyBinding.Category.create(Identifier.of(MOD_ID, "main"))
		));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (pendingScreen != null) {
				Screen screen = pendingScreen.get();
				pendingScreen = null;
				client.setScreen(screen);
			}

			if (client.player != null && !appliedSavedSkin) {
				appliedSavedSkin = true;
				CustomSkinManager.getInstance().applySaved(client.player.getUuid());
			}

			while (openKey.wasPressed()) {
				if (client.currentScreen == null && client.player != null) {
					client.setScreen(new SkinsiesScreen());
				}
			}
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> appliedSavedSkin = false);

		LOGGER.info("Skinsies client initialized!");
	}
}
