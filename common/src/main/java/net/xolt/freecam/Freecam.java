package net.xolt.freecam;

import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.xolt.freecam.config.ModBindings;
import net.xolt.freecam.config.ModConfig;
import net.xolt.freecam.config.keys.Tickable;
import net.xolt.freecam.config.model.ServerRestrictedFeature;
import net.xolt.freecam.features.DisableOnDamage;
import net.xolt.freecam.minecraft.LocalPlayerView;
import net.xolt.freecam.network.HostedServerPolicy;
import net.xolt.freecam.network.ServerPolicies;
import net.xolt.freecam.tripod.TripodRegistry;
import net.xolt.freecam.tripod.TripodSlot;
import net.xolt.freecam.util.FreeCamera;
import net.xolt.freecam.util.FreecamPosition;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

//? if >=1.21.11 {
import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Input;
//? } else {
/*import net.minecraft.client.player.Input;
*///? }

public class Freecam {

    public static final Minecraft MC = Minecraft.getInstance();
    public static final String MOD_ID = "freecam";

    private static boolean freecamEnabled = false;
    private static boolean tripodEnabled = false;
    private static boolean playerControlEnabled = false;
    private static boolean disableNextTick = false;
    private static boolean outlineEnabled = false;
    private static final DisableOnDamage disableOnDamage = new DisableOnDamage(
        ModConfig::get,
        () -> (LocalPlayerView) MC.player
    );
    private static final TripodRegistry tripods = new TripodRegistry();
    private static TripodSlot activeTripod = TripodSlot.NONE;
    private static FreeCamera freeCamera;
    private static CameraType rememberedF5 = null;
    //~ if >=1.21.11 ' Input' -> ' ClientInput'
    private static @Nullable ClientInput playerInput = null;
    //~ if >=1.21.11 ' Input' -> ' ClientInput'
    private static @Nullable ClientInput dummyPlayerInput = null;

    @ApiStatus.Internal
    public static void preTick(Minecraft mc) {
        ServerPolicies.get().setHostPolicy(mc.hasSingleplayerServer() ? HostedServerPolicy.get().forHost() : null);

        boolean damaged = disableOnDamage.tick();

        // Disable if the previous tick asked us to, the player was damaged,
        // or Freecam is restricted on the current server
        if ((disableNextTick || damaged || isRestricted()) && isEnabled()) {
            disable();
        }
        disableNextTick = false;

        if (isEnabled()) {
            // Prevent player from being controlled when freecam is enabled
            if (mc.player != null) {
                mc.player.input = playerControlEnabled ? playerInput : dummyPlayerInput;
            }
        }
    }

    @ApiStatus.Internal
    public static void postTick(Minecraft mc) {
        ModBindings.forEach(Tickable::tick);
    }

    @ApiStatus.Internal
    public static void onDisconnect() {
        if (isEnabled()) {
            disable();
        }
        ServerPolicies.get().reset();
        tripods.clear();
    }

    @ApiStatus.Internal
    public static boolean activateTripodHandler() {
        boolean activated = false;
        for (KeyMapping combo : MC.options.keyHotbarSlots) {
            while (combo.consumeClick()) {
                toggleTripod(TripodSlot.ofKeyCode(combo.getDefaultKey().getValue()));
                activated = true;
            }
        }
        return activated;
    }

    @ApiStatus.Internal
    public static boolean resetTripodHandler() {
        boolean reset = false;
        for (KeyMapping key : MC.options.keyHotbarSlots) {
            while (key.consumeClick()) {
                resetCamera(TripodSlot.ofKeyCode(key.getDefaultKey().getValue()));
                reset = true;
            }
        }
        return reset;
    }

    @ApiStatus.AvailableSince("0.3.1")
    public static void toggle() {
        if (checkAndNotifyRestrictions(ModConfig.get().shouldNotifyFreecam())) return;

        if (tripodEnabled) {
            toggleTripod(activeTripod);
            return;
        }

        if (freecamEnabled) {
            onDisableFreecam();
        } else {
            onEnableFreecam();
        }
        freecamEnabled = !freecamEnabled;
        if (!freecamEnabled) {
            onDisabled();
        }
    }

    private static void toggleTripod(TripodSlot tripod) {
        if (tripod == TripodSlot.NONE || checkAndNotifyRestrictions(ModConfig.get().shouldNotifyTripod())) {
            return;
        }

        if (tripodEnabled) {
            if (activeTripod == tripod) {
                onDisableTripod();
                tripodEnabled = false;
            } else {
                onDisableTripod();
                onEnableTripod(tripod);
            }
        } else {
            if (freecamEnabled) {
                toggle();
            }
            onEnableTripod(tripod);
            tripodEnabled = true;
        }
        if (!tripodEnabled) {
            onDisabled();
        }
    }

