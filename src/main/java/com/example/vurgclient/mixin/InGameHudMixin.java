package com.example.vurgclient.mixin;

import com.example.vurgclient.VisualOverlay;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {
	// Runs before the HUD is drawn, so the world is already rendered but the HUD and menus stay untouched.
	@Inject(method = "render", at = @At("HEAD"))
	private void vurgclient$overlay(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
		VisualOverlay.draw(context);
	}
}
