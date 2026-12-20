package com.example.vurgclient.mixin;

import com.example.vurgclient.Settings;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityMixin {
	private boolean vurgclient$espTarget() {
		if (!Settings.esp) return false;
		Entity self = (Entity) (Object) this;
		return self instanceof LivingEntity && self != MinecraftClient.getInstance().player;
	}

	// ESP: living entities show the glow outline, visible through walls.
	@Inject(method = "isGlowing", at = @At("HEAD"), cancellable = true)
	private void vurgclient$esp(CallbackInfoReturnable<Boolean> cir) {
		if (vurgclient$espTarget()) cir.setReturnValue(true);
	}

	// ESP outline color.
	@Inject(method = "getTeamColorValue", at = @At("HEAD"), cancellable = true)
	private void vurgclient$espColor(CallbackInfoReturnable<Integer> cir) {
		if (vurgclient$espTarget()) cir.setReturnValue(Settings.espColor & 0xFFFFFF);
	}
}
