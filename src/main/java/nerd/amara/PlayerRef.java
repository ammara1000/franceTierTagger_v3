package nerd.amara;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

public record PlayerRef(String pseudo, UUID uuid) {

    public static PlayerRef of(Player player) {
        return new PlayerRef(player.getName().getString(), player.getUUID());
    }

    public static PlayerRef resolve(String pseudo) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection != null) {
            for (PlayerInfo entry : connection.getOnlinePlayers()) {
                String name = entry.getProfile().name();
                if (name != null && name.equalsIgnoreCase(pseudo)) {
                    return new PlayerRef(name, entry.getProfile().id());
                }
            }
        }
        return new PlayerRef(pseudo, null);
    }
}
