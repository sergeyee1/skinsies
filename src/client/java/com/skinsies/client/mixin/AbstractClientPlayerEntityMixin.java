package com.skinsies.client.mixin;

import com.skinsies.client.skin.CustomSkinManager;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.AssetInfo;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

/**
 * Подменяет скин и плащ игрока на кастомные.
 *
 * Начиная с 1.21.9 рендер игрока получает текстуры через
 * {@link AbstractClientPlayerEntity#getSkin()}, который возвращает
 * {@link SkinTextures}. Отдельных методов getCapeTexture/getElytraTexture больше нет,
 * поэтому подменять нужно именно getSkin().
 */
@Mixin(AbstractClientPlayerEntity.class)
public abstract class AbstractClientPlayerEntityMixin {

	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
	private void skinsies$applyCustomSkin(CallbackInfoReturnable<SkinTextures> cir) {
		AbstractClientPlayerEntity self = (AbstractClientPlayerEntity) (Object) this;
		UUID uuid = self.getUuid();

		CustomSkinManager manager = CustomSkinManager.getInstance();
		Identifier customSkin = manager.getSkin(uuid);
		Identifier customCape = manager.getCape(uuid);
		if (customSkin == null && customCape == null) {
			return;
		}

		SkinTextures original = cir.getReturnValue();
		if (original == null) {
			return;
		}

		// Двухаргументный конструктор: (id, путь_к_текстуре).
		// Одноаргументный автоматически превращает путь в "textures/<path>.png",
		// а мы регистрируем текстуру в TextureManager под голым Identifier.
		AssetInfo.TextureAsset body = customSkin != null
			? new AssetInfo.TextureAssetInfo(customSkin, customSkin)
			: original.body();
		AssetInfo.TextureAsset cape = customCape != null
			? new AssetInfo.TextureAssetInfo(customCape, customCape)
			: original.cape();

		cir.setReturnValue(new SkinTextures(
			body,
			cape,
			original.elytra(),
			customSkin != null ? manager.getSkinType(uuid) : original.model(),
			original.secure()
		));
	}
}
