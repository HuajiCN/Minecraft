package com.aiminer.pathfinding;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;

import java.util.*;

public class PathFinder {
    
    private static final int MAX_ITERATIONS = 1000;
    
    public List<Location> findPath(Location start, Location end) {
        if (start.getWorld() == null || end.getWorld() == null) {
            return Collections.emptyList();
        }
        
        if (!start.getWorld().equals(end.getWorld())) {
            return Collections.emptyList();
        }
        
        Node startNode = new Node(start.getBlockX(), start.getBlockY(), start.getBlockZ());
        Node endNode = new Node(end.getBlockX(), end.getBlockY(), end.getBlockZ());
        
        return aStar(startNode, endNode, start.getWorld());
    }
    
    private List<Location> aStar(Node start, Node end, org.bukkit.World world) {
        PriorityQueue<Node> openSet = new PriorityQueue<>(Comparator.comparingDouble(Node::getFCost));
        Set<Node> closedSet = new HashSet<>();
        Map<Node, Node> cameFrom = new HashMap<>();
        Map<Node, Double> gScore = new HashMap<>();
        
        openSet.add(start);
        gScore.put(start, 0.0);
        start.setFCost(heuristic(start, end));
        
        int iterations = 0;
        
        while (!openSet.isEmpty() && iterations < MAX_ITERATIONS) {
            iterations++;
            
            Node current = openSet.poll();
            
            if (current.equals(end)) {
                return reconstructPath(cameFrom, current, world);
            }
            
            closedSet.add(current);
            
            for (Node neighbor : getNeighbors(current, world)) {
                if (closedSet.contains(neighbor)) {
                    continue;
                }
                
                double tentativeGScore = gScore.getOrDefault(current, Double.MAX_VALUE) + 
                        getMovementCost(current, neighbor, world);
                
                if (tentativeGScore < gScore.getOrDefault(neighbor, Double.MAX_VALUE)) {
                    cameFrom.put(neighbor, current);
                    gScore.put(neighbor, tentativeGScore);
                    neighbor.setFCost(tentativeGScore + heuristic(neighbor, end));
                    
                    if (!openSet.contains(neighbor)) {
                        openSet.add(neighbor);
                    }
                }
            }
        }
        
        return Collections.emptyList();
    }
    
    private List<Node> getNeighbors(Node node, org.bukkit.World world) {
        List<Node> neighbors = new ArrayList<>();
        
        int[][] directions = {
            {1, 0, 0}, {-1, 0, 0},
            {0, 1, 0}, {0, -1, 0},
            {0, 0, 1}, {0, 0, -1}
        };
        
        for (int[] dir : directions) {
            int newX = node.getX() + dir[0];
            int newY = node.getY() + dir[1];
            int newZ = node.getZ() + dir[2];
            
            if (isWalkable(newX, newY, newZ, world)) {
                neighbors.add(new Node(newX, newY, newZ));
            }
        }
        
        return neighbors;
    }
    
    private boolean isWalkable(int x, int y, int z, org.bukkit.World world) {
        if (y < world.getMinHeight() || y >= world.getMaxHeight()) {
            return false;
        }
        
        Block block = world.getBlockAt(x, y, z);
        Block blockAbove = world.getBlockAt(x, y + 1, z);
        
        Material blockType = block.getType();
        Material blockAboveType = blockAbove.getType();
        
        boolean blockPassable = blockType == Material.AIR || 
                                blockType == Material.CAVE_AIR ||
                                blockType == Material.WATER ||
                                blockType == Material.LAVA ||
                                !blockType.isSolid();
        
        boolean blockAbovePassable = blockAboveType == Material.AIR || 
                                     blockAboveType == Material.CAVE_AIR ||
                                     blockAboveType == Material.WATER ||
                                     blockAboveType == Material.LAVA ||
                                     !blockAboveType.isSolid();
        
        return blockPassable && blockAbovePassable;
    }
    
    private double getMovementCost(Node from, Node to, org.bukkit.World world) {
        double baseCost = 1.0;
        
        Block block = world.getBlockAt(to.getX(), to.getY(), to.getZ());
        Material material = block.getType();
        
        if (material == Material.WATER) {
            baseCost = 2.0;
        } else if (material == Material.LAVA) {
            baseCost = 10.0;
        }
        
        if (to.getY() > from.getY()) {
            baseCost += 0.5;
        }
        
        return baseCost;
    }
    
    private double heuristic(Node a, Node b) {
        return Math.abs(a.getX() - b.getX()) + 
               Math.abs(a.getY() - b.getY()) + 
               Math.abs(a.getZ() - b.getZ());
    }
    
    private List<Location> reconstructPath(Map<Node, Node> cameFrom, Node current, org.bukkit.World world) {
        List<Location> path = new ArrayList<>();
        path.add(new Location(world, current.getX() + 0.5, current.getY(), current.getZ() + 0.5));
        
        while (cameFrom.containsKey(current)) {
            current = cameFrom.get(current);
            path.add(0, new Location(world, current.getX() + 0.5, current.getY(), current.getZ() + 0.5));
        }
        
        return path;
    }
    
    public Location findNearestSafeLocation(Location location, int radius) {
        if (location.getWorld() == null) {
            return location;
        }
        
        for (int r = 0; r <= radius; r++) {
            for (int x = -r; x <= r; x++) {
                for (int y = -r; y <= r; y++) {
                    for (int z = -r; z <= r; z++) {
                        if (Math.abs(x) == r || Math.abs(y) == r || Math.abs(z) == r) {
                            int checkX = location.getBlockX() + x;
                            int checkY = location.getBlockY() + y;
                            int checkZ = location.getBlockZ() + z;
                            
                            if (isWalkable(checkX, checkY, checkZ, location.getWorld()) &&
                                isWalkable(checkX, checkY + 1, checkZ, location.getWorld())) {
                                Block below = location.getWorld().getBlockAt(checkX, checkY - 1, checkZ);
                                if (below.getType().isSolid()) {
                                    return new Location(location.getWorld(), 
                                            checkX + 0.5, checkY, checkZ + 0.5);
                                }
                            }
                        }
                    }
                }
            }
        }
        
        return location;
    }
    
    private static class Node {
        private final int x, y, z;
        private double fCost;
        
        public Node(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
        
        public int getX() { return x; }
        public int getY() { return y; }
        public int getZ() { return z; }
        
        public double getFCost() { return fCost; }
        public void setFCost(double fCost) { this.fCost = fCost; }
        
        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            Node node = (Node) o;
            return x == node.x && y == node.y && z == node.z;
        }
        
        @Override
        public int hashCode() {
            return Objects.hash(x, y, z);
        }
    }
}