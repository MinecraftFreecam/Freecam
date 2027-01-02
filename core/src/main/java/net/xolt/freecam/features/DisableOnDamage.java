package net.xolt.freecam.features;

import net.xolt.freecam.config.ConfigView;
import net.xolt.freecam.minecraft.LocalPlayerView;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

public class DisableOnDamage {

    private final Supplier<ConfigView> config;
    private final Supplier<@Nullable LocalPlayerView> playerSupplier;
    private @Nullable LocalPlayerView rememberedPlayer = null;
    private @Nullable Float rememberedHealth = null;

    public DisableOnDamage(Supplier<ConfigView> configSupplier, Supplier<@Nullable LocalPlayerView> playerSupplier) {
        this.config = configSupplier;
        this.playerSupplier = playerSupplier;
    }

    /// Track the player's health. Call once per tick.
    /// @return whether the player has taken damage since the last tick.
    public boolean tick() {
        LocalPlayerView player = playerSupplier.get();

        if (player != rememberedPlayer) {
            rememberedPlayer = player;
            rememberedHealth = null;
        }

        return checkHealthChanged(player);
    }

    private boolean checkHealthChanged(LocalPlayerView player) {
        if (player == null) {
            rememberedHealth = null;
            return false;
        }

        float currentHealth = player.freecam$getHealth();

        boolean shouldDisable = rememberedHealth != null
            && config.get().shouldDisableOnDamage()
            && rememberedHealth > currentHealth
            && !player.freecam$isCreative();

        rememberedHealth = currentHealth;

        return shouldDisable;
    }

}
