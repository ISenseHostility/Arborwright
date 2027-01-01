package io.github.isensehostility.arborwright;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Carries a {@link StaffAction} to the server. */
public record StaffPayload(StaffAction action) implements CustomPacketPayload {
	public static final Type<StaffPayload> TYPE = new Type<>(Compat.id("staff"));
	public static final StreamCodec<RegistryFriendlyByteBuf, StaffPayload> CODEC = StreamCodec.of((buffer, payload) -> payload.action.write(buffer), buffer -> new StaffPayload(StaffAction.read(buffer)));

	@Override
	public Type<StaffPayload> type() {
		return TYPE;
	}
}
