package com.aiminer.ai;

import com.aiminer.mining.MiningRobot;
import com.aiminer.pathfinding.PathFinder;
import com.aiminer.safety.DangerDetector;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;

import java.util.*;

public class AIDecisionEngine {
    
    private final OreIdentifier oreIdentifier;
    private final PathFinder pathFinder;
    private final DangerDetector dangerDetector;
    private final Map<Material, Integer> oreValues;
    
    public AIDecisionEngine() {
        this.oreIdentifier = new OreIdentifier();
        this.pathFinder = new PathFinder();
        this.dangerDetector = new DangerDetector();
        this.oreValues = initializeOreValues();
    }
    
    private Map<Material, Integer> initializeOreValues() {
        Map<Material, Integer> values = new HashMap<>();
        values.put(Material.DIAMOND_ORE, 100);
        values.put(Material.DEEPSLATE_DIAMOND_ORE, 100);
        values.put(Material.EMERALD_ORE, 90);
        values.put(Material.DEEPSLATE_EMERALD_ORE, 90);
        values.put(Material.GOLD_ORE, 70);
        values.put(Material.DEEPSLATE_GOLD_ORE, 70);
        values.put(Material.LAPIS_ORE, 60);
        values.put(Material.DEEPSLATE_LAPIS_ORE, 60);
        values.put(Material.REDSTONE_ORE, 50);
        values.put(Material.DEEPSLATE_REDSTONE_ORE, 50);
        values.put(Material.IRON_ORE, 40);
        values.put(Material.DEEPSLATE_IRON_ORE, 40);
        values.put(Material.COPPER_ORE, 30);
        values.put(Material.DEEPSLATE_COPPER_ORE, 30);
        values.put(Material.COAL_ORE, 20);
        values.put(Material.DEEPSLATE_COAL_ORE, 20);
        return values;
    }
    
    public MiningDecision makeDecision(MiningRobot robot, Location currentLocation) {
        List<DetectedOre> nearbyOres = scanForOres(currentLocation);
        List<Danger> nearbyDangers = dangerDetector.detectDangers(currentLocation);
        
        if (!nearbyDangers.isEmpty()) {
            Danger highestDanger = getHighestPriorityDanger(nearbyDangers);
            return createDangerAvoidanceDecision(robot, currentLocation, highestDanger);
        }
        
        if (robot.getHealth() < 6) {
            return createReturnDecision(robot, currentLocation);
        }
        
        if (robot.getInventoryFullness() > 0.9) {
            return createReturnDecision(robot, currentLocation);
        }
        
        if (!nearbyOres.isEmpty() && nearbyDangers.isEmpty()) {
            DetectedOre bestOre = selectBestOre(nearbyOres, currentLocation);
            return createMiningDecision(robot, currentLocation, bestOre);
        }
        
        return createExplorationDecision(robot, currentLocation);
    }
    
    private List<DetectedOre> scanForOres(Location location) {
        List<DetectedOre> ores = new ArrayList<>();
        int scanRadius = 10;
        
        for (int x = -scanRadius; x <= scanRadius; x++) {
            for (int y = -scanRadius; y <= scanRadius; y++) {
                for (int z = -scanRadius; z <= scanRadius; z++) {
                    Block block = location.clone().add(x, y, z).getBlock();
                    Material type = block.getType();
                    
                    if (oreIdentifier.isOre(type)) {
                        double distance = Math.sqrt(x * x + y * y + z * z);
                        int value = oreValues.getOrDefault(type, 0);
                        ores.add(new DetectedOre(block.getLocation(), type, value, distance));
                    }
                }
            }
        }
        
        ores.sort((a, b) -> {
            double scoreA = a.getValue() / (a.getDistance() + 1);
            double scoreB = b.getValue() / (b.getDistance() + 1);
            return Double.compare(scoreB, scoreA);
        });
        
        return ores;
    }
    
    private DetectedOre selectBestOre(List<DetectedOre> ores, Location currentLocation) {
        if (ores.isEmpty()) return null;
        
        return ores.stream()
                .max(Comparator.comparingDouble(ore -> {
                    double valueScore = ore.getValue();
                    double distancePenalty = ore.getDistance() * 2;
                    return valueScore - distancePenalty;
                }))
                .orElse(ores.get(0));
    }
    
