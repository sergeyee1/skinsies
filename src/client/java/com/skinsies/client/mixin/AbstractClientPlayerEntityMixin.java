package com.skinsies.client.mixin;

import com.skinsies.client.skin.CustomSkinManager;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

/**
 * Подменяет скин и плащ игрока на кастомные.
 *
 * В 1.21.1 рендер игрока получает текстуры через
 * {@link AbstractClientPlayerEntity#getSkinTextures()}, который возвращает
 * {@link SkinTextures}. Отдельных методов getCapeTexture/getElytraTexture нет,
 * поэтому подменять нужно именно getSkinTextures().
 */
@Mixin(AbstractClientPlayerEntity.class)
public abstract class AbstractClientPlayerEntityMixin {

	@Inject(method = "getSkinTextures", at = @At("RETURN"), cancellable = true)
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

		Identifier texture = customSkin != null ? customSkin : original.texture();
		Identifier cape = customCape != null ? customCape : original.capeTexture();
		SkinTextures.Model model = customSkin != null ? manager.getSkinType(uuid) : original.model();
		String textureUrl = customSkin != null ? null : original.textureUrl();
		boolean secure = customSkin != null ? false : original.secure();

		cir.setReturnValue(new SkinTextures(
			texture,
			textureUrl,
			cape,
			original.elytraTexture(),
			model,
			secure
		));
	}
}
