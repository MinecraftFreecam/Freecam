package net.xolt.freecam.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.syncher.SynchedEntityData;
import net.xolt.freecam.Freecam;
import net.xolt.freecam.config.ModConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

import static net.xolt.freecam.Freecam.MC;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {

    // Disables freecam when the player respawns/switches dimensions.
    @Inject(method = "handleRespawn", at = @At("TAIL"))
    private void onPlayerRespawn(CallbackInfo ci) {
        if (Freecam.isEnabled()) {
            Freecam.disable();
        }
    }

    /// Disables freecam upon receiving damage via synced entity data if `disableOnDamage` is enabled.
    /// Since 26.4, `ClientboundSetEntityDataPacket` can arrive before `ClientboundSetHealthPacket`,
    /// updating `DATA_HEALTH_ID` directly without calling [net.minecraft.world.entity.LivingEntity#setHealth(float)].
    @WrapOperation(
        method = "handleSetEntityData",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/network/syncher/SynchedEntityData;assignValues(Ljava/util/List;)V")
    )
    private void onHandleSetEntityData(SynchedEntityData entityData, List<?> values, Operation<Void> original) {
        LocalPlayer player = MC.player;
        if (Freecam.isEnabled() && ModConfig.get().shouldDisableOnDamage() && player != null
                && entityData == player.getEntityData() && !player.isCreative()) {
            float previousHealth = player.getHealth();
            original.call(entityData, values);
            if (previousHealth > player.getHealth()) {
                Freecam.disableNextTick();
            }
        } else {
            original.call(entityData, values);
        }
    }
}