    private Danger getHighestPriorityDanger(List<Danger> dangers) {
        return dangers.stream()
                .max(Comparator.comparingInt(Danger::getPriority))
                .orElse(dangers.get(0));
    }
    
    private MiningDecision createDangerAvoidanceDecision(MiningRobot robot, Location location, Danger danger) {
        Location safeLocation = findSafeLocation(location, danger);
        return new MiningDecision(MiningDecision.DecisionType.AVOID_DANGER, safeLocation, 
                "Danger detected: " + danger.getType());
    }
    
    private MiningDecision createReturnDecision(MiningRobot robot, Location location) {
        Location homeLocation = robot.getHomeLocation();
        return new MiningDecision(MiningDecision.DecisionType.RETURN_HOME, homeLocation,
                "Returning home - Health: " + robot.getHealth() + " Inventory: " + robot.getInventoryFullness());
    }
    
    private MiningDecision createMiningDecision(MiningRobot robot, Location location, DetectedOre ore) {
        return new MiningDecision(MiningDecision.DecisionType.MINE_ORE, ore.getLocation(),
                "Mining " + ore.getType().name() + " (Value: " + ore.getValue() + ")");
    }
    
    private MiningDecision createExplorationDecision(MiningRobot robot, Location location) {
        Location explorationTarget = findExplorationTarget(location);
        return new MiningDecision(MiningDecision.DecisionType.EXPLORE, explorationTarget,
                "Exploring for new ores");
    }
    
    private Location findSafeLocation(Location current, Danger danger) {
        Location dangerLocation = danger.getLocation();
        double dx = current.getX() - dangerLocation.getX();
        double dy = current.getY() - dangerLocation.getY();
        double dz = current.getZ() - dangerLocation.getZ();
        
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length > 0) {
            dx /= length;
            dy /= length;
            dz /= length;
        }
        
        return current.clone().add(dx * 5, Math.max(dy * 5, 2), dz * 5);
    }
    
    private Location findExplorationTarget(Location current) {
        Random random = new Random();
        double angle = random.nextDouble() * 2 * Math.PI;
        double distance = 10 + random.nextDouble() * 20;
        
        double x = current.getX() + Math.cos(angle) * distance;
        double z = current.getZ() + Math.sin(angle) * distance;
        double y = Math.max(current.getY() - 5, -60);
        
        return new Location(current.getWorld(), x, y, z);
    }
    
    public OreIdentifier getOreIdentifier() {
        return oreIdentifier;
    }
    
    public PathFinder getPathFinder() {
        return pathFinder;
    }
    
    public DangerDetector getDangerDetector() {
        return dangerDetector;
    }
    
    public static class DetectedOre {
        private final Location location;
        private final Material type;
        private final int value;
        private final double distance;
        
        public DetectedOre(Location location, Material type, int value, double distance) {
            this.location = location;
            this.type = type;
            this.value = value;
            this.distance = distance;
        }
        
        public Location getLocation() { return location; }
        public Material getType() { return type; }
        public int getValue() { return value; }
        public double getDistance() { return distance; }
    }
    
    public static class Danger {
        public enum DangerType {
            LAVA, MONSTER, VOID, FIRE, DROWNING
        }
        
        private final Location location;
        private final DangerType type;
        private final int priority;
        
        public Danger(Location location, DangerType type, int priority) {
            this.location = location;
            this.type = type;
            this.priority = priority;
        }
        
        public Location getLocation() { return location; }
        public DangerType getType() { return type; }
        public int getPriority() { return priority; }
    }
    
    public static class MiningDecision {
        public enum DecisionType {
            MINE_ORE, EXPLORE, AVOID_DANGER, RETURN_HOME, IDLE
        }
        
        private final DecisionType type;
        private final Location targetLocation;
        private final String reason;
        
        public MiningDecision(DecisionType type, Location targetLocation, String reason) {
            this.type = type;
            this.targetLocation = targetLocation;
            this.reason = reason;
        }
        
        public DecisionType getType() { return type; }
        public Location getTargetLocation() { return targetLocation; }
        public String getReason() { return reason; }
    }
}