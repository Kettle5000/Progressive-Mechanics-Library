package com.kettle.pml.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.oblivioussp.spartanweaponry.event.CommonEventHandler;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

@Mixin(value=CommonEventHandler.class, remap = false)
public abstract class CommonEventHandlerMixin {

	/**
	 * @author Kettle
	 * @reason I need to track down damage reduction
	 */
	@Inject(at = @At("HEAD"), method = "onLivingHurt", cancellable = true)
	private static void cancelHandler(LivingHurtEvent event, CallbackInfo ci) {
        ci.cancel();
    }
	
}
