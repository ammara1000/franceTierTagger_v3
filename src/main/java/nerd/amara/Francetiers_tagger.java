package nerd.amara;

import me.shedaniel.autoconfig.AutoConfig;
import nerd.amara.tiers.PlayerInfo;
import nerd.amara.tiers.Tier;
import nerd.amara.tiers.Tierlist;
import net.fabricmc.api.ClientModInitializer;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class Francetiers_tagger implements ClientModInitializer {
	public static final String MOD_ID = "francetiers_tagger";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	public static String web_url = "https://francetiers.fr/search_playerV2.php?pseudo=";
	public static CopyOnWriteArrayList<Display.TextDisplay> TextDisplayList = new CopyOnWriteArrayList<>();
	public static ConcurrentHashMap<Display.TextDisplay, Component> OriginalTextMap = new ConcurrentHashMap<>();
	private static final int TIER_RETRY_INTERVAL_TICKS = 100;
	private static int ticksSinceTierRetry = 0;

	@Override
	public void onInitializeClient() {
		Keybinds.registerKeybinds();
		AutoConfig.register(ModConfig.class, me.shedaniel.autoconfig.serializer.GsonConfigSerializer::new);
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
			CommandManager.registerCommands(dispatcher);
		});

		UpdateChecker.checkAsync();

		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "update_notification"), (drawContext, deltaTracker) -> {
			if (Minecraft.getInstance().gui.screen() == null) {
				UpdateNotification.triggerPendingIfAny();
				UpdateNotification.render(drawContext, -1, -1);
			}
		});

		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			int btnW = UpdateNotification.getWidth();
			int btnX = scaledWidth - btnW - 8;
			Button updateBtn = Button.builder(Component.empty(), b -> {
				if (UpdateNotification.isVisible()) {
					UpdateNotification.openModrinth();
				}
			}).bounds(btnX, 8, btnW, UpdateNotification.HEIGHT).build();
			updateBtn.setAlpha(0f);
			Screens.getWidgets(screen).add(updateBtn);

			ScreenEvents.afterExtract(screen).register((scr, drawContext, mouseX, mouseY, delta) -> {
				int curW = UpdateNotification.getWidth();
				updateBtn.setX(UpdateNotification.getX());
				updateBtn.setY(UpdateNotification.getY());
				updateBtn.setWidth(curW);
				updateBtn.visible = UpdateNotification.isVisible();
				UpdateNotification.render(drawContext, mouseX, mouseY);
			});
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			TextDisplayList.clear();
			OriginalTextMap.clear();
			PlayerInfoCache.clear();
			TierSuffixCache.clear();
		});

		AutoConfig.getConfigHolder(ModConfig.class).registerSaveListener((manager, data) -> {
			refreshPlayerTags();
			return InteractionResult.SUCCESS;
		});

		ClientEntityEvents.ENTITY_LOAD.register(((entity, clientWorld) -> {
			if (entity instanceof Player player) {
				loadPlayerTier(player);
			} else if (entity instanceof Display.TextDisplay textDisplay) {
				Entity vehicle = textDisplay.getVehicle();
				if (vehicle instanceof Player player) {
					TextDisplayList.addIfAbsent(textDisplay);
					updateTextDisplay(textDisplay);
				}
			}
		}));

		ClientEntityEvents.ENTITY_UNLOAD.register((entity, clientWorld) -> {
			if (entity instanceof Display.TextDisplay textDisplay) {
				TextDisplayList.remove(textDisplay);
				OriginalTextMap.remove(textDisplay);
			}
		});

		ClientTickEvents.END_LEVEL_TICK.register(world -> {
			for (Display.TextDisplay textDisplay : TextDisplayList) {
				if (textDisplay.isRemoved()) {
					TextDisplayList.remove(textDisplay);
					OriginalTextMap.remove(textDisplay);
					continue;
				}
				if (!FontConstants.hasTierFont(textDisplay.getText())) {
					OriginalTextMap.put(textDisplay, textDisplay.getText());
					updateTextDisplay(textDisplay);
				}
			}

			if (++ticksSinceTierRetry >= TIER_RETRY_INTERVAL_TICKS) {
				ticksSinceTierRetry = 0;
				loadMissingTiers(world.players());
			}

			ModConfig config = AutoConfig.getConfigHolder(ModConfig.class).getConfig();
			if (!config.enabled || !config.showParticles) return;

			for (Player player : world.players()) {
				if (player.isInvisible()) continue;

				String pseudo = player.getName().getString();
				PlayerInfoCache.CachedEntry cached = PlayerInfoCache.get(config.tierlist.cacheKey(pseudo));
				if (cached != null && cached.result == PlayerInfoCache.Result.FOUND) {
					Tier tierObj = ShowedTier.getDisplayedTierObj(cached.info, config);
					if (tierObj != null && tierObj.tier != null) {
						if (tierObj.tier.equals("HT1") || tierObj.tier.equals("RHT1")) {
							if (Math.random() < 0.2) {
								world.addParticle(ParticleTypes.END_ROD, 
									player.getX() + (Math.random() - 0.5) * 1.5, 
									player.getY() + Math.random() * 2.0, 
									player.getZ() + (Math.random() - 0.5) * 1.5, 
									0.0D, 0.05D, 0.0D);
							}
						} else if (tierObj.tier.equals("LT1") || tierObj.tier.equals("RLT1")) {
							if (Math.random() < 0.1) {
								world.addParticle(ParticleTypes.ENCHANT, 
									player.getX() + (Math.random() - 0.5) * 1.2, 
									player.getY() + Math.random() * 2.0, 
									player.getZ() + (Math.random() - 0.5) * 1.2, 
									0.0D, 0.1D, 0.0D);
							}
						}
					}
				}
			}
		});

		LOGGER.info("france tiers tagger initialized");
	}

	private static void refreshPlayerTags() {
		TierSuffixCache.clear();
		for (Display.TextDisplay textDisplay : TextDisplayList) {
			Component original = resolveOriginalText(textDisplay.getText(), OriginalTextMap.get(textDisplay));
			if (original != null) {
				textDisplay.setText(original);
			}
		}
		if (Minecraft.getInstance().level != null) {
			for (Player player : Minecraft.getInstance().level.players()) {
				((TierModifier) player).setSuffix(null);
				loadPlayerTier(player);
			}
		}
	}

	private static void loadPlayerTier(Player player) {
		String pseudo = player.getName().getString();
		Tierlist tierlist = ModConfig.activeTierlist();
		RequestManager.fetchPlayerInfo(pseudo, tierlist,
				(PlayerInfo info) -> {
					if (tierlist != ModConfig.activeTierlist()) return;
					String suffix = ShowedTier.showed_tier(info);
					((TierModifier) player).setSuffix(suffix);
					TierSuffixCache.putSuffix(pseudo, suffix);
					for (Entity passenger : player.getPassengers()) {
						if (passenger instanceof Display.TextDisplay textDisplay) {
							TextDisplayList.addIfAbsent(textDisplay);
							updateTextDisplay(textDisplay);
						}
					}
				},
				(Http.Status status) -> {
					if (status == Http.Status.NOT_FOUND) {
						LOGGER.debug("{} n'est pas classé sur FranceTiers", pseudo);
					} else {
						LOGGER.warn("Impossible de récupérer le tier de {} ({})", pseudo, status);
					}
				});
	}

	private static void loadMissingTiers(Iterable<? extends Player> players) {
		Tierlist tierlist = ModConfig.activeTierlist();
		for (Player player : players) {
			if (((TierModifier) player).getSuffix() != null) continue;

			String pseudo = player.getName().getString();
			PlayerInfoCache.CachedEntry cached = PlayerInfoCache.get(tierlist.cacheKey(pseudo));
			boolean found = cached != null && cached.result == PlayerInfoCache.Result.FOUND;
			if (found || PlayerInfoCache.isExpired(tierlist.cacheKey(pseudo))) {
				loadPlayerTier(player);
			}
		}
	}

	public static void updateTextDisplay(Display.TextDisplay textDisplay) {
		if (textDisplay.isRemoved()) {
			TextDisplayList.remove(textDisplay);
			OriginalTextMap.remove(textDisplay);
			return;
		}
		Entity vehicle = textDisplay.getVehicle();
		if (vehicle instanceof Player player) {
			String pseudo = player.getName().getString();
			if (textDisplay.getText().getString().contains(pseudo)) {
				PlayerInfoCache.CachedEntry cached = PlayerInfoCache.get(ModConfig.activeTierlist().cacheKey(pseudo));
				if (cached != null && cached.result == PlayerInfoCache.Result.FOUND) {
					setTextInTextDisplay(cached.info, textDisplay, pseudo);
				}
			}
		}
	}

	public static Component setSuffixTextDisplay(Component original, String suffix, String pseudo){
		ModConfig config = AutoConfig.getConfigHolder(ModConfig.class).getConfig();
		if (!config.enabled || !config.showInNametag || suffix == null || suffix.isEmpty()) {
			return original;
		}

		Component suffixText = Component.literal(suffix).withStyle(s -> s.withColor(ChatFormatting.WHITE).withFont(FontConstants.getActiveFont(config)));

		if (config.tierPosition == ModConfig.TierPosition.LEFT) {
			return Component.empty().append(suffixText.copy()).append(Component.literal(" ")).append(original.copy());
		} else {
			return Component.empty().append(original.copy()).append(Component.literal(" ")).append(suffixText);
		}
	}

	static Component resolveOriginalText(Component current, Component stored) {
		return FontConstants.hasTierFont(current) ? stored : current;
	}

	public static void setTextInTextDisplay(PlayerInfo info, Display.TextDisplay textDisplay, String pseudo){
		Component original = resolveOriginalText(textDisplay.getText(), OriginalTextMap.get(textDisplay));
		if (original == null) {
			return;
		}
		OriginalTextMap.put(textDisplay, original);
		textDisplay.setText(setSuffixTextDisplay(original, ShowedTier.showed_tier(info), pseudo));
	}
}
