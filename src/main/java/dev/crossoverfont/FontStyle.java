
package dev.crossoverfont;

public enum FontStyle {
    VANILLA("Vanilla"),
    RANKED("Ranked"),
    ROYAL("Royal"),
    INFERNO("Inferno"),
    FROSTBITE("Frostbite"),
    RUNIC("Runic"),
    CYBER("Cyber"),
    GOTHIC("Gothic");

    private final String displayName;

    FontStyle(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static FontStyle fromName(String name) {
        if (name == null) {
            return VANILLA;
        }

        for (FontStyle style : values()) {
            if (style.displayName.equalsIgnoreCase(name)) {
                return style;
            }
        }

        return VANILLA;
    }
}
