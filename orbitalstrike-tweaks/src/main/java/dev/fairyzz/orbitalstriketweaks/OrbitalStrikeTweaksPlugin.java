package dev.fairyzz.orbitalstriketweaks;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.concurrent.ThreadLocalRandom;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Random;
import me.fairyzz.orbitalstrike.OrbitalStrikePlugin;
import me.fairyzz.orbitalstrike.strikes.StabStrike;
import org.bukkit.ChatColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.ChunkGenerator.ChunkData;
import org.bukkit.generator.WorldInfo;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.LargeFireball;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Warden;
import org.bukkit.entity.Wither;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

public final class OrbitalStrikeTweaksPlugin extends JavaPlugin implements Listener {
    private static final String THUNDER_DUNGEON_WORLD_NAME = "thunder-dungeon";
    private static final double THUNDER_DAMAGE = 7.0;
    private static final double DUNGEON_STAB_DAMAGE = 8.0;
    private NamespacedKey beamRodKey;
    private NamespacedKey fireballRodKey;
    private NamespacedKey fireballKey;
    private NamespacedKey megaFireballRodKey;
    private NamespacedKey dungeonRodKey;
    private NamespacedKey thunderRodKey;
    private NamespacedKey tetherRodKey;
    private NamespacedKey tetherPlayerKey;
    private NamespacedKey tetherUsesKey;
    private final Map<UUID, UUID> tetherSavedPlayers = new HashMap<>();
    private OrbitalStrikePlugin orbitalStrike;
    private double minimumTntDamage;
    private double maximumTntDamage;
    private double beamDamage;
    private int beamDistance;
    private double beamRadius;
    private int beamExpansionTicks;
    private int beamParticlesPerRing;
    private int beamSonicBoomParticles;
    private int continuousBeamDurationTicks;
    private double continuousBeamDamage;
    private int continuousBeamDamageIntervalTicks;
    private boolean continuousBeamLightningHitsGround;
    private double fireballDamage;
    private int fireballDurationTicks;
    private int fireballsPerTick;
    private double fireballRadius;
    private double fireballHeight;
    private double fireballSpread;
    private float fireballExplosionYield;
    private boolean consumeFireballRod;
    private int thunderStrikeCount;
    private int thunderStrikeIntervalTicks;
    private int thunderRange;
    private int thunderCooldownSeconds;
    private double thunderRadius;
    private boolean consumeThunderRod;
    private double megaFireballDamage;
    private double megaFireballExplosionRadius;
    private int megaFireballCraterRadius;
    private float megaFireballYield;
    private double megaFireballSpawnHeight;
    private double megaFireballFallSpeed;
    private int megaFireballLifetimeTicks;
    private int megaFireballParticleCount;
    private boolean consumeMegaFireballRod;
    private int thunderDungeonDurationTicks;
    private int thunderDungeonStrikeIntervalTicks;
    private int thunderDungeonStrikeRadius;
    private final Map<UUID, Long> thunderCooldowns = new HashMap<>();
    private final Map<UUID, Set<UUID>> trackedPearls = new HashMap<>();
    private final Set<UUID> thunderDungeonPlayers = new HashSet<>();
    private boolean thunderDungeonActive;
    private final Set<UUID> totemProtected = new HashSet<>();
    private StabStrike stabStrike;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (getConfig().getInt("thunder-dungeon.duration-ticks", 500) == 500) {
            getConfig().set("thunder-dungeon.duration-ticks", 1000);
            saveConfig();
        }
        loadConfiguration();

        beamRodKey = new NamespacedKey(this, "beam_rod");
        fireballRodKey = new NamespacedKey(this, "fireball_rod");
        fireballKey = new NamespacedKey(this, "orbital_fireball");
        megaFireballRodKey = new NamespacedKey(this, "mega_fireball_rod");
        dungeonRodKey = new NamespacedKey(this, "dungeon_fishing_rod");
        thunderRodKey = new NamespacedKey(this, "thunder_rod");
        tetherRodKey = new NamespacedKey(this, "tether_fishing_rod");
        tetherPlayerKey = new NamespacedKey(this, "tether_saved_player");
        tetherUsesKey = new NamespacedKey(this, "tether_uses");
        orbitalStrike = (OrbitalStrikePlugin) getServer().getPluginManager().getPlugin("OrbitalStrike");
        if (orbitalStrike == null) {
            throw new IllegalStateException("OrbitalStrike is required.");
        }
        stabStrike = new StabStrike(orbitalStrike);

