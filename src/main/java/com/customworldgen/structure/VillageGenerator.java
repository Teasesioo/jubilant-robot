package com.customworldgen.structure;

import com.customworldgen.config.PluginConfig;
import com.customworldgen.loot.LootManager;
import com.customworldgen.noise.TerrainMath;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Lantern;
import org.bukkit.block.data.type.Snow;
import org.bukkit.generator.LimitedRegion;

import java.util.Random;

/**
 * Generates cozy medieval winter villages adapted to terrain height: central well plaza,
 * winding dirt paths, lantern posts, detailed stone-foundation timber houses, windmills,
 * and terraced wheat fields inspired by the aerial village reference.
 */
public final class VillageGenerator {

    private final LootManager lootManager;
    private final StructureGenerator structureGenerator;

    public VillageGenerator(LootManager lootManager, StructureGenerator structureGenerator) {
        this.lootManager = lootManager;
        this.structureGenerator = structureGenerator;
    }

    public void generate(LimitedRegion r, int cx, int cz, TerrainMath math, PluginConfig cfg, Random rnd) {
        int baseY = math.sampleHeight(cx, cz, cfg);
        boolean snow = cfg.isSnowOnStructures();

        // Central stone plaza + well
        buildWellPlaza(r, cx, baseY, cz, cfg.isVillageLanterns(), snow);

        int houseCount = cfg.getVillageMinHouses()
                + rnd.nextInt(Math.max(1, cfg.getVillageMaxHouses() - cfg.getVillageMinHouses() + 1));

        for (int i = 0; i < houseCount; i++) {
            double angle = (Math.PI * 2.0 / houseCount) * i + (rnd.nextDouble() - 0.5) * 0.35;
            int dist = 11 + rnd.nextInt(10);
            int hx = cx + (int) Math.round(Math.cos(angle) * dist);
            int hz = cz + (int) Math.round(Math.sin(angle) * dist);

            if (!r.isInRegion(hx, baseY, hz)) continue;
            int hy = math.sampleHeight(hx, hz, cfg);
            if (hy <= cfg.getSeaLevel() + 1 || Math.abs(hy - baseY) > 10) continue;

            // Winding dirt path from plaza to house
            carvePath(r, cx, cz, hx, hz, math, cfg, rnd);
            // Alternate detailed medieval styles
            if (i % 3 == 0) {
                buildMedievalHouse(r, hx, hy, hz, 3, 4, true, snow, cfg, rnd);
            } else {
                buildMedievalHouse(r, hx, hy, hz, 3, 3, false, snow, cfg, rnd);
            }
            if (cfg.isVillageLanterns() && i % 2 == 0) {
                buildLampPost(r, hx + 4, hy, hz + 3);
            }
        }

        // Optional windmill near village edge
        if (cfg.isVillageWindmills()) {
            int wx = cx + 18;
            int wz = cz - 14;
            if (r.isInRegion(wx, baseY, wz)) {
                int wy = math.sampleHeight(wx, wz, cfg);
                if (wy > cfg.getSeaLevel() + 1) {
                    carvePath(r, cx, cz, wx, wz, math, cfg, rnd);
                    structureGenerator.buildWindmill(r, wx, wy, wz, StructureType.OLD_WINDMILL, cfg, rnd, snow);
                }
            }
        }

        // Terraced wheat fields along gentler side of the village
        if (cfg.isVillageFields()) {
            int fx = cx - 14;
            int fz = cz + 12;
            if (r.isInRegion(fx, baseY, fz)) {
                buildTerracedField(r, fx, fz, 5, 4, math, cfg);
            }
        }
    }

