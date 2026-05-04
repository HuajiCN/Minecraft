package com.aiminer.safety;

import com.aiminer.ai.AIDecisionEngine.Danger;
import com.aiminer.ai.AIDecisionEngine.Danger.DangerType;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Monster;

import java.util.ArrayList;
import java.util.List;

public class DangerDetector {
    
    private static final int SCAN_RADIUS = 8;
    private static final int LAVA_PRIORITY = 10;
    private static final int MONSTER_PRIORITY = 8;
    private static final int VOID_PRIORITY = 12;
    private static final int FIRE_PRIORITY = 6;
    private static final int DROWNING_PRIORITY = 4;
    
    public List<Danger> detectDangers(Location location) {
        List<Danger> dangers = new ArrayList<>();
        
        dangers.addAll(detectLava(location));
        dangers.addAll(detectMonsters(location));
        dangers.addAll(detectVoid(location));
        dangers.addAll(detectFire(location));
        dangers.addAll(detectDrowning(location));
        
        return dangers;
    }
    
    private List<Danger> detectLava(Location location) {
        List<Danger> dangers = new ArrayList<>();
        
        for (int x = -SCAN_RADIUS; x <= SCAN_RADIUS; x++) {
            for (int y = -SCAN_RADIUS; y <= SCAN_RADIUS; y++) {
                for (int z = -SCAN_RADIUS; z <= SCAN_RADIUS; z++) {
                    Block block = location.clone().add(x, y, z).getBlock();
                    if (block.getType() == Material.LAVA) {
                        double distance = Math.sqrt(x * x + y * y + z * z);
                        int priority = (int) (LAVA_PRIORITY * (1 - distance / (SCAN_RADIUS * 2)));
                        dangers.add(new Danger(block.getLocation(), DangerType.LAVA, 
                                Math.max(priority, 1)));
                    }
                }
            }
        }
        
        return dangers;
    }
    
    private List<Danger> detectMonsters(Location location) {
        List<Danger> dangers = new ArrayList<>();
        
        if (location.getWorld() == null) {
            return dangers;
        }
        
        for (Entity entity : location.getWorld().getNearbyEntities(location, SCAN_RADIUS, SCAN_RADIUS, SCAN_RADIUS)) {
            if (entity instanceof Monster) {
                double distance = entity.getLocation().distance(location);
                int priority = (int) (MONSTER_PRIORITY * (1 - distance / (SCAN_RADIUS * 2)));
                dangers.add(new Danger(entity.getLocation(), DangerType.MONSTER, 
                        Math.max(priority, 1)));
            }
        }
        
        return dangers;
    }
    
    private List<Danger> detectVoid(Location location) {
        List<Danger> dangers = new ArrayList<>();
        
        if (location.getWorld() == null) {
            return dangers;
        }
        
        int voidY = location.getWorld().getMinHeight() + 5;
        if (location.getY() < voidY) {
            int priority = (int) (VOID_PRIORITY * (1 - (location.getY() - location.getWorld().getMinHeight()) / 
                    (voidY - location.getWorld().getMinHeight())));
            dangers.add(new Danger(location, DangerType.VOID, Math.max(priority, 1)));
        }
        
        return dangers;
    }
    
    private List<Danger> detectFire(Location location) {
        List<Danger> dangers = new ArrayList<>();
        
        for (int x = -SCAN_RADIUS; x <= SCAN_RADIUS; x++) {
            for (int y = -SCAN_RADIUS; y <= SCAN_RADIUS; y++) {
                for (int z = -SCAN_RADIUS; z <= SCAN_RADIUS; z++) {
                    Block block = location.clone().add(x, y, z).getBlock();
                    Material type = block.getType();
                    
                    if (type == Material.FIRE || type == Material.SOUL_FIRE) {
                        double distance = Math.sqrt(x * x + y * y + z * z);
                        int priority = (int) (FIRE_PRIORITY * (1 - distance / (SCAN_RADIUS * 2)));
                        dangers.add(new Danger(block.getLocation(), DangerType.FIRE, 
                                Math.max(priority, 1)));
                    }
                }
            }
        }
        
        return dangers;
    }
    
    private List<Danger> detectDrowning(Location location) {
        List<Danger> dangers = new ArrayList<>();
        
        if (location.getWorld() == null) {
            return dangers;
        }
        
        Block headBlock = location.clone().add(0, 1, 0).getBlock();
        if (headBlock.getType() == Material.WATER) {
            int waterCount = 0;
            for (int x = -1; x <= 1; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {
                        Block block = location.clone().add(x, y, z).getBlock();
                        if (block.getType() == Material.WATER) {
                            waterCount++;
                        }
                    }
                }
            }
            
            if (waterCount > 10) {
                dangers.add(new Danger(location, DangerType.DROWNING, DROWNING_PRIORITY));
            }
        }
        
        return dangers;
    }
    
    public boolean isLocationSafe(Location location) {
        return detectDangers(location).isEmpty();
    }
    
    public Danger getNearestDanger(Location location) {
        List<Danger> dangers = detectDangers(location);
        
        if (dangers.isEmpty()) {
            return null;
        }
        
        return dangers.stream()
                .min((d1, d2) -> {
                    double dist1 = d1.getLocation().distance(location);
                    double dist2 = d2.getLocation().distance(location);
                    return Double.compare(dist1, dist2);
                })
                .orElse(dangers.get(0));
    }
    
    public Danger getHighestPriorityDanger(Location location) {
        List<Danger> dangers = detectDangers(location);
        
        if (dangers.isEmpty()) {
            return null;
        }
        
        return dangers.stream()
                .max((d1, d2) -> Integer.compare(d1.getPriority(), d2.getPriority()))
                .orElse(dangers.get(0));
    }
}