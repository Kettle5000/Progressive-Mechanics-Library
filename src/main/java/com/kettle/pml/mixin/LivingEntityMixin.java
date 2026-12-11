package com.kettle.pml.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.kettle.pml.util.AdvancedDamageSource;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;


@Mixin(LivingEntity.class)
public class LivingEntityMixin {

	@Inject(at = @At("HEAD"), method = "getDamageAfterArmorAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F", cancellable = false)
	protected void injectoriginaldamageArmor(DamageSource source, float damage, CallbackInfoReturnable<Float> callback, @Share("original") LocalFloatRef argRef)
	{
		argRef.set(damage);
	}
	
	@Inject(at = @At("TAIL"), method = "getDamageAfterArmorAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F", cancellable = false)
	protected void retrieveoriginaldamageArmor(DamageSource source, float damage, CallbackInfoReturnable<Float> callback, @Share("original") LocalFloatRef argRef)
	{
		if (source instanceof AdvancedDamageSource ads) {
			ads.getDamageControl().setArmorReduction(argRef.get() - damage);
		}
	}
	
	@Inject(at = @At("HEAD"), method = "getDamageAfterMagicAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F", cancellable = false)
	protected void injectoriginaldamageEnch(DamageSource source, float damage, CallbackInfoReturnable<Float> callback, @Share("original") LocalFloatRef argRef)
	{
		argRef.set(damage);
	}
	
	@Inject(at = @At("TAIL"), method = "getDamageAfterMagicAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F", cancellable = false)
	protected void retrieveoriginaldamageEnch(DamageSource source, float damage, CallbackInfoReturnable<Float> callback, @Share("original") LocalFloatRef argRef)
	{
		if (source instanceof AdvancedDamageSource ads) {
			ads.getDamageControl().setEnchantmentReduction(argRef.get() - damage);
		}
	}
	
	
}
