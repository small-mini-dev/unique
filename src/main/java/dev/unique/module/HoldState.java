package dev.unique.module;

/** A held key temporarily overrides, then restores, the module's manually selected state. */
final class HoldState {
    private boolean held, baseline;
    boolean hold(boolean enabled) {if(!held){baseline=enabled;held=true;}return true;}
    boolean release(boolean enabled) {if(!held)return enabled;held=false;return baseline;}
}
