package com.kettle.pml.util;

import com.kettle.pml.core.DamageControl;

import net.minecraft.world.entity.EquipmentSlot;

public interface AdvancedDamageSource {
	
	DamageControl getDamageControl();
	boolean isCritical();
	boolean isSweeping();
	EquipmentSlot getDamagedSlot(); //This only works when First Aid is loaded
	void setDamagedSlot(EquipmentSlot slot);
	void setCritical(boolean value);
	void setSweeping(boolean value);
	void setDamageControl(DamageControl value); //not even i use this so be extremely sure when changing it
}
