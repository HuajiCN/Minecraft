package com.aiminer.mining;

import com.aiminer.ai.AIDecisionEngine;
import com.aiminer.ai.AIDecisionEngine.MiningDecision;
import com.aiminer.ai.AIDecisionEngine.MiningDecision.DecisionType;
import com.aiminer.pathfinding.PathFinder;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;

public class MiningRobot {
    
    private final JavaPlugin plugin;
    private final Player owner;
    private final AIDecisionEngine aiEngine;
    private final PathFinder pathFinder;
    
    private Location homeLocation;
    private Location currentTarget;
    private List<Location> currentPath;
    private int pathIndex;
    
    private RobotState state;
    private MiningMode miningMode;
    private int oresMined;
    private boolean running;
    
    private BukkitRunnable mainTask;
    private BukkitRunnable pathFollowTask;
    
    public MiningRobot(JavaPlugin plugin, Player owner) {
        this.plugin = plugin;
        this.owner = owner;
        this.aiEngine = new AIDecisionEngine();
        this.pathFinder = new PathFinder();
        
        this.homeLocation = owner.getLocation().clone();
        this.state = RobotState.IDLE;
        this.miningMode = MiningMode.BALANCED;
        this.oresMined = 0;
        this.running = false;
        this.currentPath = new ArrayList<>();
        this.pathIndex = 0;
    }
    
    public void start() {
        if (running) {
            return;
        }
        
        running = true;
        state = RobotState.THINKING;
        
        startMainLoop();
        
        owner.sendMessage("§a[AI Miner] Mining robot activated!");
    }
    
    public void stop() {
        running = false;
        
        if (mainTask != null) {
            mainTask.cancel();
        }
        
        if (pathFollowTask != null) {
            pathFollowTask.cancel();
        }
        
        state = RobotState.IDLE;
    }
    
