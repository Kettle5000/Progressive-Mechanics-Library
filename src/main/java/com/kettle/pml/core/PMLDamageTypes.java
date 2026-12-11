package com.kettle.pml.core;

import com.kettle.pml.util.AdvancedDamageSource;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;

/**
 * This class allows you to get and track down damage types done on Critical Hits and Sweeping Attacks
 * Perfect to detect in any damage event if a damagesource is critical or sweeping type, so your bonuses are dealt
 * according to what your desired outcome is. By default this library mod automatically modifies the damage done
 * by using mixins.
 */
public class PMLDamageTypes {
	
	public static final TagKey<DamageType> IS_MELEE_ATTACK = TagKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("pml" , "is_melee_attack"));
    
    public static Holder.Reference<DamageType> getDamageType(Level level, ResourceKey<DamageType> type) {
    	return level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type);
    }
    
    public static boolean isCritical(DamageSource source) {
    	return ((AdvancedDamageSource)(source)).isCritical();
    }
    
    public static boolean isSweeping(DamageSource source) {
    	return ((AdvancedDamageSource)(source)).isSweeping();
    }
    
    public static boolean isMeleeAttack(DamageSource source) {
    	return source.is(IS_MELEE_ATTACK);
    }
}
