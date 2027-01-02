package net.xolt.freecam.mixins;

import net.minecraft.world.entity.LivingEntity;
import net.xolt.freecam.Freecam;
import net.xolt.freecam.config.ModConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static net.xolt.freecam.config.model.FlightMode.CREATIVE;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    // Allows for the horizontal speed of creative flight to be configured separately from vertical speed.
    @Inject(method = "getFrictionInfluencedSpeed", at = @At("HEAD"), cancellable = true)
    private void onGetMovementSpeed(CallbackInfoReturnable<Float> cir) {
        if (Freecam.isEnabled() && ModConfig.get().getFlightMode().equals(CREATIVE) && freecam$this() == Freecam.getFreeCamera()) {
            cir.setReturnValue((float) (ModConfig.get().getHorizontalSpeed() / 10) * (Freecam.getFreeCamera().isSprinting() ? 2 : 1));
        }
    }

    @Unique
    private LivingEntity freecam$this() {
        return (LivingEntity) (Object) this;
    }
}
