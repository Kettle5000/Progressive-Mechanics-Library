package com.kettle.pml.events;

import java.util.Optional;

import com.jinqinxixi.trinketsandbaubles.items.ModItem;
import com.kettle.pml.PML;
import com.kettle.pml.PMLCommonConfig;
import com.kettle.pml.core.DamageControl;
import com.kettle.pml.core.PMLDamageTypes;
import com.kettle.pml.util.AdvancedDamageSource;
import com.oblivioussp.spartanweaponry.api.IWeaponTraitContainer;
import com.oblivioussp.spartanweaponry.api.WeaponTraits;
import com.oblivioussp.spartanweaponry.api.tags.ModItemTags;
import com.oblivioussp.spartanweaponry.api.trait.IMeleeTraitCallback;
import com.oblivioussp.spartanweaponry.api.trait.WeaponTrait;
import com.oblivioussp.spartanweaponry.capability.IOilHandler;
import com.oblivioussp.spartanweaponry.init.ModCapabilities;
import com.oblivioussp.spartanweaponry.init.ModParticles;
import com.oblivioussp.spartanweaponry.item.ThrowingWeaponItem;
import com.oblivioussp.spartanweaponry.util.Config;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * In order to make use of this, other mods need to subscribe to events in normal priority, that way the Damage Control is created
 * and bonuses are applied according to the conditions they want, that they can take control over where the damage should apply
 * For example the mod Forgotten Nunchakus is able to manipulate the damage of the weapon by increasing it according to amount of 
 * attacks and if the enchantment combo is present, this can be done on their side by only subscribing on normal and using the methods 
 * getDamageControl and RegisterBonus.
 * In case of conditions that need to track down stuff like, damage reduction from armor/enchantments they can only work on LivingDamageEvent
 * this also applies to First Aid mod in case someone wants to track down which Body Part has been damaged (perfect for baubles)
 * The mod Just a lot more enchantments makes full use of this mod
 */ 

@Mod.EventBusSubscriber
public class DamageHandler {
    
    /**
     * Returns the DamageControl instance for a specific DamageSource, can return null.
     * @param source DamageSource linked with its own DamageControl.
     * @return Returns a DamageControl instance or null, so checks to avoid crashes are needed
     */
    public static DamageControl getDamageControl(DamageSource source) {
    	return source instanceof AdvancedDamageSource adv ? adv.getDamageControl(): new DamageControl();
    }
    
    @SuppressWarnings({ "deprecation", "removal" })
	@SubscribeEvent
    public static void RLCraftTweaks(LivingHurtEvent event) {
    	if (PMLCommonConfig.rlcraft_tweaks && !PMLCommonConfig.poisonStoneFix) {
    		DamageSource source = event.getSource();
            if (!event.isCanceled() && source.getEntity() != null && source.getEntity() instanceof Player player && source instanceof AdvancedDamageSource ads) {
            	DamageControl control = ads.getDamageControl();
            	if (control != null && event.getEntity().hasEffect(MobEffects.POISON) && source.is(PMLDamageTypes.IS_MELEE_ATTACK)) {
            		if (PMLCommonConfig.isTrinketsandBaublesLoaded && CuriosApi.getCuriosHelper().findEquippedCurio(ModItem.POISON_STONE.get(), player).isPresent()) {
            			control.addBasePercentBonus(0.4f);
            		}
            	}
            }
    	}
    }
    //We avoid lowest since First Aid Mod defines it at that point so we subscribe just above it
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onLivingHurt(LivingHurtEvent event) {
        DamageSource source = event.getSource();
        if (source instanceof AdvancedDamageSource ads) {
        	DamageControl control = ads.getDamageControl();
            if (control != null) {
            	control.setOriginalAbsorption(event.getEntity().getAbsorptionAmount());
                float modifiedDamage = control.calculateFinalDamage(event.getAmount());
                if (modifiedDamage <= 0) {
                	event.setCanceled(true);
                } else {
                	if (PMLCommonConfig.debug) {
                		PML.LOGGER.info("PML detected damage modification final damage applied: " + modifiedDamage);
                		PML.LOGGER.info("PML base flat bonus: " + control.getBaseFlatBonus());
                		PML.LOGGER.info("PML base percent bonus: " + control.getBasePercentBonus());
                		PML.LOGGER.info("PML flat bonus: " + control.getFlatBonus());
                		PML.LOGGER.info("PML percent bonus: " + control.getPercentBonus());
                		
                	}
                	event.setAmount(modifiedDamage);
                }
            } else {
            	PML.LOGGER.error("CRITICAL ERROR: Progressive Mechanics Library lost track of a damage instance when its impossible to happen. Please send log to the github page"); 
            }
        }
        
    }
    
