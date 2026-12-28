package cc.novoline.utils.pathfinding;

import net.minecraft.util.BlockPos;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

public class AStar {

    public static AStar aStar;

    public static AStar getAStar() {
        return aStar;
    }

    public static List<Node> getPath(BlockPos pos1, BlockPos pos2) {
        List<Node> path = new CopyOnWriteArrayList<>();
        if (pos1 == null || pos2 == null) {
            return path;
        }

        List<Node> nodes = new CopyOnWriteArrayList<>();
        Node currentNode = new Node(pos1.getX(), pos1.getZ(), 0, 0);
        Node startNode = new Node(pos1.getX(), pos1.getZ(), 0, getCostToATarget(new Node(pos1.getX(), pos1.getZ(), 0, 0), pos2));
        Node endNode = new Node(pos2.getX(), pos2.getZ(), getCostToATarget(new Node(pos2.getX(), pos2.getZ(), 0, 0), pos1), 0);
        for (int i = 0; i < 1000; i++) {
            List<Node> set = new CopyOnWriteArrayList<>();
            for (int x = -1; x < 2; x++) {
                for (int z = 1; z > -2; z--) {
                    long nextX = (long) currentNode.x + x;
                    long nextZ = (long) currentNode.z + z;
                    if (nextX < Integer.MIN_VALUE || nextX > Integer.MAX_VALUE || nextZ < Integer.MIN_VALUE || nextZ > Integer.MAX_VALUE) {
                        continue;
                    }

                    int nodeX = (int) nextX;
                    int nodeZ = (int) nextZ;
                    if (!doesNodeExistHere(nodeX, nodeZ, nodes)) {
                        BlockPos nodePos = new BlockPos(nodeX, 0, nodeZ);
                        set.add(new Node(nodeX, nodeZ, getCostToATarget(startNode, nodePos), getCostToATarget(endNode, nodePos)));
                    }
                }
            }
            nodes.addAll(set);
            if (set.isEmpty()) {
                break;
            }
            currentNode = set.stream().sorted(Comparator.comparingDouble(node -> node.getFinalCost())).collect(Collectors.toList()).get(0);
            path.add(currentNode);
            if (currentNode.hCost == 0) {
                break;
            }
        }
        return path;
    }

    private static boolean doesNodeExistHere(int x, int z, List<Node> nodes) {
        for (Node node : nodes) {
            if (node.x == x && node.z == z) {
                return true;
            }
        }
        return false;
    }

    private static int getCostToATarget(Node node, BlockPos pos) {
        return getCostToATarget(node.getX(), node.getZ(), pos.getX(), pos.getZ());
    }

    private int getCostToATarget(Node node, Node pos) {
        return getCostToATarget(node.getX(), node.getZ(), pos.getX(), pos.getZ());
    }

    private static int getCostToATarget(int x, int z, int targetX, int targetZ) {
        long absDifferenceX = Math.abs((long) x - targetX);
        long absDifferenceZ = Math.abs((long) z - targetZ);
        long finalCost;
        if (absDifferenceX > 0L) {
            finalCost = absDifferenceX * 14L + Math.max(absDifferenceZ - 1L, 0L) * 10L;
        } else if (absDifferenceZ > 0L) {
            finalCost = absDifferenceZ * 14L + Math.max(absDifferenceX - 1L, 0L) * 10L;
        } else {
            return 0;
        }
        return finalCost >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) finalCost;
    }


    public static class Node {
        int x, y, z, gCost, hCost;

        public Node(int x, int z, int gCost, int hCost) {
            this.x = x;
            this.z = z;
            this.gCost = gCost;
            this.hCost = hCost;
        }

        public int getX() {
            return x;
        }

        public int getZ() {
            return z;
        }

        public int getFinalCost() {
            long finalCost = (long) gCost + hCost;
            return finalCost >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) finalCost;
        }

        public BlockPos getBlockPos(int y) {
            return new BlockPos(x, y, z);
        }

    }

}
