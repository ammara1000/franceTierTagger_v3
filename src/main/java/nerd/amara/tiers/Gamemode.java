package nerd.amara.tiers;

import net.minecraft.network.chat.Component;

public interface Gamemode {
    String getDisplayName();

    Tierlist getTierlist();

    String getGamemodeChar(int level);

    Component getIconText(boolean old);

    boolean isAll();

    boolean isOff();

    static Gamemode fromName(String name) {
        SubGamemodeType sub = SubGamemodeType.find(name);
        return sub != null ? sub : GamemodeType.fromName(name);
    }
}
