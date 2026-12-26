package nerd.amara;

import nerd.amara.tiers.PlayerInfo;
import nerd.amara.tiers.Tierlist;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

public class Keybinds {
    private static KeyMapping change_gamemode;
    private static KeyMapping open_tier_screen;
    private static KeyMapping auto_detect_kit;

    public static void registerKeybinds() {
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.parse("francetierstagger"));

        change_gamemode = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.mod.change_gamemode",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                category
        ));
        open_tier_screen = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.mod.open_tier_screen",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                category
        ));
        auto_detect_kit = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.mod.auto_detect_kit",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_Y,
                category
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (auto_detect_kit.consumeClick()) {
                InventoryChecker.checkInventory(client, true);
            }

            while (change_gamemode.consumeClick()) {
                me.shedaniel.autoconfig.ConfigHolder<ModConfig> holder = me.shedaniel.autoconfig.AutoConfig.getConfigHolder(ModConfig.class);
                ModConfig config = holder.getConfig();
                config.selectNextGamemode();
                holder.save();
                if (client.player != null) {
                    client.player.displayClientMessage(Component.translatable("francetiers_tagger.message.gamemode_selected", Component.literal(config.activeGamemode().getDisplayName()).withStyle(s -> s.withColor(ChatFormatting.AQUA))), true);
                }
            }

            while (open_tier_screen.consumeClick()) {
                ClientLevel world = client.level;
                if (world != null && client.player != null) {
                    AbstractClientPlayer closestPlayer = null;
                    double closestDistance = 50.0 * 50.0;
                    for (AbstractClientPlayer player : world.players()) {
                        if (player == client.player) continue;
                        double distance = player.distanceToSqr(client.player);
                        if (distance < closestDistance) {
                            closestDistance = distance;
                            closestPlayer = player;
                        }
                    }
                    if (closestPlayer != null) {
                        String pseudo = closestPlayer.getName().getString();
                        Tierlist tierlist = ModConfig.activeTierlist();
                        RequestManager.fetchPlayerInfo(pseudo, tierlist, (PlayerInfo info) -> {
                            client.execute(() -> {
                                client.setScreen(new TierScreen(info, tierlist));
                            });
                        }, null);
                    }
                }
            }
        });
    }
}
