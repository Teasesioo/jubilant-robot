package com.customworldgen.populator;

import com.customworldgen.CustomWorldGenerationPlugin;
import com.customworldgen.config.PluginConfig;
import com.customworldgen.noise.TerrainMath;
import com.customworldgen.tree.TreeGenerator;
import com.customworldgen.tree.TreeStyle;
import com.customworldgen.world.WorldThemeBiome;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Populates each biome with bespoke organic trees while skipping reserved building footprints.
 */
public final class TreePopulator extends BlockPopulator {

    private final CustomWorldGenerationPlugin plugin;
    private final ConcurrentHashMap<Long, TerrainMath> terrainCache = new ConcurrentHashMap<>();

    public TreePopulator(CustomWorldGenerationPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void populate(@NotNull WorldInfo worldInfo, @NotNull Random random,
                         int chunkX, int chunkZ, @NotNull LimitedRegion limitedRegion) {
        PluginConfig cfg = plugin.getPluginConfig();
        if (!cfg.isCustomTrees() || cfg.getTreeDensityMultiplier() <= 0.0) {
            return;
        }
        long seed = worldInfo.getSeed();
        TerrainMath math = terrainCache.computeIfAbsent(seed, TerrainMath::new);

        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        TerrainMath.ColumnSample center = math.sample(baseX + 8, baseZ + 8, cfg);

        int attempts = switch (center.biome()) {
            case SNOWY_TAIGA -> 3;
            case BIRCH_WINTER -> 3;
            case SAKURA_HIGHLANDS -> 2;
            case AUTUMN_PEAKS -> 2;
            case MEADOW_VALLEY, COASTAL_CLIFFS -> 1;
            default -> 0;
        };
        if (attempts == 0) return;

        int scaledAttempts = Math.max(0, (int) Math.round(attempts * cfg.getTreeDensityMultiplier()));
        for (int i = 0; i < scaledAttempts; i++) {
            int wx = baseX + 2 + random.nextInt(12);
            int wz = baseZ + 2 + random.nextInt(12);

            if (plugin.getSpatialRegistry().isBlocked(seed, wx, wz, 5)) {
                continue;
            }
            TerrainMath.ColumnSample col = math.sample(wx, wz, cfg);
            if (col.biome().isWater() || col.height() <= cfg.getSeaLevel() + 1) continue;
            if (col.height() >= cfg.getSnowlineHeight() + 26) continue;
            if (math.sampleSlope(wx, wz, cfg) > 6) continue;

            if (!shouldSpawnForBiome(col.biome(), cfg, random)) continue;
            TreeStyle style = chooseStyle(col.biome(), cfg, random);
            if (style == null) continue;

            TreeGenerator.generate(limitedRegion, wx, col.height() + 1, wz, style, random, cfg.isSnowOnLeaves());
        }
    }

    private boolean shouldSpawnForBiome(WorldThemeBiome biome, PluginConfig cfg, Random rnd) {
        double chance = switch (biome) {
            case SNOWY_TAIGA, COASTAL_CLIFFS -> cfg.getSpruceChance();
            case BIRCH_WINTER -> cfg.getBirchChance();
            case SAKURA_HIGHLANDS -> cfg.getSakuraChance();
            case AUTUMN_PEAKS -> cfg.getAutumnChance();
            case MEADOW_VALLEY -> cfg.getOrganicChance() * 0.45;
            default -> 0.0;
        };
        return rnd.nextDouble() < chance;
    }

    private TreeStyle chooseStyle(WorldThemeBiome biome, PluginConfig cfg, Random rnd) {
        List<TreeStyle> candidates = new ArrayList<>();
        switch (biome) {
            case SNOWY_TAIGA, COASTAL_CLIFFS -> {
                addIfEnabled(candidates, cfg, TreeStyle.TALL_NARROW_SPRUCE);
                addIfEnabled(candidates, cfg, TreeStyle.WIDE_LOW_SPRUCE);
                addIfEnabled(candidates, cfg, TreeStyle.GNARLED_SPRUCE);
                addIfEnabled(candidates, cfg, TreeStyle.SPARSE_ASYMMETRIC_SPRUCE);
                addIfEnabled(candidates, cfg, TreeStyle.SLENDER_MOTTLED_SPRUCE);
            }
            case BIRCH_WINTER -> {
                addIfEnabled(candidates, cfg, TreeStyle.DETAILED_BIRCH);
                addIfEnabled(candidates, cfg, TreeStyle.CURVED_BRANCHING_BIRCH);
                addIfEnabled(candidates, cfg, TreeStyle.BROAD_CANOPY_BIRCH);
            }
            case SAKURA_HIGHLANDS -> {
                addIfEnabled(candidates, cfg, TreeStyle.SAKURA_COMPACT);
                addIfEnabled(candidates, cfg, TreeStyle.SAKURA_CURVED);
                addIfEnabled(candidates, cfg, TreeStyle.SAKURA_TALL_TIERED);
            }
            case AUTUMN_PEAKS -> {
                addIfEnabled(candidates, cfg, TreeStyle.AUTUMN_SWEEPING);
                addIfEnabled(candidates, cfg, TreeStyle.DECORATIVE_ORGANIC);
            }
            case MEADOW_VALLEY -> {
                addIfEnabled(candidates, cfg, TreeStyle.DECORATIVE_ORGANIC);
                addIfEnabled(candidates, cfg, TreeStyle.TWIN_TRUNK_ORGANIC);
                addIfEnabled(candidates, cfg, TreeStyle.SLENDER_MOTTLED_SPRUCE);
            }
            default -> {}
        }
        return candidates.isEmpty() ? null : candidates.get(rnd.nextInt(candidates.size()));
    }

    private void addIfEnabled(List<TreeStyle> list, PluginConfig cfg, TreeStyle style) {
        if (cfg.isTreeVarietyEnabled(style.getConfigKey())) {
            list.add(style);
        }
    }

    public void clearCache() {
        terrainCache.clear();
    }
}
