package com.example.parkour.client;

import com.moigferdsrte.gravitychanger.util.GravityDirectionUtil;
import com.moigferdsrte.gravitychanger.util.RotationUtil;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec2;

/** 重力が変わっても、見ている方向(ワールド上)が飛ばないようにする。 */
final class ViewKeeper {
	private Direction lastGravity;
	private float lastYaw;
	private float lastPitch;

	void clear() {
		lastGravity = null;
	}

	void tick(LocalPlayer player) {
		Direction gravity = GravityDirectionUtil.getGravityDirection(player);

		if (lastGravity != null && lastGravity != gravity) {
			Vec2 world = RotationUtil.rotPlayerToWorld(lastYaw, lastPitch, lastGravity);
			Vec2 local = RotationUtil.rotWorldToPlayer(world.x, world.y, gravity);
			player.setYRot(local.x);
			player.setXRot(local.y);
			player.yRotO = local.x;
			player.xRotO = local.y;
		}

		lastGravity = gravity;
		lastYaw = player.getYRot();
		lastPitch = player.getXRot();
	}
}
