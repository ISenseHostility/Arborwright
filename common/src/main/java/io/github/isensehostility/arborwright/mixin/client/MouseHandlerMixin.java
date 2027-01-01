package io.github.isensehostility.arborwright.mixin.client;

import io.github.isensehostility.arborwright.client.StaffClient;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
	/** With the staff in hand, sneaking and scrolling goes through the trees and not through the hotbar. */
	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void arborwright$scroll(long window, double sideways, double amount, CallbackInfo info) {
		if (StaffClient.scroll(amount)) {
			info.cancel();
		}
	}
}
