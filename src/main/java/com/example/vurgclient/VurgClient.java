package com.example.vurgclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class VurgClient implements ClientModInitializer {
	private static KeyBinding openGui;

	@Override
	public void onInitializeClient() {
		Settings.load();

		openGui = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.vurgclient.gui",
				GLFW.GLFW_KEY_RIGHT_SHIFT,
				KeyBinding.Category.create(Identifier.of("vurgclient", "main"))));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openGui.wasPressed()) {
				if (client.currentScreen == null) {
					client.setScreen(new VurgScreen());
				}
			}
			if (Settings.killAura) {
				KillAura.tick(client);
			}
		});
	}
}
