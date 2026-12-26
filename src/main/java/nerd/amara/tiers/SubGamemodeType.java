package nerd.amara.tiers;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

public enum SubGamemodeType implements Gamemode {
    ALL("All", "", ""),
    OGV("OGV", "\uEB00", "\uF00A"),
    TRIDENT("Trident", "\uEB01", "\uF00B"),
    DIAMOND_VANILLA("DiamondVanilla", "\uEB02", "\uF001"),
    SPEED("Speed", "\uEB03", "\uF004"),
    BED("Bed", "\uEB04", "\uF009"),
    BOW("Bow", "\uEB05", "\uF008"),
    ELYTRA("Elytra", "\uEB06", "\uF003"),
    SPEAR_MACE("SpearMace", "\uEB07", "\uF00C"),
    CART("Cart", "\uEB08", "\uF000"),
    CREEPER("Creeper", "\uEB09", "\uF005"),
    MANHUNT("Manhunt", "\uEB0A", "\uF006"),
    SHIELDLESS("Shieldless", "\uEB0B", "\uF00D"),
    DEBUFF("Debuff", "\uEB0C", "\uF002"),
    MOD_OFF("Mod Off", "", "");

    private static final Identifier ICON_FONT_ID = Identifier.fromNamespaceAndPath("frtl", "gamemodes/subtiers");

    private final String displayName;
    private final String badgeChar;
    private final String iconChar;

    SubGamemodeType(String displayName, String badgeChar, String iconChar) {
        this.displayName = displayName;
        this.badgeChar = badgeChar;
        this.iconChar = iconChar;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public Tierlist getTierlist() {
        return Tierlist.SUB_FRANCETIERS;
    }

    @Override
    public String getGamemodeChar(int level) {
        return badgeChar;
    }

    @Override
    public Component getIconText(boolean old) {
        if (iconChar.isEmpty()) {
            return Component.empty();
        }
        return Component.literal(iconChar).setStyle(Style.EMPTY.withFont(new FontDescription.Resource(ICON_FONT_ID)).withColor(0xFFFFFFFF));
    }

    @Override
    public boolean isAll() {
        return this == ALL;
    }

    @Override
    public boolean isOff() {
        return this == MOD_OFF;
    }

    static SubGamemodeType find(String name) {
        for (SubGamemodeType type : values()) {
            if (!type.badgeChar.isEmpty() && type.displayName.equalsIgnoreCase(name)) {
                return type;
            }
        }
        return null;
    }
}
