package io.github.isensehostility.arborwright.mixin.client;

import io.github.isensehostility.arborwright.client.StaffClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftMixin {
	@Inject(method = "tick", at = @At("TAIL"))
	private void arborwright$tick(CallbackInfo info) {
		StaffClient.tick();
	}
}
