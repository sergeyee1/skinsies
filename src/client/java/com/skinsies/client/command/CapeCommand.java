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
import net.minecraft.text.Text;

import java.util.UUID;

/**
 * Команда /cape — установка и сброс кастомного плаща для локального игрока.
 * Использование:
 *   /cape set <имя_файла> — установить плащ из config/skinsies/capes/
 *   /cape reset            — сбросить плащ (убрать)
 */
public class CapeCommand implements Command<FabricClientCommandSource> {
	public static void register() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) -> {
			LiteralArgumentBuilder<FabricClientCommandSource> cape = LiteralArgumentBuilder.<FabricClientCommandSource>literal("cape");
			cape.then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("set")
				.then(RequiredArgumentBuilder.<FabricClientCommandSource, String>argument("filename", StringArgumentType.string())
					.executes(ctx -> executeSet(ctx)))
			);
			cape.then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("reset")
				.executes(ctx -> executeReset(ctx))
			);
			cape.executes(ctx -> executeOpen(ctx));
			dispatcher.register(cape);
		});
	}

	private static int executeSet(CommandContext<FabricClientCommandSource> ctx) throws CommandSyntaxException {
		String filename = StringArgumentType.getString(ctx, "filename");
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null) {
			SkinsiesClient.LOGGER.warn("Игрок не найден");
			return 0;
		}
		UUID uuid = client.player.getUuid();
		boolean success = CustomSkinManager.getInstance().selectCape(uuid, filename);
		if (success) {
			client.player.sendMessage(Text.literal("Плащ установлен: " + filename), false);
			return 1;
		}
		client.player.sendMessage(Text.literal("Не удалось загрузить плащ: " + filename), false);
		return 0;
	}

	private static int executeReset(CommandContext<FabricClientCommandSource> ctx) throws CommandSyntaxException {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null) {
			return 0;
		}
		UUID uuid = client.player.getUuid();
		CustomSkinManager.getInstance().resetCape(uuid);
		client.player.sendMessage(Text.literal("Плащ сброшен"), false);
		return 1;
	}

	private static int executeOpen(CommandContext<FabricClientCommandSource> ctx) {
		SkinsiesScreen.open(true);
		return 1;
	}

	@Override
	public int run(CommandContext<FabricClientCommandSource> ctx) throws CommandSyntaxException {
		return 0;
	}
}
