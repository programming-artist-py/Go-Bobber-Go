package com.tenbcpu.mixin;

import com.tenbcpu.ModComponents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FishingBobberEntity.class)
public class FishingBobberEntityMixin {

    private boolean velocityModified = false;

    @Inject(method = "tick", at = @At("HEAD"))
    private void modifyVelocity(CallbackInfo ci) {
        if (velocityModified) return;

        FishingBobberEntity self = (FishingBobberEntity)(Object)this;
        Entity owner = self.getOwner();

        if (owner instanceof PlayerEntity player) {
            ItemStack stack = player.getMainHandStack();

            if (stack.getItem() == Items.FISHING_ROD) {
                // Get the Power component value from the ItemStack (defaults to 1.0 if missing)
                Double power = stack.getOrDefault(ModComponents.POWER, 1.0);

                if (power != null && power != 1.0) {
                    Vec3d vel = self.getVelocity();
                    self.setVelocity(vel.multiply(power));
                    velocityModified = true;
                }
            }
        }
    }

    // Intercept the internal check method invoked in tick
    @Inject(
        method = "removeIfInvalid",
        at = @At("HEAD"),
        cancellable = true
    )
    private void preventDistanceRemoval(PlayerEntity playerEntity, CallbackInfoReturnable<Boolean> cir) {
        FishingBobberEntity self = (FishingBobberEntity)(Object)this;

        if (playerEntity == null || !playerEntity.isAlive()) {
            cir.setReturnValue(true); // Allow despawn entity if entity is nil
            return;
        }

        double distanceSq = self.squaredDistanceTo(playerEntity);
        if (distanceSq > 1024.0D) {
            cir.setReturnValue(false); // prevent bobber being despawned after 32 blocks
            return;
        }

        // If no condition is met, let the bobber despawn
    }
    @Inject(method = "remove", at = @At("HEAD"))
    private void onRemove(CallbackInfo ci) {
        velocityModified = false; // forgot this in 1.0.5/6
    }
}