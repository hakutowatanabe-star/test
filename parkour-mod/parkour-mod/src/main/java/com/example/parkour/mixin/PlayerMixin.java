package com.example.parkour.mixin;

import com.example.parkour.SlidingPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** スライディング中は姿勢を「泳ぎ」(高さ0.6)に固定する。 */
@Mixin(Player.class)
public abstract class PlayerMixin implements SlidingPlayer {
	@Unique
	private boolean parkour$sliding;

	@Override
	public boolean parkour$isSliding() {
		return this.parkour$sliding;
	}

	@Override
	public void parkour$setSliding(boolean sliding) {
		this.parkour$sliding = sliding;
	}

	@Inject(method = "updatePlayerPose", at = @At("HEAD"), cancellable = true)
	private void parkour$slidingPose(CallbackInfo ci) {
		if (this.parkour$sliding) {
			((Player) (Object) this).setPose(Pose.SWIMMING);
			ci.cancel();
		}
	}
}
