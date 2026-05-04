package com.aiminer.mining;

import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class MiningRobotManager {
    
    private final JavaPlugin plugin;
    private final Map<UUID, MiningRobot> robots;
    
    public MiningRobotManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.robots = new HashMap<>();
    }
    
    public MiningRobot createRobot(Player player) {
        if (robots.containsKey(player.getUniqueId())) {
            MiningRobot existingRobot = robots.get(player.getUniqueId());
            existingRobot.stop();
            robots.remove(player.getUniqueId());
        }
        
        MiningRobot robot = new MiningRobot(plugin, player);
        robots.put(player.getUniqueId(), robot);
        
        String miningMode = plugin.getConfig().getString("mining-mode", "balanced");
        switch (miningMode.toLowerCase()) {
            case "efficient":
                robot.setMiningMode(MiningRobot.MiningMode.EFFICIENT);
                break;
            case "treasure":
                robot.setMiningMode(MiningRobot.MiningMode.TREASURE);
                break;
            default:
                robot.setMiningMode(MiningRobot.MiningMode.BALANCED);
                break;
        }
        
        robot.start();
        
        return robot;
    }
    
    public void removeRobot(MiningRobot robot) {
        robot.stop();
        robots.remove(robot.getOwner().getUniqueId());
    }
    
    public MiningRobot getRobot(UUID playerUUID) {
        return robots.get(playerUUID);
    }
    
    public MiningRobot getRobot(Player player) {
        return robots.get(player.getUniqueId());
    }
    
    public boolean hasRobot(UUID playerUUID) {
        return robots.containsKey(playerUUID);
    }
    
    public boolean hasRobot(Player player) {
        return robots.containsKey(player.getUniqueId());
    }
    
    public void shutdownAll() {
        for (MiningRobot robot : robots.values()) {
            robot.stop();
        }
        robots.clear();
    }
    
    public int getActiveRobotCount() {
        return robots.size();
    }
}