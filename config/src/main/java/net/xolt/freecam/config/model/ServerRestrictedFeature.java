package net.xolt.freecam.config.model;

/** A feature enabled in the local config that the current server's policy blocks. */
public enum ServerRestrictedFeature {
    IGNORING_COLLISION("ignoringCollision"),
    FULL_BRIGHTNESS("fullBrightness"),
    CAMERA_INTERACTIONS("cameraInteractions");

    private final String key;

    ServerRestrictedFeature(String key) {
        this.key = "freecam.msg.restricted.feature." + key;
    }

    public String translationKey() {
        return key;
    }
}
