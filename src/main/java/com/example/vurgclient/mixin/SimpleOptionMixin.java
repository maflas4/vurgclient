package com.example.vurgclient.mixin;

import com.example.vurgclient.Settings;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SimpleOption.class)
public class SimpleOptionMixin<T> {
	// Gamma boost: report a custom gamma value to the game (vanilla caps it at 1.0).
	@SuppressWarnings("unchecked")
	@Inject(method = "getValue", at = @At("HEAD"), cancellable = true)
	private void vurgclient$gamma(CallbackInfoReturnable<T> cir) {
		if (!Settings.gammaBoost) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc == null || mc.options == null) return;
		if ((Object) this == mc.options.getGamma()) {
			cir.setReturnValue((T) (Object) Double.valueOf(Settings.gamma));
		}
	}
}
