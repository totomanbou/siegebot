package siegebot;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.BoundingBox;

/**
 * 地形・距離の道具（立てる所の判定、空き地探し、足場の補正、リーチの距離）。{@link Formation} と {@link Separation} が共有する。
 * ほかの部品（ボットの一覧・設定）には依存しない。空き地探しの探索（{@link #findOpenGridSpot}）は Bukkit に依存しない純粋な計算。
 */
final class Terrain {

    private Terrain() {
    }

    /** プレイヤーの高さ。縦の差がこれ未満の組だけを重なりの対象にする。 */
    static final double VERTICAL_OVERLAP = 1.8;
    /** 当たり判定の幅。/sb debug の重なりの判定の閾値。 */
    static final double HITBOX_WIDTH = 0.6;
    static final double HALF_WIDTH = 0.3;
    static final int BFS_MAX_RADIUS = 6;
    static final int BFS_MAX_VISITED = 160;

    /** (bx, bz) の柱で、refY の近く（dy が 0・1・-1）に立てる足の高さ。立てなければ {@link Integer#MIN_VALUE}。 */
    @FunctionalInterface
    interface StandableGrid {
        int standY(int bx, int bz, int refY);
    }

    // ---- ブロックの判定 ----

    /** 立つと危ない・入ってはいけないブロック（液体以外）。 */
    static boolean isHazard(Material m) {
        return m != null && (m == Material.WATER || m == Material.LAVA || m == Material.FIRE
                || m == Material.SOUL_FIRE || m == Material.CAMPFIRE || m == Material.SOUL_CAMPFIRE
                || m == Material.MAGMA_BLOCK || m == Material.CACTUS || m == Material.SWEET_BERRY_BUSH
                || m == Material.WITHER_ROSE || m == Material.POWDER_SNOW);
    }

    private static boolean isBad(Block b) {
        return b.isLiquid() || isHazard(b.getType());
    }

    /** 足元か頭が、液体・危険なブロック・蜘蛛の巣・登れるブロックなら true（押すと動きを邪魔する・危ない）。 */
    static boolean isImpeded(Block feet) {
        Block head = feet.getRelative(BlockFace.UP);
        return isBad(feet) || isBad(head) || feet.getType() == Material.COBWEB || head.getType() == Material.COBWEB
                || Tag.CLIMBABLE.isTagged(feet.getType());
    }

    // ---- 空いている立てる所を探す ----

    /** (x, y, z) が、occupied のどれとも（縦に重なる範囲で）水平に minDist 以上離れているか。 */
    private static boolean isClear(double x, double y, double z, List<double[]> occupied, double minDist) {
        for (double[] o : occupied) {
            if (Math.abs(y - o[1]) >= VERTICAL_OVERLAP) {
                continue;
            }
            double dx = x - o[0];
            double dz = z - o[2];
            if (dx * dx + dz * dz < minDist * minDist) {
                return false;
            }
        }
        return true;
    }

    /**
     * origin に立てるなら origin。重なるなら、origin から歩いて行ける（4 近傍で段差 ±1 まで・半径 {@link #BFS_MAX_RADIUS}・
     * 訪ねるマスは {@link #BFS_MAX_VISITED} まで）マスの中心のうち、最初に空いているものを返す。なければ origin のまま。
     *
     * @param occupied {x, y, z} の一覧（同じワールドのもの）
     */
    static double[] findOpenGridSpot(double originX, double originY, double originZ, List<double[]> occupied,
                                     double minDist, StandableGrid grid) {
        double[] origin = {originX, originY, originZ};
        if (isClear(originX, originY, originZ, occupied, minDist)) {
            return origin;
        }
        int startX = (int) Math.floor(originX);
        int startY = (int) Math.floor(originY + 0.01);
        int startZ = (int) Math.floor(originZ);
        int stand = grid.standY(startX, startZ, startY);
        if (stand != Integer.MIN_VALUE) {
            startY = stand;
        }
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        Set<Long> visited = new HashSet<>();
        queue.add(new int[] {startX, startY, startZ});
        visited.add(cellKey(startX, startZ));
        while (!queue.isEmpty()) {
            int[] cur = queue.poll();
            if ((cur[0] != startX || cur[2] != startZ || stand != Integer.MIN_VALUE)
                    && isClear(cur[0] + 0.5, cur[1], cur[2] + 0.5, occupied, minDist)) {
                return new double[] {cur[0] + 0.5, cur[1], cur[2] + 0.5};
            }
            for (int[] dd : dirs) {
                int nx = cur[0] + dd[0];
                int nz = cur[2] + dd[1];
                if (Math.abs(nx - startX) > BFS_MAX_RADIUS || Math.abs(nz - startZ) > BFS_MAX_RADIUS
                        || visited.size() >= BFS_MAX_VISITED || !visited.add(cellKey(nx, nz))) {
                    continue;
                }
                int ny = grid.standY(nx, nz, cur[1]);
                if (ny != Integer.MIN_VALUE && Math.abs(ny - cur[1]) <= 1) {
                    queue.add(new int[] {nx, ny, nz});
                }
            }
        }
        return origin;
    }

