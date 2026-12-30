package com.example.parkour.client;

import com.example.parkour.ParkourMod;
import com.example.parkour.ParkourPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;

public class ParkourClient implements ClientModInitializer {
	private KeyMapping wallKick;
	private KeyMapping wallClimb;
	private KeyMapping ledgeClimb;
	private KeyMapping slide;
	private KeyMapping wallRun;

	private final Moves moves = new Moves();
	private final ViewKeeper viewKeeper = new ViewKeeper();

	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(
				Identifier.fromNamespaceAndPath(ParkourMod.ID, "keys"));

		wallKick = register("wall_kick", InputConstants.KEY_R, category);
		wallClimb = register("wall_climb", InputConstants.KEY_G, category);
		ledgeClimb = register("ledge_climb", InputConstants.KEY_V, category);
		slide = register("slide", InputConstants.KEY_C, category);
		wallRun = register("wall_run", InputConstants.KEY_Z, category);

		ClientTickEvents.END_CLIENT_TICK.register(this::tick);
	}

	private static KeyMapping register(String name, int key, KeyMapping.Category category) {
		return KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key." + ParkourMod.ID + "." + name, key, category));
	}

	private void tick(Minecraft client) {
		LocalPlayer player = client.player;

		if (player == null) {
			moves.clear();
			viewKeeper.clear();
			return;
		}

		viewKeeper.tick(player);

		while (wallRun.consumeClick()) {
			toggleGravity(client);
		}

		while (wallKick.consumeClick()) {
			moves.wallKick(player);
		}

		while (wallClimb.consumeClick()) {
			moves.startClimb(player);
		}

		while (ledgeClimb.consumeClick()) {
			moves.startLedgeClimb(player);
		}

		while (slide.consumeClick()) {
			moves.startSlide(player);
		}

		moves.tick(player, wallClimb.isDown());
	}

	/** スニーク > ジャンプ > 右/左 の順で判定する。 */
	private static void toggleGravity(Minecraft client) {
		int action;

		if (client.options.keyShift.isDown()) {
			action = ParkourPayload.GRAVITY_RESET;
		} else if (client.options.keyJump.isDown()) {
			action = ParkourPayload.GRAVITY_FLIP;
		} else if (client.options.keyRight.isDown()) {
			action = ParkourPayload.GRAVITY_RIGHT;
		} else if (client.options.keyLeft.isDown()) {
			action = ParkourPayload.GRAVITY_LEFT;
		} else {
			return;
		}

		ClientPlayNetworking.send(new ParkourPayload(action));
	}
}
