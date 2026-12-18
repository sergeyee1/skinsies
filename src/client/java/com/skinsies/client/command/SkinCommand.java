package com.skinsies.client.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.skinsies.client.SkinsiesClient;
import com.skinsies.client.gui.SkinsiesScreen;
import com.skinsies.client.skin.CustomSkinManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.text.Text;

import java.util.UUID;

/**
 * Команда /skin — установка и сброс кастомного скина для локального игрока.
 * Использование:
 *   /skin set <имя_файла> [slim|wide] — установить скин из config/skinsies/skins/
 *   /skin reset                       — сбросить к стандартному скину
 */
public class SkinCommand implements Command<FabricClientCommandSource> {
	public static void register() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) -> {
			LiteralArgumentBuilder<FabricClientCommandSource> skin = LiteralArgumentBuilder.<FabricClientCommandSource>literal("skin");
			skin.then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("set")
				.then(RequiredArgumentBuilder.<FabricClientCommandSource, String>argument("filename", StringArgumentType.string())
					.executes(ctx -> executeSet(ctx, PlayerSkinType.WIDE))
					.then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("slim")
						.executes(ctx -> executeSet(ctx, PlayerSkinType.SLIM)))
					.then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("wide")
						.executes(ctx -> executeSet(ctx, PlayerSkinType.WIDE)))
				)
			);
			skin.then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("reset")
				.executes(ctx -> executeReset(ctx))
			);
			skin.executes(ctx -> executeOpen(ctx));
			dispatcher.register(skin);
		});
	}

	private static int executeSet(CommandContext<FabricClientCommandSource> ctx, PlayerSkinType model) throws CommandSyntaxException {
		String filename = StringArgumentType.getString(ctx, "filename");
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null) {
			SkinsiesClient.LOGGER.warn("Игрок не найден");
			return 0;
		}
		UUID uuid = client.player.getUuid();
		boolean success = CustomSkinManager.getInstance().selectSkin(uuid, filename, model);
		if (success) {
			client.player.sendMessage(Text.literal("Скин установлен: " + filename), false);
			return 1;
		}
		client.player.sendMessage(Text.literal("Не удалось загрузить скин: " + filename), false);
		return 0;
	}

	private static int executeReset(CommandContext<FabricClientCommandSource> ctx) throws CommandSyntaxException {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null) {
			return 0;
		}
		UUID uuid = client.player.getUuid();
		CustomSkinManager.getInstance().resetSkin(uuid);
		client.player.sendMessage(Text.literal("Скин сброшен к стандартному"), false);
		return 1;
	}

	private static int executeOpen(CommandContext<FabricClientCommandSource> ctx) {
		SkinsiesScreen.open(false);
		return 1;
	}

	@Override
	public int run(CommandContext<FabricClientCommandSource> ctx) throws CommandSyntaxException {
		return 0;
	}
}