    @ApiStatus.AvailableSince("1.1.8")
    public static void switchControls() {
        if (!isEnabled()) {
            return;
        }

        if (playerControlEnabled) {
            updateDummyInput();
        }

        if (MC.player != null) {
            MC.player.input = playerControlEnabled ? dummyPlayerInput : playerInput;
        }

        playerControlEnabled = !playerControlEnabled;
    }

    private static void onEnableTripod(TripodSlot tripod) {
        onEnable();

        FreecamPosition position = tripods.get(tripod);
        boolean chunkLoaded = false;
        if (position != null) {
            ChunkPos chunkPos = position.getChunkPos();
            //~ if >=26.0 'chunkPos.x, chunkPos.z' -> 'chunkPos.x(), chunkPos.z()'
            chunkLoaded = MC.level.getChunkSource().hasChunk(chunkPos.x(), chunkPos.z());
        }

        if (!chunkLoaded) {
            resetCamera(tripod);
            position = null;
        }

        freeCamera = new FreeCamera(-420 - tripod.ordinal(), () -> !isPlayerControlEnabled());
        if (position == null) {
            moveToPlayer();
        } else {
            moveToPosition(position);
        }

        freeCamera.spawn();
        MC.setCameraEntity(freeCamera);
        activeTripod = tripod;

        if (ModConfig.get().shouldNotifyTripod()) {
            sendOverlayMessage(appendServerRestrictions(Component.translatable("freecam.msg.tripod.open", tripod)));
        }
    }

    private static void onDisableTripod() {
        tripods.put(activeTripod, new FreecamPosition(freeCamera));
        onDisable();

        if (MC.player != null) {
            if (ModConfig.get().shouldNotifyTripod()) {
                sendOverlayMessage(Component.translatable("freecam.msg.tripod.close", activeTripod));
            }
        }
        activeTripod = TripodSlot.NONE;
    }

    private static void onEnableFreecam() {
        onEnable();
        freeCamera = new FreeCamera(-420, () -> !isPlayerControlEnabled());
        moveToPlayer();
        freeCamera.spawn();
        MC.setCameraEntity(freeCamera);

        if (ModConfig.get().shouldNotifyFreecam()) {
            sendOverlayMessage(appendServerRestrictions(Component.translatable("freecam.msg.enabled")));
        }
    }

    private static void onDisableFreecam() {
        onDisable();

        if (MC.player != null) {
            if (ModConfig.get().shouldNotifyFreecam()) {
                sendOverlayMessage(Component.translatable("freecam.msg.disabled"));
            }
        }
    }

    /// Notify the user if Freecam is not allowed on this server
    /// @return whether to prevent enabling Freecam
    private static boolean checkAndNotifyRestrictions(boolean notify) {
        if (isRestrictedOnServer()) {
            if (notify) {
                sendOverlayMessage(Component.translatable("freecam.msg.restricted.server", MC.getCurrentServer().ip));
            }
            return true;
        }

        if (ServerPolicies.get().allowFreecam()) return false;

        if (notify) {
            sendOverlayMessage(Component.translatable("freecam.msg.restricted.onEnable", serverPolicyOwner()));
        }
        return true;
    }

    /// Lists the enabled features the server blocks, so users know why they have no effect.
    private static @Nullable Component serverRestrictedFeatures() {
        List<ServerRestrictedFeature> features = ModConfig.get().getServerRestrictedFeatures();
        if (features.isEmpty()) {
            return null;
        }
        MutableComponent names = Component.empty();
        for (int i = 0; i < features.size(); i++) {
            if (i > 0) {
                names.append(", ");
            }
            names.append(Component.translatable(features.get(i).translationKey()));
        }
        return names;
    }

    /// Append [#serverRestrictedFeatures()] to a copy of the `component`.
    /// Returns the original `component` if no features are currently restricted.
    private static Component appendServerRestrictions(Component component) {
        Component features = serverRestrictedFeatures();
        if (features == null) return component;
        // TODO: Improve restricted features notification
        //  - consider posting restrictions in chat, for future reference
        //  - or posting the notification separately, after a delay
        //  - or notifying only when a specific restricted feature is used
        return component.copy().append(" ").append(Component.translatable(
            "freecam.msg.restricted.features",
            serverPolicyOwner(),
            features
        ));
    }

    private static Component serverPolicyOwner() {
        return Optional.ofNullable(MC.getCurrentServer())
            .<Component>map(server -> Component.literal(server.ip))
            .orElseGet(() -> Component.translatable("freecam.msg.restricted.localPolicy"));
    }

    private static void onEnable() {
        MC.smartCull = false;
        outlineEnabled = ModConfig.get().shouldOutlinePlayer();

        rememberedF5 = MC.options.getCameraType();

        playerInput = MC.player.input;
        MC.player.input = updateDummyInput();

        //~ if >=26.2 getMainCamera -> mainCamera
        if (MC.gameRenderer.mainCamera().isDetached()) {
            MC.options.setCameraType(CameraType.FIRST_PERSON);
        }
    }

