package com.example.parkour;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** クライアントからサーバーへ送る操作通知。 */
public record ParkourPayload(int action) implements CustomPacketPayload {
	public static final int RESET_FALL = 0;
	public static final int SLIDE_START = 1;
	public static final int SLIDE_STOP = 2;
	public static final int GRAVITY_RIGHT = 3;
	public static final int GRAVITY_LEFT = 4;
	public static final int GRAVITY_FLIP = 5;
	public static final int GRAVITY_RESET = 6;

	public static final CustomPacketPayload.Type<ParkourPayload> TYPE =
			new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ParkourMod.ID, "action"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ParkourPayload> CODEC =
			StreamCodec.composite(ByteBufCodecs.VAR_INT, ParkourPayload::action, ParkourPayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
