package nerd.amara;

import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.autoconfig.annotation.ConfigEntry;
import nerd.amara.tiers.Gamemode;
import nerd.amara.tiers.GamemodeType;
import nerd.amara.tiers.SubGamemodeType;
import nerd.amara.tiers.Tierlist;

@Config(name = "francetiers_tagger")
public class ModConfig implements ConfigData {
    
    @ConfigEntry.Category("general")
    public boolean enabled = true;

    @ConfigEntry.Category("general")
    public boolean checkForUpdates = true;

    @ConfigEntry.Category("general")
    @ConfigEntry.Gui.EnumHandler(option = ConfigEntry.Gui.EnumHandler.EnumDisplayOption.BUTTON)
    public Tierlist tierlist = Tierlist.FRANCETIERS;

    @ConfigEntry.Category("general")
    @ConfigEntry.Gui.EnumHandler(option = ConfigEntry.Gui.EnumHandler.EnumDisplayOption.BUTTON)
    public GamemodeType gamemode = GamemodeType.ALL;

    @ConfigEntry.Category("general")
    @ConfigEntry.Gui.EnumHandler(option = ConfigEntry.Gui.EnumHandler.EnumDisplayOption.BUTTON)
    public SubGamemodeType subGamemode = SubGamemodeType.ALL;

    @ConfigEntry.Category("display")
    public boolean showInNametag = true;

    @ConfigEntry.Category("display")
    public boolean showInTabList = true;

    @ConfigEntry.Category("display")
    public boolean showKitIcon = true;

    @ConfigEntry.Category("display")
    public boolean showParticles = true;

    @ConfigEntry.Category("display")
    public boolean smallIcons = false;

    @ConfigEntry.Category("display")
    public boolean oldIcons = false;

    @ConfigEntry.Category("display")
    @ConfigEntry.Gui.EnumHandler(option = ConfigEntry.Gui.EnumHandler.EnumDisplayOption.BUTTON)
    public TierPosition tierPosition = TierPosition.RIGHT;

    public enum TierPosition {
        LEFT("Left"),
        RIGHT("Right");

        private final String displayName;

        TierPosition(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public Gamemode activeGamemode() {
        return tierlist == Tierlist.SUB_FRANCETIERS ? subGamemode : gamemode;
    }

    public void selectGamemode(Gamemode selected) {
        tierlist = selected.getTierlist();
        if (selected instanceof SubGamemodeType sub) {
            subGamemode = sub;
        } else if (selected instanceof GamemodeType main) {
            gamemode = main;
        }
    }

    public void selectNextGamemode() {
        Gamemode[] values = tierlist == Tierlist.SUB_FRANCETIERS ? SubGamemodeType.values() : GamemodeType.values();
        selectGamemode(values[(((Enum<?>) activeGamemode()).ordinal() + 1) % values.length]);
    }

    public static Tierlist activeTierlist() {
        return AutoConfig.getConfigHolder(ModConfig.class).getConfig().tierlist;
    }

    @Override
    public void validatePostLoad() {
        if (tierlist == null) {
            tierlist = Tierlist.FRANCETIERS;
        }
        if (subGamemode == null) {
            subGamemode = SubGamemodeType.ALL;
        }
        if (gamemode == null) {
            gamemode = GamemodeType.ALL;
        }
        if (tierPosition == null) {
            tierPosition = TierPosition.RIGHT;
        }
    }
}
