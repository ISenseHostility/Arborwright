package io.github.isensehostility.arborwright.mixin;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets our leaves burn like all others. */
@Mixin(FireBlock.class)
public interface FireInvoker {
	@Invoker("setFlammable")
	void arborwright$setFlammable(Block block, int catchOdds, int burnOdds);
}
