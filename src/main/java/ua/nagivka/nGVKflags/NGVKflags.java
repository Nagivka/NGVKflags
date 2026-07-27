package ua.nagivka.nGVKflags;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class NGVKflags extends JavaPlugin implements Listener, CommandExecutor, TabCompleter {

    private LuckPermsManager luckPermsManager;
    private final Map<String, Flag> flagsMap = new LinkedHashMap<>();
    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();
    private File statsFile;
    private YamlConfiguration statsConfig;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadFlagsFromConfig();
        setupStatsFile();

        int priority = getConfig().getInt("settings.suffix-priority", 100);
        this.luckPermsManager = new LuckPermsManager(priority);

        getServer().getPluginManager().registerEvents(this, this);

        if (getCommand("flags") != null) {
            getCommand("flags").setExecutor(this);
            getCommand("flags").setTabCompleter(this);
        }

        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new NGVKExpansion(this).register();
        }

        getLogger().info("NGVKflags v1.5 загружен!");
    }

    @Override
    public void onDisable() {
        cooldowns.clear();
        flagsMap.clear();
    }

    public void loadFlagsFromConfig() {
        flagsMap.clear();
        ConfigurationSection sec = getConfig().getConfigurationSection("flags");
        if (sec == null) return;

        for (String key : sec.getKeys(false)) {
            ConfigurationSection flagSec = sec.getConfigurationSection(key);
            if (flagSec == null) continue;

            int slot = flagSec.getInt("slot");
            String rawChar = flagSec.getString("char", "");
            Material mat = Material.matchMaterial(flagSec.getString("material", "PAPER"));
            String name = flagSec.getString("name", key);
            List<String> lore = flagSec.getStringList("lore");
            String oraxenId = flagSec.getString("oraxen", "");
            int cmd = flagSec.getInt("custom-model-data", 0);

            Flag flag = new Flag(key, slot, rawChar, mat, name, lore, oraxenId, cmd);
            flagsMap.put(key.toLowerCase(), flag);
        }
    }

    private void setupStatsFile() {
        statsFile = new File(getDataFolder(), "stats.yml");
        if (!statsFile.exists()) {
            try {
                statsFile.createNewFile();
            } catch (IOException e) {
                getLogger().severe("Ошибка при создании stats.yml");
            }
        }
        statsConfig = YamlConfiguration.loadConfiguration(statsFile);
    }

    public void incrementFlagStat(String flagKey) {
        Bukkit.getScheduler().runTaskAsynchronously(this, () -> {
            synchronized (statsFile) {
                int current = statsConfig.getInt("stats." + flagKey, 0);
                statsConfig.set("stats." + flagKey, current + 1);
                try {
                    statsConfig.save(statsFile);
                } catch (IOException ignored) {}
            }
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cooldowns.remove(event.getPlayer().getUniqueId());
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0) {
            String sub = args[0].toLowerCase();

            if (sub.equals("reload")) {
                if (!sender.hasPermission("ngvkflags.admin")) {
                    sender.sendMessage(ColorUtils.colorize(getConfig().getString("messages.no-permission")));
                    return true;
                }
                reloadConfig();
                loadFlagsFromConfig();
                setupStatsFile();
                int priority = getConfig().getInt("settings.suffix-priority", 100);
                this.luckPermsManager = new LuckPermsManager(priority);
                sender.sendMessage(ColorUtils.colorize(getConfig().getString("messages.reload")));
                return true;
            }

            if (sub.equals("stats")) {
                if (!sender.hasPermission("ngvkflags.admin")) {
                    sender.sendMessage(ColorUtils.colorize(getConfig().getString("messages.no-permission")));
                    return true;
                }
                sender.sendMessage(ColorUtils.colorize("&d★ &lСтатистика выбора флагов:"));
                ConfigurationSection sec = statsConfig.getConfigurationSection("stats");
                if (sec != null && !sec.getKeys(false).isEmpty()) {
                    for (String key : sec.getKeys(false)) {
                        sender.sendMessage(ColorUtils.colorize(" &8• &f" + key + ": &a" + sec.getInt(key) + " раз(а)"));
                    }
                } else {
                    sender.sendMessage(ColorUtils.colorize(" &7Статистика пуста."));
                }
                return true;
            }

            if (sub.equals("set")) {
                if (!sender.hasPermission("ngvkflags.admin")) {
                    sender.sendMessage(ColorUtils.colorize(getConfig().getString("messages.no-permission")));
                    return true;
                }
                if (args.length < 3) {
                    sender.sendMessage(ColorUtils.colorize("&cИспользование: /flags set <игрок> <flag_id>"));
                    return true;
                }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(ColorUtils.colorize(getConfig().getString("messages.player-not-found")));
                    return true;
                }
                Flag flag = flagsMap.get(args[2].toLowerCase());
                if (flag == null) {
                    sender.sendMessage(ColorUtils.colorize(getConfig().getString("messages.flag-not-found")));
                    return true;
                }

                luckPermsManager.setFlagSuffix(target, flag.getFormattedChar());
                incrementFlagStat(flag.getKey());

                sender.sendMessage(ColorUtils.colorize(getConfig().getString("messages.flag-set-admin")
                        .replace("%player%", target.getName())
                        .replace("%flag%", flag.getKey())));

                sendNotification(target, flag.getFormattedChar(), true);
                return true;
            }

            if (sub.equals("remove")) {
                if (!sender.hasPermission("ngvkflags.admin")) {
                    sender.sendMessage(ColorUtils.colorize(getConfig().getString("messages.no-permission")));
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage(ColorUtils.colorize("&cИспользование: /flags remove <игрок>"));
                    return true;
                }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(ColorUtils.colorize(getConfig().getString("messages.player-not-found")));
                    return true;
                }

                luckPermsManager.removeFlagSuffix(target);
                sender.sendMessage(ColorUtils.colorize(getConfig().getString("messages.flag-removed-admin")
                        .replace("%player%", target.getName())));

                sendNotification(target, "", false);
                return true;
            }
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage("Только для игроков.");
            return true;
        }

        if (!player.hasPermission("ngvkflags.use")) {
            player.sendMessage(ColorUtils.colorize(getConfig().getString("messages.no-permission")));
            return true;
        }

        FlagsGUI gui = new FlagsGUI(this, player);
        player.openInventory(gui.getInventory());
        playSound(player, "sounds.gui-open");
        return true;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof FlagsGUI gui)) return;

        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;

        int slot = event.getRawSlot();

        long now = System.currentTimeMillis();
        int cooldownSec = getConfig().getInt("settings.cooldown-seconds", 3);
        if (cooldowns.containsKey(player.getUniqueId())) {
            long lastUse = cooldowns.get(player.getUniqueId());
            long diff = (now - lastUse) / 1000;
            if (diff < cooldownSec) {
                long remaining = cooldownSec - diff;
                player.sendMessage(ColorUtils.colorize(getConfig().getString("messages.cooldown")
                        .replace("%seconds%", String.valueOf(remaining))));
                playSound(player, "sounds.error");
                return;
            }
        }

        if (slot == gui.getResetSlot()) {
            luckPermsManager.removeFlagSuffix(player);
            cooldowns.put(player.getUniqueId(), now);

            sendNotification(player, "", false);
            playSound(player, "sounds.flag-reset");
            player.closeInventory();
            return;
        }

        Flag flag = gui.getFlagAtSlot(slot);
        if (flag != null) {
            luckPermsManager.setFlagSuffix(player, flag.getFormattedChar());
            cooldowns.put(player.getUniqueId(), now);
            incrementFlagStat(flag.getKey());

            sendNotification(player, flag.getFormattedChar(), true);
            playSound(player, "sounds.flag-select");
            player.closeInventory();
        }
    }

    private void sendNotification(Player player, String glyph, boolean isSet) {
        if (isSet) {
            String formattedGlyph = ColorUtils.formatGlyph(glyph);
            String msg = getConfig().getString("messages.flag-set", "");
            player.sendMessage(ColorUtils.colorize(msg.replace("%char%", formattedGlyph)));

            if (getConfig().getBoolean("actionbar.enabled", true)) {
                String bar = getConfig().getString("actionbar.flag-set", "");
                player.sendActionBar(ColorUtils.colorize(bar.replace("%char%", formattedGlyph)));
            }
        } else {
            String msg = getConfig().getString("messages.flag-removed", "");
            player.sendMessage(ColorUtils.colorize(msg));

            if (getConfig().getBoolean("actionbar.enabled", true)) {
                String bar = getConfig().getString("actionbar.flag-removed", "");
                player.sendActionBar(ColorUtils.colorize(bar));
            }
        }
    }

    private void playSound(Player player, String soundPath) {
        if (!getConfig().getBoolean("sounds.enabled", true)) return;
        String soundName = getConfig().getString(soundPath, "");
        if (soundName.isEmpty()) return;

        try {
            Sound sound = Sound.valueOf(soundName);
            player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
        } catch (IllegalArgumentException ignored) {}
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1 && sender.hasPermission("ngvkflags.admin")) {
            return filter(Arrays.asList("reload", "stats", "set", "remove"), args[0]);
        }

        if (!sender.hasPermission("ngvkflags.admin")) return Collections.emptyList();

        if (args.length == 2 && (args[0].equalsIgnoreCase("set") || args[0].equalsIgnoreCase("remove"))) {
            return null;
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("set")) {
            return filter(new ArrayList<>(flagsMap.keySet()), args[2]);
        }

        return Collections.emptyList();
    }

    private List<String> filter(List<String> list, String input) {
        List<String> result = new ArrayList<>();
        for (String str : list) {
            if (str.toLowerCase().startsWith(input.toLowerCase())) {
                result.add(str);
            }
        }
        return result;
    }

    public LuckPermsManager getLuckPermsManager() { return luckPermsManager; }
    public Map<String, Flag> getFlagsMap() { return flagsMap; }
}