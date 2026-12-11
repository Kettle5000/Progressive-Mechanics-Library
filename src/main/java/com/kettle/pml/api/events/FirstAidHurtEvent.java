package com.kettle.pml.api.events;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;
/**
 * FirstAidHurtEvent is fired before a body part is damaged. <br>
 * Order of firing is LivingAttackEvent, LivingHurtEvent, FirstAidHurtEvent and LivingDamageEvent
 * This event is fired just before any vanilla calculation is usually done, so its akin to LivingHurtEvent.
**/
@Cancelable
public class FirstAidHurtEvent extends Event{
	private final DamageSource source;
    private float amount;
    private final Player livingEntity;
	private final EquipmentSlot slot;
	public FirstAidHurtEvent(Player entity, DamageSource source, float amount, EquipmentSlot slot) {
		this.livingEntity = entity;
		this.amount = amount;
		this.source = source;
		this.slot = slot;
	}
	
	public Player getEntity() {
		return this.livingEntity;
	}
	
	public float getAmount() {
		return this.amount;
	}
	
	public void setAmount(float amount) {
		this.amount = amount;
	}
	
	public EquipmentSlot getDamagedSlot() {
		return this.slot;
	}
	
	public DamageSource getSource() {
		return source;
	}

}
