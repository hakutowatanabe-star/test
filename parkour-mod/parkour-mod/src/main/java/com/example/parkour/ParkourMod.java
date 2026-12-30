package com.example.parkour;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public class ParkourMod implements ModInitializer {
	public static final String ID = "parkour";

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.serverboundPlay().register(ParkourPayload.TYPE, ParkourPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ParkourPayload.TYPE,
				(payload, context) -> handle(context.player(), payload.action()));
	}

	private static void handle(ServerPlayer player, int action) {
		if (!player.isAlive() || player.isSpectator()) {
			return;
		}

		SlidingPlayer sliding = (SlidingPlayer) player;
		switch (action) {
			case ParkourPayload.RESET_FALL -> player.resetFallDistance();
			case ParkourPayload.SLIDE_START -> sliding.parkour$setSliding(true);
			case ParkourPayload.SLIDE_STOP -> sliding.parkour$setSliding(false);
			case ParkourPayload.GRAVITY_RIGHT, ParkourPayload.GRAVITY_LEFT,
					ParkourPayload.GRAVITY_FLIP, ParkourPayload.GRAVITY_RESET -> WallRun.apply(player, action);
			default -> {
			}
		}
	}
}
