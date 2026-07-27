package ua.nagivka.nGVKflags;

import org.bukkit.Material;

import java.util.List;

public class Flag {

    private final String key;
    private final int slot;
    private final String rawChar;
    private final String formattedChar;
    private final Material material;
    private final String name;
    private final List<String> lore;
    private final String oraxenId;
    private final int customModelData;

    public Flag(String key, int slot, String rawChar, Material material, String name, List<String> lore, String oraxenId, int customModelData) {
        this.key = key;
        this.slot = slot;
        this.rawChar = rawChar;
        this.formattedChar = ColorUtils.formatGlyph(rawChar);
        this.material = material != null ? material : Material.PAPER;
        this.name = name;
        this.lore = lore;
        this.oraxenId = oraxenId;
        this.customModelData = customModelData;
    }

    public String getKey() { return key; }
    public int getSlot() { return slot; }
    public String getRawChar() { return rawChar; }
    public String getFormattedChar() { return formattedChar; }
    public Material getMaterial() { return material; }
    public String getName() { return name; }
    public List<String> getLore() { return lore; }
    public String getOraxenId() { return oraxenId; }
    public int getCustomModelData() { return customModelData; }
}