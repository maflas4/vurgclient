package com.example.vurgclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;

public class KillAura {
	public static void tick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null || client.interactionManager == null) return;
		if (player.getAttackCooldownProgress(0.5f) < 1.0f) return;

		double range = Settings.killAuraRange;
		LivingEntity best = null;
		double bestDist = range * range;

		for (Entity e : client.world.getEntities()) {
			if (e == player || !(e instanceof LivingEntity target) || !target.isAlive()) continue;
			boolean valid = e instanceof HostileEntity || (Settings.targetPlayers && e instanceof PlayerEntity);
			if (!valid) continue;
			double d = player.squaredDistanceTo(target);
			if (d < bestDist) {
				bestDist = d;
				best = target;
			}
		}

		if (best != null) {
			client.interactionManager.attackEntity(player, best);
			player.swingHand(Hand.MAIN_HAND);
		}
	}
}
