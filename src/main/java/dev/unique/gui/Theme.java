package dev.unique.gui;

/** Accent themes share the established glass material, spacing and typography. */
public enum Theme {
    ORIGINAL("Original",0xFFFF8F4A), MINT("Mint",0xFF76DCC0), LILAC("Lilac",0xFFC1A6F5),
    OCEAN("Ocean",0xFF58A6FF), ROSE("Rose",0xFFFF6B8B), AMBER("Amber",0xFFF5B942);
    public final String label;
    public final int accent;
    Theme(String label,int accent){this.label=label;this.accent=accent;}
    public static Theme named(String label){for(var theme:values())if(theme.label.equals(label))return theme;return ORIGINAL;}
    public void apply(){applyAccent(accent);}
    public static void applyAccent(int accent){Palette.LAVA=accent;Palette.LAVA_SOFT=(accent&0xFFFFFF)|0x29000000;Palette.FOCUS=accent;Palette.SELECTION=(accent&0xFFFFFF)|0x60000000;}
}