    private static void onDisable() {
        MC.smartCull = true;
        MC.setCameraEntity(MC.player);
        playerControlEnabled = false;
        freeCamera.despawn();
        freeCamera = null;

        if (MC.player != null) {
            MC.player.input = playerInput;
        }

        playerInput = null;
        dummyPlayerInput = null;
    }

    private static void onDisabled() {
        if (rememberedF5 != null) {
            MC.options.setCameraType(rememberedF5);
        }
    }

    @ApiStatus.Internal
    public static void disable() {
        if (!isEnabled()) {
            return;
        }
        if (tripodEnabled) {
            onDisableTripod();
        } else if (freecamEnabled) {
            onDisableFreecam();
        }
        freecamEnabled = false;
        tripodEnabled = false;
        onDisabled();
    }

    private static void resetCamera(TripodSlot tripod) {
        if (tripodEnabled && activeTripod != TripodSlot.NONE && activeTripod == tripod && freeCamera != null) {
            moveToPlayer();
        } else {
            tripods.put(tripod, null);
        }

        if (ModConfig.get().shouldNotifyTripod()) {
            sendOverlayMessage(Component.translatable("freecam.msg.tripod.reset", tripod));
        }
    }

    //~ if >=1.21.11 ' Input' -> ' ClientInput'
    private static ClientInput updateDummyInput() {
        //? if >=1.21.11 {
        ClientInput input = new ClientInput();
        input.keyPresses = new Input(
            false,
            false,
            false,
            false,
            false,
            playerInput.keyPresses.shift(),
            false
        );
        //? } else {
        /*Input input = new Input();
        input.shiftKeyDown = playerInput.shiftKeyDown;
        *///? }
        return dummyPlayerInput = input;
    }

    /** Send a message to be shown over the action bar. */
    private static void sendOverlayMessage(Component message) {
        //~ if >=26.0 'displayClientMessage(message, true)' -> 'sendOverlayMessage(message)'
        Optional.ofNullable(MC.player).ifPresent(player -> player.sendOverlayMessage(message));
    }

    @ApiStatus.Experimental
    @ApiStatus.AvailableSince("1.2.3")
    public static void moveToEntity(@Nullable Entity entity) {
        if (freeCamera == null) {
            return;
        }
        if (entity == null) {
            moveToPlayer();
            return;
        }
        freeCamera.copyPosition(entity);
    }

    @ApiStatus.Experimental
    @ApiStatus.AvailableSince("1.2.3")
    public static void moveToPosition(@Nullable FreecamPosition position) {
        if (freeCamera == null) {
            return;
        }
        if (position == null) {
            moveToPlayer();
            return;
        }
        freeCamera.applyPosition(position);
    }

    @ApiStatus.Experimental
    @ApiStatus.AvailableSince("1.2.3")
    public static void moveToPlayer() {
        if (freeCamera == null) {
            return;
        }
        freeCamera.copyPosition(MC.player);
        freeCamera.applyPerspective(
                ModConfig.get().getInitialPerspective(),
                ModConfig.get().shouldCheckInitialCollision()
        );
    }

    @ApiStatus.AvailableSince("0.4.0")
    public static FreeCamera getFreeCamera() {
        return freeCamera;
    }

    @ApiStatus.AvailableSince("1.2.3")
    public static void disableNextTick() {
        disableNextTick = true;
    }

    @ApiStatus.AvailableSince("0.2.2")
    public static boolean isEnabled() {
        return freecamEnabled || tripodEnabled;
    }

    public static void toggleOutline() {
        if (!isEnabled()) {
            return;
        }
        outlineEnabled = !outlineEnabled;
    }

    public static boolean isOutlineEnabled() {
        return outlineEnabled;
    }

    @ApiStatus.Experimental
    @ApiStatus.AvailableSince("1.0.0")
    public static boolean isPlayerControlEnabled() {
        return playerControlEnabled;
    }

    /// Whether [ModConfig] has configured the current server as not allowed.
    @ApiStatus.Experimental
    @ApiStatus.AvailableSince("1.2.4")
    public static boolean isRestrictedOnServer() {
        ServerData server = MC.getCurrentServer();
        return server != null && !MC.hasSingleplayerServer() && ModConfig.get().isRestrictedOnServer(server.ip);
    }

    /// Whether the current [ServerPolicies] or [ModConfig] should prevent using Freecam.
    @ApiStatus.Experimental
    @ApiStatus.AvailableSince("1.6.0")
    public static boolean isRestricted() {
        return !ServerPolicies.get().allowFreecam() || isRestrictedOnServer();
    }
}
