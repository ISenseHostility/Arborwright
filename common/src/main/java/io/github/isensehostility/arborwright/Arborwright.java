package io.github.isensehostility.arborwright;

import java.util.function.Consumer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;

public final class Arborwright {
	public static final String MOD_ID = "arborwright";

	/** Tells the server what the player does with the staff. Every loader has its own way to send that. */
	public static Consumer<StaffAction> toServer = action -> {
	};
	/** What a right-click with the staff does on the player's own computer. Nothing on a server. */
	public static Consumer<Player> useStaff = player -> {
	};

	/** Leaves that are being moved around. */
	public static SoundEvent rustle() {
		return Compat.sound("minecraft:block.azalea_leaves.place");
	}

	private Arborwright() {
	}
}
