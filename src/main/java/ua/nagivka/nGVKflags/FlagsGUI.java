package ua.nagivka.nGVKflags;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class FlagsGUI implements InventoryHolder {

    private final Inventory inventory;
    private final Map<Integer, Flag> slotToFlag = new HashMap<>();
    private int resetSlot = -1;

    public FlagsGUI(NGVKflags plugin, Player player) {
        FileConfiguration config = plugin.getConfig();
        String title = ColorUtils.colorize(config.getString("gui.title", "Выбор флага"));
        int size = config.getInt("gui.size", 54);

        this.inventory = Bukkit.createInventory(this, size, title);
        String currentGlyph = plugin.getLuckPermsManager().getCurrentFlagChar(player);

        if (config.getBoolean("gui.filler.enabled", true)) {
            ConfigurationSection fillerSec = config.getConfigurationSection("gui.filler");
            String matName = fillerSec != null ? fillerSec.getString("material", "GRAY_STAINED_GLASS_PANE") : "GRAY_STAINED_GLASS_PANE";
            Material mat = Material.matchMaterial(matName);
            if (mat == null) mat = Material.GRAY_STAINED_GLASS_PANE;

            ItemStack filler = new ItemStack(mat);
            ItemMeta meta = filler.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(" ");
                filler.setItemMeta(meta);
            }

            for (int i = 0; i < size; i++) {
                inventory.setItem(i, filler);
            }
        }

        if (config.getBoolean("gui.reset-item.enabled", true)) {
            resetSlot = config.getInt("gui.reset-item.slot", 49);
            ConfigurationSection resetSec = config.getConfigurationSection("gui.reset-item");

            String matName = resetSec != null ? resetSec.getString("material", "BARRIER") : "BARRIER";
            Material mat = Material.matchMaterial(matName);
            if (mat == null) mat = Material.BARRIER;

            ItemStack resetItem = new ItemStack(mat);
            ItemMeta meta = resetItem.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(ColorUtils.colorize(config.getString("gui.reset-item.name", "&cСбросить")));
                List<String> lore = config.getStringList("gui.reset-item.lore");
                List<String> colorized = new ArrayList<>();
                for (String l : lore) colorized.add(ColorUtils.colorize(l));
                meta.setLore(colorized);
                resetItem.setItemMeta(meta);
            }

            inventory.setItem(resetSlot, resetItem);
        }

        for (Flag flag : plugin.getFlagsMap().values()) {
            boolean isSelected = !currentGlyph.isEmpty() && flag.getFormattedChar().equalsIgnoreCase(currentGlyph);

            ItemStack item = null;
            if (flag.getOraxenId() != null && !flag.getOraxenId().isEmpty()) {
                item = getOraxenItem(flag.getOraxenId());
            }

            if (item == null) {
                item = new ItemStack(flag.getMaterial());
            }

            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(ColorUtils.colorize(flag.getName()));

                if (flag.getCustomModelData() > 0) {
                    meta.setCustomModelData(flag.getCustomModelData());
                }

                List<String> lore = new ArrayList<>();
                for (String line : flag.getLore()) {
                    lore.add(ColorUtils.colorize(line.replace("%char%", flag.getFormattedChar())));
                }

                if (isSelected) {
                    lore.add("");
                    lore.add(ColorUtils.colorize(config.getString("gui.selected-lore-line", "&a✔ Выбран данный флаг")));
                    meta.addEnchant(Enchantment.UNBREAKING, 1, true);
                    meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
                }

                meta.setLore(lore);
                item.setItemMeta(meta);
            }

            inventory.setItem(flag.getSlot(), item);
            slotToFlag.put(flag.getSlot(), flag);
        }
    }

    private ItemStack getOraxenItem(String id) {
        if (!Bukkit.getPluginManager().isPluginEnabled("Oraxen")) return null;
        try {
            Class<?> clazz;
            try {
                clazz = Class.forName("io.thierr3y.oraxen.api.OraxenItems");
            } catch (ClassNotFoundException e) {
                clazz = Class.forName("com.oraxen.api.OraxenItems");
            }
            Object builder = clazz.getMethod("getItemById", String.class).invoke(null, id);
            if (builder != null) {
                return (ItemStack) builder.getClass().getMethod("build").invoke(builder);
            }
        } catch (Exception ignored) {}
        return null;
    }

    public Flag getFlagAtSlot(int slot) { return slotToFlag.get(slot); }
    public int getResetSlot() { return resetSlot; }

    @Override
    public Inventory getInventory() { return inventory; }
}