    private static long cellKey(int x, int z) {
        return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
    }

    /** そのマスに立てるか（足と頭が通れて、液体・危険・蜘蛛の巣でなく、足元が固く危険でない）。 */
    private static boolean canStand(Block feet) {
        Block head = feet.getRelative(BlockFace.UP);
        Block below = feet.getRelative(BlockFace.DOWN);
        return feet.isPassable() && head.isPassable() && !isBad(feet) && !isBad(head) && !isBad(below)
                && feet.getType() != Material.COBWEB && head.getType() != Material.COBWEB
                && (below.getType().isSolid() || !below.isPassable());
    }

    /** origin の近くの、他のボット（occupied）と minDist 以上離れた立てる場所。見つからなければ origin（の足場）のまま。 */
    static Location findOpenSpot(Location origin, List<Location> occupied, double minDist) {
        Location base = groundBelow(origin);
        World w = base.getWorld();
        List<double[]> occ = new ArrayList<>();
        for (Location l : occupied) {
            if (l.getWorld() == w) {
                occ.add(new double[] {l.getX(), l.getY(), l.getZ()});
            }
        }
        double[] r = findOpenGridSpot(base.getX(), base.getY(), base.getZ(), occ, minDist, (bx, bz, refY) -> {
            for (int dy : new int[] {0, 1, -1}) {
                if (canStand(w.getBlockAt(bx, refY + dy, bz))) {
                    return refY + dy;
                }
            }
            return Integer.MIN_VALUE;
        });
        return new Location(w, r[0], r[1], r[2], origin.getYaw(), origin.getPitch());
    }

    // ---- 地形・距離 ----

    /** 空中（ジャンプ中・飛行中）の位置なら、真下の足場の上に直す。経路探索は空中の地点に向かえないため。 */
    static Location groundBelow(Location loc) {
        Block b = loc.getBlock();
        int minY = loc.getWorld().getMinHeight();
        for (int i = 0; i < 32 && b.getY() > minY; i++) {
            if (b.getRelative(BlockFace.DOWN).getType().isSolid()) {
                return b.getLocation().add(0.5, 0, 0.5);
            }
            b = b.getRelative(BlockFace.DOWN);
        }
        return loc;
    }

    /** (x, z) の、高さ y の近く（上 2・下 3 まで）で立てる所（足と頭が通れて足元が固い）。なければ null。 */
    static Location standNear(World w, double x, double y, double z) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        int by = (int) Math.floor(y);
        for (int dy : new int[] {0, 1, -1, 2, -2, -3}) {
            Block feet = w.getBlockAt(bx, by + dy, bz);
            if (feet.isPassable() && !feet.isLiquid() && feet.getRelative(BlockFace.UP).isPassable()
                    && feet.getRelative(BlockFace.DOWN).getType().isSolid()) {
                return new Location(w, x, by + dy, z);
            }
        }
        return null;
    }

    /** self の目から target の当たり判定の箱までの距離（プレイヤーのリーチの測り方）。 */
    static double reachDistance(LivingEntity self, Entity target) {
        Location eye = self.getEyeLocation();
        BoundingBox b = target.getBoundingBox();
        double x = Math.max(b.getMinX(), Math.min(eye.getX(), b.getMaxX()));
        double y = Math.max(b.getMinY(), Math.min(eye.getY(), b.getMaxY()));
        double z = Math.max(b.getMinZ(), Math.min(eye.getZ(), b.getMaxZ()));
        return Math.sqrt((x - eye.getX()) * (x - eye.getX()) + (y - eye.getY()) * (y - eye.getY())
                + (z - eye.getZ()) * (z - eye.getZ()));
    }
}
