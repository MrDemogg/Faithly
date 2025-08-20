package co.AronHuisIn.faithly;

import com.destroystokyo.paper.ParticleBuilder;
import io.papermc.paper.persistence.PersistentDataContainerView;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class Commands implements CommandExecutor {
    @SuppressWarnings("unused")
    private final Faithly plugin;
    public Commands (Faithly plugin) {
        this.plugin = plugin;
    }


    public static void drawCircle(Location center, Particle particle, double radius, @Nullable Material material) {
        World world = center.getWorld();
        for (double t = 0; t <= 2*Math.PI*radius; t += 0.05) {
            double x = (radius * Math.cos(t)) + center.getX();
            double z = (center.getZ() + radius * Math.sin(t));

            Location particleLoc = new Location(center.getWorld(), x, center.getY() + 1, z);
            if (material == null) world.spawnParticle(particle, particleLoc, 1);
            else new ParticleBuilder(particle)
                    .location(particleLoc)
                    .data(material.createBlockData())
                    .receivers(50)
                    .spawn();
        }
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) return false;
        if (command.getName().equals("religion")) {
            if (args.length == 1) {
                if (args[0].equals(plugin.ISLAM) || args[0].equals(plugin.ATHEISM) || args[0].equals(plugin.CHRISTIANITY) || args[0].equals(plugin.HINDUISM)) {
                    // Изменено: работа с конфигом игроков
                    plugin.getPlayerConfig().getConfig().set("players." + player.getName(), args[0]);
                    plugin.getPlayerConfig().saveConfig();
                    return true;
                }
                else if (args[0].equalsIgnoreCase("reload") && player.hasPermission("faithly.op"))
                {
                    plugin.getPlayerConfig().reloadConfig();
                    plugin.reloadConfig();
                    sender.sendMessage("Перезагружено");
                }
            }
            if (args.length < 2) return false;
            boolean religionExists = plugin.getConfig().contains("religions." + args[0]);
            ItemStack item = player.getInventory().getItemInMainHand();
            if (item.isEmpty()) {
                sender.sendMessage(Component.text("Возьми предмет в руку").color(TextColor.color(0xFF806C)));
                return true;
            }
            if (!religionExists && item.getAmount() == 1) {
                if (args[1].equals("create")) {
                    String ownedReligion = isReligionOwner(player);
                    if (!ownedReligion.isEmpty()) {
                        sender.sendMessage(Component.text("Вы уже являетесь владельцем религии " + ownedReligion).color(TextColor.color(0xFF806C)));
                        sender.sendMessage(Component.text("Пожалуйста, сначала передайте владение другому игроку или уничтожьте её").color(TextColor.color(0xFF806C)));
                        return false;
                    }
                    SetReligionItem(item, args[0], plugin, true);
                    plugin.getConfig().set("religions." + args[0] + ".owner", player.getName());
                    plugin.getConfig().set("religions." + args[0] + ".blocked_talks", new ArrayList<>());
                    plugin.getConfig().set("religions." + args[0] + ".blocked_items", new ArrayList<>());
                    plugin.getConfig().set("religions." + args[0] + ".blocked_blocks", new ArrayList<>());
                    plugin.getPlayerConfig().getConfig().set("players." + player.getName(), args[0]);
                    player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_BREAK, 10, 1);
                    drawCircle(player.getLocation(), Particle.BLOCK, 6, Material.GOLD_BLOCK);
                    plugin.saveConfig();
                }
                else {
                    sender.sendMessage(Component.text("Неправильный запрос").color(TextColor.color(0xFF806C)));
                    return false;
                }
            }
            if (!(args[1].equals("block") || args[1].equals("allow")) || !(args[2].equals("item") || args[2].equals("words") || args[2].equals("blocks"))) return false;
            if (!Objects.requireNonNull(plugin.getConfig().getString("religions." + args[0] + ".owner")).equalsIgnoreCase(player.getName())) {
                sender.sendMessage(Component.text("Нет доступа").color(TextColor.color(0xFF806C)));
                return true;
            }
            PersistentDataContainerView persistentDataContainerView = item.getItemMeta().getPersistentDataContainer();
            if (!persistentDataContainerView.has(new NamespacedKey(plugin, "religion"))) {
                sender.sendMessage(Component.text("Возьми религиозный предмет").color(TextColor.color(0xFF806C)));
                return true;
            }
            List<String> SINS_talk = plugin.getConfig().getStringList("religions." + args[0] + ".blocked_talks");
            List<String> SINS_items = plugin.getConfig().getStringList("religions." + args[0] + ".blocked_items");
            List<String> SINS_blocks = plugin.getConfig().getStringList("religions." + args[0] + ".blocked_blocks"); // НОВОЕ: список блоков
            if (args[1].equals("block")) {
                if (args[2].equals("words")) {
                    SINS_talk.addAll(Arrays.asList(args).subList(3, args.length));
                }
                if (args[2].equals("item")) {
                    if (Material.getMaterial(args[3].toUpperCase()) == null) {
                        sender.sendMessage(Component.text("Материала не существует или в названии ошибка мб").color(TextColor.color(0xFF806C)));
                        return true;
                    }
                    if (!SINS_items.contains(args[3].toUpperCase())) SINS_items.add(args[3].toUpperCase());
                }
                if (args[2].equals("blocks")) {
                    Material blockMaterial = Material.getMaterial(args[3].toUpperCase());
                    if (blockMaterial == null || !blockMaterial.isBlock()) {
                        sender.sendMessage(Component.text("Такого блока не существует или это не блок").color(TextColor.color(0xFF806C)));
                        return true;
                    }
                    if (!SINS_blocks.contains(args[3].toUpperCase())) {
                        SINS_blocks.add(args[3].toUpperCase());
                    }
                }
            }

            if (args[1].equals("allow")) {
                if (args[2].equals("words")) {
                    SINS_talk.removeAll(Arrays.asList(args).subList(3, args.length));
                }
                if (args[2].equals("item")) {
                    SINS_items.remove(args[3].toUpperCase());
                }
                if (args[2].equals("blocks")) {
                    SINS_blocks.remove(args[3].toUpperCase());
                }
            }
            sender.sendMessage(Component.text("Изменения выполнены").color(TextColor.color(0xA6FF6A)));
            plugin.getConfig().set("religions." + args[0] + ".blocked_talks", SINS_talk);
            plugin.getConfig().set("religions." + args[0] + ".blocked_items", SINS_items);
            plugin.getConfig().set("religions." + args[0] + ".blocked_blocks", SINS_blocks); // НОВОЕ
            plugin.getPlayerConfig().getConfig().set("players." + player.getName(), args[0]);

            plugin.saveConfig();
        }
        return true;
    }

    public String isReligionOwner(Player player)
    {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("religions");

        if (section != null) for (String key : section.getKeys(false)) {
            String owner = section.getString(key + ".owner");
            if (owner != null && owner.equalsIgnoreCase(player.getName()) &&
                    !key.equals(plugin.ATHEISM) && !key.equals(plugin.ISLAM) && !key.equals(plugin.HINDUISM)
            && !key.equals(plugin.CHRISTIANITY)) return key;
        }

        return "";
    }



    public static void SetReligionItem(ItemStack item, String religion, Faithly plugin, boolean isMain) {
        ItemMeta itemMeta = item.getItemMeta();
        // Получение перевода
        // Создаем TranslatableComponent для оригинального имени предмета
        TranslatableComponent baseName = Component.translatable(item.translationKey());

        // Добавляем пользовательский текст желтым цветом
        Component customName = Component.text(" " + religion, NamedTextColor.YELLOW);

        // Соединяем название предмета и пользовательский текст
        Component finalName = baseName.append(customName).decoration(TextDecoration.ITALIC, false);
        PersistentDataContainer persistentDataContainer = itemMeta.getPersistentDataContainer();
        persistentDataContainer.set(plugin.RELIGION_KEY, PersistentDataType.STRING, religion);
        TextComponent lore;
        if (isMain) {
            lore = Component.text("Владелец предмета - владелец религии")
                    .color(TextColor.color(0xFF5854));
            persistentDataContainer.set(plugin.MAIN_KEY, PersistentDataType.BOOLEAN, true);
        }
        else {
            lore = Component.text("Приглашение в религию")
                    .color(TextColor.color(0x42F7A2));
            persistentDataContainer.set(plugin.MEMBER_KEY, PersistentDataType.STRING, "");
        }
        lore.append(Component.newline()).append(Component.text("ПКМ в воздух для принятия"))
                .append(Component.newline()).append(Component.text("(Если еще не принято)"));
        itemMeta.displayName(finalName);

        itemMeta.lore(List.of(lore));

        item.setItemMeta(itemMeta);
    }
}
