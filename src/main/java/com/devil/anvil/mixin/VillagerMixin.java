package com.devil.anvil.mixin;

// Notice the extra ".villager" added to the path right here!
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
public class VillagerMixin {

    // The tick method runs 20 times every single second. 
    @Inject(method = "tick", at = @At("TAIL"))
    private void forceInstantBreeding(CallbackInfo ci) {
        Villager villager = (Villager) (Object) this;

        // In Minecraft, babies have a negative age, and adults on cooldown have a positive age.
        // If the age is above 0 (meaning they are on cooldown), we forcefully slam it back to 0!
        if (villager.getAge() > 0) {
            villager.setAge(0);
        }
    }
}