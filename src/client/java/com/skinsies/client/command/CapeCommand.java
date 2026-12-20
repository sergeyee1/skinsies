package com.skinsies.client.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.skinsies.client.SkinsiesClient;
import com.skinsies.client.skin.CustomSkinManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.MinecraftClient;
import net.minecraft.command.CommandSource;
import net.minecraft.text.Text;

import java.util.List;
import java.util.UUID;

/**
 * Команда /cape — установка и сброс кастомного плаща для локального игрока.
 * Использование:
 *   /cape set <имя_файла> — установить плащ из config/skinsies/capes/
 *   /cape list            — список доступных плащей
 *   /cape reset           — сбросить плащ (убрать)
 */
public class CapeCommand {
	public static void register() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) -> {
			LiteralArgumentBuilder<FabricClientCommandSource> cape = LiteralArgumentBuilder.<FabricClientCommandSource>literal("cape");
			cape.then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("set")
				.then(RequiredArgumentBuilder.<FabricClientCommandSource, String>argument("filename", StringArgumentType.string())
					.suggests((ctx, builder) -> CommandSource.suggestMatching(CustomSkinManager.getInstance().listCapes(), builder))
					.executes(CapeCommand::executeSet)
				)
			);
			cape.then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("list")
				.executes(CapeCommand::executeList)
			);
			cape.then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("reset")
				.executes(CapeCommand::executeReset)
			);
			cape.executes(CapeCommand::executeUsage);
			dispatcher.register(cape);
		});
	}

	private static int executeSet(CommandContext<FabricClientCommandSource> ctx) {
		String filename = StringArgumentType.getString(ctx, "filename");
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null) {
			SkinsiesClient.LOGGER.warn("Player not found");
			return 0;
		}
		UUID uuid = client.player.getUuid();
		boolean success = CustomSkinManager.getInstance().selectCape(uuid, filename);
		if (success) {
			client.player.sendMessage(Text.translatable("skinsies.message.cape.set", filename), false);
			return 1;
		}
		client.player.sendMessage(Text.translatable("skinsies.message.error", filename), false);
		return 0;
	}

	private static int executeList(CommandContext<FabricClientCommandSource> ctx) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null) {
			return 0;
		}
		List<String> capes = CustomSkinManager.getInstance().listCapes();
		if (capes.isEmpty()) {
			client.player.sendMessage(Text.translatable("skinsies.command.list.empty", "config/skinsies/" + CustomSkinManager.CAPES_DIR), false);
			return 1;
		}
		client.player.sendMessage(Text.translatable("skinsies.command.list.capes", capes.size()), false);
		for (String name : capes) {
			client.player.sendMessage(Text.translatable("skinsies.command.list.entry", name), false);
		}
		return capes.size();
	}

	private static int executeReset(CommandContext<FabricClientCommandSource> ctx) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null) {
			return 0;
		}
		UUID uuid = client.player.getUuid();
		CustomSkinManager.getInstance().resetCape(uuid);
		client.player.sendMessage(Text.translatable("skinsies.message.cape.reset"), false);
		return 1;
	}

	private static int executeUsage(CommandContext<FabricClientCommandSource> ctx) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player != null) {
			client.player.sendMessage(Text.translatable("skinsies.command.cape.usage"), false);
		}
		return 1;
	}
}
