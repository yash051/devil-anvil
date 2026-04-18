package com.devil.anvil.mixin;

import com.devil.anvil.DevilAnvil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// We target the core class that determines how fast a block breaks
@Mixin(BlockBehaviour.BlockStateBase.class)
public class BlockStateBaseMixin {

    @Inject(method = "getDestroyProgress", at = @At("HEAD"), cancellable = true)
    private void allowBedrockMining(Player player, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        BlockState state = (BlockState) (Object) this;
        
        // If the block is Bedrock AND the player is holding our special pickaxe
        if (state.is(Blocks.BEDROCK) && player.getMainHandItem().is(DevilAnvil.BEDROCK_PICKAXE.get())) {
            
            // By default, bedrock skips all math and returns 0.0F here.
            // We force it to return a positive breaking speed. 
            // 0.05F means it breaks in exactly 1 second (20 ticks).
            cir.setReturnValue(0.05F);
        }
    }
}