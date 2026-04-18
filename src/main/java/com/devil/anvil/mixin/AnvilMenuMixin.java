package com.devil.anvil.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {

    // Use a shadow for cost, but we'll use a safer way to get the player
    @Shadow @Final private DataSlot cost;

    /**
     * We target createResult (m_39778_ is the hidden name for 1.21.1).
     * Injecting at HEAD allows us to "Cheat" before the cost is checked.
     */
    @Inject(method = {"createResult", "m_39778_"}, at = @At("HEAD"), require = 0)
    private void startBypass(CallbackInfo ci) {
        try {
            // We use reflection to find the player. This is 'Bootstrap' safe.
            // It searches the AnvilMenu and its parents for the player field.
            Player player = null;
            Class<?> clazz = this.getClass();
            while (clazz != null && player == null) {
                for (Field f : clazz.getDeclaredFields()) {
                    if (f.getType() == Player.class) {
                        f.setAccessible(true);
                        player = (Player) f.get(this);
                        break;
                    }
                }
                clazz = clazz.getSuperclass();
            }

            if (player != null) {
                // Setting instabuild to true makes the Anvil ignore the "40" limit
                player.getAbilities().instabuild = true;
            }
        } catch (Exception ignored) {
            // If reflection fails, the mod just won't bypass the limit, but won't crash!
        }
    }

    /**
     * Injecting at TAIL (end of method) to clean up and set cost.
     */
    @Inject(method = {"createResult", "m_39778_"}, at = @At("TAIL"), require = 0)
    private void endBypass(CallbackInfo ci) {
        try {
            Player player = null;
            Class<?> clazz = this.getClass();
            while (clazz != null && player == null) {
                for (Field f : clazz.getDeclaredFields()) {
                    if (f.getType() == Player.class) {
                        f.setAccessible(true);
                        player = (Player) f.get(this);
                        break;
                    }
                }
                clazz = clazz.getSuperclass();
            }

            if (player != null && !player.isCreative()) {
                player.getAbilities().instabuild = false;
            }
        } catch (Exception ignored) {}

        // Force the final displayed cost to 1
        if (this.cost.get() > 0) {
            this.cost.set(1);
        }
    }
}