    private void startMainLoop() {
        mainTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (!running) {
                    cancel();
                    return;
                }
                
                if (!owner.isOnline()) {
                    stop();
                    return;
                }
                
                update();
            }
        };
        
        mainTask.runTaskTimer(plugin, 20L, 20L);
    }
    
    private void update() {
        Location robotLocation = owner.getLocation();
        
        MiningDecision decision = aiEngine.makeDecision(this, robotLocation);
        
        switch (decision.getType()) {
            case MINE_ORE:
                handleMiningDecision(decision);
                break;
            case EXPLORE:
                handleExplorationDecision(decision);
                break;
            case AVOID_DANGER:
                handleDangerAvoidanceDecision(decision);
                break;
            case RETURN_HOME:
                handleReturnDecision(decision);
                break;
            case IDLE:
                state = RobotState.IDLE;
                break;
        }
    }
    
    private void handleMiningDecision(MiningDecision decision) {
        state = RobotState.MINING;
        currentTarget = decision.getTargetLocation();
        
        if (isAdjacent(owner.getLocation(), currentTarget)) {
            mineBlock(currentTarget.getBlock());
        } else {
            navigateTo(currentTarget);
        }
    }
    
    private void handleExplorationDecision(MiningDecision decision) {
        state = RobotState.EXPLORING;
        currentTarget = decision.getTargetLocation();
        navigateTo(currentTarget);
    }
    
    private void handleDangerAvoidanceDecision(MiningDecision decision) {
        state = RobotState.AVOIDING_DANGER;
        currentTarget = decision.getTargetLocation();
        navigateTo(currentTarget);
        
        owner.sendMessage("§c[AI Miner] Danger detected! Moving to safety.");
    }
    
    private void handleReturnDecision(MiningDecision decision) {
        state = RobotState.RETURNING;
        currentTarget = homeLocation;
        navigateTo(currentTarget);
        
        if (isAdjacent(owner.getLocation(), homeLocation)) {
            depositItems();
            state = RobotState.IDLE;
            owner.sendMessage("§e[AI Miner] Returned home and deposited items.");
        }
    }
    
    private void navigateTo(Location target) {
        if (target == null) {
            return;
        }
        
        List<Location> path = pathFinder.findPath(owner.getLocation(), target);
        
        if (path.isEmpty()) {
            owner.sendMessage("§c[AI Miner] Cannot find path to target!");
            state = RobotState.IDLE;
            return;
        }
        
        currentPath = path;
        pathIndex = 0;
        
        startPathFollowing();
    }
    
    private void startPathFollowing() {
        if (pathFollowTask != null) {
            pathFollowTask.cancel();
        }
        
        pathFollowTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (!running || currentPath.isEmpty() || pathIndex >= currentPath.size()) {
                    cancel();
                    return;
                }
                
                Location nextPoint = currentPath.get(pathIndex);
                owner.teleport(nextPoint);
                pathIndex++;
                
                if (pathIndex >= currentPath.size()) {
                    cancel();
                    onPathComplete();
                }
            }
        };
        
        pathFollowTask.runTaskTimer(plugin, 5L, 5L);
    }
    
    private void onPathComplete() {
        if (state == RobotState.MINING && currentTarget != null) {
            if (isAdjacent(owner.getLocation(), currentTarget)) {
                mineBlock(currentTarget.getBlock());
            }
        }
    }
    
    private void mineBlock(Block block) {
        Material blockType = block.getType();
        
        if (!aiEngine.getOreIdentifier().isOre(blockType)) {
            return;
        }
        
        ItemStack tool = getBestTool(blockType);
        if (tool != null) {
            owner.getInventory().addItem(block.getDrops(tool).toArray(new ItemStack[0]));
        } else {
            owner.getInventory().addItem(block.getDrops().toArray(new ItemStack[0]));
        }
        
        block.setType(Material.AIR);
        oresMined++;
        
        owner.sendMessage("§b[AI Miner] Mined " + blockType.name() + " (Total: " + oresMined + ")");
    }
    
    private ItemStack getBestTool(Material blockType) {
        Inventory inventory = owner.getInventory();
        Material preferredTool = aiEngine.getOreIdentifier().getPreferredTool(blockType);
        
        for (ItemStack item : inventory.getContents()) {
            if (item != null && item.getType() == preferredTool) {
                return item;
            }
        }
        
        for (ItemStack item : inventory.getContents()) {
            if (item != null && item.getType().name().contains("PICKAXE")) {
                return item;
            }
        }
        
        return null;
    }
    
    private void depositItems() {
        Inventory playerInventory = owner.getInventory();
        
        for (ItemStack item : playerInventory.getContents()) {
            if (item != null && isValuableItem(item.getType())) {
                owner.getEnderChest().addItem(item);
                playerInventory.remove(item);
            }
        }
    }
    
    private boolean isValuableItem(Material material) {
        String name = material.name();
        return name.contains("DIAMOND") || name.contains("EMERALD") || 
               name.contains("GOLD") || name.contains("IRON") ||
               name.contains("LAPIS") || name.contains("REDSTONE") ||
               name.contains("COAL") || name.contains("COPPER");
    }
    
    private boolean isAdjacent(Location loc1, Location loc2) {
        if (loc1.getWorld() == null || loc2.getWorld() == null) {
            return false;
        }
        
        if (!loc1.getWorld().equals(loc2.getWorld())) {
            return false;
        }
        
        double distance = loc1.distance(loc2);
        return distance <= 2.0;
    }
    
    public void setMiningMode(MiningMode mode) {
        this.miningMode = mode;
    }
    
    public void setHomeLocation(Location location) {
        this.homeLocation = location.clone();
    }
    
    public double getHealth() {
        return owner.getHealth();
    }
    
    public Location getPosition() {
        return owner.getLocation();
    }
    
    public RobotState getState() {
        return state;
    }
    
    public MiningMode getMiningMode() {
        return miningMode;
    }
    
    public int getOresMined() {
        return oresMined;
    }
    
    public double getInventoryFullness() {
        Inventory inventory = owner.getInventory();
        int usedSlots = 0;
        int totalSlots = inventory.getSize();
        
        for (ItemStack item : inventory.getContents()) {
            if (item != null) {
                usedSlots++;
            }
        }
        
        return (double) usedSlots / totalSlots;
    }
    
    public String getInventoryStatus() {
        Inventory inventory = owner.getInventory();
        int usedSlots = 0;
        int totalSlots = inventory.getSize();
        
        for (ItemStack item : inventory.getContents()) {
            if (item != null) {
                usedSlots++;
            }
        }
        
        return usedSlots + "/" + totalSlots + " slots";
    }
    
    public Location getHomeLocation() {
        return homeLocation;
    }
    
    public Player getOwner() {
        return owner;
    }
    
    public enum RobotState {
        IDLE,
        THINKING,
        MINING,
        EXPLORING,
        AVOIDING_DANGER,
        RETURNING
    }
    
    public enum MiningMode {
        BALANCED,
        EFFICIENT,
        TREASURE
    }
}