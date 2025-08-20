package co.AronHuisIn.faithly;

import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class TabComplete implements TabCompleter {
    private final Faithly plugin;

    public TabComplete (Faithly plugin) {
        this.plugin = plugin;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, Command cmd, @NotNull String alias, String[] args)
    {
        if (cmd.getName().equalsIgnoreCase("religion") && sender instanceof Player player)
        {

            List<String> argList = new ArrayList<>();
            ConfigurationSection religions = plugin.getConfig().getConfigurationSection("religions");

            if (args.length == 1) {
                argList.add("<религия>");
                if (sender.hasPermission("faithly.op")) argList.add("reload");
                if (religions != null) for (String religion : religions.getKeys(false)) {
                    String owner = plugin.getConfig().getString("religions." + religion + ".owner");
                    if (Objects.equals(owner, player.getName())) argList.add(religion);
                }
                if (!argList.contains(plugin.ATHEISM)) {
                    argList.add(plugin.ATHEISM);
                    argList.add(plugin.CHRISTIANITY);
                    argList.add(plugin.ISLAM);
                    argList.add(plugin.HINDUISM);
                }
                return argList.stream().filter(arg -> arg.startsWith(args[0])).collect(Collectors.toList());
            }

            if (args.length == 2) {
                if (plugin.getConfig().contains("religions." + args[0])) {
                    if (Objects.equals(plugin.getConfig().getString("religions." + args[0] + ".owner"), player.getName())) {
                        argList.add("block");
                        argList.add("allow");
                    }
                }
                else argList.add("create");
                return argList.stream().filter(arg -> arg.startsWith(args[1])).collect(Collectors.toList());
            }

            boolean blockMode = args[1].equals("block");
            boolean allowMode = args[1].equals("allow");

            if (blockMode || allowMode) {

                if (args.length == 3) {
                    argList.add("words");
                    argList.add("item");
                    argList.add("blocks");
                }

                if (args.length >= 4) {
                    if (args[2].equals("words")) {
                        if (blockMode) argList.add("<слово для блокировки>");
                        else {
                            List<String> SINS_talk = plugin.getConfig().getStringList("religions." + args[0] + ".blocked_talks");
                            argList.addAll(SINS_talk);
                        }
                    }
                    if (args[2].equals("item")) {
                        if (blockMode) for (Material material : Material.values()) {
                            if (material.isItem()) argList.add(material.name());
                        }
                        else {
                            List<String> SINS_items = plugin.getConfig().getStringList("religions." + args[0] + ".blocked_items");
                            argList.addAll(SINS_items);
                        }
                    }
                    if (args[2].equals("blocks")) {
                        if (blockMode) for (Material material : Material.values()) {
                            if (material.isBlock()) {
                                argList.add(material.name());
                            }
                        }
                        else {
                            List<String> SINS_blocks = plugin.getConfig().getStringList("religions." + args[0] + ".blocked_blocks");
                            argList.addAll(SINS_blocks);
                        }
                    }
                }

                String prefix = args.length >= 4 ? args[3] : args[2];
                return argList.stream().filter(arg -> arg.startsWith(prefix)).collect(Collectors.toList());
            }
            return argList;

        }

        return null; // default return
    }
}
