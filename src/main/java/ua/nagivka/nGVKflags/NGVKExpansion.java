package ua.nagivka.nGVKflags;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class NGVKExpansion extends PlaceholderExpansion {

    private final NGVKflags plugin;

    public NGVKExpansion(NGVKflags plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() { return "ngvkflags"; }

    @Override
    public @NotNull String getAuthor() { return "Nagivka"; }

    @Override
    public @NotNull String getVersion() { return "1.5"; }

    @Override
    public boolean persist() { return true; }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) return "";

        if (params.equalsIgnoreCase("current_char")) {
            if (player.isOnline()) {
                return plugin.getLuckPermsManager().getCurrentFlagChar((Player) player);
            }
            return "";
        }

        if (params.equalsIgnoreCase("current_name")) {
            if (player.isOnline()) {
                String currentChar = plugin.getLuckPermsManager().getCurrentFlagChar((Player) player);
                for (Flag flag : plugin.getFlagsMap().values()) {
                    if (flag.getFormattedChar().equalsIgnoreCase(currentChar)) {
                        return flag.getName();
                    }
                }
            }
            return "Нет";
        }

        if (params.equalsIgnoreCase("total_flags")) {
            return String.valueOf(plugin.getFlagsMap().size());
        }

        return null;
    }
}