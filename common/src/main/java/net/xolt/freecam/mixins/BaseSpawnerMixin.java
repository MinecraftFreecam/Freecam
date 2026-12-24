package net.xolt.freecam.mixins;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import net.xolt.freecam.Freecam;
import net.xolt.freecam.util.FreeCamera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/// Prevents spawners from appearing active because the free camera is nearby.
/// The camera is one of the client level's players, so vanilla counts it as a player in range.
@Mixin(BaseSpawner.class)
public class BaseSpawnerMixin {

    @Shadow private int requiredPlayerRange;

    @ModifyReturnValue(method = "isNearPlayer", at = @At("RETURN"))
    private boolean onIsNearPlayer(boolean original, Level level, BlockPos pos) {
        // The integrated server's level never contains the camera.
        if (!original || !level.isClientSide() || !Freecam.isEnabled()) {
            return original;
        }

        // Same check as vanilla's hasNearbyAlivePlayer, but without the camera.
        // A negative range means any distance.
        double maxDistanceSqr = requiredPlayerRange < 0
                ? Double.POSITIVE_INFINITY
                : (double) requiredPlayerRange * requiredPlayerRange;
        for (Player player : level.players()) {
            if (!(player instanceof FreeCamera)
                    && EntitySelector.NO_SPECTATORS.test(player)
                    && EntitySelector.LIVING_ENTITY_STILL_ALIVE.test(player)
                    && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < maxDistanceSqr) {
                return true;
            }
        }
        return false;
    }
}
