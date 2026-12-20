package com.customworldgen.command;

import com.customworldgen.CustomWorldGenerationPlugin;
import com.customworldgen.config.PluginConfig;
import com.customworldgen.noise.TerrainMath;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * Administrative command (/cwg reload|info|biome|weather) using Paper's Adventure Component API
 * with zero deprecated ChatColor usage.
 */
public final class CwgCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBS = List.of("reload", "info", "biome", "weather");
    private final CustomWorldGenerationPlugin plugin;

    public CwgCommand(CustomWorldGenerationPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("customworldgen.admin")) {
            sender.sendMessage(Component.text("Недостаточно прав для использования этой команды.", NamedTextColor.RED));
            return true;
        }
        String sub = args.length == 0 ? "info" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "reload" -> {
                plugin.reloadPluginConfig();
                sender.sendMessage(Component.text("[CustomWorldGeneration] Конфигурация перезагружена. ", NamedTextColor.GREEN)
                        .append(Component.text("Изменения плотности деревьев, структур, лута и погоды применены сразу.", NamedTextColor.GRAY)));
            }
            case "info" -> {
                PluginConfig cfg = plugin.getPluginConfig();
                sender.sendMessage(Component.text("=== CustomWorldGeneration 1.0.0 ===", NamedTextColor.AQUA));
                sender.sendMessage(Component.text("Режим TerraformGenerator: ", NamedTextColor.GRAY)
                        .append(Component.text(cfg.getIntegrationMode().name(), NamedTextColor.WHITE)));
                sender.sendMessage(Component.text("TerraformGenerator найден: ", NamedTextColor.GRAY)
                        .append(Component.text(plugin.getTerraformIntegration().isTerraformInstalled() ? "Да" : "Нет", NamedTextColor.WHITE)));
                sender.sendMessage(Component.text("Масштаб гор: ", NamedTextColor.GRAY)
                        .append(Component.text(String.valueOf(cfg.getMountainScale()), NamedTextColor.WHITE))
                        .append(Component.text(" | Линия снега: Y=", NamedTextColor.GRAY))
                        .append(Component.text(String.valueOf(cfg.getSnowlineHeight()), NamedTextColor.WHITE)));
                sender.sendMessage(Component.text("Деревни: ", NamedTextColor.GRAY)
                        .append(Component.text(String.valueOf(cfg.isVillagesEnabled()), NamedTextColor.WHITE))
                        .append(Component.text(" | Структуры: ", NamedTextColor.GRAY))
                        .append(Component.text(String.valueOf(cfg.isStructuresEnabled()), NamedTextColor.WHITE))
                        .append(Component.text(" | Зимняя погода: ", NamedTextColor.GRAY))
                        .append(Component.text(String.valueOf(cfg.isWinterWeather()), NamedTextColor.WHITE)));
            }
            case "biome" -> {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage(Component.text("Команда доступна только игроку.", NamedTextColor.YELLOW));
                    return true;
                }
                Location loc = p.getLocation();
                TerrainMath math = plugin.getChunkGenerator().getTerrainMath(p.getWorld().getSeed());
                TerrainMath.ColumnSample col = math.sample(loc.getBlockX(), loc.getBlockZ(), plugin.getPluginConfig());
                sender.sendMessage(Component.text("Зона: ", NamedTextColor.AQUA)
                        .append(Component.text(col.biome().getDisplayName(), NamedTextColor.WHITE))
                        .append(Component.text(" | Ванильный биом (снег): ", NamedTextColor.GRAY))
                        .append(Component.text(col.biome().getBukkitBiome().name(), NamedTextColor.WHITE))
                        .append(Component.text(" | Целевая высота: ", NamedTextColor.GRAY))
                        .append(Component.text(String.valueOf(col.height()), NamedTextColor.WHITE)));
            }
            case "weather" -> {
                if (sender instanceof Player p) {
                    World w = p.getWorld();
                    w.setThundering(false);
                    w.setStorm(true);
                    w.setWeatherDuration(6000);
                    sender.sendMessage(Component.text("Снегопад активирован в мире '" + w.getName() + "'.", NamedTextColor.AQUA));
                } else {
                    sender.sendMessage(Component.text("Выполните команду из игры, чтобы обновить погоду текущего мира.", NamedTextColor.YELLOW));
                }
            }
            default -> sender.sendMessage(Component.text("Использование: /cwg <reload|info|biome|weather>", NamedTextColor.YELLOW));
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return SUBS.stream().filter(s -> s.startsWith(prefix)).toList();
        }
        return List.of();
    }
}
