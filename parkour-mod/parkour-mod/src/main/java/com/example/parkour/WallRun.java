package com.example.parkour;

import com.moigferdsrte.gravitychanger.util.GravityDirectionUtil;
import com.moigferdsrte.gravitychanger.util.RotationUtil;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 壁走り: 重力の向きを切り替える(サーバー側)。 */
public final class WallRun {
	private WallRun() {
	}

	static void apply(ServerPlayer player, int action) {
		if (player.isPassenger()) {
			return;
		}

		Direction current = GravityDirectionUtil.getGravityDirection(player);
		Direction up = current.getOpposite();
		Direction forward = horizontalFacing(player.getLookAngle(), up);
		Direction right = cross(forward, up);

		Direction next = switch (action) {
			case ParkourPayload.GRAVITY_RIGHT -> right;
			case ParkourPayload.GRAVITY_LEFT -> right.getOpposite();
			case ParkourPayload.GRAVITY_FLIP -> up;
			default -> Direction.DOWN;
		};

		if (next == current) {
			return;
		}

		// 体の中心を保って回転し、ブロックに埋まる場合は新しい「上」へずらす
		AABB oldBox = player.getBoundingBox();
		Vec3 aligned = RotationUtil.getCenterAlignedPosition(oldBox, player.getDimensions(player.getPose()), next);
		Vec3 newUp = step(next.getOpposite());

		for (int i = 0; i <= 20; i++) {
			Vec3 pos = aligned.add(newUp.scale(i * 0.1));
			AABB box = RotationUtil.makeBoxFromDimensions(player.getDimensions(player.getPose()), next, pos);

			if (player.level().noCollision(player, box.deflate(1.0E-4))) {
				GravityDirectionUtil.setGravityDirection(player, next);
				player.teleportTo(pos.x, pos.y, pos.z);
				player.resetFallDistance();
				return;
			}
		}
		// 空きがなければ何もしない
	}

	/** 視線のうち「上」の軸を除いた、一番近い向き。 */
	private static Direction horizontalFacing(Vec3 look, Direction up) {
		Direction best = null;
		double bestDot = -Double.MAX_VALUE;

		for (Direction direction : Direction.values()) {
			if (direction.getAxis() == up.getAxis()) {
				continue;
			}

			double dot = look.dot(step(direction));

			if (dot > bestDot) {
				bestDot = dot;
				best = direction;
			}
		}

		return best;
	}

	private static Vec3 step(Direction d) {
		return new Vec3(d.getStepX(), d.getStepY(), d.getStepZ());
	}

	/** forward × up = 右 */
	private static Direction cross(Direction forward, Direction up) {
		Vec3 v = step(forward).cross(step(up));

		for (Direction direction : Direction.values()) {
			if (v.dot(step(direction)) > 0.5) {
				return direction;
			}
		}

		throw new IllegalStateException("forward and up must be perpendicular");
	}
}
