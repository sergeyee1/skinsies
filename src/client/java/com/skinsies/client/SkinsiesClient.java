package com.skinsies.client;

import com.skinsies.client.command.CapeCommand;
import com.skinsies.client.command.SkinCommand;
import com.skinsies.client.skin.CustomSkinManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SkinsiesClient implements ClientModInitializer {
	public static final String MOD_ID = "skinsies";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static boolean appliedSavedSkin;

	@Override
	public void onInitializeClient() {
		// Создаём папки для скинов и плащей, чтобы пользователь сразу их видел
		CustomSkinManager.ensureDirectories();

		// Регистрируем клиентские команды /skin и /cape
		SkinCommand.register();
		CapeCommand.register();

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player != null && !appliedSavedSkin) {
				appliedSavedSkin = true;
				CustomSkinManager.getInstance().applySaved(client.player.getUuid());
			}
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> appliedSavedSkin = false);

		LOGGER.info("Skinsies client initialized!");
	}
}
