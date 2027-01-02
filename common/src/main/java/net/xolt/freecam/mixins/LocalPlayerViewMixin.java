package net.xolt.freecam.mixins;


import net.minecraft.client.player.LocalPlayer;
import net.xolt.freecam.minecraft.LocalPlayerView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/// Make [LocalPlayer] implement our [LocalPlayerView].
@Mixin(LocalPlayer.class)
abstract class LocalPlayerViewMixin implements LocalPlayerView {

    @Unique
    @Override
    public float freecam$getHealth() {
        return freecam$this().getHealth();
    }

    @Unique
    @Override
    public boolean freecam$isCreative() {
        return freecam$this().isCreative();
    }

    @Unique
    private LocalPlayer freecam$this() {
        return (LocalPlayer) (Object) this;
    }
}
