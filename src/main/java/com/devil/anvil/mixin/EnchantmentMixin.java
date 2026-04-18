package com.devil.anvil.mixin;

import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Enchantment.class)
public class EnchantmentMixin {

    // 1. INFINITY + MENDING FIX
    @Inject(method = "areCompatible", at = @At("HEAD"), cancellable = true)
    private static void allowAllEnchantments(Holder<Enchantment> a, Holder<Enchantment> b, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(true);
    }

    // 2. THE NEW SHARPNESS 10 FIX
    // We inject at "RETURN" so we can check the vanilla game's math first!
    @Inject(method = "getMaxLevel", at = @At("RETURN"), cancellable = true)
    private void limitToTen(CallbackInfoReturnable<Integer> cir) {
        int vanillaMax = cir.getReturnValue();
        
        // If it's a leveled enchantment (like Sharpness 5), force the cap to exactly 10.
        // If it's a single-level enchantment (like Mending 1), do nothing!
        if (vanillaMax > 1) {
            cir.setReturnValue(10);
        }
    }
}