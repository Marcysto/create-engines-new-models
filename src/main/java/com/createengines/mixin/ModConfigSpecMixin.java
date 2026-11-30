package com.createengines.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.createengines.config.ConfigRegroup;
import com.electronwill.nightconfig.core.CommentedConfig;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Lets {@link ConfigRegroup} move old keys before the server config is corrected, the only moment the old values are still
 * there to read. Wrapping the spec instead would hide it from the config screens, which look for a {@code ModConfigSpec}.
 */
@Mixin(value = ModConfigSpec.class, remap = false)
public class ModConfigSpecMixin {

	@Inject(method = "correct(Lcom/electronwill/nightconfig/core/CommentedConfig;)V", at = @At("HEAD"), require = 1)
	private void createengines$regroup(CommentedConfig config, CallbackInfo ci) {
		ConfigRegroup.beforeCorrect(this, config);
	}
}
