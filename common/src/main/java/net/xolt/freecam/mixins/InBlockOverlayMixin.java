//? if >=26.4-0 {
package net.xolt.freecam.mixins;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.world.level.block.state.BlockState;
import net.xolt.freecam.Freecam;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/// Since 26.4, the in-wall overlay checks the camera position instead of the player's eye position,
/// so it would render whenever the free camera is inside a block.
@Mixin(LevelExtractor.class)
public class InBlockOverlayMixin {

    @SuppressWarnings("UnresolvedMixinReference")
    @Inject(
        method = {
            "getViewBlockingState", // Vanilla
            "getViewBlockingStateAndPos", // NeoForge
        },
        at = @At("HEAD"),
        require = 1, // Require either or both injection points, not all of them.
        cancellable = true
    )
    private static void onGetViewBlockingState(LocalPlayer player, Frustum frustum, CallbackInfoReturnable<BlockState> cir) {
        if (Freecam.isEnabled()) {
            cir.setReturnValue(null);
        }
    }
}
//? }