        getServer().getPluginManager().registerEvents(this, this);
    }

    @Override
    public void onDisable() {
        World dungeonWorld = Bukkit.getWorld(THUNDER_DUNGEON_WORLD_NAME);
        if (dungeonWorld != null) resetThunderDungeonWorld(dungeonWorld);
        thunderDungeonActive = false;
        thunderDungeonPlayers.clear();
        trackedPearls.clear();
    }

    private void loadConfiguration() {
        minimumTntDamage = getConfig().getDouble("tnt-damage.minimum-hearts", 4.0) * 2;
        maximumTntDamage = getConfig().getDouble("tnt-damage.maximum-hearts", 6.0) * 2;
        beamDamage = getConfig().getDouble("beam.damage-hearts", 4.0) * 2;
        beamDistance = getConfig().getInt("beam.distance", 160);
        beamRadius = getConfig().getDouble("beam.radius", 2.0);
        beamExpansionTicks = getConfig().getInt("beam.expansion-ticks", 20);
        beamParticlesPerRing = getConfig().getInt("beam.particles-per-ring", 144);
        beamSonicBoomParticles = getConfig().getInt("beam.sonic-boom-particles", 8);
        continuousBeamDurationTicks = getConfig().getInt(
                "beam.continuous.lightning.duration-ticks", 60);
        continuousBeamDamage = getConfig().getDouble(
                "beam.continuous.lightning.damage-hearts", 1.0) * 2;
        continuousBeamDamageIntervalTicks = getConfig().getInt(
                "beam.continuous.lightning.interval-ticks", 10);
        continuousBeamLightningHitsGround = getConfig().getBoolean(
                "beam.continuous.lightning.hit-ground", true);
        fireballDamage = getConfig().getDouble("fireball.damage-hearts", 1.5) * 2;
        fireballDurationTicks = getConfig().getInt("fireball.duration-ticks", 200);
        fireballsPerTick = getConfig().getInt("fireball.fireballs-per-tick", 4);
        fireballRadius = getConfig().getDouble("fireball.radius", 32.0);
        fireballHeight = getConfig().getDouble("fireball.height", 20);
        fireballSpread = getConfig().getDouble("fireball.spread", 1.5);
        fireballExplosionYield = (float) getConfig().getDouble("fireball.explosion-yield", 2.0);
        consumeFireballRod = getConfig().getBoolean("fireball.consume-rod", true);
        thunderStrikeCount = 3;
        thunderStrikeIntervalTicks = Math.max(20, getConfig().getInt("thunder.interval-ticks", 20));
        thunderRange = getConfig().getInt("thunder.range", 160);
        thunderCooldownSeconds = getConfig().getInt("thunder.cooldown-seconds", 10);
        thunderRadius = getConfig().getDouble("thunder.radius", 2.5);
        consumeThunderRod = getConfig().getBoolean("thunder.consume-rod", true);
        megaFireballDamage = Math.min(5.0,
                getConfig().getDouble("mega-fireball.damage-hearts", 5.0)) * 2;
        megaFireballExplosionRadius = getConfig().getDouble("mega-fireball.explosion-radius", 12.0);
        megaFireballCraterRadius = getConfig().getInt("mega-fireball.crater-radius", 20);
        megaFireballYield = (float) getConfig().getDouble("mega-fireball.explosion-yield", 12.0);
        megaFireballSpawnHeight = getConfig().getDouble("mega-fireball.spawn-height", 32.0);
        megaFireballFallSpeed = getConfig().getDouble("mega-fireball.fall-speed", 0.35);
        megaFireballLifetimeTicks = getConfig().getInt("mega-fireball.lifetime-ticks", 100);
        megaFireballParticleCount = getConfig().getInt("mega-fireball.particles", 24);
        consumeMegaFireballRod = getConfig().getBoolean("mega-fireball.consume-rod", true);
        thunderDungeonDurationTicks = getConfig().getInt("thunder-dungeon.duration-ticks", 1000);
        thunderDungeonStrikeIntervalTicks = getConfig().getInt(
                "thunder-dungeon.strike-interval-ticks", 15);
        thunderDungeonStrikeRadius = getConfig().getInt("thunder-dungeon.strike-radius", 20);

        if (!Double.isFinite(minimumTntDamage) || !Double.isFinite(maximumTntDamage)
                || !Double.isFinite(beamDamage) || !Double.isFinite(fireballDamage)
                || minimumTntDamage < 0
                || maximumTntDamage < minimumTntDamage || beamDamage < 0
                || fireballDamage < 0                 || beamDistance < 1 || beamRadius <= 0
                || beamExpansionTicks < 1 || beamParticlesPerRing < 1
                || beamSonicBoomParticles < 0 || fireballDurationTicks < 1
                || fireballsPerTick < 1 || fireballRadius < 0 || fireballHeight < 1
                || fireballSpread < 0 || fireballExplosionYield < 0
                || continuousBeamDurationTicks < 1 || continuousBeamDamage < 0
                || continuousBeamDamageIntervalTicks < 1 || thunderStrikeCount < 1
                || thunderStrikeIntervalTicks < 1 || thunderRange < 1
                || thunderCooldownSeconds < 1 || !Double.isFinite(thunderRadius)
                || thunderRadius <= 0 || !Double.isFinite(megaFireballDamage)
                || !Double.isFinite(megaFireballExplosionRadius)
                || !Float.isFinite(megaFireballYield)
                || !Double.isFinite(megaFireballSpawnHeight)
                || !Double.isFinite(megaFireballFallSpeed)
                || megaFireballDamage < 0 || megaFireballExplosionRadius <= 0
                || megaFireballCraterRadius < 1 || megaFireballCraterRadius > 24
                || megaFireballYield < 0 || megaFireballSpawnHeight < 1
                || megaFireballFallSpeed <= 0 || megaFireballLifetimeTicks < 1
                || megaFireballParticleCount < 0 || thunderDungeonDurationTicks < 1
                || thunderDungeonStrikeIntervalTicks < 1 || thunderDungeonStrikeRadius < 1) {
            throw new IllegalStateException("OrbitalStrikeTweaks configuration contains invalid values.");
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("orbitaltweaks")) {
            if (args.length != 1 || !args[0].equalsIgnoreCase("reload")) return false;
            reloadConfig();
            loadConfiguration();
            sender.sendMessage(ChatColor.GREEN + "OrbitalStrikeTweaks configuration reloaded.");
            return true;
        }
        String commandName = command.getName().toLowerCase(java.util.Locale.ROOT);
        boolean beam = commandName.equals("beamrod") || label.equalsIgnoreCase("continuousbeamrod");
        boolean fireball = commandName.equals("fireballrod");
        boolean mega = commandName.equals("megafireballrod");
        boolean dungeon = commandName.equals("dungeonrod");
        boolean tether = commandName.equals("tetherrod");
        boolean thunder = commandName.equals("thunderrod");
        if (!beam && !fireball && !mega && !dungeon && !tether && !thunder) return false;
        if (args.length > 1) return false;

        Player target;
        if (args.length == 1) {
            target = getServer().getPlayerExact(args[0]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "That player is not online.");
                return true;
            }
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            sender.sendMessage(ChatColor.RED + "Specify a player from the console.");
            return true;
        }

        boolean continuousBeam = label.equalsIgnoreCase("continuousbeamrod");
        ItemStack rod = mega ? createMegaFireballRod()
                : dungeon ? createDungeonRod()
                : tether ? createTetherRod()
                : thunder ? createThunderRod()
                : beam ? createBeamRod(continuousBeam)
                : createFireballRod();
        target.getInventory().addItem(rod).values()
                .forEach(item -> target.getWorld().dropItemNaturally(target.getLocation(), item));
        String rodName = mega ? "Massive Fireball"
                : dungeon ? "Thunder Dungeon"
                : thunder ? "Thunder"
                : tether ? "Two-Use Tether"
                : beam ? (continuousBeam ? "Continuous Beam" : "Beam")
                : "Fireball";
        target.sendMessage(ChatColor.GOLD + "You received a " + rodName + " fishing rod.");
        if (!sender.equals(target)) {
            sender.sendMessage(ChatColor.GREEN + "Gave a " + rodName
                    + " fishing rod to " + target.getName() + ".");
        }
        return true;
    }

    private ItemStack createBeamRod(boolean continuous) {
        ItemStack rod = new ItemStack(Material.FISHING_ROD);
        ItemMeta meta = rod.getItemMeta();
        meta.setDisplayName(ChatColor.DARK_PURPLE + "" + ChatColor.BOLD
                + (continuous ? "Continuous Beam" : "Beam"));
        meta.setLore(java.util.List.of(
                ChatColor.GRAY + (continuous
                        ? "Right-click to fire three seconds of 3x3 lightning."
                        : "Right-click to fire a sonic beam at your crosshair."),
                ChatColor.RED + (continuous
                        ? "Deals " + formatHearts(continuousBeamDamage)
                                + " of true damage per lightning strike."
                        : "Deals " + formatHearts(beamDamage) + " of true damage.")
        ));
        meta.getPersistentDataContainer().set(beamRodKey, PersistentDataType.STRING,
                continuous ? "continuous" : "impact");
        Damageable damageable = (Damageable) meta;
        damageable.setDamage(rod.getType().getMaxDurability() - 1);
        rod.setItemMeta(meta);
        return rod;
    }

    private ItemStack createFireballRod() {
        ItemStack rod = new ItemStack(Material.FISHING_ROD);
        ItemMeta meta = rod.getItemMeta();
        meta.setDisplayName(ChatColor.GOLD + "" + ChatColor.BOLD + "Fireball");
        meta.setLore(java.util.List.of(
                ChatColor.GRAY + "Pull to rain fireballs at your target.",
                ChatColor.RED + "Each fireball deals "
                        + formatHearts(fireballDamage) + " of true damage."
        ));
        meta.getPersistentDataContainer().set(fireballRodKey, PersistentDataType.BYTE, (byte) 1);
        rod.setItemMeta(meta);
        return rod;
    }

    private ItemStack createMegaFireballRod() {
        ItemStack rod = new ItemStack(Material.FISHING_ROD);
        ItemMeta meta = rod.getItemMeta();
        meta.setDisplayName(ChatColor.RED + "" + ChatColor.BOLD + "Massive Fireball");
        meta.setLore(java.util.List.of(
                ChatColor.GRAY + "Pull to mark a target, then escape before impact.",
                ChatColor.RED + "Impact deals 6 hearts and creates a massive crater."
        ));
        meta.getPersistentDataContainer().set(megaFireballRodKey, PersistentDataType.BYTE, (byte) 1);
        Damageable damageable = (Damageable) meta;
        damageable.setDamage(rod.getType().getMaxDurability() - 1);
        rod.setItemMeta(meta);
        return rod;
    }

    private ItemStack createDungeonRod() {
        ItemStack rod = new ItemStack(Material.FISHING_ROD);
        ItemMeta meta = rod.getItemMeta();
        meta.setDisplayName(ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "Thunder Dungeon");
        meta.setLore(java.util.List.of(
                ChatColor.GRAY + "Hook a player to send both of you into the storm.",
                ChatColor.GRAY + "The arena lasts "
                        + String.format(java.util.Locale.ROOT, "%.1f",
                        thunderDungeonDurationTicks / 20.0) + " seconds."
        ));
        meta.getPersistentDataContainer().set(dungeonRodKey, PersistentDataType.BYTE, (byte) 1);
        Damageable damageable = (Damageable) meta;
        damageable.setDamage(rod.getType().getMaxDurability() - 1);
        rod.setItemMeta(meta);
        return rod;
    }

    private ItemStack createThunderRod() {
        ItemStack rod = new ItemStack(Material.FISHING_ROD);
        ItemMeta meta = rod.getItemMeta();
        meta.setDisplayName(ChatColor.AQUA + "" + ChatColor.BOLD + "Thunder Rod");
        meta.setLore(java.util.List.of(
                ChatColor.GRAY + "Right-click to call down " + thunderStrikeCount
                        + " lightning strikes at your crosshair.",
                ChatColor.GRAY + "Each hit deals " + formatHearts(THUNDER_DAMAGE)
                        + " in a " + String.format(java.util.Locale.ROOT, "%.0f",
                        thunderRadius * 2) + "-block circular area.",
                ChatColor.GRAY + "Automatically targets a mob or player under your crosshair.",
                ChatColor.RED + "Cooldown: " + thunderCooldownSeconds + " seconds."
        ));
        meta.getPersistentDataContainer().set(thunderRodKey, PersistentDataType.BYTE, (byte) 1);
        rod.setItemMeta(meta);
        return rod;
    }

    private ItemStack createTetherRod() {
        ItemStack rod = new ItemStack(Material.FISHING_ROD);
        ItemMeta meta = rod.getItemMeta();
        meta.setDisplayName(ChatColor.YELLOW + "" + ChatColor.BOLD + "Tether Fishing Rod");
        meta.setLore(java.util.List.of(
                ChatColor.GRAY + "First pull: save the hooked player.",
                ChatColor.GRAY + "Second pull: teleport the saved player to you.",
                ChatColor.RED + "Durability: 2 uses"
        ));
        meta.getPersistentDataContainer().set(tetherRodKey, PersistentDataType.INTEGER, 2);
        meta.getPersistentDataContainer().set(tetherUsesKey, PersistentDataType.INTEGER, 2);
        Damageable damageable = (Damageable) meta;
        damageable.setDamage(rod.getType().getMaxDurability() - 3);
        rod.setItemMeta(meta);
        return rod;
    }

    private boolean isBeamRod(ItemStack item) {
        return item != null && item.getType() == Material.FISHING_ROD
                && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(beamRodKey, PersistentDataType.STRING);
    }

    private boolean isFireballRod(ItemStack item) {
        return item != null && item.getType() == Material.FISHING_ROD
                && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(fireballRodKey, PersistentDataType.BYTE);
    }

    private boolean isMegaFireballRod(ItemStack item) {
        return item != null && item.getType() == Material.FISHING_ROD
                && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(megaFireballRodKey, PersistentDataType.BYTE);
    }

    private boolean isDungeonRod(ItemStack item) {
        return item != null && item.getType() == Material.FISHING_ROD
                && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(dungeonRodKey, PersistentDataType.BYTE);
    }

    private boolean isThunderRod(ItemStack item) {
        return item != null && item.getType() == Material.FISHING_ROD
                && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(thunderRodKey, PersistentDataType.BYTE);
    }

    private boolean isTetherRod(ItemStack item) {
        return item != null && item.getType() == Material.FISHING_ROD
                && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(tetherRodKey, PersistentDataType.INTEGER);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onOrbitalTntDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof TNTPrimed tnt)) return;
        String strikeType = orbitalStrike.getStrikeType(tnt);
        if (strikeType == null) return;

        if (event.getEntity() instanceof Player player
                && totemProtected.contains(player.getUniqueId())) {
            event.setCancelled(true);
            return;
        }
        if ("stab".equalsIgnoreCase(strikeType)) {
            event.setDamage(DUNGEON_STAB_DAMAGE);
            return;
        }
        double damage = minimumTntDamage == maximumTntDamage
                ? minimumTntDamage
                : ThreadLocalRandom.current().nextDouble(minimumTntDamage, maximumTntDamage);
        event.setDamage(damage);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onTotemResurrect(EntityResurrectEvent event) {
        if (!(event.getEntity() instanceof Player player) || event.isCancelled()) return;
        UUID id = player.getUniqueId();
        totemProtected.add(id);
        new BukkitRunnable() {
            @Override
            public void run() {
                totemProtected.remove(id);
            }
        }.runTaskLater(this, 2L);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerFish(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.REEL_IN) return;

        Player player = event.getPlayer();
        ItemStack beamRod = findHeldBeamRod(player);
        if (beamRod != null) {
            event.setCancelled(true);
            String variant = beamRod.getItemMeta().getPersistentDataContainer()
                    .getOrDefault(beamRodKey, PersistentDataType.STRING, "impact");
            beamRod.setAmount(0);
            if ("continuous".equals(variant)) fireContinuousBeam(player);
            else fireBeam(player);
            return;
        }

        ItemStack held = findHeldSpecialRod(player);
        if (held == null) return;
        event.setCancelled(true);
        if (isMegaFireballRod(held)) {
            if (consumeMegaFireballRod) held.setAmount(held.getAmount() - 1);
            fireMegaFireball(player);
        } else if (isDungeonRod(held) && event.getCaught() instanceof Player target) {
            enterThunderDungeon(player, target, held);
        } else if (isTetherRod(held) && event.getCaught() instanceof Player target) {
            tetherPull(player, target, held);
        }
    }

    private ItemStack findHeldBeamRod(Player player) {
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        if (isBeamRod(mainHand)) return mainHand;
        ItemStack offHand = player.getInventory().getItemInOffHand();
        return isBeamRod(offHand) ? offHand : null;
    }

    private ItemStack findHeldSpecialRod(Player player) {
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        if (isMegaFireballRod(mainHand) || isDungeonRod(mainHand) || isTetherRod(mainHand)) return mainHand;
        ItemStack offHand = player.getInventory().getItemInOffHand();
        if (isMegaFireballRod(offHand) || isDungeonRod(offHand) || isTetherRod(offHand)) return offHand;
        return null;
    }

    private LivingEntity findLookedAtPlayer(Player player, double distance) {
        Location origin = player.getEyeLocation();
        Vector direction = origin.getDirection().normalize();
        RayTraceResult entityHit = player.getWorld().rayTraceEntities(
                origin, direction, distance, 0.8,
                entity -> entity instanceof Player target
                        && !target.equals(player) && !target.isDead());
        if (entityHit == null || !(entityHit.getHitEntity() instanceof Player target)) return null;
        RayTraceResult blockHit = player.getWorld().rayTraceBlocks(origin, direction, distance);
        if (blockHit != null
                && blockHit.getHitPosition().distance(origin.toVector())
                < entityHit.getHitPosition().distance(origin.toVector())) return null;
        return target;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR
                && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack interactedItem = event.getItem();
        if (isTetherRod(interactedItem)) {
            event.setCancelled(true);
            LivingEntity lookedAt = findLookedAtPlayer(player, 64.0);
            if (lookedAt instanceof Player target) {
                tetherPull(player, target, interactedItem);
            } else if (tetherSavedPlayers.containsKey(player.getUniqueId())) {
                tetherPull(player, null, interactedItem);
            } else {
                player.sendMessage(ChatColor.RED + "Look at a player to save them.");
            }
            return;
        }
        if (isDungeonRod(interactedItem)) {
            event.setCancelled(true);
            LivingEntity lookedAt = findLookedAtPlayer(player, 64.0);
            if (lookedAt instanceof Player target) {
                enterThunderDungeon(player, target, interactedItem);
            } else {
                player.sendMessage(ChatColor.RED + "Look at a player to enter the Thunder Dungeon.");
            }
            return;
        }
        if (isThunderRod(interactedItem)) {
            event.setCancelled(true);
            long now = System.currentTimeMillis();
            long expiration = thunderCooldowns.getOrDefault(player.getUniqueId(), 0L);
            if (expiration > now) {
                player.sendMessage(ChatColor.RED + "Thunder is ready in "
                        + Math.max(1, (expiration - now + 999L) / 1000L) + " seconds.");
                return;
            }
            thunderCooldowns.put(player.getUniqueId(),
                    now + thunderCooldownSeconds * 1000L);
            if (consumeThunderRod) interactedItem.setAmount(interactedItem.getAmount() - 1);
            fireThunder(player);
            return;
        }
        ItemStack fireballRod = isFireballRod(interactedItem) ? interactedItem : null;
        if (fireballRod == null) return;

        event.setCancelled(true);
        if (consumeFireballRod) fireballRod.setAmount(fireballRod.getAmount() - 1);
        fireFireballs(player);
    }

    private void fireBeam(Player player) {
        Location origin = player.getEyeLocation();
        Vector direction = origin.getDirection().normalize();
        Location impact = traceImpact(player, origin, direction);
        if (impact == null) return;

        player.getWorld().playSound(impact, Sound.ENTITY_WARDEN_SONIC_CHARGE, 1.0f, 0.7f);
        player.getWorld().playSound(impact, Sound.ENTITY_WARDEN_SONIC_BOOM, 1.0f, 0.8f);
        expandSonicBall(impact);

        for (Entity entity : impact.getWorld().getNearbyEntities(impact, beamRadius, beamRadius, beamRadius)) {
            if (!(entity instanceof LivingEntity target) || target.isDead()) continue;
            if (target.getLocation().distanceSquared(impact) > beamRadius * beamRadius) continue;
            applyTrueDamage(target, player, beamDamage);
        }
    }

    private Location traceImpact(Player player, Location origin, Vector direction) {
        return traceImpact(player, origin, direction, beamDistance);
    }

    private Location traceImpact(Player player, Location origin, Vector direction, double range) {
        RayTraceResult blockHit = player.getWorld().rayTraceBlocks(origin, direction, range);
        RayTraceResult entityHit = player.getWorld().rayTraceEntities(
                origin, direction, range, 0.8,
                entity -> entity instanceof LivingEntity && !entity.equals(player) && !entity.isDead()
        );

        double blockDistance = blockHit == null
                ? range
                : blockHit.getHitPosition().distance(origin.toVector());
        double entityDistance = entityHit == null
                ? range
                : entityHit.getHitPosition().distance(origin.toVector());
        if (entityDistance < blockDistance && entityHit != null) {
            return entityHit.getHitPosition().toLocation(player.getWorld());
        }
        if (blockHit != null) {
            return blockHit.getHitPosition().toLocation(player.getWorld());
        }
        return origin.clone().add(direction.multiply(range));
    }

    private void fireThunder(Player player) {
        new BukkitRunnable() {
            int strike;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead()) {
                    cancel();
                    return;
                }
                Location origin = player.getEyeLocation();
                Vector direction = origin.getDirection().normalize();
                LivingEntity target = findTargetOnCrosshair(
                        player, origin, direction, thunderRange);
                Location strikeLocation = target == null
                        ? traceImpact(player, origin, direction, thunderRange)
                        : target.getLocation().clone();
                World world = strikeLocation.getWorld();
                world.playSound(strikeLocation, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.85f, 0.8f);
                world.strikeLightningEffect(strikeLocation);
                double radiusSquared = thunderRadius * thunderRadius;
                for (int point = 0; point < 24; point++) {
                    double angle = Math.PI * 2 * point / 24;
                    Location edge = strikeLocation.clone().add(
                            Math.cos(angle) * thunderRadius, 0.15,
                            Math.sin(angle) * thunderRadius);
                    world.spawnParticle(Particle.ELECTRIC_SPARK, edge,
                            1, 0.02, 0.02, 0.02, 0.01);
                }
                world.spawnParticle(Particle.ELECTRIC_SPARK,
                        strikeLocation.clone().add(0, 1, 0), 18, 0.45, 0.8, 0.45, 0.06);
                for (Entity entity : world.getNearbyEntities(
                        strikeLocation, thunderRadius, thunderRadius, thunderRadius)) {
                    if (!(entity instanceof LivingEntity victim) || victim.equals(player)
                            || victim.isDead()) continue;
                    Location victimLocation = victim.getLocation();
                    double dx = victimLocation.getX() - strikeLocation.getX();
                    double dz = victimLocation.getZ() - strikeLocation.getZ();
                    boolean lockedTarget = victim.equals(target);
                    if (!lockedTarget && (dx * dx + dz * dz > radiusSquared
                            || Math.abs(victimLocation.getY() - strikeLocation.getY())
                            > thunderRadius)) continue;
                    victim.setNoDamageTicks(0);
                    applyTrueDamage(victim, player, THUNDER_DAMAGE);
                }
                if (++strike >= thunderStrikeCount) cancel();
            }
        }.runTaskTimer(this, 0L, thunderStrikeIntervalTicks);
    }

    private void expandSonicBall(Location center) {
        Particle.DustOptions blackDust = new Particle.DustOptions(Color.fromRGB(0, 0, 0), 1.25f);
        new BukkitRunnable() {
            int tick;

            @Override
            public void run() {
                if (tick >= beamExpansionTicks) {
                    cancel();
                    return;
                }
                double radius = beamRadius * (tick + 1.0) / beamExpansionTicks;
                int points = Math.max(24, (int) (beamParticlesPerRing * radius / beamRadius));
                for (int i = 0; i < points; i++) {
                    double phi = Math.acos(1 - 2.0 * (i + 0.5) / points);
                    double theta = Math.PI * (1 + Math.sqrt(5)) * i;
                    Vector offset = new Vector(
                            Math.sin(phi) * Math.cos(theta),
                            Math.cos(phi),
                            Math.sin(phi) * Math.sin(theta)
                    ).multiply(radius);
                    Location point = center.clone().add(offset);
                    center.getWorld().spawnParticle(Particle.DUST, point, 1, 0, 0, 0, 0, blackDust);
                    if (i % 6 == 0) {
                        center.getWorld().spawnParticle(Particle.SMOKE, point, 2, 0.03, 0.03, 0.03, 0);
                    }
                    if (i % 12 == 0) {
                        center.getWorld().spawnParticle(Particle.SONIC_BOOM, point,
                                beamSonicBoomParticles, 0.08, 0.08, 0.08, 0);
                    }
                }
                if (tick % 5 == 0) {
                    center.getWorld().playSound(center, Sound.BLOCK_BEACON_AMBIENT, 0.35f,
                            1.2f + tick * 0.03f);
                }
                tick++;
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private void fireContinuousBeam(Player player) {
        player.getWorld().playSound(player.getEyeLocation(), Sound.ENTITY_WARDEN_SONIC_CHARGE,
                1.0f, 1.1f);
        new BukkitRunnable() {
            int tick;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || tick >= continuousBeamDurationTicks) {
                    cancel();
                    return;
                }

                Location origin = player.getEyeLocation();
                Vector direction = origin.getDirection().normalize();
                if (tick % continuousBeamDamageIntervalTicks == 0) {
                    strikeContinuousGrid(player, origin, direction);
                }
                if (tick % 10 == 0) {
                    player.getWorld().playSound(origin, Sound.ENTITY_WARDEN_SONIC_BOOM,
                            0.45f, 1.15f);
                }
                tick++;
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private void strikeContinuousGrid(Player player, Location origin, Vector direction) {
        LivingEntity target = findTargetOnCrosshair(player, origin, direction);
        Location center = target == null
                ? traceImpact(player, origin, direction)
                : target.getLocation();
        if (center == null) return;

        int strike = 0;
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                Location strikeLocation = center.clone().add(x, 0, z);
                if (continuousBeamLightningHitsGround) {
                    player.getWorld().strikeLightning(strikeLocation);
                } else {
                    player.getWorld().strikeLightningEffect(strikeLocation);
                }
                if (target == null) {
                    player.getWorld().spawnParticle(Particle.ELECTRIC_SPARK,
                            strikeLocation.clone().add(0, 0.15, 0),
                            8, 0.15, 0.15, 0.15, 0.02);
                }
                int damageDelay = strike++;
                if (target != null) {
                    new BukkitRunnable() {
                        @Override
                        public void run() {
                            if (!target.isValid() || target.isDead()) return;
                            target.setNoDamageTicks(0);
                            applyTrueDamage(target, player, continuousBeamDamage);
                        }
                    }.runTaskLater(this, damageDelay);
                }
            }
        }
    }

    private LivingEntity findTargetOnCrosshair(Player player, Location origin, Vector direction) {
        return findTargetOnCrosshair(player, origin, direction, beamDistance);
    }

    private LivingEntity findTargetOnCrosshair(Player player, Location origin, Vector direction,
                                               double range) {
        RayTraceResult entityHit = player.getWorld().rayTraceEntities(
                origin, direction, range, 0.8,
                entity -> entity instanceof LivingEntity target
                        && !target.equals(player) && !target.isDead());
        if (entityHit == null || !(entityHit.getHitEntity() instanceof LivingEntity target)) return null;
        RayTraceResult blockHit = player.getWorld().rayTraceBlocks(origin, direction, range);
        if (blockHit != null
                && blockHit.getHitPosition().distance(origin.toVector())
                < entityHit.getHitPosition().distance(origin.toVector())) return null;
        return target;
    }

    private void fireMegaFireball(Player player) {
        Location target = traceCrosshair(player);
        if (target == null) return;
        Location spawn = target.clone().add(0, megaFireballSpawnHeight, 0);
        LargeFireball fireball = target.getWorld().spawn(spawn, LargeFireball.class);
        fireball.setShooter(player);
        fireball.setYield(megaFireballYield);
        fireball.setVelocity(new Vector(0, -megaFireballFallSpeed, 0));
        fireball.setGlowing(true);
        fireball.getPersistentDataContainer().set(fireballKey, PersistentDataType.BYTE, (byte) 2);

        new BukkitRunnable() {
            int ticks;
            @Override
            public void run() {
                if (!fireball.isValid() || fireball.isDead()
                        || ticks++ >= megaFireballLifetimeTicks) {
                    if (fireball.isValid()) fireball.remove();
                    cancel();
                    return;
                }
                Location ball = fireball.getLocation();
                fireball.getWorld().spawnParticle(Particle.FLAME, ball, 90, 2.6, 2.6, 2.6, 0.16);
                fireball.getWorld().spawnParticle(Particle.LAVA, ball, 28, 1.8, 1.8, 1.8, 0);
                fireball.getWorld().spawnParticle(Particle.SMOKE, ball, 42, 2.3, 2.3, 2.3, 0.05);
                if (ball.getY() <= target.getY() + 3) {
                    fireball.remove();
                    detonateMegaFireball(player, target);
                    cancel();
                }
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private void detonateMegaFireball(Player player, Location target) {
        if (!target.getWorld().isChunkLoaded(target.getChunk())) return;
        target.getWorld().spawnParticle(Particle.EXPLOSION_EMITTER,
                target.clone().add(0, 1, 0), Math.max(80, megaFireballParticleCount),
                megaFireballCraterRadius * 0.25, 4.0,
                megaFireballCraterRadius * 0.25, 0);
        target.getWorld().playSound(target, Sound.ENTITY_GENERIC_EXPLODE, 4.0f, 0.55f);
        for (Entity entity : target.getWorld().getNearbyEntities(target,
                megaFireballExplosionRadius, megaFireballExplosionRadius,
                megaFireballExplosionRadius)) {
            if (!(entity instanceof LivingEntity victim) || victim.isDead()) continue;
            if (victim.getLocation().distance(target) <= megaFireballExplosionRadius) {
                double damage = victim instanceof Warden || victim instanceof Wither
                        ? megaFireballDamage * 0.5 : megaFireballDamage;
                applyTrueDamage(victim, player, damage);
            }
        }
        int craterRadius = megaFireballCraterRadius;
        int craterRadiusSquared = craterRadius * craterRadius;
        World world = target.getWorld();
        int targetX = target.getBlockX();
        int targetY = target.getBlockY();
        int targetZ = target.getBlockZ();
        for (int x = -craterRadius; x <= craterRadius; x++) {
            for (int z = -craterRadius; z <= craterRadius; z++) {
                if (x * x + z * z > craterRadiusSquared) continue;
                int blockX = targetX + x;
                int blockZ = targetZ + z;
                if (!world.isChunkLoaded(blockX >> 4, blockZ >> 4)) continue;
                int maxY = (int) Math.sqrt(craterRadiusSquared - x * x - z * z);
                for (int y = -maxY; y <= maxY; y++) {
                    Material type = world.getBlockAt(blockX, targetY + y, blockZ).getType();
                    if (type != Material.BEDROCK && type != Material.OBSIDIAN) {
                        world.getBlockAt(blockX, targetY + y, blockZ).setType(Material.AIR);
                    }
                }
            }
        }
        for (int i = 0; i < craterRadius * 20; i++) {
            double phi = ThreadLocalRandom.current().nextDouble(-Math.PI / 2, Math.PI / 2);
            double theta = ThreadLocalRandom.current().nextDouble(0, Math.PI * 2);
            double radius = (craterRadius - 0.5)
                    * Math.pow(ThreadLocalRandom.current().nextDouble(), 1.0 / 3.0);
            Location point = target.clone().add(
                    Math.cos(phi) * Math.cos(theta) * radius,
                    Math.sin(phi) * radius,
                    Math.cos(phi) * Math.sin(theta) * radius);
            target.getWorld().spawnParticle(Particle.FLAME, point, 1, 0.05, 0.05, 0.05, 0);
        }
    }

    private static final class ThunderDungeonGenerator extends ChunkGenerator {
        @Override
        public void generateNoise(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, ChunkData chunkData) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    int worldX = chunkX * 16 + x;
                    int worldZ = chunkZ * 16 + z;

                    double broadHills = Math.sin(worldX * 0.055) * 7.0
                            + Math.cos(worldZ * 0.048) * 6.0;
                    double rollingTerrain = Math.sin((worldX + worldZ) * 0.025) * 5.0
                            + Math.cos((worldX - worldZ) * 0.018) * 4.0;
                    double ridges = Math.sin(worldX * 0.11 + Math.cos(worldZ * 0.07)) * 2.5;
                    int surface = 66 + (int) (broadHills + rollingTerrain + ridges);
                    chunkData.setBlock(x, 0, z, Material.BEDROCK);
                    chunkData.setRegion(x, 1, z, x + 1, surface - 2, z + 1,
                            Material.DEEPSLATE);
                    for (int y = surface - 2; y <= surface; y++) {
                        Material block = ((worldX + worldZ + y) % 5 == 0)
                                ? Material.DEEPSLATE
                                : Material.BLACKSTONE;
                        chunkData.setBlock(x, y, z, block);
                    }
                }
            }
        }
    }

    private void enterThunderDungeon(Player caster, Player target, ItemStack rod) {
        if (thunderDungeonActive) {
            caster.sendMessage(ChatColor.RED + "The Thunder Dungeon is already in use.");
            return;
        }
        if (!caster.isOnline() || !target.isOnline() || caster.equals(target)) return;

        thunderDungeonActive = true;
        Location casterReturn = caster.getLocation().clone();
        Location targetReturn = target.getLocation().clone();

        World createdWorld = Bukkit.getWorld(THUNDER_DUNGEON_WORLD_NAME);
        if (createdWorld == null) {
            try {
                getLogger().info("Creating the Thunder Dungeon world...");
                createdWorld = new WorldCreator(THUNDER_DUNGEON_WORLD_NAME)
                        .environment(World.Environment.NORMAL)
                        .type(WorldType.NORMAL)
                        .generateStructures(false)
                        .generator(new ThunderDungeonGenerator())
                        .createWorld();
            } catch (RuntimeException exception) {
                getLogger().log(java.util.logging.Level.SEVERE,
                        "Could not create the Thunder Dungeon world.", exception);
                resetThunderDungeonWorld(Bukkit.getWorld(THUNDER_DUNGEON_WORLD_NAME));
                thunderDungeonActive = false;
                caster.sendMessage(ChatColor.RED + "Could not create the Thunder Dungeon.");
                return;
            }
        }
        if (createdWorld == null) {
            getLogger().severe("Thunder Dungeon WorldCreator returned null.");
            thunderDungeonActive = false;
            caster.sendMessage(ChatColor.RED + "Could not create the Thunder Dungeon.");
            return;
        }

        final World dungeonWorld = createdWorld;
        try {
            dungeonWorld.setStorm(true);
            dungeonWorld.setThundering(true);
            dungeonWorld.setWeatherDuration(Integer.MAX_VALUE);
            dungeonWorld.setThunderDuration(Integer.MAX_VALUE);
            dungeonWorld.setFullTime(18000L);
            dungeonWorld.setDifficulty(org.bukkit.Difficulty.PEACEFUL);

            int arenaGroundY = dungeonWorld.getHighestBlockYAt(0, 0);
            Location arena = new Location(dungeonWorld, 0.5, arenaGroundY + 1.0, 0.5);
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    Location pad = new Location(dungeonWorld, x, arenaGroundY, z);
                    pad.getBlock().setType((x + z) % 3 == 0
                            ? Material.DEEPSLATE_TILES
                            : Material.POLISHED_BLACKSTONE);
                    new Location(dungeonWorld, x, arenaGroundY + 1, z)
                            .getBlock().setType(Material.AIR);
                }
            }

            thunderDungeonPlayers.add(caster.getUniqueId());
            thunderDungeonPlayers.add(target.getUniqueId());
            removeTrackedPearls(caster);
            removeTrackedPearls(target);
            if (!caster.teleport(arena.clone().add(-3, 0, 0))
                    || !target.teleport(arena.clone().add(3, 0, 0))) {
                finishThunderDungeon(dungeonWorld, caster, target, casterReturn, targetReturn);
                caster.sendMessage(ChatColor.RED + "Could not teleport both players into the dungeon.");
                return;
            }
            rod.setAmount(rod.getAmount() - 1);

            new BukkitRunnable() {
                int ticks;

                @Override
                public void run() {
                    if (!caster.isOnline() || !target.isOnline()
                            || !caster.getWorld().equals(dungeonWorld)
                            || !target.getWorld().equals(dungeonWorld)) {
                        finishThunderDungeon(dungeonWorld, caster, target, casterReturn, targetReturn);
                        cancel();
                        return;
                    }
                    if (++ticks >= thunderDungeonDurationTicks) {
                        finishThunderDungeon(dungeonWorld, caster, target, casterReturn, targetReturn);
                        cancel();
                        return;
                    }
                    if (ticks % 4 == 0) {
                        caster.getWorld().spawnParticle(
                                Particle.SQUID_INK, caster.getEyeLocation(), 6, 1.2, 0.6, 1.2, 0);
                        target.getWorld().spawnParticle(
                                Particle.SQUID_INK, target.getEyeLocation(), 6, 1.2, 0.6, 1.2, 0);
                    }
                    if (ticks % thunderDungeonStrikeIntervalTicks == 0) {
                        Location rainPoint = arena.clone().add(
                                ThreadLocalRandom.current().nextInt(
                                        -thunderDungeonStrikeRadius,
                                        thunderDungeonStrikeRadius + 1),
                                0.0,
                                ThreadLocalRandom.current().nextInt(
                                        -thunderDungeonStrikeRadius,
                                        thunderDungeonStrikeRadius + 1));
                        int rainGroundY = dungeonWorld.getHighestBlockYAt(rainPoint.getBlockX(),
                                rainPoint.getBlockZ());
                        rainPoint.setY(rainGroundY + 1.0);
                        Location strike = rainPoint.clone();
                        dungeonWorld.strikeLightning(strike);
                        TNTPrimed tnt = dungeonWorld.spawn(
                                strike.clone().add(0, 18, 0), TNTPrimed.class);
                        tnt.setFuseTicks(40);
                        tnt.setYield(2.5f);
                    }
                    if (ticks % 67 == 0) fireOrbitalStabshot(target);
                }
            }.runTaskTimer(this, 0L, 1L);
        } catch (RuntimeException exception) {
            getLogger().log(java.util.logging.Level.SEVERE,
                    "Thunder Dungeon session failed.", exception);
            finishThunderDungeon(dungeonWorld, caster, target, casterReturn, targetReturn);
            caster.sendMessage(ChatColor.RED + "The Thunder Dungeon ended unexpectedly.");
        }
    }

    private void finishThunderDungeon(World dungeonWorld, Player caster, Player target,
                                      Location casterReturn, Location targetReturn) {
        removeTrackedPearls(caster);
        removeTrackedPearls(target);
        if (caster.isOnline() && caster.getWorld().equals(dungeonWorld)) {
            caster.teleport(casterReturn);
        }
        if (target.isOnline() && target.getWorld().equals(dungeonWorld)) {
            target.teleport(targetReturn);
        }
        for (Entity entity : dungeonWorld.getEntities()) {
            if (entity instanceof TNTPrimed) entity.remove();
        }
        thunderDungeonPlayers.remove(caster.getUniqueId());
        thunderDungeonPlayers.remove(target.getUniqueId());
        thunderDungeonActive = false;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onThunderDungeonPearlTeleport(PlayerTeleportEvent event) {
        if (event.getCause() != PlayerTeleportEvent.TeleportCause.ENDER_PEARL) return;
        World from = event.getFrom().getWorld();
        World to = event.getTo() == null ? null : event.getTo().getWorld();
        if (thunderDungeonPlayers.contains(event.getPlayer().getUniqueId())
                || from != null && THUNDER_DUNGEON_WORLD_NAME.equals(from.getName())
                || to != null && THUNDER_DUNGEON_WORLD_NAME.equals(to.getName())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEnderPearlLaunch(ProjectileLaunchEvent event) {
        if (!(event.getEntity() instanceof EnderPearl pearl)
                || !(pearl.getShooter() instanceof Player player)) return;
        UUID playerId = player.getUniqueId();
        if (thunderDungeonPlayers.contains(playerId)
                || THUNDER_DUNGEON_WORLD_NAME.equals(player.getWorld().getName())) {
            event.setCancelled(true);
            return;
        }
        trackedPearls.computeIfAbsent(playerId, ignored -> new HashSet<>())
                .add(pearl.getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEnderPearlHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof EnderPearl pearl)
                || !(pearl.getShooter() instanceof Player player)) return;
        forgetTrackedPearl(player.getUniqueId(), pearl.getUniqueId());
    }

    private void removeTrackedPearls(Player player) {
        Set<UUID> pearlIds = trackedPearls.remove(player.getUniqueId());
        if (pearlIds == null) return;
        for (UUID pearlId : pearlIds) {
            Entity entity = Bukkit.getEntity(pearlId);
            if (entity instanceof EnderPearl pearl) pearl.remove();
        }
    }

    private void forgetTrackedPearl(UUID playerId, UUID pearlId) {
        Set<UUID> pearlIds = trackedPearls.get(playerId);
        if (pearlIds == null) return;
        pearlIds.remove(pearlId);
        if (pearlIds.isEmpty()) trackedPearls.remove(playerId);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onThunderDungeonBlockBreak(BlockBreakEvent event) {
        if (THUNDER_DUNGEON_WORLD_NAME.equals(event.getBlock().getWorld().getName())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onThunderDungeonBlockPlace(BlockPlaceEvent event) {
        if (THUNDER_DUNGEON_WORLD_NAME.equals(event.getBlock().getWorld().getName())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onThunderDungeonExplosion(EntityExplodeEvent event) {
        if (THUNDER_DUNGEON_WORLD_NAME.equals(event.getLocation().getWorld().getName())) {
            event.blockList().clear();
        }
    }

    private boolean resetThunderDungeonWorld(World dungeonWorld) {
        try {
            if (dungeonWorld != null) {
                World fallback = Bukkit.getWorlds().stream()
                        .filter(world -> !world.equals(dungeonWorld))
                        .findFirst()
                        .orElse(null);
                if (fallback == null) {
                    getLogger().severe("Could not find a safe world before resetting the Thunder Dungeon.");
                    return false;
                }
                for (Player player : dungeonWorld.getPlayers()) {
                    player.teleport(fallback.getSpawnLocation());
                }
                if (!dungeonWorld.getPlayers().isEmpty()
                        || !Bukkit.unloadWorld(dungeonWorld, false)) {
                    getLogger().severe("Could not unload the Thunder Dungeon for reset.");
                    return false;
                }
            }

            Path worldContainer = getServer().getWorldContainer().toPath()
                    .toAbsolutePath().normalize();
            Path worldPath = worldContainer.resolve(THUNDER_DUNGEON_WORLD_NAME).normalize();
            if (!worldPath.startsWith(worldContainer) || worldPath.equals(worldContainer)) {
                throw new IOException("Invalid Thunder Dungeon world path.");
            }
            if (Files.exists(worldPath)) {
                try (var paths = Files.walk(worldPath)) {
                    for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                        Files.deleteIfExists(path);
                    }
                }
            }
            return true;
        } catch (IOException exception) {
            getLogger().log(java.util.logging.Level.SEVERE,
                    "Could not delete the Thunder Dungeon world for reset.", exception);
            return false;
        }
    }

    private void fireOrbitalStabshot(Player target) {
        Location center = target.getLocation();
        target.getWorld().spawnParticle(Particle.SONIC_BOOM, center.clone().add(0, 1, 0), 2);
        new BukkitRunnable() {
            int ticks;
            @Override
            public void run() {
                if (ticks++ >= 20) {
                    if (target.isOnline() && target.isValid()) {
                        stabStrike.spawn(target.getWorld(), target.getLocation().add(0, 1, 0));
                    }
                    cancel();
                    return;
                }
                Location warning = target.getLocation().add(0, 0.2, 0);
                target.getWorld().spawnParticle(Particle.ELECTRIC_SPARK,
                        warning, 8, 0.8, 0.1, 0.8, 0.02);
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private void shootAt(Player target, Location origin) {
        if (!target.isOnline() || target.isDead()) return;
        Vector velocity = target.getLocation().add(0, 1, 0).toVector()
                .subtract(origin.toVector()).normalize().multiply(1.8);
        Arrow arrow = origin.getWorld().spawn(origin, Arrow.class);
        arrow.setVelocity(velocity);
        arrow.setShooter(target);
        arrow.setPickupStatus(org.bukkit.entity.AbstractArrow.PickupStatus.DISALLOWED);
    }

    private void tetherPull(Player caster, Player target, ItemStack rod) {
        Integer uses = rod.getItemMeta().getPersistentDataContainer()
                .getOrDefault(tetherUsesKey, PersistentDataType.INTEGER, 2);
        if (uses <= 0) {
            rod.setAmount(0);
            caster.sendMessage(ChatColor.RED + "The tether fishing rod has no uses left.");
            return;
        }

        if (tetherSavedPlayers.containsKey(caster.getUniqueId())) {
            UUID savedId = tetherSavedPlayers.remove(caster.getUniqueId());
            Player saved = Bukkit.getPlayer(savedId);
            if (saved == null) {
                caster.sendMessage(ChatColor.RED + "The saved player is no longer online.");
                setTetherUses(rod, uses - 1);
                return;
            }
            saved.teleport(caster.getLocation());
            caster.sendTitle(ChatColor.YELLOW + "TETHERED", ChatColor.WHITE + saved.getName(), 5, 30, 10);
            caster.getWorld().playSound(caster.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.2f);
            setTetherUses(rod, uses - 1);
        } else {
            if (target == null) {
                caster.sendMessage(ChatColor.RED + "Look at a player to save them.");
                return;
            }
            tetherSavedPlayers.put(caster.getUniqueId(), target.getUniqueId());
            caster.sendMessage(ChatColor.GREEN + "Saved " + target.getName()
                    + ". Reel again to teleport them to you.");
            setTetherUses(rod, uses - 1);
        }
    }

    private void setTetherUses(ItemStack rod, int uses) {
        ItemMeta meta = rod.getItemMeta();
        meta.getPersistentDataContainer().set(tetherUsesKey, PersistentDataType.INTEGER, uses);
        meta.setLore(java.util.List.of(
                ChatColor.GRAY + "First pull: save the hooked player.",
                ChatColor.GRAY + "Second pull: teleport the saved player to you.",
                ChatColor.RED + "Uses remaining: " + uses
        ));
        rod.setItemMeta(meta);
        if (rod.hasItemMeta() && rod.getItemMeta() instanceof Damageable) {
            Damageable damageable = (Damageable) rod.getItemMeta();
            damageable.setDamage(rod.getType().getMaxDurability() - 3 + (2 - uses));
            rod.setItemMeta(damageable);
        }
        if (uses <= 0) rod.setAmount(0);
    }

    private void fireFireballs(Player player) {
        Location target = traceCrosshair(player);
        if (target == null) return;

        player.getWorld().playSound(target, Sound.ITEM_FIRECHARGE_USE, 1.0f, 0.7f);
        player.getWorld().spawnParticle(Particle.FLAME, target, 24, 0.5, 0.5, 0.5, 0.04);
        new BukkitRunnable() {
            int tick;

            @Override
            public void run() {
                if (tick++ >= fireballDurationTicks) {
                    cancel();
                    return;
                }
                for (int i = 0; i < fireballsPerTick; i++) {
                    double angle = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
                    double radius = Math.sqrt(ThreadLocalRandom.current().nextDouble())
                            * fireballRadius;
                    Location spawn = target.clone()
                            .add(Math.cos(angle) * radius, fireballHeight, Math.sin(angle) * radius);
                    LargeFireball fireball = player.getWorld().spawn(spawn, LargeFireball.class);
                    fireball.setShooter(player);
                    fireball.setYield(fireballExplosionYield);
                    fireball.setVelocity(new Vector(
                            ThreadLocalRandom.current().nextDouble(-fireballSpread, fireballSpread),
                            -1.5,
                            ThreadLocalRandom.current().nextDouble(-fireballSpread, fireballSpread)
                    ));
                    fireball.getPersistentDataContainer().set(fireballKey,
                            PersistentDataType.BYTE, (byte) 1);
                }
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private Location traceCrosshair(Player player) {
        Location origin = player.getEyeLocation();
        Vector direction = origin.getDirection().normalize();
        RayTraceResult blockHit = player.getWorld().rayTraceBlocks(origin, direction, beamDistance);
        RayTraceResult entityHit = player.getWorld().rayTraceEntities(
                origin, direction, beamDistance, 0.8,
                entity -> entity instanceof LivingEntity && !entity.equals(player) && !entity.isDead()
        );

        double blockDistance = blockHit == null
                ? beamDistance
                : blockHit.getHitPosition().distance(origin.toVector());
        double entityDistance = entityHit == null
                ? beamDistance
                : entityHit.getHitPosition().distance(origin.toVector());
        if (entityHit != null && entityDistance < blockDistance) {
            return entityHit.getHitPosition().toLocation(player.getWorld());
        }
        if (blockHit != null) {
            return blockHit.getHitPosition().toLocation(player.getWorld());
        }
        return origin.clone().add(direction.multiply(beamDistance));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFireballDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof LargeFireball fireball)
                || !fireball.getPersistentDataContainer().has(fireballKey, PersistentDataType.BYTE)) return;
        byte variant = fireball.getPersistentDataContainer()
                .getOrDefault(fireballKey, PersistentDataType.BYTE, (byte) 1);
        double damage = variant == 2 ? megaFireballDamage : fireballDamage;
        event.setDamage(damage);
    }

    private void applyTrueDamage(LivingEntity target, Player source, double damage) {
        DamageSource damageSource = DamageSource.builder(DamageType.SONIC_BOOM)
                .withCausingEntity(source)
                .withDirectEntity(source)
                .withDamageLocation(target.getLocation())
                .build();
        target.damage(damage, damageSource);
    }

    private String formatHearts(double damage) {
        double hearts = damage / 2;
        String formatted = hearts % 1 == 0
                ? String.format(java.util.Locale.ROOT, "%.0f", hearts)
                : String.format(java.util.Locale.ROOT, "%.1f", hearts);
        return formatted + (hearts == 1 ? " heart" : " hearts");
    }

}
