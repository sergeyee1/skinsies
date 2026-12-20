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
import net.minecraft.client.util.SkinTextures;
import net.minecraft.command.CommandSource;
import net.minecraft.text.Text;

import java.util.List;
import java.util.UUID;

/**
 * Команда /skin — установка и сброс кастомного скина для локального игрока.
 * Использование:
 *   /skin set <имя_файла> [slim|wide] — установить скин из config/skinsies/skins/
 *   /skin list                        — список доступных скинов
 *   /skin reset                       — сбросить к стандартному скину
 */
public class SkinCommand {
	public static void register() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) -> {
			LiteralArgumentBuilder<FabricClientCommandSource> skin = LiteralArgumentBuilder.<FabricClientCommandSource>literal("skin");
			skin.then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("set")
				.then(RequiredArgumentBuilder.<FabricClientCommandSource, String>argument("filename", StringArgumentType.string())
					.suggests((ctx, builder) -> CommandSource.suggestMatching(CustomSkinManager.getInstance().listSkins(), builder))
					.executes(ctx -> executeSet(ctx, SkinTextures.Model.WIDE))
					.then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("slim")
						.executes(ctx -> executeSet(ctx, SkinTextures.Model.SLIM)))
					.then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("wide")
						.executes(ctx -> executeSet(ctx, SkinTextures.Model.WIDE)))
				)
			);
			skin.then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("list")
				.executes(SkinCommand::executeList)
			);
			skin.then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("reset")
				.executes(SkinCommand::executeReset)
			);
			skin.executes(SkinCommand::executeUsage);
			dispatcher.register(skin);
		});
	}

	private static int executeSet(CommandContext<FabricClientCommandSource> ctx, SkinTextures.Model model) {
		String filename = StringArgumentType.getString(ctx, "filename");
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null) {
			SkinsiesClient.LOGGER.warn("Player not found");
			return 0;
		}
		UUID uuid = client.player.getUuid();
		boolean success = CustomSkinManager.getInstance().selectSkin(uuid, filename, model);
		if (success) {
			client.player.sendMessage(Text.translatable("skinsies.message.skin.set", filename, model.getName()), false);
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
		List<String> skins = CustomSkinManager.getInstance().listSkins();
		if (skins.isEmpty()) {
			client.player.sendMessage(Text.translatable("skinsies.command.list.empty", "config/skinsies/" + CustomSkinManager.SKINS_DIR), false);
			return 1;
		}
		client.player.sendMessage(Text.translatable("skinsies.command.list.skins", skins.size()), false);
		for (String name : skins) {
			client.player.sendMessage(Text.translatable("skinsies.command.list.entry", name), false);
		}
		return skins.size();
	}

	private static int executeReset(CommandContext<FabricClientCommandSource> ctx) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null) {
			return 0;
		}
		UUID uuid = client.player.getUuid();
		CustomSkinManager.getInstance().resetSkin(uuid);
		client.player.sendMessage(Text.translatable("skinsies.message.skin.reset"), false);
		return 1;
	}

	private static int executeUsage(CommandContext<FabricClientCommandSource> ctx) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player != null) {
			client.player.sendMessage(Text.translatable("skinsies.command.skin.usage"), false);
		}
		return 1;
	}
}