    private void buildWellPlaza(LimitedRegion r, int cx, int y, int cz, boolean lanterns, boolean snow) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= 4.3) {
                    setType(r, cx + dx, y - 1, cz + dz, (dx + dz) % 2 == 0 ? Material.COBBLESTONE : Material.STONE_BRICKS);
                    setType(r, cx + dx, y, cz + dz, Material.AIR);
                }
            }
        }
        // Well base
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    setType(r, cx, y - 1, cz, Material.WATER);
                    setType(r, cx, y, cz, Material.AIR);
                } else {
                    setType(r, cx + dx, y, cz + dz, Material.COBBLESTONE);
                }
            }
        }
        for (int dy = 1; dy <= 3; dy++) {
            setType(r, cx - 1, y + dy, cz - 1, Material.SPRUCE_FENCE);
            setType(r, cx + 1, y + dy, cz - 1, Material.SPRUCE_FENCE);
            setType(r, cx - 1, y + dy, cz + 1, Material.SPRUCE_FENCE);
            setType(r, cx + 1, y + dy, cz + 1, Material.SPRUCE_FENCE);
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                setType(r, cx + dx, y + 4, cz + dz, Material.SPRUCE_SLAB);
                if (snow) setSnow(r, cx + dx, y + 5, cz + dz);
            }
        }
        if (lanterns) {
            placeLantern(r, cx, y + 3, cz, true);
            buildLampPost(r, cx + 4, y, cz);
            buildLampPost(r, cx - 4, y, cz);
        }
    }

    private void buildMedievalHouse(LimitedRegion r, int cx, int y, int cz, int hx, int hz,
                                    boolean mossyRoof, boolean snow, PluginConfig cfg, Random rnd) {
        // Stone foundation down into slope
        for (int dx = -hx - 1; dx <= hx + 1; dx++) {
            for (int dz = -hz - 1; dz <= hz + 1; dz++) {
                for (int fy = y - 1; fy >= y - 7; fy--) {
                    if (!r.isInRegion(cx + dx, fy, cz + dz)) break;
                    if (r.getType(cx + dx, fy, cz + dz).isSolid()) break;
                    r.setType(cx + dx, fy, cz + dz, rnd.nextBoolean() ? Material.COBBLESTONE : Material.STONE_BRICKS);
                }
            }
        }
        // Timber walls & stone lower trim
        for (int dy = 1; dy <= 4; dy++) {
            for (int dx = -hx; dx <= hx; dx++) {
                for (int dz = -hz; dz <= hz; dz++) {
                    boolean corner = Math.abs(dx) == hx && Math.abs(dz) == hz;
                    boolean wall = Math.abs(dx) == hx || Math.abs(dz) == hz;
                    if (corner) {
                        setType(r, cx + dx, y + dy, cz + dz, Material.SPRUCE_LOG);
                    } else if (wall) {
                        if (dy == 1) setType(r, cx + dx, y + dy, cz + dz, Material.STONE_BRICKS);
                        else if (dy == 2 && (dx == 0 || dz == 0)) setType(r, cx + dx, y + dy, cz + dz, Material.GLASS_PANE);
                        else setType(r, cx + dx, y + dy, cz + dz, dy == 3 ? Material.CALCITE : Material.SPRUCE_PLANKS);
                    } else {
                        setType(r, cx + dx, y + dy, cz + dz, Material.AIR);
                    }
                }
            }
        }
        // Doorway
        setType(r, cx, y + 1, cz + hz, Material.AIR);
        setType(r, cx, y + 2, cz + hz, Material.AIR);
        // Roof
        for (int step = 0; step <= hx + 1; step++) {
            int ry = y + 4 + step;
            for (int dz = -hz - 1; dz <= hz + 1; dz++) {
                Material rm = mossyRoof && rnd.nextDouble() < 0.45 ? Material.MOSS_BLOCK : Material.DARK_OAK_PLANKS;
                setType(r, cx - (hx + 1 - step), ry, cz + dz, rm);
                setType(r, cx + (hx + 1 - step), ry, cz + dz, rm);
                if (snow && rnd.nextDouble() < 0.72) {
                    setSnow(r, cx - (hx + 1 - step), ry + 1, cz + dz);
                    setSnow(r, cx + (hx + 1 - step), ry + 1, cz + dz);
                }
            }
        }
        // Cozy chest inside some houses
        if (rnd.nextDouble() < 0.55) {
            int chestX = cx + 1;
            int chestZ = cz - 1;
            if (r.isInRegion(chestX, y + 1, chestZ)) {
                r.setType(chestX, y + 1, chestZ, Material.CHEST);
                BlockState st = r.getBlockState(chestX, y + 1, chestZ);
                if (st instanceof Chest chest) {
                    lootManager.fillInventory(chest.getBlockInventory(), StructureType.SMALL_HUT, cfg, rnd);
                    chest.update(true, false);
                }
            }
        }
    }

    private void buildTerracedField(LimitedRegion r, int cx, int cz, int rx, int rz, TerrainMath math, PluginConfig cfg) {
        for (int dx = -rx; dx <= rx; dx++) {
            for (int dz = -rz; dz <= rz; dz++) {
                int x = cx + dx, z = cz + dz;
                int y = math.sampleHeight(x, z, cfg);
                if (!r.isInRegion(x, y, z) || y <= cfg.getSeaLevel()) continue;
                boolean edge = Math.abs(dx) == rx || Math.abs(dz) == rz;
                if (edge) {
                    setType(r, x, y, z, Material.COBBLESTONE_WALL);
                } else if (dx == 0 && dz == 0) {
                    setType(r, x, y - 1, z, Material.WATER);
                } else {
                    setType(r, x, y - 1, z, Material.FARMLAND);
                    setType(r, x, y, z, Material.WHEAT);
                }
            }
        }
    }

    private void carvePath(LimitedRegion r, int x0, int z0, int x1, int z1, TerrainMath math, PluginConfig cfg, Random rnd) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
        if (steps == 0) return;
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            int px = (int) Math.round(x0 + (x1 - x0) * t + Math.sin(t * Math.PI * 2.0) * 1.2);
            int pz = (int) Math.round(z0 + (z1 - z0) * t);
            for (int dx = -1; dx <= 1; dx++) {
                int x = px + dx, z = pz;
                int y = math.sampleHeight(x, z, cfg);
                if (r.isInRegion(x, y - 1, z) && y > cfg.getSeaLevel()) {
                    setType(r, x, y - 1, z, rnd.nextDouble() < 0.7 ? Material.DIRT_PATH : Material.GRAVEL);
                    if (r.getType(x, y, z) == Material.SNOW) {
                        setType(r, x, y, z, Material.AIR);
                    }
                }
            }
        }
    }

    private void buildLampPost(LimitedRegion r, int x, int y, int z) {
        setType(r, x, y, z, Material.COBBLESTONE_WALL);
        setType(r, x, y + 1, z, Material.SPRUCE_FENCE);
        setType(r, x, y + 2, z, Material.SPRUCE_FENCE);
        setType(r, x, y + 3, z, Material.SPRUCE_FENCE);
        placeLantern(r, x, y + 4, z, false);
    }

    private void placeLantern(LimitedRegion r, int x, int y, int z, boolean hanging) {
        if (!r.isInRegion(x, y, z)) return;
        BlockData data = Bukkit.createBlockData(Material.LANTERN);
        if (data instanceof Lantern l) l.setHanging(hanging);
        r.setBlockData(x, y, z, data);
    }

    private void setSnow(LimitedRegion r, int x, int y, int z) {
        if (!r.isInRegion(x, y, z)) return;
        if (r.getType(x, y, z).isAir()) {
            BlockData d = Bukkit.createBlockData(Material.SNOW);
            if (d instanceof Snow s) s.setLayers(1);
            r.setBlockData(x, y, z, d);
        }
    }

    private void setType(LimitedRegion r, int x, int y, int z, Material m) {
        if (!r.isInRegion(x, y, z)) return;
        r.setType(x, y, z, m);
    }
}
