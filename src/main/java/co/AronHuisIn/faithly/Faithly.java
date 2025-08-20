package co.AronHuisIn.faithly;

import io.papermc.paper.event.player.AsyncChatEvent;
import io.papermc.paper.persistence.PersistentDataContainerView;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemDespawnEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public final class Faithly extends JavaPlugin implements Listener {

    NamespacedKey MEMBER_KEY = new NamespacedKey(this, "member");
    NamespacedKey RELIGION_KEY = new NamespacedKey(this, "religion");
    NamespacedKey MAIN_KEY = new NamespacedKey(this, "main");

    String CHRISTIANITY = "christianity";
    String ISLAM = "islam";
    String ATHEISM = "atheism";
    String HINDUISM = "hinduism";

    String AUTHOR = "CreateKesha";

    private PlayerConfig playerConfig; // Добавлено

    private final Map<Item, BukkitRunnable> activeSpheres = new HashMap<>();

    List<String> default_SINS_talk = Arrays.asList("лох", "пидор", "сука", "шлюха", "твоямать", "еблан", "соси", "я маг", "бога нет", "я атеист", "долбаеб", "долбаёб", "долбоеб", "долбоёб");

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent e) {
        Player player = e.getPlayer();
        if (!playerConfig.getConfig().contains("players." + player.getName())
                || !getConfig().contains("religions." + playerConfig.getConfig().getString("players." + player.getName()))) {
            playerConfig.getConfig().set("players." + player.getName(), ATHEISM);
            playerConfig.saveConfig();
        }

        clearInventoriesByNonExistReligions(player.getInventory());
    }

    private boolean religionNotExists(ItemStack item)
    {
        if (item == null) return false;
        PersistentDataContainerView pcdView = item.getPersistentDataContainer();
        String religion = pcdView.get(RELIGION_KEY, PersistentDataType.STRING);
        return religion != null && !getConfig().contains("religions." + religion);
    }

    public void clearInventoriesByNonExistReligions(Inventory inventory) {
        // Обрабатываем обычные слоты инвентаря
        for (int i = 0; i < inventory.getSize(); i++) {
            ItemStack item = inventory.getItem(i);
            if (religionNotExists(item)) inventory.setItem(i, null); // Удаляем предмет
        }

        // Если инвентарь — это PlayerInventory, обрабатываем броню
        if (inventory instanceof PlayerInventory playerInventory) {
            ItemStack[] armorContents = playerInventory.getArmorContents();
            for (int i = 0; i < armorContents.length; i++) {
                ItemStack item = inventory.getItem(i);
                if (religionNotExists(item)) inventory.setItem(i, null); // Удаляем предмет
            }
            playerInventory.setArmorContents(armorContents); // Обновляем броню
        }
    }

    @Override
    public void onEnable() {

        playerConfig = new PlayerConfig(this); // Добавлено

        Bukkit.getPluginManager().registerEvents(this,this);

        if (!playerConfig.getConfig().contains("religions.islam") || !playerConfig.getConfig().contains("religions.christianity") || !playerConfig.getConfig().contains("religions.hinduism")) {
            getConfig().set("religions.islam.blocked_items", Arrays.asList("porkchop", "COOKED_PORKCHOP"));
            getConfig().set("religions.islam.blocked_talks", default_SINS_talk);
            getConfig().set("religions.islam.owner", AUTHOR);
            getConfig().set("religions.hinduism.blocked_talks", default_SINS_talk);
            getConfig().set("religions.hinduism.blocked_items", Arrays.asList("BEEF", "COOKED_BEEF"));
            getConfig().set("religions.hinduism.owner", AUTHOR);
            getConfig().set("religions.christianity.owner", AUTHOR);
            getConfig().set("religions.christianity.blocked_talks", default_SINS_talk);
            getConfig().set("religions.atheism.owner", AUTHOR);
            getConfig().set("religions.atheism.blocked_talks", new ArrayList<>());
            getConfig().set("religions.atheism.blocked_items", new ArrayList<>());
            saveConfig();
        }

        Objects.requireNonNull(getCommand("religion")).setExecutor(new Commands(this));
        Objects.requireNonNull(getCommand("religion")).setTabCompleter(new TabComplete(this));

    }

    public PlayerConfig getPlayerConfig() {
        return playerConfig;
    }

    @EventHandler
    public void onChat(AsyncChatEvent event) {
        event.renderer((source, sourceDisplayName, message, viewer) -> {
            if (playerConfig.getConfig().contains("players." + source.getName()) && !Objects.requireNonNull(playerConfig.getConfig().getString("players." + source.getName())).equals(ATHEISM)) {
                String religion = playerConfig.getConfig().getString("players." + source.getName());
                if (getConfig().contains("religions." + religion)) {
                    String stringMessage = PlainTextComponentSerializer.plainText().serialize(message).replace(" ", "");
                    List<String> SINS_talk = getConfig().getStringList("religions." + religion + ".blocked_talks");

                    SINS_talk.forEach(talk -> {
                        if (stringMessage.toLowerCase().contains(talk.toLowerCase().replace(" ", ""))) GodsPunishment(source);
                        if (Objects.requireNonNull(getConfig().getString("religions." + religion + ".owner")).equals(source.getName())) {
                            for (int i = 0; i < 10; i++) GodsPunishment(source);
                        }
                    });
                }
            }
            return sourceDisplayName
                    .append(Component.text(": "))
                    .append(message);
        });
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!playerConfig.getConfig().contains("players." + player.getName())
                || !getConfig().contains("religions." + playerConfig.getConfig().getString("players." + player.getName()))) {
            playerConfig.getConfig().set("players." + player.getName(), ATHEISM);
            return;
        }
        String religion = playerConfig.getConfig().getString("players." + player.getName());
        List<String> SINS_items = getConfig().getStringList("religions." + religion + ".blocked_items");
        ItemStack itemInMainHand = player.getInventory().getItemInMainHand();
        ItemStack itemInOffHand = player.getInventory().getItemInOffHand();
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            Block clickedBlock = event.getClickedBlock();
            if (clickedBlock != null) {
                Material blockType = clickedBlock.getType();
                List<String> blockedBlocks = getConfig().getStringList("religions." + religion + ".blocked_blocks");

                if (blockedBlocks.contains(blockType.name())) {
                    GodsPunishment(player);
                    if (Objects.requireNonNull(getConfig().getString("religions." + religion + ".owner")).equals(player.getName())) {
                        for (int i = 0; i < 10; i++) GodsPunishment(player);
                    }
                    event.setCancelled(true);
                    return;
                }
            }
        }
        getLogger().warning(" - AAAAAAAAAA");
        if (itemInMainHand.isEmpty()) return;
        ItemMeta mainHandItemMeta = itemInMainHand.getItemMeta();
        PersistentDataContainer pdc = mainHandItemMeta.getPersistentDataContainer();
        String itemReligion = pdc.get(RELIGION_KEY, PersistentDataType.STRING);
        String oldOwner = getConfig().getString("religions." + itemReligion + ".owner");
        if (!pdc.has(RELIGION_KEY) && !SINS_items.isEmpty()) {
            for (String itemName : SINS_items) {
                Material material = Material.matchMaterial(itemName);
                if (Objects.requireNonNull(material).equals(itemInMainHand.getType())) {
                    GodsPunishment(player);
                    if (Objects.requireNonNull(getConfig().getString("religions." + religion + ".owner")).equals(player.getName())) {
                        for (int i = 0; i < 10; i++) GodsPunishment(player);
                    }
                    break;
                }
            }
        } else if (itemInMainHand.getItemMeta().getPersistentDataContainer().has(MAIN_KEY) && !itemInOffHand.isEmpty()) {
            Commands.SetReligionItem(itemInOffHand, itemReligion, this, true);
            pdc.remove(RELIGION_KEY);
            pdc.remove(MAIN_KEY);
            mainHandItemMeta.displayName(Component.translatable(itemInMainHand.translationKey()).decoration(TextDecoration.ITALIC, false));
            mainHandItemMeta.lore(List.of());
            itemInMainHand.setItemMeta(mainHandItemMeta);
            firework(player.getLocation(), Color.LIME, Color.PURPLE);
        }
        else {
            if (pdc.has(MAIN_KEY) && oldOwner != null && !oldOwner.equals(player.getName())) {
                playerConfig.getConfig().set("players." + oldOwner, ATHEISM); // Изменено
                getConfig().set("religions." + itemReligion + ".owner", player.getName());
                playerConfig.getConfig().set("players." + player.getName(), itemReligion); // Изменено
                player.showTitle(Title.title(Component.text("Поздравляю!")
                        .color(TextColor.color(0xFFA558)), Component.text("Вы новый владелец " + itemReligion)));
                Player oldPlayer = getServer().getPlayer(oldOwner);
                if (oldPlayer != null && oldPlayer.isOnline()) oldPlayer.showTitle(Title.title(Component.text("К сожалению...")
                        .color(TextColor.color(0x80FDFF)), Component.text("Вы больше не владелец " + itemReligion)));
            }
            else if (pdc.has(MEMBER_KEY) && !Objects.equals(playerConfig.getConfig().getString("players." + player.getName()), itemReligion)) {
                String member = pdc.get(MEMBER_KEY, PersistentDataType.STRING);
                if (member != null && member.isEmpty() && getConfig().get("religions." + itemReligion + ".owner") != player.getName()) {
                    pdc.set(MEMBER_KEY, PersistentDataType.STRING, player.getName());
                    List<Component> appendLore = new ArrayList<>();
                    appendLore.add(Component.newline());
                    appendLore.add(Component.text("(Использовано)"));
                    Objects.requireNonNull(mainHandItemMeta.lore()).addAll(appendLore);
                    playerConfig.getConfig().set("players." + player.getName(), itemReligion);
                    player.showTitle(Title.title(Component.text("Поздравляю!")
                            .color(TextColor.color(0xFFA558)), Component.text("Вы член " + itemReligion)));
                }

            }
            itemInMainHand.setItemMeta(mainHandItemMeta);
        }
        saveConfig();
        playerConfig.saveConfig();
    }
    @EventHandler
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Item item)) return;
        if (item.getHealth() - event.getFinalDamage() <= 0)
        {
            if (activeSpheres.containsKey(item))
            {
                activeSpheres.get(item).cancel();
                activeSpheres.remove(item);
            }
            KillReligion(item);
        }
    }

    private void KillReligion(Item itemEntity) {
        ItemStack item = itemEntity.getItemStack();
        PersistentDataContainerView persistentDataContainerView = item.getPersistentDataContainer();
        if (!persistentDataContainerView.has(RELIGION_KEY)) return;
        String religion = persistentDataContainerView.get(RELIGION_KEY, PersistentDataType.STRING);
        if (persistentDataContainerView.has(MAIN_KEY)) {
            Set<String> members = Objects.requireNonNull(playerConfig.getConfig().getConfigurationSection("players")).getKeys(false);
            getConfig().set("religions." + religion, null);
            for (String playerName : members) {
                if (Objects.requireNonNull(playerConfig.getConfig().getString("players." + playerName)).equalsIgnoreCase(religion)) {
                    playerConfig.getConfig().set("players." + playerName, ATHEISM);
                    Player player = getServer().getPlayer(playerName);
                    if (player != null) {
                        player.showTitle(Title.title(Component.text("Ваша религия пала")
                                .color(TextColor.color(0xFFA558)), Component.text("")));
                        clearInventoriesByNonExistReligions(player.getInventory());
                    }
                }
            }
            itemEntity.getWorld().playSound(itemEntity.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, 10, 3);
            List<Entity> entities = itemEntity.getNearbyEntities(5,5,5);
            entities.forEach(entity -> {
                if (entity instanceof Player) {
                    levitatePlayer((Player) entity, 2, 5);
                    pushAway((LivingEntity) entity, itemEntity.getLocation());
                }
            });
        }
        if (persistentDataContainerView.has(MEMBER_KEY)) {
            String member = persistentDataContainerView.get(MEMBER_KEY, PersistentDataType.STRING);
            if (member != null && Objects.equals(playerConfig.getConfig().getString("players." + member), religion) &&
                    !Objects.equals(getConfig().getString("religions." + religion + ".owner"), member)) {
                playerConfig.getConfig().set("players." + member, ATHEISM);
                firework(itemEntity.getLocation(), Color.AQUA, Color.FUCHSIA);
            }
        }
        saveConfig(); // Основной конфиг
        playerConfig.saveConfig(); // Конфиг игроков
    }

    public void firework(Location location, Color color, Color fade) {

        // Создаем объект Firework
        Firework firework = location.getWorld().spawn(location, Firework.class);

        // Создаем эффект для фейерверка
        FireworkEffect effect = FireworkEffect.builder()
                .withColor(color)           // Цвет огня
                .withFade(fade)          // Цвет исчезновения
                .with(FireworkEffect.Type.BALL)                // Тип эффекта (шар)
                .withTrail()                    // След
                .withFlicker()                  // Мерцание
                .build();

        // Получаем мета-данные фейерверка
        FireworkMeta meta = firework.getFireworkMeta();
        meta.addEffect(effect);           // Добавляем эффект
        meta.setPower(1);                 // Устанавливаем силу (влияет на высоту)

        firework.setFireworkMeta(meta);    // Применяем мета-данные к фейерверку

        // Подождем, чтобы фейерверк успел взорваться, и уничтожим его
        firework.detonate();               // Взорвать фейерверк
    }

    private void startParticleEffect(Item item, Particle particle) {
        BukkitRunnable task = new BukkitRunnable() {

            @Override
            public void run() {
                Commands.drawCircle(item.getLocation(), particle, 1, null);
            }
        };

        activeSpheres.put(item, task);
        task.runTaskTimer(this, 0, 15); // Запуск каждые 5 тиков
    }

    @EventHandler
    public void onItemDrop(PlayerDropItemEvent event) {
        Item droppedItem = event.getItemDrop();
        ItemStack itemStack = droppedItem.getItemStack();

        // Проверяем наличие компонента "religion"
        if (itemStack.hasItemMeta()) {
            PersistentDataContainer pdc = itemStack.getItemMeta().getPersistentDataContainer();
            if (pdc.has(RELIGION_KEY)) {
                // Создаём эффект вокруг предмета
                startParticleEffect(droppedItem, pdc.has(MAIN_KEY) ? Particle.ENCHANT : Particle.ITEM_SLIME);
            }
        }
    }

    @EventHandler
    public void onItemDespawn(ItemDespawnEvent event) {
        Item despawningItem = event.getEntity();

        getLogger().warning("Деспавн айтема + " + activeSpheres.containsKey(despawningItem));
        // Удаляем эффект, если предмет исчезает
        if (activeSpheres.containsKey(despawningItem)) {
            activeSpheres.get(despawningItem).cancel();
            getLogger().warning("Отмена activespheres");
            activeSpheres.remove(despawningItem);
            getLogger().warning("удаление");
            PersistentDataContainer pdc = despawningItem.getItemStack().getItemMeta().getPersistentDataContainer();
            if (pdc.has(RELIGION_KEY)) KillReligion(despawningItem);
        }
    }

    public void levitatePlayer(Player player, int level, int blocks) {
        int duration = (int) Math.ceil(blocks / (0.9 + 0.9 * level)) * 20;
        player.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, duration, level));
    }

    void pushAway(LivingEntity willBePushed, Location pushFrom) {
        try {
            willBePushed.setVelocity(pushFrom.toVector().subtract(willBePushed.getLocation().toVector()).normalize().multiply(-5));
        } catch (IllegalArgumentException ignored) {

        }
    }

    @EventHandler
    public void onPrepareItemCraft(PrepareItemCraftEvent event) {
        CraftingInventory craftingInventory = event.getInventory();
        ItemStack[] matrix = craftingInventory.getMatrix();

        ItemStack religionItem = null;
        ItemStack otherItem = null;

        for (ItemStack item : matrix) {
            if (item == null) continue;

            PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
            if (pdc.has(MEMBER_KEY)) {
                craftingInventory.setResult(null);
                return;
            }
            if (pdc.has(MAIN_KEY)) {
                if (religionItem != null) { // Уже есть religionItem
                    craftingInventory.setResult(null);
                    return;
                }
                religionItem = item;
            } else {
                if (otherItem != null) { // Уже есть otherItem
                    craftingInventory.setResult(null);
                    return;
                }
                otherItem = item;
            }
        }

        if (religionItem != null) {
            // Если есть religionItem, но нет otherItem или есть otherItem, но условия не выполнены
            if (otherItem == null || otherItem.getAmount() > 1) {
                craftingInventory.setResult(null);
            } else {
                // Условие для кастомного крафта: ровно один religionItem и один otherItem
                ItemStack result = otherItem.clone();
                String religionValue = religionItem.getItemMeta().getPersistentDataContainer()
                        .get(RELIGION_KEY, PersistentDataType.STRING);
                if (religionValue != null) { // Проверяем, что religionValue существует
                    Commands.SetReligionItem(result, religionValue, this, false);
                    craftingInventory.setResult(result);
                } else {
                    craftingInventory.setResult(null);
                }
            }
        }
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event)
    {
        ItemStack item = event.getItemInHand();
        if (item.getPersistentDataContainer().has(RELIGION_KEY, PersistentDataType.STRING)) event.setCancelled(true);
    }

    @EventHandler
    public void onInventoryOpen(InventoryOpenEvent event)
    {
        Inventory inventory = event.getInventory();

        clearInventoriesByNonExistReligions(inventory);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getClickedInventory() instanceof CraftingInventory craftingInventory) || !(event.getSlot() == 0)) return;
        ItemStack[] craftingMatrix = craftingInventory.getMatrix();

        ItemStack itemWithReligion = null; // Первый предмет с ключом "religion"
        int secondItemIndex = -1; // Индекс второго предмета

        // Проверяем предметы в сетке крафта
        for (int i = 0; i < craftingMatrix.length; i++) {
            ItemStack item = craftingMatrix[i];
            if (item == null || item.getType() == Material.AIR) continue;

            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                PersistentDataContainer pdc = meta.getPersistentDataContainer();
                if (pdc.has(RELIGION_KEY, PersistentDataType.STRING)) {
                    itemWithReligion = item;
                } else {
                    secondItemIndex = i;
                }
            }
        }

        // Если оба предмета найдены, обработка удаления
        if (itemWithReligion != null && secondItemIndex != -1) {
            // Оставляем первый предмет (с ключом "religion") нетронутым
            ItemStack updatedItem = itemWithReligion.clone();
            updatedItem.setAmount(itemWithReligion.getAmount()); // Устанавливаем изначальное количество
            craftingMatrix[secondItemIndex] = null; // Удаляем второй предмет

            // Оставляем результат крафта как есть, чтобы он был забран игроком
            ItemStack resultItem = craftingInventory.getResult();
            if (resultItem != null && !resultItem.getType().equals(Material.AIR)) {
                event.setCursor(resultItem);
            }

            // Обновляем крафтовую сетку
            craftingInventory.setMatrix(craftingMatrix);

        }
    }

    @EventHandler
    public void onItemPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        Item pickedUpItem = event.getItem();
        // Останавливаем эффект, если предмет поднимается
        if (activeSpheres.containsKey(pickedUpItem)) {
            activeSpheres.get(pickedUpItem).cancel();
            activeSpheres.remove(pickedUpItem);
        }
    }

    public void dropElytraAndBuckets(Player player) {
        // Инвентарь
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];
            if (item != null && (item.getType() == Material.ELYTRA || item.getType() == Material.WATER_BUCKET)) {
                player.getWorld().dropItemNaturally(player.getLocation(), item);
                player.getInventory().setItem(i, null);
            }
        }

        // Броня
        ItemStack[] armor = player.getInventory().getArmorContents();
        for (int i = 0; i < armor.length; i++) {
            ItemStack item = armor[i];
            if (item != null && (item.getType() == Material.ELYTRA || item.getType() == Material.WATER_BUCKET)) {
                player.getWorld().dropItemNaturally(player.getLocation(), item);
                armor[i] = null;
            }
        }
        player.getInventory().setArmorContents(armor);

        player.updateInventory();
    }

    public void GodsPunishment(Player player) {
        new BukkitRunnable() {

            @Override
            public void run() {
                getLogger().info("ой ща кого-то ебанет");
                double random = Math.random();
                if (random > 0.5)
                {
                    dropElytraAndBuckets(player);
                }
                if (random <= 0.5) player.getWorld().strikeLightning(player.getLocation());
                else if (random <= 0.85 && player.getLocation().y() < 400) levitatePlayer(player, 999, 999);
                else if (player.getLocation().y() < 400) player.teleport(player.getLocation().add(0, 2000, 0));
                playerConfig.getConfig().set("players." + player.getName(), ATHEISM); // Изменено
                saveConfig(); // Основной конфиг
                playerConfig.saveConfig(); // Конфиг игроков
                getLogger().info("ебануло");
            }
        }.runTask(this);
    }

    @Override
    public void onDisable() {
        saveConfig();
        playerConfig.saveConfig();
    }
}
