package com.example.parkour.client;

import com.example.parkour.ParkourPayload;
import com.example.parkour.SlidingPlayer;
import com.moigferdsrte.gravitychanger.util.GravityDirectionUtil;
import com.moigferdsrte.gravitychanger.util.RotationUtil;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 壁キック・壁登り・崖登り・スライディング。
 * 計算はプレイヤー基準の座標(y が頭の方向)で行うので、壁走り中でも使える。
 */
final class Moves {
	// 調整用の値
	private static final double WALL_DISTANCE = 0.15;
	private static final double KICK_AWAY = 0.45;
	private static final double KICK_UP = 0.5;
	private static final int KICK_COOLDOWN = 6;
	private static final double CLIMB_SPEED = 0.22;
	private static final int CLIMB_TICKS = 20;
	private static final float LOOK_UP_PITCH = -45.0F;
	private static final double LEDGE_HEIGHT = 1.25;
	private static final double SLIDE_SPEED = 0.6;
	private static final int SLIDE_TICKS = 14;

	private int kickCooldown;
	private int climbLeft;
	private boolean climbUsed;
	private int ledgeLeft;
	private Vec3 ledgeForward;
	private int slideLeft;
	private Vec3 slideForward;
	private Direction lastGravity;

	void clear() {
		kickCooldown = 0;
		climbLeft = 0;
		climbUsed = false;
		ledgeLeft = 0;
		slideLeft = 0;
		lastGravity = null;
	}

	void wallKick(LocalPlayer player) {
		if (unavailable(player) || player.onGround() || kickCooldown > 0) {
			return;
		}

		Vec3 away = Vec3.ZERO;

		for (Vec3 side : new Vec3[] {new Vec3(1, 0, 0), new Vec3(-1, 0, 0), new Vec3(0, 0, 1), new Vec3(0, 0, -1)}) {
			if (blocked(player, side.scale(WALL_DISTANCE))) {
				away = away.subtract(side);
			}
		}

		if (away.lengthSqr() < 0.5) {
			return;
		}

		setLocalVelocity(player, away.normalize().scale(KICK_AWAY).add(0, KICK_UP, 0));
		kickCooldown = KICK_COOLDOWN;
		climbLeft = 0;
		send(ParkourPayload.RESET_FALL);
	}

	void startClimb(LocalPlayer player) {
		if (unavailable(player) || climbUsed || player.getXRot() > LOOK_UP_PITCH) {
			return;
		}

		if (blocked(player, forward(player).scale(WALL_DISTANCE))) {
			climbLeft = CLIMB_TICKS;
			climbUsed = true;
		}
	}

	void startLedgeClimb(LocalPlayer player) {
		if (unavailable(player)) {
			return;
		}

		Vec3 forward = forward(player);
		Vec3 ahead = forward.scale(WALL_DISTANCE);

		if (!blocked(player, ahead)) {
			return;
		}

		// 足元から LEDGE_HEIGHT 以内に壁の頂点があるか
		for (double height = 0.25; height <= LEDGE_HEIGHT; height += 0.25) {
			if (!blocked(player, ahead.add(0, height, 0)) && !blocked(player, new Vec3(0, height, 0))) {
				ledgeForward = forward;
				ledgeLeft = 15;
				climbLeft = 0;
				send(ParkourPayload.RESET_FALL);
				return;
			}
		}
	}

	void startSlide(LocalPlayer player) {
		if (unavailable(player) || !player.onGround() || slideLeft > 0) {
			return;
		}

		slideForward = forward(player);
		slideLeft = SLIDE_TICKS;
		((SlidingPlayer) player).parkour$setSliding(true);
		send(ParkourPayload.SLIDE_START);
	}

	void tick(LocalPlayer player, boolean climbHeld) {
		Direction gravity = GravityDirectionUtil.getGravityDirection(player);

		// 重力が変わったら実行中の動作は打ち切る
		if (lastGravity != null && lastGravity != gravity) {
			climbLeft = 0;
			ledgeLeft = 0;
			stopSlide(player);
		}

		lastGravity = gravity;

		if (kickCooldown > 0) {
			kickCooldown--;
		}

		if (player.onGround()) {
			climbUsed = false;
		}

		if (unavailable(player)) {
			climbLeft = 0;
			ledgeLeft = 0;
			stopSlide(player);
			return;
		}

		tickClimb(player, climbHeld);
		tickLedge(player);
		tickSlide(player);
	}

	private void tickClimb(LocalPlayer player, boolean held) {
		if (climbLeft <= 0) {
			return;
		}

		if (!held || !blocked(player, forward(player).scale(WALL_DISTANCE))) {
			climbLeft = 0;
			return;
		}

		climbLeft--;
		Vec3 velocity = localVelocity(player);
		setLocalVelocity(player, new Vec3(velocity.x, CLIMB_SPEED, velocity.z));
		send(ParkourPayload.RESET_FALL);
	}

	private void tickLedge(LocalPlayer player) {
		if (ledgeLeft <= 0) {
			return;
		}

		ledgeLeft--;

		if (blocked(player, ledgeForward.scale(WALL_DISTANCE))) {
			setLocalVelocity(player, new Vec3(0, 0.3, 0));
		} else {
			setLocalVelocity(player, ledgeForward.scale(0.25).add(0, 0.15, 0));
			ledgeLeft = 0;
		}
	}

	private void tickSlide(LocalPlayer player) {
		if (slideLeft <= 0) {
			return;
		}

		slideLeft--;

		if (slideLeft == 0 || blocked(player, slideForward.scale(WALL_DISTANCE))) {
			stopSlide(player);
			return;
		}

		double speed = SLIDE_SPEED * (0.4 + 0.6 * slideLeft / SLIDE_TICKS);
		Vec3 velocity = localVelocity(player);
		setLocalVelocity(player, slideForward.scale(speed).add(0, velocity.y, 0));
	}

	private void stopSlide(LocalPlayer player) {
		slideLeft = 0;

		if (((SlidingPlayer) player).parkour$isSliding()) {
			((SlidingPlayer) player).parkour$setSliding(false);
			send(ParkourPayload.SLIDE_STOP);
		}
	}

	private static boolean unavailable(LocalPlayer player) {
		return !player.isAlive() || player.isSpectator() || player.isPassenger()
				|| player.isInWater() || player.isFallFlying() || player.getAbilities().flying;
	}

	/** プレイヤー基準で offset だけ動いた位置がブロックに当たるか。 */
	private static boolean blocked(LocalPlayer player, Vec3 offset) {
		Vec3 world = RotationUtil.vecPlayerToWorld(offset, GravityDirectionUtil.getGravityDirection(player));
		AABB box = player.getBoundingBox().deflate(1.0E-4).move(world);
		return !player.level().noCollision(player, box);
	}

	/** 体の正面(上下を除く)。 */
	private static Vec3 forward(LocalPlayer player) {
		return RotationUtil.rotToVec(player.getYRot(), 0.0F);
	}

	private static Vec3 localVelocity(LocalPlayer player) {
		return RotationUtil.vecWorldToPlayer(player.getDeltaMovement(), GravityDirectionUtil.getGravityDirection(player));
	}

	private static void setLocalVelocity(LocalPlayer player, Vec3 local) {
		player.setDeltaMovement(RotationUtil.vecPlayerToWorld(local, GravityDirectionUtil.getGravityDirection(player)));
	}

	private static void send(int action) {
		ClientPlayNetworking.send(new ParkourPayload(action));
	}
}
