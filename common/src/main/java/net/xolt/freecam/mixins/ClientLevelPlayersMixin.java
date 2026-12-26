package net.xolt.freecam.mixins;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.xolt.freecam.util.FreeCamera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/// Prevents the Freecam camera from being 'tracked' by the level, i.e., included in the level's [player list][ClientLevel#players()].
/// The level's player list is used for things handled by [EntityGetter][net.minecraft.world.level.EntityGetter] methods,
/// including things like [mob-spawners][net.minecraft.world.level.BaseSpawner] deciding whether to animate.
/// Most other things (like ticking and rendering) are handled separately from the full [entity list][ClientLevel#getEntities()].
///
/// **NOTE:** A future update may start using [ClientLevel#players()] for more things, if so we should re-consider this approach.
@Mixin(ClientLevel.EntityCallbacks.class)
public class ClientLevelPlayersMixin {

    /// Players are added to [ClientLevel#players()] when they start being tracked by the level.
    @Inject(method = "onTrackingStart(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void skipAddingFreeCameraToPlayers(Entity entity, CallbackInfo ci) {
        if (entity instanceof FreeCamera) ci.cancel();
    }
}
