package com.aiminer.ai;

import org.bukkit.Material;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class OreIdentifier {
    
    private final Set<Material> oreTypes;
    private final Map<Material, OreCategory> oreCategories;
    private final Map<Material, Double> miningDifficulty;
    
    public OreIdentifier() {
        this.oreTypes = initializeOreTypes();
        this.oreCategories = initializeOreCategories();
        this.miningDifficulty = initializeMiningDifficulty();
    }
    
    private Set<Material> initializeOreTypes() {
        Set<Material> ores = new HashSet<>();
        
        ores.add(Material.COAL_ORE);
        ores.add(Material.DEEPSLATE_COAL_ORE);
        ores.add(Material.IRON_ORE);
        ores.add(Material.DEEPSLATE_IRON_ORE);
        ores.add(Material.COPPER_ORE);
        ores.add(Material.DEEPSLATE_COPPER_ORE);
        ores.add(Material.GOLD_ORE);
        ores.add(Material.DEEPSLATE_GOLD_ORE);
        ores.add(Material.LAPIS_ORE);
        ores.add(Material.DEEPSLATE_LAPIS_ORE);
        ores.add(Material.REDSTONE_ORE);
        ores.add(Material.DEEPSLATE_REDSTONE_ORE);
        ores.add(Material.DIAMOND_ORE);
        ores.add(Material.DEEPSLATE_DIAMOND_ORE);
        ores.add(Material.EMERALD_ORE);
        ores.add(Material.DEEPSLATE_EMERALD_ORE);
        ores.add(Material.NETHER_GOLD_ORE);
        ores.add(Material.NETHER_QUARTZ_ORE);
        ores.add(Material.ANCIENT_DEBRIS);
        
        return ores;
    }
    
    private Map<Material, OreCategory> initializeOreCategories() {
        Map<Material, OreCategory> categories = new HashMap<>();
        
        for (Material ore : oreTypes) {
            if (ore.name().contains("DIAMOND")) {
                categories.put(ore, OreCategory.PRECIOUS);
            } else if (ore.name().contains("EMERALD")) {
                categories.put(ore, OreCategory.PRECIOUS);
            } else if (ore.name().contains("GOLD") || ore.name().contains("ANCIENT_DEBRIS")) {
                categories.put(ore, OreCategory.VALUABLE);
            } else if (ore.name().contains("LAPIS") || ore.name().contains("REDSTONE")) {
                categories.put(ore, OreCategory.USEFUL);
            } else if (ore.name().contains("IRON") || ore.name().contains("COPPER")) {
                categories.put(ore, OreCategory.COMMON);
            } else {
                categories.put(ore, OreCategory.BASIC);
            }
        }
        
        return categories;
    }
    
    private Map<Material, Double> initializeMiningDifficulty() {
        Map<Material, Double> difficulty = new HashMap<>();
        
        for (Material ore : oreTypes) {
            if (ore.name().startsWith("DEEPSLATE_")) {
                difficulty.put(ore, 1.5);
            } else if (ore == Material.ANCIENT_DEBRIS) {
                difficulty.put(ore, 2.0);
            } else {
                difficulty.put(ore, 1.0);
            }
        }
        
        return difficulty;
    }
    
    public boolean isOre(Material material) {
        return oreTypes.contains(material);
    }
    
    public OreCategory getCategory(Material material) {
        return oreCategories.getOrDefault(material, OreCategory.UNKNOWN);
    }
    
    public double getMiningDifficulty(Material material) {
        return miningDifficulty.getOrDefault(material, 1.0);
    }
    
    public int getOreValue(Material material) {
        OreCategory category = getCategory(material);
        switch (category) {
            case PRECIOUS:
                return 100;
            case VALUABLE:
                return 70;
            case USEFUL:
                return 50;
            case COMMON:
                return 30;
            case BASIC:
                return 10;
            default:
                return 0;
        }
    }
    
    public Material getPreferredTool(Material ore) {
        if (ore.name().contains("DIAMOND") || ore.name().contains("EMERALD") || 
            ore.name().contains("GOLD") || ore == Material.ANCIENT_DEBRIS) {
            return Material.DIAMOND_PICKAXE;
        } else if (ore.name().contains("IRON") || ore.name().contains("LAPIS") || 
                   ore.name().contains("REDSTONE") || ore.name().contains("COPPER")) {
            return Material.IRON_PICKAXE;
        } else {
            return Material.STONE_PICKAXE;
        }
    }
    
    public boolean requiresSilkTouch(Material ore) {
        return ore == Material.LAPIS_ORE || ore == Material.DEEPSLATE_LAPIS_ORE ||
               ore == Material.REDSTONE_ORE || ore == Material.DEEPSLATE_REDSTONE_ORE;
    }
    
    public enum OreCategory {
        PRECIOUS,
        VALUABLE,
        USEFUL,
        COMMON,
        BASIC,
        UNKNOWN
    }
}