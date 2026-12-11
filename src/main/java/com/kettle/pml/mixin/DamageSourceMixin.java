package com.kettle.pml.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import com.kettle.pml.core.DamageControl;
import com.kettle.pml.util.AdvancedDamageSource;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;

@Mixin(DamageSource.class)
public abstract class DamageSourceMixin implements AdvancedDamageSource{
	@Unique
	public boolean isCritical;
	@Unique
	public boolean isSweeping;
	@Unique
	public DamageControl control = new DamageControl();
	@Unique
	public EquipmentSlot firstaidslot = EquipmentSlot.HEAD;
	
	@Unique
	public DamageControl getDamageControl() {
		return this.control;
	}
	
	@Unique
	public EquipmentSlot getDamagedSlot() {
		return this.firstaidslot;
	}
	
	@Unique
	public void setDamagedSlot(EquipmentSlot slot) {
		this.firstaidslot = slot;
	}
	
	@Unique
	public boolean isCritical() {
		return this.isCritical;
	}
	
	@Unique
	public boolean isSweeping() {
		return this.isSweeping;
	}
	
	@Unique
	public void setCritical(boolean value) {
		this.isCritical = value;
	}
	
	@Unique
	public void setSweeping(boolean value) {
		this.isSweeping = value;
	}
	
	@Unique
	public void setDamageControl(DamageControl value) {
		this.control = value;
	}
}
