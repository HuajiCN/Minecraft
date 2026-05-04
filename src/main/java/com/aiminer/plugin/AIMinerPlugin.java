package com.aiminer.plugin;

import com.aiminer.ai.AIDecisionEngine;
import com.aiminer.mining.MiningRobot;
import com.aiminer.mining.MiningRobotManager;
import com.aiminer.pathfinding.PathFinder;
import com.aiminer.safety.DangerDetector;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class AIMinerPlugin extends JavaPlugin implements CommandExecutor {
    
    private MiningRobotManager robotManager;
    private AIDecisionEngine aiEngine;
    private Map<UUID, MiningRobot> playerRobots;
    
    @Override
    public void onEnable() {
        saveDefaultConfig();
        
        robotManager = new MiningRobotManager(this);
        aiEngine = new AIDecisionEngine();
        playerRobots = new HashMap<>();
        
        getCommand("aiminer").setExecutor(this);
        
        getLogger().info("AI Miner Plugin has been enabled!");
    }
    
    @Override
    public void onDisable() {
        if (robotManager != null) {
            robotManager.shutdownAll();
        }
        getLogger().info("AI Miner Plugin has been disabled!");
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be used by players!");
            return true;
        }
        
        Player player = (Player) sender;
        
        if (!player.hasPermission("aiminer.control")) {
            player.sendMessage(ChatColor.RED + "You don't have permission to use this command!");
            return true;
        }
        
        if (args.length == 0) {
            sendHelpMessage(player);
            return true;
        }
        
        switch (args[0].toLowerCase()) {
            case "start":
                return handleStart(player);
            case "stop":
                return handleStop(player);
            case "status":
                return handleStatus(player);
            case "config":
                return handleConfig(player, args);
            default:
                sendHelpMessage(player);
                return true;
        }
    }
    
    private boolean handleStart(Player player) {
        if (playerRobots.containsKey(player.getUniqueId())) {
            player.sendMessage(ChatColor.YELLOW + "You already have an active mining robot!");
            return true;
        }
        
        MiningRobot robot = robotManager.createRobot(player);
        playerRobots.put(player.getUniqueId(), robot);
        
        player.sendMessage(ChatColor.GREEN + "AI Mining Robot spawned and activated!");
        player.sendMessage(ChatColor.GRAY + "The robot will start mining autonomously.");
        player.sendMessage(ChatColor.GRAY + "Use /aiminer status to check its progress.");
        
        return true;
    }
    
    private boolean handleStop(Player player) {
        MiningRobot robot = playerRobots.remove(player.getUniqueId());
        
        if (robot == null) {
            player.sendMessage(ChatColor.YELLOW + "You don't have an active mining robot!");
            return true;
        }
        
        robot.stop();
        robotManager.removeRobot(robot);
        
        player.sendMessage(ChatColor.RED + "AI Mining Robot has been stopped and removed.");
        
        return true;
    }
    
    private boolean handleStatus(Player player) {
        MiningRobot robot = playerRobots.get(player.getUniqueId());
        
        if (robot == null) {
            player.sendMessage(ChatColor.YELLOW + "You don't have an active mining robot!");
            return true;
        }
        
        player.sendMessage(ChatColor.GOLD + "=== AI Mining Robot Status ===");
        player.sendMessage(ChatColor.YELLOW + "Health: " + ChatColor.WHITE + robot.getHealth() + "/20");
        player.sendMessage(ChatColor.YELLOW + "Position: " + ChatColor.WHITE + robot.getPosition());
        player.sendMessage(ChatColor.YELLOW + "State: " + ChatColor.WHITE + robot.getState());
        player.sendMessage(ChatColor.YELLOW + "Mining Mode: " + ChatColor.WHITE + robot.getMiningMode());
        player.sendMessage(ChatColor.YELLOW + "Ores Mined: " + ChatColor.WHITE + robot.getOresMined());
        player.sendMessage(ChatColor.YELLOW + "Inventory: " + ChatColor.WHITE + robot.getInventoryStatus());
        
        return true;
    }
    
    private boolean handleConfig(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(ChatColor.GOLD + "=== AI Miner Configuration ===");
            player.sendMessage(ChatColor.YELLOW + "Mining Mode: " + ChatColor.WHITE + getConfig().getString("mining-mode", "balanced"));
            player.sendMessage(ChatColor.YELLOW + "Scan Radius: " + ChatColor.WHITE + getConfig().getInt("scan-radius", 10));
            player.sendMessage(ChatColor.YELLOW + "Auto Return: " + ChatColor.WHITE + getConfig().getBoolean("auto-return", true));
            player.sendMessage(ChatColor.YELLOW + "Danger Avoidance: " + ChatColor.WHITE + getConfig().getBoolean("danger-avoidance", true));
            return true;
        }
        
        switch (args[1].toLowerCase()) {
            case "mode":
                if (args.length < 3) {
                    player.sendMessage(ChatColor.RED + "Usage: /aiminer config mode <balanced|efficient|treasure>");
                    return true;
                }
                String mode = args[2].toLowerCase();
                if (mode.equals("balanced") || mode.equals("efficient") || mode.equals("treasure")) {
                    getConfig().set("mining-mode", mode);
                    saveConfig();
                    player.sendMessage(ChatColor.GREEN + "Mining mode set to: " + mode);
                } else {
                    player.sendMessage(ChatColor.RED + "Invalid mode! Use: balanced, efficient, or treasure");
                }
                return true;
            case "radius":
                if (args.length < 3) {
                    player.sendMessage(ChatColor.RED + "Usage: /aiminer config radius <number>");
                    return true;
                }
                try {
                    int radius = Integer.parseInt(args[2]);
                    if (radius > 0 && radius <= 50) {
                        getConfig().set("scan-radius", radius);
                        saveConfig();
                        player.sendMessage(ChatColor.GREEN + "Scan radius set to: " + radius);
                    } else {
                        player.sendMessage(ChatColor.RED + "Radius must be between 1 and 50!");
                    }
                } catch (NumberFormatException e) {
                    player.sendMessage(ChatColor.RED + "Invalid number!");
                }
                return true;
            default:
                player.sendMessage(ChatColor.RED + "Unknown config option!");
                return true;
        }
    }
    
    private void sendHelpMessage(Player player) {
        player.sendMessage(ChatColor.GOLD + "=== AI Miner Commands ===");
        player.sendMessage(ChatColor.YELLOW + "/aiminer start " + ChatColor.GRAY + "- Spawn and start mining robot");
        player.sendMessage(ChatColor.YELLOW + "/aiminer stop " + ChatColor.GRAY + "- Stop and remove mining robot");
        player.sendMessage(ChatColor.YELLOW + "/aiminer status " + ChatColor.GRAY + "- Check robot status");
        player.sendMessage(ChatColor.YELLOW + "/aiminer config " + ChatColor.GRAY + "- View/set configuration");
    }
    
    public MiningRobotManager getRobotManager() {
        return robotManager;
    }
    
    public AIDecisionEngine getAiEngine() {
        return aiEngine;
    }
}