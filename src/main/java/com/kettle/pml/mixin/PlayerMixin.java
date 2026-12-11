package com.kettle.pml.mixin;

import org.spongepowered.asm.mixin.Debug;
import org.spongepowered.asm.mixin.Mixin;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.injection.At;

import com.kettle.pml.util.AdvancedDamageSource;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

@Debug(export=true)
@Mixin(value = Player.class, priority = 990)
public class PlayerMixin {

	@ModifyExpressionValue(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/DamageSources;playerAttack(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/damagesource/DamageSource;", ordinal = 0))
	private DamageSource modifyCriticalDamage(DamageSource originalSource, Entity targetIn, @Local(ordinal = 2) boolean flag2) {
		if (originalSource instanceof AdvancedDamageSource ads) {
			ads.setCritical(flag2);
		}
		return originalSource;
	}

	@ModifyExpressionValue(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/DamageSources;playerAttack(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/damagesource/DamageSource;", ordinal = 1))
	private DamageSource modifySweepAttackDamage(DamageSource original, Entity target) {
		if (original instanceof AdvancedDamageSource ads) {
			ads.setSweeping(true);
		}
		return original;
	}
}