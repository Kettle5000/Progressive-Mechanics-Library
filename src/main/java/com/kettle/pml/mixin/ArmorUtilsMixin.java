package com.kettle.pml.mixin;

import java.util.List;

import org.apache.commons.lang3.mutable.MutableInt;
import org.spongepowered.asm.mixin.Debug;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import com.kettle.pml.api.events.FirstAidHurtEvent;
import com.kettle.pml.util.AdvancedDamageSource;

import ichttt.mods.firstaid.FirstAid;
import ichttt.mods.firstaid.FirstAidConfig;
import ichttt.mods.firstaid.common.util.ArmorUtils;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.registries.ForgeRegistries;

@Debug(export=true)
@Mixin(value=ArmorUtils.class, remap = false)
public abstract class ArmorUtilsMixin {

	@Shadow
	private static double getValueFromAttributes(Attribute attribute, EquipmentSlot slot, ItemStack itemStack) {
		throw new AssertionError();
	}
	
	@Shadow
	private static double getGlobalRestAttribute(Player player, Attribute attribute) {
		throw new AssertionError();
	}
	
	@Shadow
	public static double applyArmorModifier(EquipmentSlot slot, double rawArmor) {
		throw new AssertionError();
	}
	
	@Shadow
	public static double applyToughnessModifier(EquipmentSlot slot, double rawToughness) {
		throw new AssertionError();
	}
	
	
	/**
	 * @author Kettle
	 * @reason I need to track down damage reduction
	 */
    @Overwrite
    public static float applyEnchantmentModifiers(Player player, EquipmentSlot slot, DamageSource source, float damage) {
    	int k;
        FirstAidConfig.Server.ArmorEnchantmentMode enchantmentMode = FirstAidConfig.SERVER.armorEnchantmentMode.get();
        if (enchantmentMode == FirstAidConfig.Server.ArmorEnchantmentMode.LOCAL_ENCHANTMENTS) {
            ItemStack itemStackFromSlot = player.getItemBySlot(slot);
//            k = EnchantmentHelper.getDamageProtection(() -> Iterators.singletonIterator(player.getItemBySlot(slot)), source);
            MutableInt mutableInt = new MutableInt();
            EnchantmentHelper.runIterationOnItem((enchantment, level) -> {
                int val = enchantment.getDamageProtection(level, source);
                List<? extends String> resourceLocation = FirstAidConfig.SERVER.enchMulOverrideResourceLocations.get();
                List<? extends Integer> multiplierOverride = FirstAidConfig.SERVER.enchMulOverrideMultiplier.get();
                String enchantRlAsString = ForgeRegistries.ENCHANTMENTS.getKey(enchantment).toString();
                int multiplier = FirstAidConfig.SERVER.enchantmentMultiplier.get();
                boolean debug = FirstAidConfig.GENERAL.debug.get();
                if (debug) {
                    FirstAid.LOGGER.info("Searching for enchantment multiplier override for {}, base is {}", enchantRlAsString, multiplier);
                }
                for (int i = 0; i < Math.min(resourceLocation.size(), multiplierOverride.size()); i++) {
                    String s = resourceLocation.get(i);
                    if (s.equals(enchantRlAsString)) {
                        multiplier = multiplierOverride.get(i);
                        if (debug) {
                            FirstAid.LOGGER.info("Found enchantment multiplier override for {}, new value is {}", enchantRlAsString, multiplier);
                        }
                        break;
                    }
                }
                mutableInt.add(val * multiplier);
            }, itemStackFromSlot);
            k = mutableInt.getValue();
        } else if (enchantmentMode == FirstAidConfig.Server.ArmorEnchantmentMode.GLOBAL_ENCHANTMENTS) {
            k = EnchantmentHelper.getDamageProtection(player.getArmorSlots(), source);
        } else {
            throw new RuntimeException("What dark magic is " + enchantmentMode);
        }
        float after = damage;
        if (k > 0) {
        	after = CombatRules.getDamageAfterMagicAbsorb(damage, (float) k);
        }
        if (source instanceof AdvancedDamageSource ads) {
        	ads.setDamagedSlot(slot);
        	ads.getDamageControl().setEnchantmentReduction(damage - after);
        }
        return after;
        
    }
    
    /**
	 * @author Kettle
	 * @reason I need to track down damage reduction
	 */
    @Overwrite
    public static float applyArmor(Player entity, ItemStack itemStack,  DamageSource source, float damage, EquipmentSlot slot) {
    	 if (source.is(DamageTypeTags.BYPASSES_ARMOR)) return damage;
         Item item = itemStack.getItem();
         float totalArmor = 0F;
         float totalToughness = 0F;
         if (item instanceof ArmorItem) {
             totalArmor = (float) getValueFromAttributes(Attributes.ARMOR, slot, itemStack);
             totalToughness = (float) getValueFromAttributes(Attributes.ARMOR_TOUGHNESS, slot, itemStack); //getToughness
             totalArmor = (float) applyArmorModifier(slot, totalArmor);
             totalToughness = (float) applyToughnessModifier(slot, totalToughness);
         }
         totalArmor += getGlobalRestAttribute(entity, Attributes.ARMOR);
         totalToughness += getGlobalRestAttribute(entity, Attributes.ARMOR_TOUGHNESS);
         FirstAidHurtEvent event = new FirstAidHurtEvent(entity, source, damage, slot);
         damage = MinecraftForge.EVENT_BUS.post(event) ? 0 : event.getAmount();
         float after = damage;
         if (damage > 0 && (totalArmor > 0 || totalToughness > 0)) {
             if (item instanceof ArmorItem && (!source.is(DamageTypeTags.IS_FIRE) || !item.isFireResistant())) {
                 int itemDamage = Math.max((int) damage, 1);
                 itemStack.hurtAndBreak(itemDamage, entity, (player) -> player.broadcastBreakEvent(slot));
             }
             after = CombatRules.getDamageAfterAbsorb(damage, totalArmor, totalToughness);
         }
         if (source instanceof AdvancedDamageSource ads) {
          	ads.getDamageControl().setArmorReduction(damage - after);
         }
         return after;
        
    }
}