    @SubscribeEvent
    public static void SpartanFixing(LivingHurtEvent ev)
	{
    	if (!PMLCommonConfig.spartanloaded) return;
		DamageSource source = ev.getSource();
		float dmgDealt = ev.getAmount();
		LivingEntity target = ev.getEntity();
		if(dmgDealt == 0.0f)
			return;
		
		// Ensure that the source of damage is direct (not from projectiles, etc)
		if(source.getDirectEntity() == source.getEntity() && source.getEntity() instanceof LivingEntity && PMLDamageTypes.isMeleeAttack(source))
		{
			DamageControl control = DamageHandler.getDamageControl(source);
			if (control == null) return;
			LivingEntity attacker = (LivingEntity)source.getEntity();
			Level level = attacker.level();
			
			ItemStack attackerStack = attacker.getMainHandItem();
			ItemStack targetStack = target.getMainHandItem();

			boolean doTraitDamageParticles = false;
			boolean doOilDamageParticles = false;
			
			if(!attackerStack.isEmpty() && attackerStack.getItem() instanceof IWeaponTraitContainer<?> container)
			{
				float dmgUnmodified = dmgDealt;
				
				for(WeaponTrait trait : container.getAllWeaponTraits())
				{
					Optional<IMeleeTraitCallback> opt = trait.getMeleeCallback();
					if(opt.isPresent())
						dmgDealt = opt.get().modifyDamageDealt(container.getMaterial(), dmgDealt, source, attacker, target);
				}
				if(dmgDealt > dmgUnmodified)
					control.addBaseFlatBonus(dmgDealt - dmgUnmodified);
					doTraitDamageParticles = true;
			}
			if(attackerStack.getItem() instanceof ThrowingWeaponItem && attackerStack.hasTag() && 
					attackerStack.getTag().getInt(ThrowingWeaponItem.NBT_AMMO_USED) >= ((ThrowingWeaponItem)attackerStack.getItem()).getMaxAmmo(attackerStack))
				// Only do punching damage when melee attacking using a throwing weapon without ammo
				dmgDealt = 1.0f;
			
			// Apply any valid oil effects
			if(attackerStack.is(ModItemTags.OILABLE_WEAPONS))
			{
				IOilHandler oilHandler = attackerStack.getCapability(ModCapabilities.OIL_CAPABILITY).resolve().get();
				if(oilHandler.isOiled())
				{
					float dmgUnmodified = dmgDealt;
					dmgDealt = oilHandler.useEffect(dmgDealt, level, target, attacker, attackerStack);
					if(dmgDealt != dmgUnmodified)
						doOilDamageParticles = true;
				}
			}
			
			if(!targetStack.isEmpty() && targetStack.getItem() instanceof IWeaponTraitContainer<?> container)
			{
				for(WeaponTrait trait : container.getAllWeaponTraits())
				{
					Optional<IMeleeTraitCallback> opt = trait.getMeleeCallback();
					if(opt.isPresent()) {
						float dmgUnmodified = dmgDealt;
						dmgDealt = opt.get().modifyDamageTaken(container.getMaterial(), dmgDealt, source, attacker, target);
						control.addBaseFlatBonus(dmgDealt - dmgUnmodified);
					}
				}
			}
			if(dmgDealt != ev.getAmount())
			{
				if(!level.isClientSide) 
				{
					// Emit particles when damage has been enhanced or mitigated, depending on what has happened
					if(doTraitDamageParticles && dmgDealt > ev.getAmount())
						((ServerLevel)level).sendParticles(ModParticles.DAMAGE_BOOSTED.get(), target.getX(), target.getY() + (target.getBbHeight() * 0.5f), target.getZ(), 8, 0.2d, 0.2d, 0.2d, 0.5d);
					else if(dmgDealt < ev.getAmount())
						((ServerLevel)level).sendParticles(ModParticles.DAMAGE_REDUCED.get(), target.getX(), target.getY() + (target.getBbHeight() * 0.5f), target.getZ(), 8, 0.2d, 0.2d, 0.2d, 0.5d);
					if(doOilDamageParticles)
						((ServerLevel)level).sendParticles(ModParticles.OIL_DAMAGE_BOOSTED.get(), target.getX(), target.getY() + (target.getBbHeight() * 0.5f), target.getZ(), 8, 0.2d, 0.2d, 0.2d, 0.5d);
				}
			}
		}
	}
    
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onWarHammerEffect(LivingDamageEvent event) {
    	if (!PMLCommonConfig.spartanloaded || !PMLCommonConfig.isFirstAidLoaded) return; //we fix the issue of first aid overlooking this
    	DamageSource source = event.getSource();
    	if (!source.is(PMLDamageTypes.IS_MELEE_ATTACK)) return;
		float dmgDealt = event.getAmount();
		LivingEntity target = event.getEntity();
		if(dmgDealt == 0.0f)
			return;
		if (!(source instanceof AdvancedDamageSource ads)) return;
		if (source.getEntity() instanceof LivingEntity attacker && target instanceof Player && !source.is(DamageTypeTags.BYPASSES_ARMOR)) {
			Item mainhand = attacker.getMainHandItem().getItem();
			boolean hastrait = false;
			if (mainhand instanceof IWeaponTraitContainer<?> container) {
				for(WeaponTrait trait : container.getAllWeaponTraits()) {
					if (trait == WeaponTraits.ARMOUR_PIERCING.get()) {
						hastrait = true;
						break;
					}
				}	
			}
			if (hastrait) {
				DamageControl control = ads.getDamageControl();
				float percentage = Config.INSTANCE.armorPiercePercentage.get().floatValue() * 0.01f;
				float armor_reduction = control.getArmorReduction();
				control.setArmorReduction(armor_reduction * (1.0f - percentage));
				event.setAmount(event.getAmount() + (armor_reduction * percentage));
			}
		}
		
    }
    
}
