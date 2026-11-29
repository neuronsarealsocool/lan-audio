package io.github.neuronsarealsocool.lanaudio;

/** Android 15+ prohibits starting our mediaPlayback service from a boot receiver. */
public final class BootPolicy {
    private BootPolicy() { }
    public static boolean supported(int sdk) { return sdk>=23 && sdk<35; }
    public static boolean shouldStart(boolean enabled,int sdk,int currentBoot,int lastStartedBoot) {
        return enabled && supported(sdk)
            && (currentBoot<0 || lastStartedBoot<0 || currentBoot!=lastStartedBoot);
    }
}
