package com.kodari.godmace;

import com.cryptomorin.xseries.XAttribute;
import com.cryptomorin.xseries.XEnchantment;
import com.cryptomorin.xseries.XMaterial;
import com.cryptomorin.xseries.XPotion;
import com.cryptomorin.xseries.particles.XParticle;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.bukkit.BanList;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.block.BlockState;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.ChunkGenerator.ChunkData;
import org.bukkit.generator.WorldInfo;
import org.bukkit.Sound;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.BlockFace;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Pose;
import org.bukkit.entity.Warden;
import org.bukkit.entity.Wither;
import org.bukkit.entity.WitherSkull;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Item;
import org.bukkit.entity.ArmorStand;
import org.bukkit.block.Block;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

public final class GodMacePlugin extends JavaPlugin implements Listener {
    private record AbyssShardHit(UUID memberId, long expiresAt) {}
    private record AbyssMaceHitWindow(int hits, long startedAt) {}

    private static final String SINGULARITY_WORLD_NAME = "singularity-domain-map";
    private static final double ABYSS_WARDEN_TELEPORT_DISTANCE = 40.0;
    private static final int SINGULARITY_MAP_SPAWN_X = 462;
    private static final int SINGULARITY_MAP_SPAWN_Y = 140;
    private static final int SINGULARITY_MAP_SPAWN_Z = 168;
    private static final int SINGULARITY_PARTICIPANT_X = 524;
    private static final int SINGULARITY_PARTICIPANT_Y = 53;
    private static final int SINGULARITY_PARTICIPANT_Z = 168;
    private static final List<String> VOW_INTRO_LINES = List.of(
            "All power demands a price.",
            "Keep your power. Surrender your fate.",
            "If death finds you by hand or beast...",
            "Or takes you by the world itself...",
            "Your soul will be cast from this realm.",
            "No mercy. No return.",
            "Will you bind your fate?"
    );
    private static final List<String> VOW_ACCEPTANCE_LINES = List.of(
            "So the vow is sealed.",
            "May your strength outlast your fate."
    );
    private NamespacedKey maceKey;
    private NamespacedKey killsKey;
    private NamespacedKey originalHealthKey;
    private NamespacedKey loreVersionKey;
    private NamespacedKey nicknameKey;
    private NamespacedKey banOnKillKey;
    private NamespacedKey swordKey;
    private NamespacedKey maceStageKey;
    private NamespacedKey chainKey;
    private NamespacedKey singularityShardKey;
    private NamespacedKey singularitySwapCooldownKey;
    private NamespacedKey abyssShardKey;
    private final Set<UUID> charging = new HashSet<>();
    private final Set<UUID> activeBeams = new HashSet<>();
    private final Set<UUID> beamDeaths = new HashSet<>();
    private final Map<UUID, Integer> fallProtectionLeases = new HashMap<>();
    private final Set<UUID> pickupAnnouncementsDisabled = new HashSet<>();
    private final Map<UUID, Long> dashCooldowns = new HashMap<>();
    private final Map<UUID, Long> beamCooldowns = new HashMap<>();
    private final Map<UUID, Long> knockUpCooldowns = new HashMap<>();
    private final Map<UUID, Map<Integer, Long>> chainCooldowns = new HashMap<>();
    private final Map<UUID, Integer> chainSelections = new HashMap<>();
    private final Map<UUID, Long> aetherCooldowns = new HashMap<>();
    private final Map<UUID, Long> aetherStormCooldowns = new HashMap<>();
    private final Map<UUID, Long> healCooldowns = new HashMap<>();
    private final Map<UUID, Long> judgementCooldowns = new HashMap<>();
    private final Map<UUID, Long> judgementLaunchCooldowns = new HashMap<>();
    private final Map<UUID, Long> teleportCooldowns = new HashMap<>();
    private final Map<UUID, Long> blackHoleCooldowns = new HashMap<>();
    private final Set<UUID> activeBlackHoles = new HashSet<>();
    private final Map<UUID, Integer> aetherBlocks = new HashMap<>();
    private final Map<UUID, Set<UUID>> trustedPlayers = new HashMap<>();
    private final Map<UUID, Long> singularityCooldowns = new HashMap<>();
    private final Map<UUID, Long> abyssCooldowns = new HashMap<>();
    private final Map<UUID, Set<UUID>> abyssWardenArmies = new HashMap<>();
    private final Map<UUID, UUID> abyssWardenOwners = new HashMap<>();
    private final Map<UUID, UUID> abyssTargets = new HashMap<>();
    private final Map<UUID, UUID> abyssWardenTargets = new HashMap<>();
    private final Map<UUID, Long> abyssWardenTeleportCooldowns = new HashMap<>();
    private final Map<UUID, BukkitRunnable> abyssWardenEmergenceTasks = new HashMap<>();
    private final Map<UUID, Long> abyssOwnerSlamCooldowns = new HashMap<>();
    private final Map<UUID, Long> abyssBeruSlamCooldowns = new HashMap<>();
    private final Map<UUID, Long> abyssBeruLanceCooldowns = new HashMap<>();
    private final Map<UUID, Long> abyssBeruSnareCooldowns = new HashMap<>();
    private final Map<UUID, Long> abyssBeruBurstCooldowns = new HashMap<>();
    private final Map<UUID, Long> abyssBeruRiftCooldowns = new HashMap<>();
    private final Map<UUID, Long> abyssIgrisShriekCooldowns = new HashMap<>();
    private final Map<UUID, Long> abyssIgrisBeamCooldowns = new HashMap<>();
    private final Map<UUID, Long> abyssIgrisMeleeCooldowns = new HashMap<>();
    private final Map<UUID, Long> abyssIgrisSlamCooldowns = new HashMap<>();
    private final Map<UUID, Long> abyssIgrisNovaCooldowns = new HashMap<>();
    private final Map<UUID, Long> abyssIgrisCleaveCooldowns = new HashMap<>();
    private final Map<UUID, Long> abyssIgrisRushCooldowns = new HashMap<>();
    private final Map<UUID, Long> abyssIgrisBarrageCooldowns = new HashMap<>();
    private final Map<UUID, Double> abyssDamageOverrides = new HashMap<>();
    private final Map<UUID, Long> abyssIgrisWitherEffectAt = new HashMap<>();
    private final Map<UUID, AbyssMaceHitWindow> abyssIgrisMaceHitWindows = new HashMap<>();
    private final Map<UUID, Long> abyssIgrisMaceCounterCooldowns = new HashMap<>();
    private final Map<UUID, Location> abyssWardenChunkTickets = new HashMap<>();
    private final Set<UUID> activeSingularityDomains = new HashSet<>();
    private final Set<UUID> activeAetherLocks = new HashSet<>();
    private final Set<UUID> activeAetherStorms = new HashSet<>();
    private final Set<UUID> abyssWardenEmerging = new HashSet<>();
    private final Set<UUID> abyssAggroActivated = new HashSet<>();
    private final Set<UUID> abyssMembersDespawning = new HashSet<>();
    private final Map<UUID, Long> abyssRecallCooldowns = new HashMap<>();
    private final Map<UUID, AbyssShardHit> abyssShardHits = new HashMap<>();
    private final Map<UUID, Long> abyssAbilityReadyAt = new HashMap<>();
    private final Map<UUID, Integer> abyssAbilitiesSinceKnockback = new HashMap<>();
    private final Map<Location, org.bukkit.block.data.BlockData> temporaryBlocks = new HashMap<>();
    private final Map<Location, Double> artifactPlatforms = new HashMap<>();
    private final Map<Location, Set<Location>> artifactPlatformBarriers = new HashMap<>();
    private final Map<Location, BukkitRunnable> artifactPlatformEffects = new HashMap<>();
    private final Map<UUID, Map<String, BossBar>> cooldownBars = new HashMap<>();
    private final Map<UUID, Map<String, BukkitRunnable>> cooldownBarTasks = new HashMap<>();
    private final Set<UUID> activeChains = new HashSet<>();
    private final Map<UUID, Integer> activeChainTypes = new HashMap<>();
    private final Map<UUID, BukkitRunnable> chainRenderTasks = new HashMap<>();
    private final Map<UUID, BukkitRunnable> chainPullTasks = new HashMap<>();
    private final Map<UUID, BossBar> activeChainBars = new HashMap<>();
    private final Set<UUID> pendingVows = new HashSet<>();
    private final Map<UUID, Location> singularityReturns = new HashMap<>();
    private final Map<Location, BlockState> singularitySphereOriginals = new HashMap<>();
    private final Set<UUID> cooldownExempt = new HashSet<>();
    private double beamDamage;
    private double knockUpDamage;
    private double abyssWardenHealth;
    private double abyssAwarenessRange;
    private double abyssTargetRange;
    private int abyssCooldownSeconds;
    private int abyssWardenCount;
    private int abyssWardenTeleportCooldownSeconds;
    private int abyssAbilityCooldownSeconds;
    private double chainRange;
    private double chainPullSpeed;
    private double dashSpeed;
    private double dashDistance;
    private int cosmicTeleportCooldownSeconds;
    private double cosmicTeleportRange;
    private double cosmicBlackHoleRadius;
    private double cosmicBlackHoleDamage;
    private double cosmicBlackHolePull;
    private int cosmicBlackHoleDurationTicks;
    private int cosmicBlackHoleCooldownSeconds;
    private double judgementRange;
    private double judgementHeight;
    private int judgementCooldownSeconds;
    private int judgementLaunchCooldownSeconds;
    private int aetherGuardBlocks;
    private int aetherGuardDurationTicks;
    private int aetherGuardCooldownSeconds;
    private double aetherRestorationHealth;
    private int aetherRestorationDurationTicks;
    private int aetherRestorationCooldownSeconds;
    private int aetherStormCooldownSeconds;
    private int singularitySphereRadius;
    private int singularityFormationTicks;
    private int singularityDomainTicks;
    private int singularityCooldownSeconds;
    private int singularitySwapCooldownSeconds;
    private int chainCooldownSeconds;
    private double abyssWardenMeleeDamage;
    private boolean poseApiWarningSent;
    private Material chainParticleMaterial;
    private boolean wardenPathfinderApiChecked;
    private boolean wardenPathfinderWarningSent;
    private Method wardenPathfinderGetter;
    private Method wardenPathfinderMoveTo;
    private Method wardenPathfinderStop;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        migrateConfigurationDefaults();
        loadConfigurationValues();
        chainParticleMaterial = XMaterial.matchXMaterial("CHAIN")
                .map(XMaterial::parseMaterial)
                .orElseThrow(() -> new IllegalStateException("CHAIN material is unavailable."));
        maceKey = new NamespacedKey(this, "god_mace");
        killsKey = new NamespacedKey(this, "kills");
        originalHealthKey = new NamespacedKey(this, "original_max_health");
        loreVersionKey = new NamespacedKey(this, "lore_version");
        nicknameKey = new NamespacedKey(this, "nickname");
        banOnKillKey = new NamespacedKey(this, "ban_on_kill");
        swordKey = new NamespacedKey(this, "legendary_sword");
        maceStageKey = new NamespacedKey(this, "mace_stage");
        chainKey = new NamespacedKey(this, "mace_chain");
        singularityShardKey = new NamespacedKey(this, "singularity_shard");
        singularitySwapCooldownKey = new NamespacedKey(this, "singularity_swap");
        abyssShardKey = new NamespacedKey(this, "abyss_shard");
        getServer().getPluginManager().registerEvents(this, this);
        restoreArtifactPlatforms(null);
        ItemStack recipeMace = createMace();
        Material core = XMaterial.matchXMaterial("HEAVY_CORE").map(XMaterial::parseMaterial).orElse(null);
        Material head = XMaterial.matchXMaterial("PLAYER_HEAD").map(XMaterial::parseMaterial).orElse(null);
        Material rod = XMaterial.matchXMaterial("BREEZE_ROD").map(XMaterial::parseMaterial).orElse(null);
        if (recipeMace != null && core != null && head != null && rod != null) {
            ShapedRecipe recipe = new ShapedRecipe(new NamespacedKey(this, "god_mace"), recipeMace);
            recipe.shape(" C ", " H ", " R ");
            recipe.setIngredient('C', core);
            recipe.setIngredient('H', head);
            recipe.setIngredient('R', rod);
            Bukkit.addRecipe(recipe);
        }
        getServer().getScheduler().runTaskTimer(this, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                for (ItemStack item : player.getInventory().getContents()) {
                    if (isMace(item) && (!item.getItemMeta().hasLore() || item.getItemMeta().getPersistentDataContainer().getOrDefault(loreVersionKey, PersistentDataType.INTEGER, 0) < 11)) updateMace(item, kills(item));
                }
                if (!activeAetherLocks.contains(player.getUniqueId())) restoreHealth(player);
            }
        }, 1L, 10L);
    }

    private void migrateConfigurationDefaults() {
        boolean changed = false;
        if (Double.compare(getConfig().getDouble("chain.range", 48.0), 48.0) == 0) {
            getConfig().set("chain.range", 70.0);
            changed = true;
        }
        if (Double.compare(getConfig().getDouble("chain.pull-speed", 2.5), 2.5) == 0) {
            getConfig().set("chain.pull-speed", 0.8);
            changed = true;
        }
        if (Double.compare(getConfig().getDouble("swords.cosmic-teleport-range", 80.0), 80.0) == 0) {
            getConfig().set("swords.cosmic-teleport-range", 50.0);
            changed = true;
        }
        if (getConfig().getInt("abyss.ability-cooldown-seconds", 1) == 1) {
            getConfig().set("abyss.ability-cooldown-seconds", 5);
            changed = true;
        }
        if (Double.compare(getConfig().getDouble("abyss.awareness-range", 48.0), 48.0) == 0) {
            getConfig().set("abyss.awareness-range", 128.0);
            changed = true;
        }
        if (getConfig().getInt("abyss.warden-teleport-cooldown-seconds", 10) == 10) {
            getConfig().set("abyss.warden-teleport-cooldown-seconds", 3);
            changed = true;
        }
        if (changed) saveConfig();
    }

    private void loadConfigurationValues() {
        double newBeamDamage = getConfig().getDouble("damage.beam", 8.0);
        double newKnockUpDamage = getConfig().getDouble("damage.knockup", 5.0);
        double newAbyssWardenHealth = getConfig().getDouble("abyss.warden-health", 180.0);
        double newAbyssWardenMeleeDamage = Math.min(5.0,
                getConfig().getDouble("abyss.warden-melee-damage", 5.0));
        double newAbyssAwarenessRange = getConfig().getDouble("abyss.awareness-range", 128.0);
        double newAbyssTargetRange = getConfig().getDouble("abyss.target-range", 256.0);
        int newAbyssCooldownSeconds = getConfig().getInt("abyss.cooldown-seconds", 180);
        int newAbyssWardenCount = Math.min(2, getConfig().getInt("abyss.warden-count", 2));
        int newAbyssWardenTeleportCooldownSeconds = getConfig().getInt(
                "abyss.warden-teleport-cooldown-seconds", 3);
        int newAbyssAbilityCooldownSeconds = getConfig().getInt(
                "abyss.ability-cooldown-seconds", 5);
        double newChainRange = getConfig().getDouble("chain.range", 70.0);
        double newChainPullSpeed = getConfig().getDouble("chain.pull-speed", 0.8);
        double newDashSpeed = getConfig().getDouble("dash.speed", 2.0);
        double newDashDistance = getConfig().getDouble("dash.max-distance", 14.0);
        int newCosmicTeleportCooldownSeconds = getConfig().getInt(
                "swords.cosmic-teleport-cooldown-seconds", 10);
        double newCosmicTeleportRange = getConfig().getDouble("swords.cosmic-teleport-range", 50.0);
        double newCosmicBlackHoleRadius = getConfig().getDouble("swords.black-hole.radius", 12.0);
        double newCosmicBlackHoleDamage = getConfig().getDouble("swords.black-hole.damage", 6.0);
        double newCosmicBlackHolePull = getConfig().getDouble(
                "swords.black-hole.pull-strength", 0.11);
        int newCosmicBlackHoleDurationTicks = getConfig().getInt(
                "swords.black-hole.duration-ticks", 60);
        int newCosmicBlackHoleCooldownSeconds = getConfig().getInt(
                "swords.black-hole.cooldown-seconds", 30);
        double newJudgementRange = getConfig().getDouble("swords.judgement.range", 64.0);
        double newJudgementHeight = getConfig().getDouble("swords.judgement.height", 7.0);
        int newJudgementCooldownSeconds = getConfig().getInt(
                "swords.judgement.cooldown-seconds", 45);
        int newJudgementLaunchCooldownSeconds = getConfig().getInt(
                "swords.judgement.launch-cooldown-seconds", 20);
        int newAetherGuardBlocks = getConfig().getInt("swords.aether.guard-blocks", 3);
        int newAetherGuardDurationTicks = getConfig().getInt(
                "swords.aether.guard-duration-ticks", 200);
        int newAetherGuardCooldownSeconds = getConfig().getInt(
                "swords.aether.guard-cooldown-seconds", 25);
        double newAetherRestorationHealth = getConfig().getDouble(
                "swords.aether.restoration-health", 40.0);
        int newAetherRestorationDurationTicks = getConfig().getInt(
                "swords.aether.restoration-duration-ticks", 400);
        int newAetherRestorationCooldownSeconds = getConfig().getInt(
                "swords.aether.restoration-cooldown-seconds", 40);
        int newAetherStormCooldownSeconds = getConfig().getInt(
                "swords.aether.storm-cooldown-seconds", 30);
        int newSingularitySphereRadius = getConfig().getInt("singularity.sphere-radius", 18);
        int newSingularityFormationTicks = getConfig().getInt("singularity.formation-ticks", 60);
        int newSingularityDomainTicks = getConfig().getInt("singularity.domain-duration-ticks", 900);
        int newSingularityCooldownSeconds = getConfig().getInt("singularity.cooldown-seconds", 105);
        int newSingularitySwapCooldownSeconds = getConfig().getInt(
                "singularity.swap-cooldown-seconds", 5);
        int newChainCooldownSeconds = getConfig().getInt("chain.cooldown-seconds", 15);

        if (!Double.isFinite(newBeamDamage) || !Double.isFinite(newKnockUpDamage)
                || !Double.isFinite(newAbyssWardenHealth)
                || !Double.isFinite(newAbyssWardenMeleeDamage)
                || !Double.isFinite(newAbyssAwarenessRange)
                || !Double.isFinite(newAbyssTargetRange)
                || !Double.isFinite(newChainRange) || !Double.isFinite(newChainPullSpeed)
                || !Double.isFinite(newDashSpeed) || !Double.isFinite(newDashDistance)
                || !Double.isFinite(newCosmicTeleportRange)
                || !Double.isFinite(newCosmicBlackHoleRadius)
                || !Double.isFinite(newCosmicBlackHoleDamage)
                || !Double.isFinite(newCosmicBlackHolePull)
                || !Double.isFinite(newJudgementRange) || !Double.isFinite(newJudgementHeight)
                || !Double.isFinite(newAetherRestorationHealth)
                || newBeamDamage < 0 || newKnockUpDamage < 0
                || newAbyssWardenHealth <= 0 || newAbyssWardenMeleeDamage < 0
                || newAbyssAwarenessRange <= 0 || newChainRange <= 0
                || newAbyssTargetRange <= 0
                || newChainPullSpeed <= 0 || newDashSpeed <= 0 || newDashDistance <= 0
                || newCosmicTeleportRange <= 0 || newCosmicBlackHoleRadius <= 0
                || newCosmicBlackHoleDamage < 0 || newCosmicBlackHolePull < 0
                || newJudgementRange <= 0 || newJudgementHeight < 0
                || newAetherRestorationHealth <= 0 || newAbyssWardenCount < 1
                || newAbyssWardenTeleportCooldownSeconds < 1
                || newAbyssAbilityCooldownSeconds < 1
                || newAbyssCooldownSeconds < 1 || newCosmicTeleportCooldownSeconds < 1
                || newCosmicBlackHoleDurationTicks < 1
                || newCosmicBlackHoleCooldownSeconds < 1 || newJudgementCooldownSeconds < 1
                || newJudgementLaunchCooldownSeconds < 1
                || newAetherGuardBlocks < 0 || newAetherGuardDurationTicks < 1
                || newAetherGuardCooldownSeconds < 1 || newAetherRestorationDurationTicks < 1
                || newAetherRestorationCooldownSeconds < 1 || newAetherStormCooldownSeconds < 1
                || newSingularitySphereRadius < 1 || newSingularityFormationTicks < 1
                || newSingularityDomainTicks < 1 || newSingularityCooldownSeconds < 1
                || newSingularitySwapCooldownSeconds < 1 || newChainCooldownSeconds < 1) {
            throw new IllegalStateException("God Mace configuration contains invalid values.");
        }

        beamDamage = newBeamDamage;
        knockUpDamage = newKnockUpDamage;
        abyssWardenHealth = newAbyssWardenHealth;
        abyssWardenMeleeDamage = newAbyssWardenMeleeDamage;
        abyssAwarenessRange = newAbyssAwarenessRange;
        abyssTargetRange = newAbyssTargetRange;
        abyssCooldownSeconds = newAbyssCooldownSeconds;
        abyssWardenCount = newAbyssWardenCount;
        abyssWardenTeleportCooldownSeconds = newAbyssWardenTeleportCooldownSeconds;
        abyssAbilityCooldownSeconds = newAbyssAbilityCooldownSeconds;
        chainRange = newChainRange;
        chainPullSpeed = newChainPullSpeed;
        dashSpeed = newDashSpeed;
        dashDistance = newDashDistance;
        cosmicTeleportCooldownSeconds = newCosmicTeleportCooldownSeconds;
        cosmicTeleportRange = newCosmicTeleportRange;
        cosmicBlackHoleRadius = newCosmicBlackHoleRadius;
        cosmicBlackHoleDamage = newCosmicBlackHoleDamage;
        cosmicBlackHolePull = newCosmicBlackHolePull;
        cosmicBlackHoleDurationTicks = newCosmicBlackHoleDurationTicks;
        cosmicBlackHoleCooldownSeconds = newCosmicBlackHoleCooldownSeconds;
        judgementRange = newJudgementRange;
        judgementHeight = newJudgementHeight;
        judgementCooldownSeconds = newJudgementCooldownSeconds;
        judgementLaunchCooldownSeconds = newJudgementLaunchCooldownSeconds;
        aetherGuardBlocks = newAetherGuardBlocks;
        aetherGuardDurationTicks = newAetherGuardDurationTicks;
        aetherGuardCooldownSeconds = newAetherGuardCooldownSeconds;
        aetherRestorationHealth = newAetherRestorationHealth;
        aetherRestorationDurationTicks = newAetherRestorationDurationTicks;
        aetherRestorationCooldownSeconds = newAetherRestorationCooldownSeconds;
        aetherStormCooldownSeconds = newAetherStormCooldownSeconds;
        singularitySphereRadius = newSingularitySphereRadius;
        singularityFormationTicks = newSingularityFormationTicks;
        singularityDomainTicks = newSingularityDomainTicks;
        singularityCooldownSeconds = newSingularityCooldownSeconds;
        singularitySwapCooldownSeconds = newSingularitySwapCooldownSeconds;
        chainCooldownSeconds = newChainCooldownSeconds;
    }

    private void spawnAbyssTeleportEffect(Location location) {
        World world = location.getWorld();
        if (world == null) return;
        world.spawnParticle(Particle.DUST, location, 48,
                0.65, 1.0, 0.65, 0.0,
                new Particle.DustOptions(org.bukkit.Color.fromRGB(8, 24, 80), 1.8f));
        world.spawnParticle(Particle.SQUID_INK, location, 20,
                0.55, 0.9, 0.55, 0.04);
    }

    @Override
    public void onDisable() {
        for (Player player : Bukkit.getOnlinePlayers()) restoreHealth(player);
        for (Set<UUID> army : abyssWardenArmies.values()) {
            for (UUID memberId : army) {
                Entity entity = Bukkit.getEntity(memberId);
                if (entity != null) entity.remove();
                clearAbyssWardenState(memberId);
            }
        }
        abyssWardenArmies.clear();
        abyssWardenOwners.clear();
        abyssTargets.clear();
        abyssWardenTargets.clear();
        abyssWardenEmerging.clear();
        for (BukkitRunnable task : abyssWardenEmergenceTasks.values()) task.cancel();
        abyssWardenEmergenceTasks.clear();
        abyssMembersDespawning.clear();
        abyssShardHits.clear();
        abyssRecallCooldowns.clear();
        abyssDamageOverrides.clear();
        abyssIgrisWitherEffectAt.clear();
        abyssIgrisMaceHitWindows.clear();
        abyssIgrisMaceCounterCooldowns.clear();
        abyssAbilityReadyAt.clear();
        abyssAbilitiesSinceKnockback.clear();
        abyssAggroActivated.clear();
        abyssIgrisBarrageCooldowns.clear();
        abyssWardenChunkTickets.clear();
        for (World world : Bukkit.getWorlds()) world.removePluginChunkTickets(this);
        for (UUID playerId : new HashSet<>(activeChains)) finishChain(playerId, false);
        for (UUID playerId : new HashSet<>(activeChainBars.keySet())) clearActiveChainBar(playerId);
        for (UUID playerId : new HashSet<>(cooldownBars.keySet())) clearCooldownBar(playerId);
        activeBlackHoles.clear();
        activeBeams.clear();
        World singularityWorld = Bukkit.getWorld(SINGULARITY_WORLD_NAME);
        if (singularityWorld != null) {
            closeSingularityDimension(singularityWorld);
            if (Bukkit.unloadWorld(singularityWorld, false)) {
                try {
                    installPristineSingularityMap();
                } catch (IOException exception) {
                    getLogger().severe("Could not restore the Singularity map on disable: "
                            + exception.getMessage());
                }
            } else {
                getLogger().severe("Could not unload the Singularity map on disable.");
            }
        }
        restoreExteriorSingularity();
        Bukkit.removeRecipe(new NamespacedKey(this, "god_mace"));
    }

    private ItemStack createMace() {
        ItemStack mace = XMaterial.matchXMaterial("MACE").map(XMaterial::parseItem).orElse(null);
        if (mace == null) return null;
        ItemMeta meta = mace.getItemMeta();
        meta.getPersistentDataContainer().set(maceKey, PersistentDataType.BYTE, (byte) 1);
        mace.setItemMeta(meta);
        updateMace(mace, 0);
        return mace;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("banonkill")) {
            if (args.length != 1) return false;
            Player target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "That player is not online.");
                return true;
            }
            boolean enabled = !target.getPersistentDataContainer().has(banOnKillKey, PersistentDataType.BYTE);
            if (enabled) {
                target.getPersistentDataContainer().set(banOnKillKey, PersistentDataType.BYTE, (byte) 1);
            } else {
                target.getPersistentDataContainer().remove(banOnKillKey);
            }
            sender.sendMessage(ChatColor.AQUA + "Ban-on-kill " + (enabled ? "enabled" : "disabled")
                    + " for " + target.getName() + ".");
            if (!sender.equals(target)) {
                target.sendMessage(ChatColor.AQUA + "Ban-on-kill has been "
                        + (enabled ? "enabled" : "disabled") + " for you.");
            }
            return true;
        }
        if (command.getName().equalsIgnoreCase("vow")) {
            if (args.length == 1
                    && (args[0].equalsIgnoreCase("yes") || args[0].equalsIgnoreCase("no"))) {
                if (!(sender instanceof Player target)) {
                    sender.sendMessage("Only players can answer a vow.");
                    return true;
                }
                if (!pendingVows.remove(target.getUniqueId())) return true;
                if (args[0].equalsIgnoreCase("yes")) showVowAcceptance(target);
                return true;
            }
            if (args.length != 1) return false;
            if (!sender.hasPermission("godmace.admin")) {
                sender.sendMessage(ChatColor.RED + "You do not have permission to start a vow.");
                return true;
            }
            Player target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "That player is not online.");
                return true;
            }
            if (!pendingVows.add(target.getUniqueId())) {
                sender.sendMessage(ChatColor.YELLOW + "That player already has a pending vow.");
                return true;
            }
            showVowIntroduction(target);
            sender.sendMessage(ChatColor.DARK_PURPLE + "Started the God Mace vow for "
                    + target.getName() + ".");
            return true;
        }
        if (command.getName().equalsIgnoreCase("godmace")) {
            if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
                if (!sender.hasPermission("godmace.admin")) {
                    sender.sendMessage(ChatColor.RED + "You do not have permission to reload GodMace.");
                    return true;
                }
                reloadConfig();
                try {
                    loadConfigurationValues();
                } catch (IllegalStateException exception) {
                    getLogger().severe("Could not reload config.yml: " + exception.getMessage());
                    sender.sendMessage(ChatColor.RED
                            + "Config reload failed; previous settings are still active.");
                    return true;
                }
                sender.sendMessage(ChatColor.GREEN + "GodMace configuration reloaded.");
                return true;
            }
            if (args.length != 0) return false;
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Only players can receive a God Mace.");
                return true;
            }
            ItemStack mace = createMace();
            if (mace == null) {
                player.sendMessage(ChatColor.RED + "Maces are not available on this server.");
                return true;
            }
            player.getInventory().addItem(mace).values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
            player.sendMessage(ChatColor.AQUA + "You received a God Mace.");
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }
        if (command.getName().equalsIgnoreCase("sword")) {
            if (args.length < 1 || args.length > 2) return false;
            Player target = args.length == 2 ? Bukkit.getPlayerExact(args[1]) : player;
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "That player is not online.");
                return true;
            }
            ItemStack weapon = createLegendaryWeapon(args[0]);
            if (weapon == null) {
                player.sendMessage(ChatColor.RED + "Unknown weapon. Use aether, judgement, or cosmic.");
                return true;
            }
            target.getInventory().addItem(weapon).values()
                    .forEach(item -> target.getWorld().dropItemNaturally(target.getLocation(), item));
            target.sendMessage(ChatColor.AQUA + "You received the "
                    + weapon.getItemMeta().getDisplayName() + ChatColor.AQUA + ".");
            return true;
        }
        if (command.getName().equalsIgnoreCase("shard")) {
            if (args.length < 1 || args.length > 2) return false;
            Player target = args.length == 2 ? Bukkit.getPlayerExact(args[1]) : player;
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "That player is not online.");
                return true;
            }
            ItemStack shard = createShard(args[0]);
            if (shard == null) {
                player.sendMessage(ChatColor.RED + "Unknown shard. Use singularity or abyss.");
                return true;
            }
            target.getInventory().addItem(shard).values()
                    .forEach(item -> target.getWorld().dropItemNaturally(target.getLocation(), item));
            target.sendMessage(ChatColor.LIGHT_PURPLE + "You received "
                    + shard.getItemMeta().getDisplayName() + ChatColor.LIGHT_PURPLE + ".");
            return true;
        }
        if (command.getName().equalsIgnoreCase("trust")) {
            if (args.length != 1) return false;
            Player target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                player.sendMessage(ChatColor.RED + "That player is not online.");
                return true;
            }
            Set<UUID> trusted = trustedPlayers.computeIfAbsent(player.getUniqueId(), id -> new HashSet<>());
            if (!trusted.add(target.getUniqueId())) {
                trusted.remove(target.getUniqueId());
                player.sendMessage(ChatColor.YELLOW + target.getName() + " is no longer trusted.");
            } else {
                player.sendMessage(ChatColor.GREEN + target.getName() + " is now trusted.");
            }
            return true;
        }
        if (command.getName().equalsIgnoreCase("artifactplatform")) {
            if (args.length > 1) return false;
            double radius = args.length == 1 ? Double.parseDouble(args[0]) : 5.0;
            if (!Double.isFinite(radius) || radius < 1 || radius > 50) {
                player.sendMessage(ChatColor.RED + "Radius must be between 1 and 50.");
                return true;
            }
            boolean created = createArtifactPlatform(player, radius);
            if (created) {
                player.playSound(player.getLocation(), Sound.BLOCK_END_PORTAL_SPAWN, 0.8f, 1.4f);
            }
            player.sendMessage(created
                    ? ChatColor.LIGHT_PURPLE + "Created a permanent artifact platform with radius "
                            + radius + ". Run the command here again to remove it."
                    : ChatColor.YELLOW + "Removed the artifact platform at this location.");
            return true;
        }
        if (command.getName().equalsIgnoreCase("mace6")) {
            ItemStack mace = player.getInventory().getItemInMainHand();
            if (!isMace(mace)) {
                player.sendMessage(ChatColor.RED + "Hold your God Mace to activate Stage 6.");
                return true;
            }
            ItemMeta maceMeta = mace.getItemMeta();
            maceMeta.getPersistentDataContainer().set(maceStageKey, PersistentDataType.INTEGER, 6);
            mace.setItemMeta(maceMeta);
            updateMace(mace, Math.max(6, kills(mace)));
            player.sendMessage(ChatColor.DARK_PURPLE + "God Mace Stage 6 activated.");
            return true;
        }
        if (command.getName().equalsIgnoreCase("chain")) {
            if (args.length != 1) return false;
            int chain;
            try {
                chain = Integer.parseInt(args[0]);
            } catch (NumberFormatException ex) {
                return false;
            }
            if (chain < 1 || chain > 3) return false;
            ItemStack mace = player.getInventory().getItemInMainHand();
            if (!isMace(mace) || mace.getItemMeta().getPersistentDataContainer()
                    .getOrDefault(maceStageKey, PersistentDataType.INTEGER, 0) < 6) {
                player.sendMessage(ChatColor.RED + "Stage 6 chains require an activated God Mace.");
                return true;
            }
            if (canUseChainAbility(player, chain, chainCooldownSeconds)) activateChain(player, chain);
            return true;
        }
        if (command.getName().equalsIgnoreCase("removecooldowns")) {
            UUID id = player.getUniqueId();
            clearPlayerCooldowns(player);
            if (cooldownExempt.remove(id)) {
                player.sendMessage(ChatColor.YELLOW + "Ability cooldowns enabled.");
            } else {
                cooldownExempt.add(id);
                player.sendMessage(ChatColor.AQUA + "Ability cooldowns disabled. Use the command again to enable them.");
            }
            return true;
        }
        if (command.getName().equalsIgnoreCase("maceannounce")) {
            UUID id = player.getUniqueId();
            if (pickupAnnouncementsDisabled.remove(id)) {
                player.sendMessage(ChatColor.GREEN + "God Mace pickup announcements enabled.");
            } else {
                pickupAnnouncementsDisabled.add(id);
                player.sendMessage(ChatColor.YELLOW + "God Mace pickup announcements disabled.");
            }
            return true;
        }
        if (command.getName().equalsIgnoreCase("maxmace")) {
            ItemStack mace = player.getInventory().getItemInMainHand();
            if (!isMace(mace)) {
                player.sendMessage(ChatColor.RED + "Hold your God Mace to max it out.");
                return true;
            }
            updateMace(mace, Math.max(5, kills(mace)));
            player.sendMessage(ChatColor.AQUA + "Your God Mace is fully unlocked.");
            return true;
        }
        if (command.getName().equalsIgnoreCase("nick")) {
            if (args.length > 1) return false;
            if (args.length == 0 || args[0].equalsIgnoreCase("off")
                    || args[0].equalsIgnoreCase("reset")) {
                player.getPersistentDataContainer().remove(nicknameKey);
                applyNickname(player, player.getName());
                player.sendMessage(ChatColor.GREEN + "Your nickname has been reset.");
                return true;
            }
            if (args[0].length() > 16 || args[0].contains("\n") || args[0].contains("\r")) {
                player.sendMessage(ChatColor.RED + "Nicknames must be 16 characters or fewer and cannot contain new lines.");
                return true;
            }
            String nickname = ChatColor.translateAlternateColorCodes('&', args[0]);
            player.getPersistentDataContainer().set(nicknameKey, PersistentDataType.STRING, args[0]);
            applyNickname(player, nickname);
            player.sendMessage(ChatColor.GREEN + "Your nickname is now " + nickname + ChatColor.GREEN + ".");
            return true;
        }
        if (command.getName().equalsIgnoreCase("ability")) {
            if (args.length != 1) return false;
            String ability = args[0].toLowerCase(java.util.Locale.ROOT);
            ItemStack held = player.getInventory().getItemInMainHand();
            if (ability.startsWith("aether")) {
                if (!isLegendaryWeapon(held, "aether")) {
                    player.sendMessage(ChatColor.RED + "Hold the Aether Sword.");
                    return true;
                }
                if (ability.endsWith("storm")) {
                    if (activeAetherStorms.contains(player.getUniqueId())) {
                        player.sendMessage(ChatColor.YELLOW + "Aether Storm is already active.");
                    } else if (canUseAbility(player, aetherStormCooldowns,
                            aetherStormCooldownSeconds, "Aether Storm",
                            ChatColor.AQUA, BarColor.BLUE)) {
                        activateAetherStorm(player);
                    }
                } else if (ability.endsWith("block") || ability.equalsIgnoreCase("aether")) {
                    if (aetherBlocks.containsKey(player.getUniqueId())) {
                        player.sendMessage(ChatColor.YELLOW + "Aether Guard is already active.");
                    } else if (canUseAbility(player, aetherCooldowns,
                            aetherGuardCooldownSeconds, "Aether Guard",
                            ChatColor.AQUA, BarColor.BLUE)) {
                        activateAetherBlock(player);
                    }
                } else if (ability.endsWith("heal")) {
                    if (activeAetherLocks.contains(player.getUniqueId())) {
                        player.sendMessage(ChatColor.YELLOW + "Aether Restoration is already active.");
                    } else if (canUseAbility(player, healCooldowns,
                            aetherRestorationCooldownSeconds, "Aether Restoration",
                            ChatColor.LIGHT_PURPLE, BarColor.PURPLE)) {
                        activateAetherHeal(player);
                    }
                } else return false;
                return true;
            }
            if (ability.equalsIgnoreCase("judgement") || ability.equalsIgnoreCase("launch")) {
                if (!isLegendaryWeapon(held, "judgement")) {
                    player.sendMessage(ChatColor.RED + "Hold the Judgement Axe.");
                    return true;
                }
                if (ability.equalsIgnoreCase("launch")) activateJudgementLaunch(player);
                else activateJudgement(player);
                return true;
            }
            if (ability.startsWith("cosmic")) {
                if (!isLegendaryWeapon(held, "cosmic")) {
                    player.sendMessage(ChatColor.RED + "Hold the Cosmic Sovereign Sword.");
                    return true;
                }
                if (ability.endsWith("teleport")) {
                    if (useAbility(player, teleportCooldowns, cosmicTeleportCooldownSeconds,
                            "Cosmic Teleport",
                            ChatColor.LIGHT_PURPLE, BarColor.PURPLE)) activateCosmicTeleport(player);
                } else if (ability.endsWith("blackhole")) {
                    if (activeBlackHoles.contains(player.getUniqueId())) {
                        player.sendMessage(ChatColor.YELLOW + "Cosmic Black Hole is already active.");
                    } else if (canUseAbility(player, blackHoleCooldowns,
                            cosmicBlackHoleCooldownSeconds, "Cosmic Black Hole",
                            ChatColor.DARK_PURPLE, BarColor.PURPLE)) {
                        activateBlackHole(player);
                    }
                } else return false;
                return true;
            }
        }
        if (args.length != 1 || (!args[0].equalsIgnoreCase("dash") && !args[0].equalsIgnoreCase("beam") && !args[0].equalsIgnoreCase("knockup"))) return false;
        ItemStack mace = player.getInventory().getItemInMainHand();
        if (!isMace(mace)) {
            player.sendMessage(ChatColor.RED + "Hold your God Mace to use its abilities.");
            return true;
        }
        int kills = kills(mace);
        if (args[0].equalsIgnoreCase("dash")) {
            if (kills < 1) {
                player.sendMessage(ChatColor.RED + "Dash unlocks at 1 kill.");
            } else if (useAbility(player, dashCooldowns, 10, "Dash",
                    ChatColor.YELLOW, BarColor.YELLOW)) {
                dash(player);
            }
        } else if (args[0].equalsIgnoreCase("knockup")) {
            if (kills < 4) {
                player.sendMessage(ChatColor.RED + "Knock-up unlocks at 4 kills.");
            } else if (useAbility(player, knockUpCooldowns, 20, "Knock-up",
                    ChatColor.RED, BarColor.RED)) {
                knockUp(player);
            }
        } else if (kills < 3) {
            player.sendMessage(ChatColor.RED + "Beam unlocks at 3 kills.");
        } else if (activeBeams.contains(player.getUniqueId())) {
            player.sendMessage(ChatColor.RED + "Your beam is already active.");
        } else if (canUseAbility(player, beamCooldowns, 30, "Sonic Beam",
                ChatColor.AQUA, BarColor.BLUE)) {
            startBeam(player, mace);
        }
        return true;
    }

    private boolean useAbility(Player player, Map<UUID, Long> cooldowns, int seconds,
                               String ability, ChatColor titleColor, BarColor barColor) {
        if (!canUseAbility(player, cooldowns, seconds, ability, titleColor, barColor)) return false;
        startAbilityCooldown(player, cooldowns, seconds, ability, titleColor, barColor);
        return true;
    }

    private boolean canUseAbility(Player player, Map<UUID, Long> cooldowns, int seconds,
                                  String ability, ChatColor titleColor, BarColor barColor) {
        if (cooldownExempt.contains(player.getUniqueId())) return true;
        long now = System.currentTimeMillis();
        long expiration = cooldowns.getOrDefault(player.getUniqueId(), 0L);
        long remaining = expiration - now;
        if (remaining > 0) {
            showCooldownBar(player, ability, titleColor, barColor,
                    expiration, seconds * 1000L);
            return false;
        }
        return true;
    }

    private void startAbilityCooldown(Player player, Map<UUID, Long> cooldowns, int seconds,
                                      String ability, ChatColor titleColor, BarColor barColor) {
        if (cooldownExempt.contains(player.getUniqueId())) return;
        long expiration = System.currentTimeMillis() + seconds * 1000L;
        cooldowns.put(player.getUniqueId(), expiration);
        if (player.isOnline()) {
            showCooldownBar(player, ability, titleColor, barColor,
                    expiration, seconds * 1000L);
        }
    }

    private void useBeruRift(Warden beru, LivingEntity target) {
        Location center = beru.getLocation().add(0.0, 1.0, 0.0);
        Location impact = target.getLocation().add(0.0, 1.0, 0.0);
        Vector direction = impact.toVector().subtract(center.toVector());
        double distance = Math.min(14.0, direction.length());
        if (distance < 0.1) return;
        direction.normalize();
        World world = beru.getWorld();
        Particle.DustOptions blue = new Particle.DustOptions(
                org.bukkit.Color.fromRGB(15, 45, 145), 1.8f);
        Particle.DustOptions black = new Particle.DustOptions(
                org.bukkit.Color.fromRGB(2, 2, 8), 1.4f);
        for (double along = 0.0; along <= distance; along += 0.2) {
            Location point = center.clone().add(direction.clone().multiply(along));
            world.spawnParticle(Particle.DUST, point, 4,
                    0.12, 0.18, 0.12, 0.0, along % 0.4 < 0.2 ? blue : black);
            world.spawnParticle(Particle.SCULK_SOUL, point, 2,
                    0.08, 0.12, 0.08, 0.01);
        }
        world.playSound(center, Sound.ENTITY_WARDEN_SONIC_CHARGE, 1.0f, 0.9f);
        world.playSound(impact, Sound.ENTITY_WARDEN_SONIC_BOOM, 0.85f, 1.1f);
        damageAbyssTarget(beru, target, 5.0);
        Vector pull = beru.getLocation().toVector()
                .subtract(target.getLocation().toVector()).setY(0.0);
        if (pull.lengthSquared() > 0.01) {
            target.setVelocity(target.getVelocity().add(pull.normalize().multiply(0.32)));
        }
        world.spawnParticle(Particle.SQUID_INK, impact, 38,
                0.45, 0.65, 0.45, 0.04);
        world.spawnParticle(Particle.DUST, impact, 52,
                0.55, 0.7, 0.55, 0.0, blue);
    }

    private void useBeruSnare(Warden beru, LivingEntity target) {
        Location impact = target.getLocation().add(0.0, 1.0, 0.0);
        Particle.DustOptions blue = new Particle.DustOptions(
                org.bukkit.Color.fromRGB(35, 95, 255), 1.7f);
        beru.getWorld().playSound(impact, Sound.ENTITY_WARDEN_SONIC_CHARGE,
                0.9f, 1.5f);
        beru.getWorld().spawnParticle(Particle.SCULK_SOUL, impact, 38,
                0.45, 0.65, 0.45, 0.045);
        beru.getWorld().spawnParticle(Particle.DUST, impact, 32,
                0.4, 0.6, 0.4, 0.0, blue);
        damageAbyssTarget(beru, target, 4.0);
        target.addPotionEffect(new org.bukkit.potion.PotionEffect(
                org.bukkit.potion.PotionEffectType.SLOWNESS, 60, 1, false, true, true));
    }

    private void useBeruSoulBurst(Player owner, Warden beru) {
        Location center = beru.getLocation().clone().add(0.0, 1.0, 0.0);
        World world = beru.getWorld();
        world.playSound(center, Sound.ENTITY_WARDEN_HEARTBEAT, 1.0f, 0.75f);
        world.spawnParticle(Particle.SQUID_INK, center, 46,
                1.5, 0.8, 1.5, 0.06);
        world.spawnParticle(Particle.SCULK_SOUL, center, 55,
                1.6, 0.8, 1.6, 0.055);
        for (Entity nearby : beru.getNearbyEntities(6.0, 3.0, 6.0)) {
            if (!(nearby instanceof LivingEntity target) || !isAbyssEnemy(owner, target)) continue;
            damageAbyssTarget(beru, target, 4.5);
            target.addPotionEffect(new org.bukkit.potion.PotionEffect(
                    org.bukkit.potion.PotionEffectType.WEAKNESS, 50, 0, false, true, true));
        }
    }

    private boolean canUseChainAbility(Player player, int chain, int seconds) {
        if (activeChains.contains(player.getUniqueId())) return false;
        if (cooldownExempt.contains(player.getUniqueId())) return true;
        long now = System.currentTimeMillis();
        Map<Integer, Long> cooldowns = chainCooldowns.computeIfAbsent(
                player.getUniqueId(), id -> new HashMap<>());
        long expiration = cooldowns.getOrDefault(chain, 0L);
        long remaining = expiration - now;
        String ability = "Grappling Hook";
        if (remaining > 0) {
            showCooldownBar(player, ability, ChatColor.YELLOW,
                    BarColor.YELLOW, expiration, seconds * 1000L);
            return false;
        }
        return true;
    }

    private void startChainCooldown(UUID playerId, int chain, int seconds) {
        if (cooldownExempt.contains(playerId)) return;
        long expiration = System.currentTimeMillis() + seconds * 1000L;
        chainCooldowns.computeIfAbsent(playerId, id -> new HashMap<>())
                .put(chain, expiration);
        Player player = Bukkit.getPlayer(playerId);
        if (player != null && player.isOnline()) {
            String ability = "Grappling Hook";
            showCooldownBar(player, ability, ChatColor.YELLOW,
                    BarColor.YELLOW, expiration, seconds * 1000L);
        }
    }

    private void showCooldownBar(Player player, String ability, ChatColor titleColor,
                                 BarColor barColor, long expiration, long duration) {
        UUID playerId = player.getUniqueId();
        if (cooldownExempt.contains(playerId)) return;
        String key = ability.toLowerCase(java.util.Locale.ROOT);
        Map<String, BukkitRunnable> playerTasks = cooldownBarTasks.computeIfAbsent(
                playerId, ignored -> new HashMap<>());
        BukkitRunnable previousTask = playerTasks.remove(key);
        if (previousTask != null) previousTask.cancel();
        Map<String, BossBar> playerBars = cooldownBars.computeIfAbsent(
                playerId, ignored -> new HashMap<>());
        BossBar bar = playerBars.computeIfAbsent(key,
                ignored -> Bukkit.createBossBar("", barColor, BarStyle.SOLID));
        bar.setColor(barColor);
        bar.setVisible(true);
        if (!bar.getPlayers().contains(player)) bar.addPlayer(player);
        long safeDuration = Math.max(1L, duration);
        BukkitRunnable task = new BukkitRunnable() {
            @Override
            public void run() {
                if (!player.isOnline()) {
                    clearCooldownBar(playerId, key);
                    return;
                }
                long remaining = expiration - System.currentTimeMillis();
                if (remaining <= 0) {
                    clearCooldownBar(playerId, key);
                    return;
                }
                bar.setTitle(titleColor + ability);
                bar.setProgress(Math.max(0.0, Math.min(1.0, remaining / (double) safeDuration)));
            }
        };
        playerTasks.put(key, task);
        task.runTaskTimer(this, 0L, 5L);
    }

    private void clearCooldownBar(UUID playerId) {
        Map<String, BukkitRunnable> tasks = cooldownBarTasks.remove(playerId);
        if (tasks != null) {
            for (BukkitRunnable task : tasks.values()) {
                if (!task.isCancelled()) task.cancel();
            }
        }
        Map<String, BossBar> bars = cooldownBars.remove(playerId);
        if (bars != null) {
            for (BossBar bar : bars.values()) {
                bar.removeAll();
                bar.setVisible(false);
            }
        }
    }

    private void clearCooldownBar(UUID playerId, String key) {
        Map<String, BukkitRunnable> tasks = cooldownBarTasks.get(playerId);
        if (tasks != null) {
            BukkitRunnable task = tasks.remove(key);
            if (task != null && !task.isCancelled()) task.cancel();
            if (tasks.isEmpty()) cooldownBarTasks.remove(playerId);
        }
        Map<String, BossBar> bars = cooldownBars.get(playerId);
        if (bars != null) {
            BossBar bar = bars.remove(key);
            if (bar != null) {
                bar.removeAll();
                bar.setVisible(false);
            }
            if (bars.isEmpty()) cooldownBars.remove(playerId);
        }
    }

    private boolean isMace(ItemStack item) {
        return item != null && item.hasItemMeta() && item.getItemMeta().getPersistentDataContainer().has(maceKey, PersistentDataType.BYTE);
    }

    private boolean isMaceWeapon(ItemStack item) {
        return item != null && item.getType() == Material.MACE;
    }

    private int kills(ItemStack item) {
        return item.getItemMeta().getPersistentDataContainer().getOrDefault(killsKey, PersistentDataType.INTEGER, 0);
    }

    private void updateMace(ItemStack item, int count) {
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(killsKey, PersistentDataType.INTEGER, count);
        meta.getPersistentDataContainer().set(loreVersionKey, PersistentDataType.INTEGER, 11);
        meta.setDisplayName(ChatColor.DARK_GRAY + "" + ChatColor.BOLD + "Return by Death");
        meta.setCustomModelData(count >= 6 ? 4 : count >= 5 ? 3 : count >= 3 ? 2 : 1);
        meta.setEnchantmentGlintOverride(count >= 1);
        meta.setUnbreakable(true);
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "The Moon Shines Bright On a Dark Knight.");
        lore.add(ChatColor.RED + "Kills: " + count);
        if (count >= 1) {
            lore.add("");
            lore.add(ChatColor.YELLOW + "" + ChatColor.BOLD + "DASH AND WIND BURST "
                    + ChatColor.GOLD + "[1 kill]");
            lore.add(ChatColor.GRAY + "Unlocks dash and adds Wind Burst.");
            lore.add(ChatColor.GRAY + "/ability dash (10s cooldown)");
        }
        if (count >= 2) {
            lore.add("");
            lore.add(ChatColor.YELLOW + "" + ChatColor.BOLD + "DENSITY V "
                    + ChatColor.GOLD + "[2 kills]");
            lore.add(ChatColor.GRAY + "The mace gains Density V.");
        }
        if (count >= 3) {
            lore.add("");
            lore.add(ChatColor.YELLOW + "" + ChatColor.BOLD + "SONIC BEAM "
                    + ChatColor.GOLD + "[3 kills]");
            lore.add(ChatColor.GRAY + "Deals " + formatHearts(beamDamage) + " of true damage.");
            lore.add(ChatColor.GRAY + "/ability beam (30s cooldown)");
        }
        if (count >= 4) {
            lore.add("");
            lore.add(ChatColor.YELLOW + "" + ChatColor.BOLD + "KNOCK-UP "
                    + ChatColor.GOLD + "[4 kills]");
            lore.add(ChatColor.GRAY + "Launches nearby enemies skyward and deals "
                    + formatHearts(knockUpDamage) + " of true damage.");
            lore.add(ChatColor.GRAY + "/ability knockup (20s cooldown)");
        }
        if (count >= 5) {
            lore.add("");
            lore.add(ChatColor.YELLOW + "" + ChatColor.BOLD + "WITHER'S JUDGMENT "
                    + ChatColor.GOLD + "[5 kills]");
            lore.add(ChatColor.GRAY + "Bans mace victims after this is unlocked.");
        }
        if (count >= 6) {
            lore.add("");
            lore.add(ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "STAGE 6 - GRAVITY CHAINS");
            lore.add(ChatColor.GRAY + "/mace6 activates this stage.");
            lore.add(ChatColor.GRAY + "Right-click cycles chains 1-3.");
            lore.add(ChatColor.GRAY + "/chain <1|2|3> ("
                    + chainCooldownSeconds + "s independent cooldown)");
        }
        meta.setLore(lore);
        if (count >= 1) XEnchantment.matchXEnchantment("WIND_BURST").ifPresent(e -> meta.addEnchant(e.getEnchant(), 1, true));
        if (count >= 2) XEnchantment.matchXEnchantment("DENSITY").ifPresent(e -> meta.addEnchant(e.getEnchant(), 5, true));
        item.setItemMeta(meta);
    }

    private boolean isAbyssShard(ItemStack item) {
        return item != null && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer()
                .has(abyssShardKey, PersistentDataType.BYTE);
    }

    private ItemStack createShard(String name) {
        String variant = name.toLowerCase(java.util.Locale.ROOT);
        if (!variant.equals("singularity") && !variant.equals("abyss")) return null;
        ItemStack shard = new ItemStack(variant.equals("singularity")
                ? Material.AMETHYST_SHARD
                : Material.ECHO_SHARD);
        ItemMeta meta = shard.getItemMeta();
        if (variant.equals("singularity")) {
            meta.setDisplayName(ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD
                    + "Enchanted Amethyst Shard");
            meta.setLore(java.util.List.of(
                    ChatColor.DARK_PURPLE + "" + ChatColor.ITALIC + "Reality folds around a violet void.",
                    ChatColor.GRAY + "Right-click - open Singularity Fold for 45 seconds.",
                    ChatColor.GRAY + "Inside domain: right-click to swap places with an entity.",
                    ChatColor.GRAY + "Swap cooldown: 5 seconds. Fold cooldown: 1 minute 45 seconds."));
            meta.getPersistentDataContainer().set(singularityShardKey, PersistentDataType.BYTE, (byte) 1);
        } else {
            meta.setDisplayName(ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "Abyss");
            meta.setLore(java.util.List.of(
                    ChatColor.DARK_PURPLE + "" + ChatColor.ITALIC + "The deep remembers every heartbeat.",
                    ChatColor.GRAY + "Right-click - summon the Abyssal Wardens.",
                    ChatColor.GRAY + "They hunt your enemies and protect their summoner.",
                    ChatColor.GRAY + "Cooldown starts after all wardens fall: 3 minutes."));
            meta.getPersistentDataContainer().set(abyssShardKey, PersistentDataType.BYTE, (byte) 1);
        }
        meta.addEnchant(org.bukkit.enchantments.Enchantment.UNBREAKING, 1, true);
        meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS);
        shard.setItemMeta(meta);
        return shard;
    }

    private void renameAbyssShard(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return;
        ItemMeta meta = item.getItemMeta();
        if (!meta.getPersistentDataContainer().has(abyssShardKey, PersistentDataType.BYTE)) return;
        if (meta.hasDisplayName()
                && ChatColor.stripColor(meta.getDisplayName()).equalsIgnoreCase("Abyss")) return;
        meta.setDisplayName(ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "Abyss");
        item.setItemMeta(meta);
    }

    private boolean createArtifactPlatform(Player player, double radius) {
        Location center = player.getLocation().getBlock().getLocation().add(0.5, 0, 0.5);
        center.setY(player.getLocation().getBlockY());
        if (artifactPlatforms.containsKey(center)) {
            removeArtifactPlatform(center);
            return false;
        }
        artifactPlatforms.put(center, radius);
        Set<Location> placedBarriers = new HashSet<>();
        for (double x = -radius; x <= radius; x += 1.0) {
            for (double z = -radius; z <= radius; z += 1.0) {
                if (x * x + z * z > radius * radius) continue;
                Location blockLocation = center.clone().add(x, -1, z);
                if (blockLocation.getBlock().getType() == Material.AIR
                        || blockLocation.getBlock().getType() == Material.CAVE_AIR) {
                    blockLocation.getBlock().setType(Material.BARRIER);
                    placedBarriers.add(blockLocation.getBlock().getLocation());
                }
            }
        }
        artifactPlatformBarriers.put(center, placedBarriers);
        startArtifactPlatformEffects(center, radius);
        saveArtifactPlatforms();
        return true;
    }

    private void startArtifactPlatformEffects(Location center, double radius) {
        org.bukkit.Particle.DustOptions platformDust = new org.bukkit.Particle.DustOptions(
                org.bukkit.Color.fromRGB(130, 45, 190), 0.7f);
        BukkitRunnable effect = new BukkitRunnable() {
            int age;

            @Override
            public void run() {
                if (!artifactPlatforms.containsKey(center)) {
                    cancel();
                    return;
                }
                if (!center.getWorld().isChunkLoaded(
                        center.getBlockX() >> 4, center.getBlockZ() >> 4)) return;
                double rotation = age * 0.015;
                for (int point = 0; point < 24; point++) {
                    double angle = rotation + point * Math.PI * 2 / 24;
                    Location particle = center.clone().add(
                            Math.cos(angle) * radius, 0.12, Math.sin(angle) * radius);
                    center.getWorld().spawnParticle(Particle.DUST, particle,
                            1, 0, 0, 0, 0, platformDust);
                }
                for (int stream = 0; stream < 8; stream++) {
                    double progress = ((age + stream * 10) % 80) / 80.0;
                    double angle = rotation + stream * Math.PI / 4;
                    double streamRadius = radius * 0.85 * (1.0 - progress);
                    Location particle = center.clone().add(
                            Math.cos(angle) * streamRadius,
                            0.15 + progress * 1.5,
                            Math.sin(angle) * streamRadius);
                    center.getWorld().spawnParticle(Particle.ENCHANT, particle,
                            3, 0.04, 0.04, 0.04, 0.08);
                }
                age += 5;
            }
        };
        artifactPlatformEffects.put(center, effect);
        effect.runTaskTimer(this, 0L, 5L);
    }

    private void removeArtifactPlatform(Location center) {
        artifactPlatforms.remove(center);
        BukkitRunnable effect = artifactPlatformEffects.remove(center);
        if (effect != null) effect.cancel();
        Set<Location> barriers = artifactPlatformBarriers.remove(center);
        if (barriers != null) {
            for (Location blockLocation : barriers) {
                if (blockLocation.getBlock().getType() == Material.BARRIER) {
                    blockLocation.getBlock().setType(Material.AIR);
                }
            }
        }
        saveArtifactPlatforms();
    }

    private void saveArtifactPlatforms() {
        List<Map<String, Object>> savedPlatforms = new ArrayList<>();
        for (Map.Entry<Location, Double> platform : artifactPlatforms.entrySet()) {
            Location center = platform.getKey();
            Map<String, Object> saved = new HashMap<>();
            saved.put("world", center.getWorld().getName());
            saved.put("x", center.getX());
            saved.put("y", center.getY());
            saved.put("z", center.getZ());
            saved.put("radius", platform.getValue());
            List<Map<String, Object>> savedBarriers = new ArrayList<>();
            for (Location block : artifactPlatformBarriers.getOrDefault(center, Set.of())) {
                Map<String, Object> position = new HashMap<>();
                position.put("x", block.getBlockX());
                position.put("y", block.getBlockY());
                position.put("z", block.getBlockZ());
                savedBarriers.add(position);
            }
            saved.put("barriers", savedBarriers);
            savedPlatforms.add(saved);
        }
        getConfig().set("artifact-platforms", savedPlatforms);
        saveConfig();
    }

    private void restoreArtifactPlatforms(World onlyWorld) {
        for (Map<?, ?> saved : getConfig().getMapList("artifact-platforms")) {
            Object worldValue = saved.get("world");
            if (!(worldValue instanceof String worldName)
                    || (onlyWorld != null && !onlyWorld.getName().equals(worldName))) continue;
            World world = Bukkit.getWorld(worldName);
            Number x = saved.get("x") instanceof Number number ? number : null;
            Number y = saved.get("y") instanceof Number number ? number : null;
            Number z = saved.get("z") instanceof Number number ? number : null;
            Number radius = saved.get("radius") instanceof Number number ? number : null;
            if (world == null || x == null || y == null || z == null || radius == null
                    || !Double.isFinite(radius.doubleValue())
                    || radius.doubleValue() < 1 || radius.doubleValue() > 50) continue;
            Location center = new Location(world, x.doubleValue(), y.doubleValue(), z.doubleValue());
            if (artifactPlatforms.containsKey(center)) continue;
            artifactPlatforms.put(center, radius.doubleValue());
            Set<Location> barriers = new HashSet<>();
            Object barrierValue = saved.get("barriers");
            if (barrierValue instanceof List<?> savedBarriers) {
                for (Object savedBarrier : savedBarriers) {
                    if (!(savedBarrier instanceof Map<?, ?> position)) continue;
                    Number blockX = position.get("x") instanceof Number number ? number : null;
                    Number blockY = position.get("y") instanceof Number number ? number : null;
                    Number blockZ = position.get("z") instanceof Number number ? number : null;
                    if (blockX == null || blockY == null || blockZ == null) continue;
                    Location block = new Location(world,
                            blockX.intValue(), blockY.intValue(), blockZ.intValue());
                    if (block.getBlock().getType() == Material.BARRIER) barriers.add(block);
                }
            }
            artifactPlatformBarriers.put(center, barriers);
            startArtifactPlatformEffects(center, radius.doubleValue());
        }
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        restoreArtifactPlatforms(event.getWorld());
    }

    private String artifactBookTitle(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return "";
        ItemMeta meta = item.getItemMeta();
        String title = meta instanceof BookMeta book && book.hasTitle()
                ? book.getTitle()
                : meta.hasDisplayName() ? meta.getDisplayName() : "";
        return ChatColor.stripColor(title).trim().toLowerCase(java.util.Locale.ROOT);
    }

    private ItemStack createLegendaryWeapon(String name) {
        String variant = name.toLowerCase(java.util.Locale.ROOT);
        int modelData;
        String displayName;
        ChatColor color;
        if (variant.equals("aether")) {
            modelData = 101;
            displayName = "Aether Sword";
            color = ChatColor.AQUA;
        } else if (variant.equals("judgement") || variant.equals("judgment")) {
            variant = "judgement";
            modelData = 102;
            displayName = "Judgement Axe";
            color = ChatColor.DARK_PURPLE;
        } else if (variant.equals("cosmic") || variant.equals("cosmic-sovereign")
                || variant.equals("cosmic_sovereign")) {
            variant = "cosmic";
            modelData = 103;
            displayName = "Cosmic Sovereign";
            color = ChatColor.LIGHT_PURPLE;
        } else {
            return null;
        }

        Material material = variant.equals("judgement")
                ? Material.NETHERITE_AXE : Material.NETHERITE_SWORD;
        ItemStack weapon = new ItemStack(material);
        ItemMeta meta = weapon.getItemMeta();
        meta.setDisplayName(color + "" + ChatColor.BOLD + displayName);
        meta.setCustomModelData(modelData);
        meta.getPersistentDataContainer().set(swordKey, PersistentDataType.STRING, variant);
        List<String> lore = new ArrayList<>();
        if (variant.equals("aether")) {
            lore.add(ChatColor.AQUA + "" + ChatColor.ITALIC + "Guarded in radiant light.");
            lore.add(ChatColor.GRAY + "Right-click - block all damage for 10 seconds.");
            lore.add(ChatColor.LIGHT_PURPLE + "" + ChatColor.ITALIC + "Rise as a celestial champion.");
            lore.add(ChatColor.GRAY + "Sneak + right-click - restore you to 20 hearts for 20 seconds.");
            lore.add(ChatColor.GRAY + "40-second cooldown starts when the effect ends.");
            lore.add(ChatColor.AQUA + "Aether Storm: /ability aetherstorm.");
            lore.add(ChatColor.GRAY + "Strikes untrusted players in a 20x20 area for 4 seconds.");
            meta.addEnchant(Enchantment.SHARPNESS, 5, true);
            meta.addEnchant(Enchantment.FIRE_ASPECT, 2, true);
            meta.setUnbreakable(true);
        } else if (variant.equals("judgement")) {
            lore.add(ChatColor.DARK_PURPLE + "" + ChatColor.ITALIC + "The void delivers what it chooses.");
            lore.add(ChatColor.GRAY + "Right-click - teleport 7 blocks above a target up to 64 blocks away.");
            lore.add(ChatColor.GRAY + "Sneak + right-click - launch yourself about 35 blocks upward.");
            lore.add(ChatColor.GRAY + "/ability launch (20-second cooldown)");
        } else {
            lore.add(ChatColor.LIGHT_PURPLE + "" + ChatColor.ITALIC + "The stars open a path beneath you.");
            lore.add(ChatColor.GRAY + "Right-click - cross the void up to 80 blocks.");
            lore.add(ChatColor.DARK_GRAY + "" + ChatColor.ITALIC + "A singularity answers your gaze.");
            lore.add(ChatColor.GRAY + "Sneak + right-click - summon a lightning black hole.");
        }
        lore.add(ChatColor.GRAY + "/trust <player> to protect an ally");
        meta.setLore(lore);
        weapon.setItemMeta(meta);
        return weapon;
    }

    private boolean isLegendaryWeapon(ItemStack item, String variant) {
        Material expectedType = variant.equals("judgement")
                ? Material.NETHERITE_AXE : Material.NETHERITE_SWORD;
        if (item == null || item.getType() != expectedType || !item.hasItemMeta()) return false;
        String value = item.getItemMeta().getPersistentDataContainer()
                .get(swordKey, PersistentDataType.STRING);
        return variant.equals(value);
    }

    private boolean isTrusted(Player owner, Entity target) {
        if (!(target instanceof Player player)) return false;
        Set<UUID> trusted = trustedPlayers.get(owner.getUniqueId());
        return trusted != null && trusted.contains(player.getUniqueId());
    }

    private LivingEntity findCrosshairEntity(Player player, double distance) {
        Vector direction = player.getEyeLocation().getDirection().normalize();
        LivingEntity closest = null;
        double closestDistance = distance;
        for (Entity entity : player.getWorld().getNearbyEntities(
                player.getEyeLocation(), distance, distance, distance)) {
            if (!(entity instanceof LivingEntity candidate) || candidate.equals(player)
                    || candidate.isDead() || isTrusted(player, candidate)) continue;
            Location center = candidate.getLocation().add(0, candidate.getHeight() / 2.0, 0);
            Vector toEntity = center.toVector().subtract(player.getEyeLocation().toVector());
            double projection = toEntity.dot(direction);
            if (projection < 0 || projection > closestDistance) continue;
            Vector closestPoint = player.getEyeLocation().toVector()
                    .add(direction.clone().multiply(projection));
            if (closestPoint.distance(center.toVector()) <= candidate.getWidth() / 2.0 + 0.75) {
                closest = candidate;
                closestDistance = projection;
            }
        }
        return closest;
    }

    private void activateAetherBlock(Player player) {
        UUID playerId = player.getUniqueId();
        aetherBlocks.put(playerId, aetherGuardBlocks);
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1.0f, 1.4f);
        player.sendMessage(ChatColor.AQUA + "Aether guard active: all damage is blocked for "
                + aetherGuardDurationTicks / 20 + " seconds.");
        new BukkitRunnable() {
            @Override
            public void run() {
                aetherBlocks.remove(playerId);
                startAbilityCooldown(player, aetherCooldowns, aetherGuardCooldownSeconds, "Aether Guard",
                        ChatColor.AQUA, BarColor.BLUE);
            }
        }.runTaskLater(this, aetherGuardDurationTicks);
    }

    private void activateAetherHeal(Player player) {
        if (!activeAetherLocks.add(player.getUniqueId())) {
            player.sendMessage(ChatColor.YELLOW + "Aether restoration is already active.");
            return;
        }
        XAttribute.of("max_health").ifPresent(attribute -> {
            AttributeInstance maxHealth = player.getAttribute(attribute.get());
            if (maxHealth != null) {
                double original = maxHealth.getBaseValue();
                player.getPersistentDataContainer().set(originalHealthKey, PersistentDataType.DOUBLE, original);
                maxHealth.setBaseValue(aetherRestorationHealth);
                player.setHealth(aetherRestorationHealth);
            }
        });
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 1.0f, 1.6f);
        player.getWorld().spawnParticle(org.bukkit.Particle.END_ROD,
                player.getLocation().add(0, 1, 0), 80, 2, 1, 2, 0.05);
        new BukkitRunnable() {
            @Override
            public void run() {
                if (player.isOnline()) {
                    activeAetherLocks.remove(player.getUniqueId());
                    restoreHealth(player);
                }
            }
        }.runTaskLater(this, aetherRestorationDurationTicks);
        new BukkitRunnable() {
            @Override
            public void run() {
                startAbilityCooldown(player, healCooldowns, aetherRestorationCooldownSeconds,
                        "Aether Restoration",
                        ChatColor.LIGHT_PURPLE, BarColor.PURPLE);
            }
        }.runTaskLater(this, aetherRestorationDurationTicks);
    }

    private void activateAetherStorm(Player player) {
        UUID playerId = player.getUniqueId();
        if (!activeAetherStorms.add(playerId)) return;
        player.getWorld().playSound(player.getLocation(),
                Sound.ITEM_TRIDENT_THUNDER, 1.0f, 0.8f);
        player.sendMessage(ChatColor.AQUA
                + "Aether Storm: nearby untrusted players are struck for 1.5 hearts each second.");
        new BukkitRunnable() {
            int strikes;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead()) {
                    activeAetherStorms.remove(playerId);
                    cancel();
                    return;
                }
                Location center = player.getLocation();
                World world = player.getWorld();
                Location cloudCenter = center.clone().add(0.0, 5.0, 0.0);
                world.spawnParticle(Particle.CLOUD, cloudCenter, 35,
                        5.0, 0.8, 5.0, 0.025);
                world.spawnParticle(Particle.SMOKE, cloudCenter, 28,
                        5.5, 0.45, 5.5, 0.015);
                for (int drop = 0; drop < 24; drop++) {
                    double x = ThreadLocalRandom.current().nextDouble(-8.0, 8.0);
                    double z = ThreadLocalRandom.current().nextDouble(-8.0, 8.0);
                    Location rain = center.clone().add(x, 1.0
                            + ThreadLocalRandom.current().nextDouble(1.0, 5.0), z);
                    world.spawnParticle(Particle.FALLING_WATER, rain, 2,
                            0.08, 0.15, 0.08, 0.0);
                }
                Location stormFlash = center.clone().add(
                        ThreadLocalRandom.current().nextDouble(-8.0, 8.0), 0.0,
                        ThreadLocalRandom.current().nextDouble(-8.0, 8.0));
                world.strikeLightningEffect(stormFlash);
                for (Entity entity : player.getWorld().getNearbyEntities(
                        center, 10.0, 10.0, 10.0)) {
                    if (!(entity instanceof Player target) || target.equals(player)
                            || target.isDead() || isTrusted(player, target)) continue;
                    target.getWorld().strikeLightningEffect(target.getLocation());
                    Location impact = target.getLocation().add(0.0, 1.0, 0.0);
                    world.spawnParticle(Particle.ELECTRIC_SPARK, impact, 24,
                            0.8, 1.0, 0.8, 0.15);
                    world.spawnParticle(Particle.END_ROD, impact, 16,
                            0.45, 0.8, 0.45, 0.08);
                    applyTrueDamage(target, player, 3.0);
                }
                if (++strikes >= 4) {
                    activeAetherStorms.remove(playerId);
                    startAbilityCooldown(player, aetherStormCooldowns,
                            aetherStormCooldownSeconds, "Aether Storm",
                            ChatColor.AQUA, BarColor.BLUE);
                    cancel();
                }
            }
        }.runTaskTimer(this, 20L, 20L);
    }

    private static final class SingularityMapGenerator extends ChunkGenerator {
        @Override
        public void generateNoise(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, ChunkData chunkData) {
        }
    }

    private void activateSingularityFold(Player player) {
        if (activeSingularityDomains.contains(player.getUniqueId())) {
            if (player.getWorld().getName().equals(SINGULARITY_WORLD_NAME)) {
                foldWithCrosshair(player);
            } else {
                player.sendMessage(ChatColor.DARK_PURPLE + "The Singularity Fold is still forming.");
            }
            return;
        }
        if (!activeSingularityDomains.isEmpty()) {
            player.sendMessage(ChatColor.RED + "Another Singularity Fold is already active.");
            return;
        }
        long remaining = singularityCooldowns.getOrDefault(player.getUniqueId(), 0L)
                - System.currentTimeMillis();
        if (remaining > 0) {
            long expiration = singularityCooldowns.get(player.getUniqueId());
            showCooldownBar(player, "Singularity Fold", ChatColor.DARK_PURPLE,
                    BarColor.PURPLE, expiration, singularityCooldownSeconds * 1000L);
            return;
        }
        activeSingularityDomains.add(player.getUniqueId());

        Location exteriorReturn = player.getLocation().clone();
        Location exterior = exteriorReturn.clone().add(0, 1, 0);
        World dimension;
        try {
            dimension = loadPristineSingularityWorld();
        } catch (IOException exception) {
            activeSingularityDomains.remove(player.getUniqueId());
            getLogger().severe("Could not prepare the Singularity map: " + exception.getMessage());
            player.sendMessage(ChatColor.RED + "Could not prepare the Singularity Fold map.");
            return;
        }
        final World foldWorld = dimension;
        try {
            dimension.setStorm(false);
            dimension.setThundering(false);
            dimension.setTime(18000L);
            dimension.setFullTime(18000L);
            dimension.setDifficulty(org.bukkit.Difficulty.PEACEFUL);
            dimension.setSpawnFlags(false, false);
            suppressEndDragonFight(dimension);
            Location center = dimension.getSpawnLocation();
            player.getWorld().playSound(exterior, Sound.BLOCK_BEACON_ACTIVATE, 1.2f, 0.45f);

            new BukkitRunnable() {
                int ticks;
                int rowsBuilt;

                @Override
                public void run() {
                    try {
                        ticks++;
                        if (!player.isOnline() || !player.getWorld().equals(exterior.getWorld())) {
                            activeSingularityDomains.remove(player.getUniqueId());
                            restoreExteriorSingularity();
                            resetSingularityDimension(foldWorld);
                            cancel();
                            return;
                        }
                        int rowsToBuild = (ticks * (singularitySphereRadius * 2 + 1)
                                + singularityFormationTicks - 1) / singularityFormationTicks;
                        while (rowsBuilt < rowsToBuild) {
                            createExteriorSingularity(exterior, singularitySphereRadius - rowsBuilt);
                            rowsBuilt++;
                        }
                        if (ticks >= singularityFormationTicks) {
                            enterSingularityDimension(player, exteriorReturn, exterior, foldWorld, center);
                            cancel();
                        } else if (ticks % 20 == 0) {
                            player.getWorld().playSound(
                                    exterior, Sound.BLOCK_BEACON_AMBIENT, 0.7f, 0.55f);
                        }
                    } catch (RuntimeException exception) {
                        failSingularityFormation(player, foldWorld, exception);
                        cancel();
                    }
                }
            }.runTaskTimer(this, 0L, 1L);
        } catch (RuntimeException exception) {
            failSingularityFormation(player, foldWorld, exception);
        }
    }

    private void failSingularityFormation(Player player, World world, RuntimeException exception) {
        activeSingularityDomains.remove(player.getUniqueId());
        closeSingularityDimension(world);
        restoreExteriorSingularity();
        resetSingularityDimension(world);
        getLogger().log(java.util.logging.Level.SEVERE, "Singularity Fold formation failed.", exception);
        if (player.isOnline()) {
            player.sendMessage(ChatColor.RED + "The Singularity Fold failed to form. Check the server log.");
        }
    }

    private void createExteriorSingularity(Location center, int verticalOffset) {
        World world = center.getWorld();
        int blockY = center.getBlockY() + verticalOffset;
        if (blockY < world.getMinHeight() || blockY >= world.getMaxHeight()) return;
        double innerRadiusSquared = Math.pow(singularitySphereRadius - 1.5, 2);
        double outerRadiusSquared = singularitySphereRadius * singularitySphereRadius;
        for (int x = center.getBlockX() - singularitySphereRadius;
             x <= center.getBlockX() + singularitySphereRadius; x++) {
            for (int z = center.getBlockZ() - singularitySphereRadius;
                 z <= center.getBlockZ() + singularitySphereRadius; z++) {
                double dx = x + 0.5 - center.getX();
                double dy = blockY + 0.5 - center.getY();
                double dz = z + 0.5 - center.getZ();
                double distanceSquared = dx * dx + dy * dy + dz * dz;
                if (distanceSquared > outerRadiusSquared || distanceSquared < innerRadiusSquared) {
                    continue;
                }
                Block block = world.getBlockAt(x, blockY, z);
                Location blockLocation = block.getLocation();
                singularitySphereOriginals.putIfAbsent(blockLocation, block.getState());
                Material shell = Math.floorMod(x * 31 + blockY * 17 + z * 13, 17) == 0
                        ? Material.CRYING_OBSIDIAN : Material.OBSIDIAN;
                block.setType(shell, false);
            }
        }
    }

    private World loadPristineSingularityWorld() throws IOException {
        World existing = Bukkit.getWorld(SINGULARITY_WORLD_NAME);
        if (existing != null) {
            World fallback = Bukkit.getWorlds().get(0);
            for (Player player : existing.getPlayers()) {
                player.teleport(fallback.getSpawnLocation());
            }
            if (!Bukkit.unloadWorld(existing, false)) {
                throw new IOException("The previous Singularity world is still in use.");
            }
        }
        installPristineSingularityMap();
        World world = new WorldCreator(SINGULARITY_WORLD_NAME)
                .environment(World.Environment.THE_END)
                .type(WorldType.NORMAL)
                .generateStructures(false)
                .generator(new SingularityMapGenerator())
                .createWorld();
        if (world == null) {
            throw new IOException("The server could not load the imported map.");
        }
        world.setSpawnFlags(false, false);
        suppressEndDragonFight(world);
        removeEndFountain(world);
        world.setSpawnLocation(
                SINGULARITY_MAP_SPAWN_X, SINGULARITY_MAP_SPAWN_Y, SINGULARITY_MAP_SPAWN_Z);
        world.getChunkAt(SINGULARITY_MAP_SPAWN_X >> 4, SINGULARITY_MAP_SPAWN_Z >> 4).load();
        Block spawnFloor = world.getBlockAt(SINGULARITY_MAP_SPAWN_X,
                SINGULARITY_MAP_SPAWN_Y - 1, SINGULARITY_MAP_SPAWN_Z);
        Material spawnFloorType = spawnFloor.getType();
        boolean hasHeadroom = world.getBlockAt(SINGULARITY_MAP_SPAWN_X,
                SINGULARITY_MAP_SPAWN_Y, SINGULARITY_MAP_SPAWN_Z).isPassable()
                && world.getBlockAt(SINGULARITY_MAP_SPAWN_X,
                SINGULARITY_MAP_SPAWN_Y + 1, SINGULARITY_MAP_SPAWN_Z).isPassable();
        if (!spawnFloorType.isSolid() || !hasHeadroom) {
            String worldFolder = world.getWorldFolder().toString();
            Bukkit.unloadWorld(world, false);
            throw new IOException("The imported map spawn needs solid ground and two clear blocks; found "
                    + spawnFloorType + " at the floor in " + worldFolder + ".");
        }
        return world;
    }

    private void installPristineSingularityMap() throws IOException {
        Path worldContainer = getServer().getWorldContainer().toPath().toAbsolutePath().normalize();
        World primaryWorld = getServer().getWorlds().stream()
                .filter(world -> world.getEnvironment() == World.Environment.NORMAL)
                .findFirst()
                .orElseThrow(() -> new IOException("No primary overworld is loaded."));
        Path primaryWorldPath = primaryWorld.getWorldFolder().toPath()
                .toAbsolutePath().normalize();
        Path worldPath = worldContainer.resolve(SINGULARITY_WORLD_NAME).normalize();
        Path stagingPath = worldContainer.resolve(SINGULARITY_WORLD_NAME + ".staging").normalize();
        Path backupPath = worldContainer.resolve(SINGULARITY_WORLD_NAME + ".backup").normalize();
        Path paperDimensionPath = primaryWorldPath.resolve("dimensions")
                .resolve("minecraft").resolve(SINGULARITY_WORLD_NAME).normalize();
        if (!primaryWorldPath.startsWith(worldContainer)
                || !worldPath.startsWith(worldContainer)
                || !stagingPath.startsWith(worldContainer)
                || !backupPath.startsWith(worldContainer)
                || !paperDimensionPath.startsWith(primaryWorldPath)
                || worldPath.equals(worldContainer)
                || paperDimensionPath.equals(primaryWorldPath)) {
            throw new IOException("Invalid Singularity world path.");
        }

        deleteTree(stagingPath);
        deleteTree(backupPath);
        Files.createDirectories(stagingPath);
        boolean hasLevel = false;
        boolean hasRegion = false;
        try (InputStream resource = getResource("singularity-map.zip")) {
            if (resource == null) {
                throw new IOException("singularity-map.zip is missing from the plugin JAR.");
            }
            String mapRoot = findSingularityMapRoot();
            try (ZipInputStream zip = new ZipInputStream(resource)) {
                ZipEntry entry;
                byte[] buffer = new byte[8192];
                while ((entry = zip.getNextEntry()) != null) {
                    String name = entry.getName().replace('\\', '/');
                    if (!name.startsWith(mapRoot)) {
                        zip.closeEntry();
                        continue;
                    }
                    String relativeName = name.substring(mapRoot.length());
                    if (relativeName.isEmpty() || isExcludedMapFile(relativeName)) {
                        zip.closeEntry();
                        continue;
                    }
                    Path destination = stagingPath.resolve(relativeName).normalize();
                    if (!destination.startsWith(stagingPath)) {
                        throw new IOException("Unsafe path in Singularity map archive.");
                    }
                    Path endDestination = stagingPath.resolve("DIM1").resolve(relativeName).normalize();
                    if (isEndDimensionChunkData(relativeName)
                            && !endDestination.startsWith(stagingPath)) {
                        throw new IOException("Unsafe path in Singularity End map archive.");
                    }
                    if (entry.isDirectory()) {
                        Files.createDirectories(destination);
                        if (isEndDimensionChunkData(relativeName)) {
                            Files.createDirectories(endDestination);
                        }
                    } else {
                        Path parent = destination.getParent();
                        if (parent != null) Files.createDirectories(parent);
                        try (var output = Files.newOutputStream(destination)) {
                            int read;
                            while ((read = zip.read(buffer)) != -1) {
                                output.write(buffer, 0, read);
                            }
                        }
                        if (isEndDimensionChunkData(relativeName)) {
                            Path endParent = endDestination.getParent();
                            if (endParent != null) Files.createDirectories(endParent);
                            Files.copy(destination, endDestination, StandardCopyOption.REPLACE_EXISTING);
                        }
                        if (relativeName.equals("level.dat")) hasLevel = true;
                        if (relativeName.startsWith("region/")) hasRegion = true;
                    }
                    zip.closeEntry();
                }
            }
            if (!hasLevel || !hasRegion) {
                throw new IOException("The nested map archive is missing level.dat or region data.");
            }
        } catch (IOException exception) {
            deleteTree(stagingPath);
            throw exception;
        }

        boolean previousWorldMoved = false;
        try {
            deleteTree(paperDimensionPath);
            if (Files.exists(worldPath)) {
                movePath(worldPath, backupPath);
                previousWorldMoved = true;
            }
            movePath(stagingPath, worldPath);
        } catch (IOException exception) {
            if (previousWorldMoved && !Files.exists(worldPath) && Files.exists(backupPath)) {
                try {
                    movePath(backupPath, worldPath);
                } catch (IOException restoreException) {
                    exception.addSuppressed(restoreException);
                }
            }
            deleteTree(stagingPath);
            throw exception;
        }
        if (previousWorldMoved) deleteTree(backupPath);
    }

    private String findSingularityMapRoot() throws IOException {
        try (InputStream resource = getResource("singularity-map.zip")) {
            if (resource == null) {
                throw new IOException("singularity-map.zip is missing from the plugin JAR.");
            }
            try (ZipInputStream zip = new ZipInputStream(resource)) {
                ZipEntry entry;
                while ((entry = zip.getNextEntry()) != null) {
                    String name = entry.getName().replace('\\', '/');
                    if (name.endsWith("/level.dat") || name.equals("level.dat")) {
                        return name.substring(0, name.length() - "level.dat".length());
                    }
                }
            }
        }
        throw new IOException("Could not find the nested world root in singularity-map.zip.");
    }

    private boolean isExcludedMapFile(String relativeName) {
        return relativeName.startsWith("entities/")
                || relativeName.startsWith("playerdata/")
                || relativeName.startsWith("advancements/")
                || relativeName.startsWith("stats/")
                || relativeName.startsWith("DIM1/")
                || relativeName.startsWith("DIM-1/")
                || relativeName.startsWith("serverconfig/")
                || relativeName.equals("session.lock")
                || relativeName.equals("level.dat_old");
    }

    private void suppressEndDragonFight(World world) {
        org.bukkit.boss.DragonBattle battle = world.getEnderDragonBattle();
        if (battle != null) {
            battle.setPreviouslyKilled(true);
            battle.getBossBar().removeAll();
            battle.getBossBar().setVisible(false);
        }
        for (Entity entity : world.getEntities()) {
            if (entity instanceof EnderDragon) entity.remove();
        }
    }

    private void removeEndFountain(World world) {
        world.getChunkAt(0, 0).load();
        int top = Math.min(world.getMaxHeight(), 128);
        for (int x = -8; x <= 8; x++) {
            for (int z = -8; z <= 8; z++) {
                for (int y = world.getMinHeight(); y < top; y++) {
                    Block block = world.getBlockAt(x, y, z);
                    Material type = block.getType();
                    if (type == Material.BEDROCK || type == Material.OBSIDIAN
                            || type == Material.END_PORTAL || type == Material.END_GATEWAY
                            || type == Material.END_PORTAL_FRAME) {
                        block.setType(Material.AIR, false);
                    }
                }
            }
        }
    }

    private boolean isEndDimensionChunkData(String relativeName) {
        return relativeName.startsWith("region/")
                || relativeName.startsWith("entities/")
                || relativeName.startsWith("poi/");
    }

    private void movePath(Path source, Path destination) throws IOException {
        try {
            Files.move(source, destination, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(source, destination);
        }
    }

    private void deleteTree(Path path) throws IOException {
        if (!Files.exists(path)) return;
        try (var paths = Files.walk(path)) {
            for (Path entry : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(entry);
            }
        }
    }

    private boolean resetSingularityDimension(World world) {
        if (!Bukkit.unloadWorld(world, false)) {
            getLogger().severe("Could not unload the Singularity map; the reset was skipped.");
            return false;
        }
        try {
            installPristineSingularityMap();
            return true;
        } catch (IOException exception) {
            getLogger().severe("Could not reset the Singularity map: " + exception.getMessage());
            return false;
        }
    }

    private void restoreExteriorSingularity() {
        for (BlockState original : singularitySphereOriginals.values()) {
            if (!original.update(true, false)) {
                getLogger().warning("Could not restore an original block under the Singularity sphere.");
            }
        }
        singularitySphereOriginals.clear();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSingularitySphereBreak(BlockBreakEvent event) {
        if (singularitySphereOriginals.containsKey(event.getBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSingularitySphereEntityExplosion(EntityExplodeEvent event) {
        event.blockList().removeIf(block ->
                singularitySphereOriginals.containsKey(block.getLocation()));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSingularitySphereBlockExplosion(BlockExplodeEvent event) {
        event.blockList().removeIf(block ->
                singularitySphereOriginals.containsKey(block.getLocation()));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSingularityDragonSpawn(CreatureSpawnEvent event) {
        if (event.getEntityType() == org.bukkit.entity.EntityType.ENDER_DRAGON
                && event.getLocation().getWorld().getName().equals(SINGULARITY_WORLD_NAME)) {
            event.setCancelled(true);
        }
    }

    private void enterSingularityDimension(Player owner, Location ownerReturn, Location sphereCenter,
                                           World world, Location center) {
        Location ownerDestination = center.clone();
        Location participantCenter = new Location(world,
                SINGULARITY_PARTICIPANT_X + 0.5,
                SINGULARITY_PARTICIPANT_Y,
                SINGULARITY_PARTICIPANT_Z + 0.5);
        participantCenter.setYaw(90.0f);
        participantCenter.setPitch(0.0f);
        singularityReturns.put(owner.getUniqueId(), ownerReturn);
        owner.teleport(ownerDestination);
        int participantIndex = 0;
        for (Entity entity : sphereCenter.getWorld().getNearbyEntities(
                sphereCenter, singularitySphereRadius,
                singularitySphereRadius, singularitySphereRadius)) {
            if (entity.equals(owner)
                    || entity.getLocation().distanceSquared(sphereCenter)
                    > singularitySphereRadius * singularitySphereRadius) continue;
            singularityReturns.put(entity.getUniqueId(), entity.getLocation().clone());
            double angle = participantIndex++ * Math.PI * (3 - Math.sqrt(5));
            double radius = 2 + (participantIndex % 4) * 1.2;
            entity.teleport(participantCenter.clone().add(
                    Math.cos(angle) * radius, 0, Math.sin(angle) * radius));
        }
        sphereCenter.getWorld().playSound(sphereCenter, Sound.BLOCK_END_PORTAL_SPAWN, 1.0f, 0.55f);
        runSingularityDomain(owner.getUniqueId(), world, center);
    }

    private void runSingularityDomain(UUID ownerId, World world, Location center) {
        new BukkitRunnable() {
            int ticks;

            @Override
            public void run() {
                ticks++;
                if (ticks >= singularityDomainTicks) {
                    activeSingularityDomains.remove(ownerId);
                    closeSingularityDimension(world);
                    restoreExteriorSingularity();
                    resetSingularityDimension(world);
                    long cooldownExpiration = System.currentTimeMillis()
                            + singularityCooldownSeconds * 1000L;
                    singularityCooldowns.put(ownerId, cooldownExpiration);
                    Player owner = Bukkit.getPlayer(ownerId);
                    if (owner != null) {
                        showCooldownBar(owner, "Singularity Fold", ChatColor.DARK_PURPLE,
                                BarColor.PURPLE, cooldownExpiration,
                                singularityCooldownSeconds * 1000L);
                    }
                    cancel();
                    return;
                }
                if (ticks % 20 == 0) suppressEndDragonFight(world);
                if (ticks % 5 == 0) {
                    world.spawnParticle(Particle.END_ROD, center.clone().add(0, 30, 0),
                            16, 32, 24, 32, 0.005);
                    world.spawnParticle(Particle.REVERSE_PORTAL, center.clone().add(0, 25, 0),
                            10, 28, 20, 28, 0.01);
                    world.spawnParticle(Particle.WITCH, center.clone().add(0, 18, 0),
                            10, 24, 18, 24, 0.01);
                }
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private void closeSingularityDimension(World dimension) {
        for (Entity entity : dimension.getEntities()) {
            if (entity instanceof Player player) {
                Location returnLocation = singularityReturns.remove(player.getUniqueId());
                if (returnLocation != null) {
                    player.teleport(returnLocation);
                } else {
                    World fallback = Bukkit.getWorlds().get(0);
                    player.teleport(fallback.getSpawnLocation());
                }
            } else {
                Location returnLocation = singularityReturns.remove(entity.getUniqueId());
                if (returnLocation != null) entity.teleport(returnLocation);
            }
        }
    }

    private void foldWithCrosshair(Player player) {
        LivingEntity target = findCrosshairEntity(player, 64.0);
        if (target == null) {
            player.sendMessage(ChatColor.RED + "No entity is in front of you to fold.");
            return;
        }
        long swapExpiration = player.getPersistentDataContainer()
                .getOrDefault(singularitySwapCooldownKey, PersistentDataType.LONG, 0L);
        long remaining = swapExpiration - System.currentTimeMillis();
        if (remaining > 0) {
            showCooldownBar(player, "Space Swap", ChatColor.DARK_PURPLE, BarColor.PURPLE,
                    swapExpiration, singularitySwapCooldownSeconds * 1000L);
            return;
        }
        Location userLocation = player.getLocation().clone();
        Location targetLocation = target.getLocation().clone();
        targetLocation.setYaw(userLocation.getYaw());
        targetLocation.setPitch(userLocation.getPitch());
        float targetYaw = target.getLocation().getYaw();
        float targetPitch = target.getLocation().getPitch();
        userLocation.setYaw(targetYaw);
        userLocation.setPitch(targetPitch);
        player.teleport(targetLocation);
        target.teleport(userLocation);
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_END_PORTAL_SPAWN, 1.0f, 1.8f);
        player.getWorld().spawnParticle(Particle.REVERSE_PORTAL,
                player.getLocation().add(0, 1, 0), 60, 1.5, 1.5, 1.5, 0.1);
        swapExpiration = System.currentTimeMillis() + singularitySwapCooldownSeconds * 1000L;
        player.getPersistentDataContainer().set(singularitySwapCooldownKey,
                PersistentDataType.LONG, swapExpiration);
        showCooldownBar(player, "Space Swap", ChatColor.DARK_PURPLE, BarColor.PURPLE,
                swapExpiration, singularitySwapCooldownSeconds * 1000L);
    }

    private void activateAbyss(Player player) {
        UUID ownerId = player.getUniqueId();
        Set<UUID> existing = abyssWardenArmies.get(ownerId);
        LivingEntity lookedAt = findCrosshairEntity(player, 64.0);
        if (existing != null && !existing.isEmpty()) {
            if (lookedAt == null || !isAbyssEnemy(player, lookedAt)) {
                player.sendMessage(ChatColor.GRAY + "Look at an enemy to command the Abyss.");
                return;
            }
            markAbyssTarget(player, lookedAt, true);
            player.getWorld().playSound(player.getLocation(),
                    Sound.ENTITY_WARDEN_AGITATED, 1.0f, 0.65f);
            player.sendMessage(ChatColor.DARK_PURPLE + lookedAt.getName()
                    + " marked by the Abyss.");
            return;
        }
        long remaining = abyssCooldowns.getOrDefault(ownerId, 0L)
                - System.currentTimeMillis();
        if (remaining > 0) {
            long expiration = abyssCooldowns.get(ownerId);
            showCooldownBar(player, "Abyss", ChatColor.DARK_PURPLE, BarColor.PURPLE,
                    expiration, abyssCooldownSeconds * 1000L);
            return;
        }
        Set<UUID> army = new HashSet<>();
        abyssAggroActivated.remove(ownerId);
        abyssAbilitiesSinceKnockback.remove(ownerId);
        for (int i = 0; i < abyssWardenCount; i++) {
            summonAbyssalWarden(player, army, i);
        }
        summonAbyssalIgris(player, army, abyssWardenCount);
        abyssWardenArmies.put(ownerId, army);
        abyssTargets.remove(ownerId);
        player.getWorld().playSound(player.getLocation(),
                Sound.ENTITY_WARDEN_ROAR, 1.4f, 0.7f);
        startAbyssArmyTask(player, army);
    }

    private void recallAbyssArmy(Player owner) {
        UUID ownerId = owner.getUniqueId();
        Set<UUID> army = abyssWardenArmies.get(ownerId);
        if (army == null || army.isEmpty()) {
            owner.sendMessage(ChatColor.GRAY + "You have no Abyss summons to recall.");
            return;
        }
        long now = System.currentTimeMillis();
        long cooldown = abyssRecallCooldowns.getOrDefault(ownerId, 0L);
        if (cooldown > now) {
            owner.sendMessage(ChatColor.YELLOW + "Abyss recall is ready in "
                    + Math.max(1, (cooldown - now + 999) / 1000) + " seconds.");
            return;
        }
        int recalled = 0;
        for (UUID memberId : army) {
            Entity entity = Bukkit.getEntity(memberId);
            if (!(entity instanceof LivingEntity member) || !member.isValid() || member.isDead()
                    || abyssMembersDespawning.contains(memberId)) continue;
            Location origin = member.getLocation();
            spawnAbyssTeleportEffect(origin);
            abyssWardenTargets.remove(memberId);
            if (member instanceof Mob mob) mob.setTarget(null);
            if (member instanceof Warden warden) {
                Location destination = findAbyssEmergenceNear(owner.getLocation());
                if (destination == null) continue;
                beginAbyssWardenEmergence(warden, destination, owner);
            } else {
                Location destination = owner.getLocation().clone().add(2.5, 1.5, 0.0);
                member.teleport(destination);
                member.setVelocity(new Vector(0.0, 0.0, 0.0));
                updateAbyssWardenChunkTicket(member);
                spawnAbyssTeleportEffect(destination);
            }
            abyssWardenTeleportCooldowns.put(memberId,
                    now + abyssWardenTeleportCooldownSeconds * 1000L);
            recalled++;
        }
        if (recalled == 0) {
            owner.sendMessage(ChatColor.YELLOW + "Your Abyss summons cannot be recalled right now.");
            return;
        }
        abyssRecallCooldowns.put(ownerId, now + 10_000L);
        owner.getWorld().playSound(owner.getLocation(),
                Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 0.65f);
        owner.sendMessage(ChatColor.DARK_PURPLE + "Your Abyss summons answer your call. "
                + ChatColor.GRAY + "Recall cooldown: 10 seconds.");
    }

    private void summonAbyssalWarden(Player owner, Set<UUID> wardens, int index) {
        World world = owner.getWorld();
        double angle = index * Math.PI * 2 / Math.max(1, abyssWardenCount);
        double radius = 2.5 + (index % 2) * 0.7;
        int blockX = owner.getLocation().getBlockX() + (int) Math.round(Math.cos(angle) * radius);
        int blockZ = owner.getLocation().getBlockZ() + (int) Math.round(Math.sin(angle) * radius);
        Block ground = findAbyssGround(world, blockX, blockZ, owner.getLocation().getBlockY());
        if (ground == null) {
            blockX = owner.getLocation().getBlockX();
            blockZ = owner.getLocation().getBlockZ();
            ground = findAbyssGround(world, blockX, blockZ, owner.getLocation().getBlockY());
        }
        Location emergence = ground != null
                ? new Location(world, blockX + 0.5, ground.getY() + 1.0, blockZ + 0.5)
                : owner.getLocation().clone().add(Math.cos(angle) * 2, 0, Math.sin(angle) * 2);
        if (!isAbyssSpawnClear(emergence)) {
            emergence = findAbyssEmergenceNear(owner.getLocation());
            if (emergence == null) {
                emergence = owner.getLocation().clone().add(2.0, 0.0, 0.0);
            }
        }
        double startY = Math.max(world.getMinHeight() + 0.1, emergence.getY() - 2.5);
        Location buried = emergence.clone();
        buried.setY(startY);
        Warden warden = world.spawn(buried, Warden.class, summoned -> {
            summoned.setCustomName("Abyssal Warden");
            summoned.setCustomNameVisible(false);
            summoned.setRemoveWhenFarAway(false);
            summoned.setPersistent(true);
            summoned.setAI(false);
            summoned.setAware(false);
            summoned.setGravity(false);
            summoned.setInvulnerable(true);
            XAttribute.of("max_health").ifPresent(attribute -> {
                AttributeInstance health = summoned.getAttribute(attribute.get());
                if (health != null) health.setBaseValue(abyssWardenHealth);
            });
            XAttribute.of("attack_damage").ifPresent(attribute -> {
                AttributeInstance damage = summoned.getAttribute(attribute.get());
                if (damage != null) damage.setBaseValue(abyssWardenMeleeDamage);
            });
            summoned.setHealth(abyssWardenHealth);
        });
        UUID wardenId = warden.getUniqueId();
        wardens.add(wardenId);
        abyssWardenOwners.put(wardenId, owner.getUniqueId());
        updateAbyssWardenChunkTicket(warden);
        beginAbyssWardenEmergence(warden, emergence, owner, index * 3L);
    }

    private void summonAbyssalIgris(Player owner, Set<UUID> army, int index) {
        Location spawn = findAbyssEmergenceNear(owner.getLocation());
        if (spawn == null) spawn = owner.getLocation().clone().add(2.0, 1.5, 0.0);
        else spawn.add(0.0, 1.5, 0.0);
        Wither igris = owner.getWorld().spawn(spawn, Wither.class, summoned -> {
            summoned.setCustomName(ChatColor.BLACK + "Abyssal Wither");
            summoned.setCustomNameVisible(false);
            summoned.setRemoveWhenFarAway(false);
            summoned.setPersistent(true);
            summoned.setAI(true);
            summoned.setCanPickupItems(false);
            XAttribute.of("max_health").ifPresent(attribute -> {
                AttributeInstance health = summoned.getAttribute(attribute.get());
                if (health != null) health.setBaseValue(160.0);
            });
            XAttribute.of("attack_damage").ifPresent(attribute -> {
                AttributeInstance damage = summoned.getAttribute(attribute.get());
                if (damage != null) damage.setBaseValue(22.0);
            });
            XAttribute.of("attack_knockback").ifPresent(attribute -> {
                AttributeInstance knockback = summoned.getAttribute(attribute.get());
                if (knockback != null) knockback.setBaseValue(0.0);
            });
            XAttribute.of("movement_speed").ifPresent(attribute -> {
                AttributeInstance speed = summoned.getAttribute(attribute.get());
                if (speed != null) speed.setBaseValue(0.38);
            });
            summoned.setHealth(160.0);
        });
        UUID igrisId = igris.getUniqueId();
        army.add(igrisId);
        abyssWardenOwners.put(igrisId, owner.getUniqueId());
        igris.getBossBar().setVisible(false);
        long summonedAt = System.currentTimeMillis();
        abyssIgrisShriekCooldowns.put(igrisId, summonedAt + 8_000L);
        abyssIgrisBeamCooldowns.put(igrisId, summonedAt + 6_000L);
        abyssIgrisMeleeCooldowns.put(igrisId, summonedAt);
        abyssIgrisSlamCooldowns.put(igrisId, summonedAt + 8_000L);
        abyssIgrisNovaCooldowns.put(igrisId, summonedAt + 7_000L);
        abyssIgrisCleaveCooldowns.put(igrisId, summonedAt + 4_000L);
        abyssIgrisRushCooldowns.put(igrisId, summonedAt + 5_000L);
        abyssIgrisBarrageCooldowns.put(igrisId, summonedAt + 6_000L);
        Location aura = igris.getLocation().add(0.0, 1.0, 0.0);
        igris.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, aura,
                24, 0.45, 0.65, 0.45, 0.025);
        igris.getWorld().playSound(aura, Sound.ENTITY_WITHER_SPAWN, 0.8f, 0.75f);
    }

    private boolean isAbyssSpawnClear(Location location) {
        World world = location.getWorld();
        int x = location.getBlockX();
        int y = location.getBlockY();
        int z = location.getBlockZ();
        return y + 2 < world.getMaxHeight()
                && world.getBlockAt(x, y, z).isPassable()
                && world.getBlockAt(x, y + 1, z).isPassable()
                && world.getBlockAt(x, y + 2, z).isPassable();
    }

    private void beginAbyssWardenEmergence(Warden warden, Location emergence, Player owner) {
        Block ground = emergence.getWorld().getBlockAt(
                emergence.getBlockX(), emergence.getBlockY() - 1, emergence.getBlockZ());
        beginAbyssWardenEmergence(warden, emergence, owner, 0L);
    }

    private void beginAbyssWardenEmergence(Warden warden, Location emergence, Player owner,
                                            long delay) {
        UUID wardenId = warden.getUniqueId();
        if (!warden.isValid()) return;
        BukkitRunnable previousTask = abyssWardenEmergenceTasks.remove(wardenId);
        if (previousTask != null) previousTask.cancel();
        abyssWardenEmerging.add(wardenId);
        abyssWardenTargets.remove(wardenId);
        LivingEntity previousTarget = warden.getTarget();
        if (previousTarget != null) {
            warden.clearAnger(previousTarget);
            warden.setTarget(null);
        }
        World world = emergence.getWorld();
        Location emergencePoint = emergence.clone();
        emergencePoint.setY(Math.min(world.getMaxHeight() - 2, emergencePoint.getY()));
        Location buried = emergencePoint.clone().subtract(0, 2.5, 0);
        buried.setY(Math.max(world.getMinHeight() + 0.1, buried.getY()));
        float frozenYaw = emergencePoint.getYaw();
        float frozenPitch = emergencePoint.getPitch();
        stopAbyssWardenPathfinding(warden);
        clearAbyssWardenAnger(warden, owner);
        warden.setAI(false);
        warden.setAware(false);
        warden.setGravity(false);
        warden.setInvulnerable(true);
        warden.setVelocity(new Vector(0, 0, 0));
        warden.teleport(buried);
        updateAbyssWardenChunkTicket(warden);
        Particle.DustOptions abyssDust = new Particle.DustOptions(
                org.bukkit.Color.fromRGB(8, 24, 80), 1.5f);

        BukkitRunnable emergenceTask = new BukkitRunnable() {
            int tick;
            boolean started;

            @Override
            public void run() {
                if (!warden.isValid() || !owner.isOnline()) {
                    abyssWardenEmerging.remove(wardenId);
                    abyssWardenEmergenceTasks.remove(wardenId);
                    warden.remove();
                    cancel();
                    return;
                }
                if (!started) {
                    setAbyssWardenPose(warden, Pose.EMERGING, true);
                    world.playSound(emergence, Sound.ENTITY_WARDEN_DIG, 0.9f, 0.65f);
                    started = true;
                }
                if (tick >= 18) {
                    Location emerged = emergencePoint.clone();
                    emerged.setYaw(frozenYaw);
                    emerged.setPitch(frozenPitch);
                    warden.teleport(emerged);
                    warden.setRotation(frozenYaw, frozenPitch);
                    updateAbyssWardenChunkTicket(warden);
                    warden.setInvulnerable(false);
                    warden.setGravity(true);
                    warden.setAware(true);
                    warden.setAI(true);
                    warden.setVelocity(new Vector(0, 0, 0));
                    setAbyssWardenPose(warden, Pose.STANDING, false);
                    abyssWardenEmerging.remove(wardenId);
                    abyssWardenEmergenceTasks.remove(wardenId);
                    world.spawnParticle(Particle.SCULK_SOUL,
                            emergence.clone().add(0, 1, 0), 36, 0.8, 1, 0.8, 0.08);
                    world.spawnParticle(Particle.DUST,
                            emergence.clone().add(0, 1, 0), 28, 0.7, 1, 0.7, 0.02, abyssDust);
                    world.spawnParticle(Particle.SQUID_INK,
                            emergence.clone().add(0, 1, 0), 24, 0.65, 0.9, 0.65, 0.04);
                    world.playSound(emergence, Sound.ENTITY_WARDEN_EMERGE, 1.1f, 0.65f);
                    cancel();
                    return;
                }
                warden.setAI(false);
                warden.setAware(false);
                warden.setGravity(false);
                warden.setTarget(null);
                warden.clearAnger(owner);
                warden.setVelocity(new Vector(0, 0, 0));
                Location frozenPosition = buried.clone();
                double progress = (tick + 1.0) / 18.0;
                frozenPosition.setY(buried.getY()
                        + (emergencePoint.getY() - buried.getY()) * progress);
                frozenPosition.setYaw(frozenYaw);
                frozenPosition.setPitch(frozenPitch);
                warden.teleport(frozenPosition);
                updateAbyssWardenChunkTicket(warden);
                warden.setRotation(frozenYaw, frozenPitch);
                setAbyssWardenPose(warden, Pose.EMERGING, true);
                if (tick % 3 == 0) {
                    world.spawnParticle(Particle.DUST,
                            emergence.clone().subtract(0, 0.1, 0),
                            12, 0.7, 0.08, 0.7, 0.0, abyssDust);
                    world.spawnParticle(Particle.SCULK_SOUL, emergencePoint,
                            6, 0.45, 0.9, 0.45, 0.04);
                    world.spawnParticle(Particle.DUST, emergencePoint,
                            5, 0.55, 0.8, 0.55, 0, abyssDust);
                }
                tick++;
            }
        };
        abyssWardenEmergenceTasks.put(wardenId, emergenceTask);
        emergenceTask.runTaskTimer(this, delay, 1L);
    }

    private void clearAbyssWardenAnger(Warden warden, Player owner) {
        warden.clearAnger(owner);
        for (Entity nearby : warden.getNearbyEntities(32.0, 32.0, 32.0)) {
            warden.clearAnger(nearby);
        }
    }

    private void setAbyssWardenPose(Warden warden, Pose pose, boolean fixed) {
        try {
            Entity.class.getMethod("setPose", Pose.class, boolean.class)
                    .invoke(warden, pose, fixed);
        } catch (NoSuchMethodException exception) {
            if (!poseApiWarningSent) {
                getLogger().warning("Paper's entity pose API is unavailable; Abyss Warden emergence "
                        + "will use the particle animation only.");
                poseApiWarningSent = true;
            }
        } catch (IllegalAccessException | InvocationTargetException exception) {
            getLogger().warning("Could not set the Abyss Warden pose: " + exception.getMessage());
        }
    }

    private Object getAbyssWardenPathfinder(Mob warden) {
        if (!wardenPathfinderApiChecked) {
            wardenPathfinderApiChecked = true;
            try {
                wardenPathfinderGetter = org.bukkit.entity.Mob.class.getMethod("getPathfinder");
                Class<?> pathfinderType = wardenPathfinderGetter.getReturnType();
                wardenPathfinderMoveTo = pathfinderType.getMethod(
                        "moveTo", Location.class, double.class);
                wardenPathfinderStop = pathfinderType.getMethod("stopPathfinding");
            } catch (NoSuchMethodException ignored) {
                return null;
            }
        }
        if (wardenPathfinderGetter == null) return null;
        try {
            return wardenPathfinderGetter.invoke(warden);
        } catch (IllegalAccessException | InvocationTargetException exception) {
            warnAbyssWardenPathfinder(exception);
            return null;
        }
    }

    private void moveAbyssWardenToOwner(Mob warden, Player owner) {
        Object pathfinder = getAbyssWardenPathfinder(warden);
        if (pathfinder != null) {
            try {
                wardenPathfinderMoveTo.invoke(pathfinder, owner.getLocation(), 0.95);
                return;
            } catch (IllegalAccessException | InvocationTargetException exception) {
                warnAbyssWardenPathfinder(exception);
            }
        }
        Vector towardOwner = owner.getLocation().toVector()
                .subtract(warden.getLocation().toVector());
        Vector horizontal = new Vector(towardOwner.getX(), 0, towardOwner.getZ());
        if (horizontal.lengthSquared() <= 0.0001) return;
        horizontal.normalize().multiply(0.18);
        float yaw = (float) Math.toDegrees(Math.atan2(-horizontal.getX(), horizontal.getZ()));
        warden.setRotation(yaw, 0);
        Vector velocity = warden.getVelocity();
        warden.setVelocity(new Vector(horizontal.getX(), velocity.getY(), horizontal.getZ()));
    }

    private void stopAbyssWardenPathfinding(Mob warden) {
        Object pathfinder = getAbyssWardenPathfinder(warden);
        if (pathfinder == null) return;
        try {
            wardenPathfinderStop.invoke(pathfinder);
        } catch (IllegalAccessException | InvocationTargetException exception) {
            warnAbyssWardenPathfinder(exception);
        }
    }

    private void warnAbyssWardenPathfinder(Exception exception) {
        if (wardenPathfinderWarningSent) return;
        getLogger().warning("Paper Warden pathfinding could not be used; using smooth movement instead: "
                + exception.getMessage());
        wardenPathfinderWarningSent = true;
        wardenPathfinderGetter = null;
        wardenPathfinderMoveTo = null;
        wardenPathfinderStop = null;
    }

    private Block findAbyssGround(World world, int x, int z, int playerY) {
        int top = Math.min(world.getMaxHeight() - 1, playerY + 4);
        int bottom = world.getMinHeight();
        for (int y = top; y >= bottom; y--) {
            Block block = world.getBlockAt(x, y, z);
            if (block.getType().isSolid()) return block;
        }
        return null;
    }

    private Location findAbyssEmergenceNear(Location around) {
        World world = around.getWorld();
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
            double radius = ThreadLocalRandom.current().nextDouble(2.0, 4.0);
            int x = (int) Math.floor(around.getX() + Math.cos(angle) * radius);
            int z = (int) Math.floor(around.getZ() + Math.sin(angle) * radius);
            Block ground = findAbyssGround(world, x, z, around.getBlockY());
            if (ground == null) continue;
            int y = ground.getY() + 1;
            if (y + 2 >= world.getMaxHeight()
                    || !world.getBlockAt(x, y, z).isPassable()
                    || !world.getBlockAt(x, y + 1, z).isPassable()
                    || !world.getBlockAt(x, y + 2, z).isPassable()) continue;
            return new Location(world, x + 0.5, y, z + 0.5);
        }
        return null;
    }

    private void updateAbyssWardenChunkTicket(LivingEntity warden) {
        Location location = warden.getLocation();
        int chunkX = location.getBlockX() >> 4;
        int chunkZ = location.getBlockZ() >> 4;
        UUID wardenId = warden.getUniqueId();
        Location previous = abyssWardenChunkTickets.get(wardenId);
        if (previous != null && previous.getWorld().equals(location.getWorld())
                && previous.getBlockX() == chunkX && previous.getBlockZ() == chunkZ) return;
        location.getWorld().addPluginChunkTicket(chunkX, chunkZ, this);
        if (previous != null) {
            previous.getWorld().removePluginChunkTicket(
                    previous.getBlockX(), previous.getBlockZ(), this);
        }
        abyssWardenChunkTickets.put(wardenId,
                new Location(location.getWorld(), chunkX, 0, chunkZ));
    }

    private void releaseAbyssWardenChunkTicket(UUID wardenId) {
        Location ticket = abyssWardenChunkTickets.remove(wardenId);
        if (ticket != null) {
            ticket.getWorld().removePluginChunkTicket(
                    ticket.getBlockX(), ticket.getBlockZ(), this);
        }
    }

    private void startAbyssArmyTask(Player owner, Set<UUID> members) {
        new BukkitRunnable() {
            int ticks;

            @Override
            public void run() {
                Set<UUID> alive = abyssWardenArmies.get(owner.getUniqueId());
                if (alive == null) {
                    cancel();
                    return;
                }
                if (!owner.isOnline()) {
                    for (UUID id : alive) {
                        Entity entity = Bukkit.getEntity(id);
                        if (entity != null) entity.remove();
                        clearAbyssWardenState(id);
                    }
                    abyssWardenArmies.remove(owner.getUniqueId());
                    abyssTargets.remove(owner.getUniqueId());
                    abyssOwnerSlamCooldowns.remove(owner.getUniqueId());
                    abyssAbilityReadyAt.remove(owner.getUniqueId());
                    abyssAbilitiesSinceKnockback.remove(owner.getUniqueId());
                    abyssAggroActivated.remove(owner.getUniqueId());
                    abyssRecallCooldowns.remove(owner.getUniqueId());
                    cancel();
                    return;
                }
                ticks += 5;
                if (ticks % 20 == 0) {
                    long now = System.currentTimeMillis();
                    abyssIgrisWitherEffectAt.entrySet().removeIf(entry -> entry.getValue() <= now);
                }
                Set<UUID> remove = new HashSet<>();
                for (UUID id : alive) {
                    Entity entity = Bukkit.getEntity(id);
                    if (!(entity instanceof LivingEntity member) || !member.isValid()
                            || member.isDead()) {
                        remove.add(id);
                        clearAbyssWardenState(id);
                        continue;
                    }
                    updateAbyssWardenChunkTicket(member);
                    if (abyssWardenEmerging.contains(id)
                            || abyssMembersDespawning.contains(id)) continue;
                    LivingEntity target = getAbyssTarget(owner, member);
                    if (target != null
                            && target.getLocation().distanceSquared(owner.getLocation())
                            > abyssTargetRange * abyssTargetRange) {
                        target = null;
                    }
                    if (target != null) {
                        abyssWardenTargets.put(id, target.getUniqueId());
                        if (member instanceof Mob mob && !target.equals(mob.getTarget())) {
                            mob.setTarget(target);
                        }
                        if (member instanceof Warden warden) {
                            if (warden.getLocation().distanceSquared(target.getLocation())
                                    > ABYSS_WARDEN_TELEPORT_DISTANCE
                                    * ABYSS_WARDEN_TELEPORT_DISTANCE) {
                                teleportAbyssWardenToTarget(warden, target);
                            }
                            setAbyssWardenPose(warden, Pose.STANDING, false);
                            tickAbyssBeru(owner, warden, target, ticks);
                        } else if (member instanceof Wither igris) {
                            tickAbyssIgris(owner, igris, target, ticks);
                        }
                    } else {
                        abyssWardenTargets.remove(id);
                        if (member instanceof Warden warden && warden.getTarget() != null) {
                            warden.clearAnger(warden.getTarget());
                        }
                        if (member instanceof Mob mob && mob.getTarget() != null) {
                            mob.setTarget(null);
                        }
                        if (member instanceof Warden warden) {
                            setAbyssWardenPose(warden, Pose.STANDING, true);
                            warden.clearAnger(owner);
                        }
                        double returnDistance = member instanceof Warden
                                ? ABYSS_WARDEN_TELEPORT_DISTANCE : 100.0;
                        if (!member.getWorld().equals(owner.getWorld())
                                || member.getLocation().distanceSquared(owner.getLocation())
                                > returnDistance * returnDistance) {
                            if (abyssWardenTeleportCooldowns.getOrDefault(id, 0L) <= System.currentTimeMillis()) {
                                if (member instanceof Warden warden) {
                                    teleportAbyssWardenToOwner(warden, owner);
                                } else {
                                    teleportAbyssIgrisToOwner(member, owner);
                                }
                            }
                        } else if (member.getLocation().distanceSquared(owner.getLocation()) > 9
                                && ticks % 20 == 0 && member instanceof Mob mob) {
                            moveAbyssWardenToOwner(mob, owner);
                        } else if (member instanceof Mob mob) {
                            stopAbyssWardenPathfinding(mob);
                            Vector velocity = mob.getVelocity();
                            mob.setVelocity(new Vector(
                                    velocity.getX() * 0.25, velocity.getY(),
                                    velocity.getZ() * 0.25));
                        }
                    }
                }
                alive.removeAll(remove);
                if (alive.isEmpty()) {
                    abyssWardenArmies.remove(owner.getUniqueId());
                    abyssTargets.remove(owner.getUniqueId());
                    abyssOwnerSlamCooldowns.remove(owner.getUniqueId());
                    abyssAbilityReadyAt.remove(owner.getUniqueId());
                    abyssAbilitiesSinceKnockback.remove(owner.getUniqueId());
                    abyssAggroActivated.remove(owner.getUniqueId());
                    abyssRecallCooldowns.remove(owner.getUniqueId());
                    long cooldownExpiration = System.currentTimeMillis()
                            + abyssCooldownSeconds * 1000L;
                    abyssCooldowns.put(owner.getUniqueId(), cooldownExpiration);
                    showCooldownBar(owner, "Abyss", ChatColor.DARK_PURPLE, BarColor.PURPLE,
                            cooldownExpiration, abyssCooldownSeconds * 1000L);
                    cancel();
                }
            }
        }.runTaskTimer(this, 0L, 5L);
    }

    private LivingEntity getAbyssTarget(Player owner, LivingEntity member) {
        if (!abyssAggroActivated.contains(owner.getUniqueId())) return null;
        UUID targetId = abyssTargets.get(owner.getUniqueId());
        if (targetId != null) {
            Entity targetEntity = Bukkit.getEntity(targetId);
            if (targetEntity instanceof LivingEntity target && isAbyssEnemy(owner, target)
                    && target.getWorld().equals(member.getWorld())
                    && target.getLocation().distanceSquared(owner.getLocation())
                    <= abyssTargetRange * abyssTargetRange) return target;
            abyssTargets.remove(owner.getUniqueId());
        }
        return findNearestEnemy(owner, member, abyssAwarenessRange);
    }

    private void tickAbyssBeru(Player owner, Warden beru, LivingEntity target, int ticks) {
        long now = System.currentTimeMillis();
        boolean berserk = beru.getHealth() <= beru.getMaxHealth() * 0.5;
        if (ticks % 20 == 0) {
            if (berserk) {
                spawnBeruBerserkAura(beru);
            } else {
                spawnSummonAura(beru, Particle.SCULK_SOUL, Particle.SOUL_FIRE_FLAME, 0.85);
            }
        }
        if (target == null || !isAbyssEnemy(owner, target)) return;
        double distanceSquared = beru.getLocation().distanceSquared(target.getLocation());
        if (distanceSquared <= 3.5 * 3.5) return;
        if (!canUseAbyssAbility(owner.getUniqueId(), now)) return;
        if (distanceSquared <= 14.0 * 14.0
                && abyssBeruRiftCooldowns.getOrDefault(beru.getUniqueId(), 0L) <= now) {
            useBeruRift(beru, target);
            abyssBeruRiftCooldowns.put(beru.getUniqueId(), now + 6_500L);
            recordAbyssAbility(owner.getUniqueId(), now, false);
            return;
        }
        if (distanceSquared <= 8.0 * 8.0
                && abyssAbilitiesSinceKnockback.getOrDefault(owner.getUniqueId(), 0) >= 4
                && abyssBeruSlamCooldowns.getOrDefault(beru.getUniqueId(), 0L) <= now
                && abyssOwnerSlamCooldowns.getOrDefault(owner.getUniqueId(), 0L) <= now) {
            performBeruSlam(owner, beru);
            haltAbyssHorizontalMomentum(beru);
            abyssOwnerSlamCooldowns.put(owner.getUniqueId(), now + 6_000L);
            abyssBeruSlamCooldowns.put(beru.getUniqueId(), now + 6_000L);
            recordAbyssAbility(owner.getUniqueId(), now, true);
            return;
        }
        if (distanceSquared <= 24.0 * 24.0
                && abyssBeruSnareCooldowns.getOrDefault(beru.getUniqueId(), 0L) <= now) {
            useBeruSnare(beru, target);
            abyssBeruSnareCooldowns.put(beru.getUniqueId(), now + 8_000L);
            recordAbyssAbility(owner.getUniqueId(), now, false);
            return;
        }
        if (distanceSquared <= 8.0 * 8.0
                && abyssBeruBurstCooldowns.getOrDefault(beru.getUniqueId(), 0L) <= now) {
            useBeruSoulBurst(owner, beru);
            abyssBeruBurstCooldowns.put(beru.getUniqueId(), now + 10_000L);
            recordAbyssAbility(owner.getUniqueId(), now, false);
            return;
        }
        if (distanceSquared <= 28.0 * 28.0
                && abyssAbilitiesSinceKnockback.getOrDefault(owner.getUniqueId(), 0) >= 4
                && abyssBeruLanceCooldowns.getOrDefault(beru.getUniqueId(), 0L) <= now) {
            useBeruLance(owner, beru, target);
            abyssBeruLanceCooldowns.put(beru.getUniqueId(), now + (berserk ? 3_500L : 5_000L));
            recordAbyssAbility(owner.getUniqueId(), now, true);
        }
    }

    private boolean canUseAbyssAbility(UUID ownerId, long now) {
        return cooldownExempt.contains(ownerId)
                || abyssAbilityReadyAt.getOrDefault(ownerId, 0L) <= now;
    }

    private void recordAbyssAbility(UUID ownerId, long now, boolean knockback) {
        if (!cooldownExempt.contains(ownerId)) {
            abyssAbilityReadyAt.put(ownerId, now + abyssAbilityCooldownSeconds * 1_000L);
        }
        int abilitiesSinceKnockback = abyssAbilitiesSinceKnockback.getOrDefault(ownerId, 0);
        abyssAbilitiesSinceKnockback.put(ownerId,
                knockback ? 0 : abilitiesSinceKnockback + 1);
    }

    private void haltAbyssHorizontalMomentum(LivingEntity member) {
        Vector velocity = member.getVelocity();
        member.setVelocity(new Vector(0.0, velocity.getY(), 0.0));
    }

    private void preserveAbyssBeamMomentum(Wither igris) {
        Vector momentum = igris.getVelocity().clone();
        if (momentum.getX() * momentum.getX() + momentum.getZ() * momentum.getZ() < 0.0025) return;
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (!igris.isValid()) return;
            Vector current = igris.getVelocity();
            if (current.getX() * current.getX() + current.getZ() * current.getZ() < 0.0025) {
                igris.setVelocity(new Vector(momentum.getX(), current.getY(), momentum.getZ()));
            }
        }, 1L);
    }

    private void spawnBeruBerserkAura(Warden beru) {
        Location center = beru.getLocation().add(0.0, 1.0, 0.0);
        Particle.DustOptions blue = new Particle.DustOptions(
                org.bukkit.Color.fromRGB(25, 45, 190), 1.8f);
        beru.getWorld().spawnParticle(Particle.SCULK_SOUL, center, 26,
                0.75, 0.9, 0.75, 0.055);
        beru.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, center, 18,
                0.55, 0.8, 0.55, 0.035);
        beru.getWorld().spawnParticle(Particle.DUST, center, 18,
                0.65, 0.8, 0.65, 0.0, blue);
        beru.getWorld().spawnParticle(Particle.DUST, center, 42,
                0.7, 0.9, 0.7, 0.0,
                new Particle.DustOptions(org.bukkit.Color.fromRGB(2, 2, 8), 1.4f));
    }

    private void spawnSummonAura(LivingEntity summon, Particle primary,
                                 Particle secondary, double radius) {
        Location center = summon.getLocation().add(0.0, 1.0, 0.0);
        summon.getWorld().spawnParticle(primary, center, 16,
                radius * 0.65, 0.8, radius * 0.65, 0.045);
        summon.getWorld().spawnParticle(secondary, center, 10,
                radius * 0.5, 0.65, radius * 0.5, 0.025);
    }

    private void performBeruSlam(Player owner, Warden beru) {
        Location center = beru.getLocation().clone().add(0.0, 0.15, 0.0);
        World world = beru.getWorld();
        world.playSound(center, Sound.ENTITY_WARDEN_SONIC_BOOM, 1.1f, 0.85f);
        world.spawnParticle(Particle.DUST, center.clone().add(0.0, 1.0, 0.0), 72,
                1.4, 0.8, 1.4, 0.0,
                new Particle.DustOptions(org.bukkit.Color.fromRGB(8, 24, 80), 1.8f));
        world.spawnParticle(Particle.SCULK_SOUL, center, 48, 2.2, 0.8, 2.2, 0.045);
        world.spawnParticle(Particle.SOUL_FIRE_FLAME, center, 28, 2.0, 0.45, 2.0, 0.025);
        for (Entity nearby : beru.getNearbyEntities(5.5, 3.0, 5.5)) {
            if (!(nearby instanceof LivingEntity target) || !isAbyssEnemy(owner, target)) continue;
            damageAbyssTarget(beru, target, 6.0);
            Vector knockback = target.getLocation().toVector()
                    .subtract(center.toVector()).setY(0.0);
            target.setVelocity(knockback.lengthSquared() > 0.0001
                    ? target.getVelocity().add(knockback.normalize().multiply(0.9).setY(0.7))
                    : target.getVelocity().add(new Vector(0.0, 0.7, 0.0)));
        }
    }

    private void useBeruLance(Player owner, Warden beru, LivingEntity target) {
        Location start = beru.getEyeLocation();
        Location targetPoint = target.getEyeLocation();
        Vector path = targetPoint.toVector().subtract(start.toVector());
        double distance = Math.min(28.0, path.length());
        if (distance < 0.1) return;
        Vector direction = path.normalize();
        RayTraceResult blockHit = beru.getWorld().rayTraceBlocks(start, direction, distance);
        double clearDistance = blockHit == null ? distance
                : blockHit.getHitPosition().distance(start.toVector());
        Particle.DustOptions blue = new Particle.DustOptions(
                org.bukkit.Color.fromRGB(35, 95, 255), 1.8f);
        Particle.DustOptions ice = new Particle.DustOptions(
                org.bukkit.Color.fromRGB(165, 225, 255), 1.2f);
        for (double along = 0.0; along <= clearDistance; along += 0.22) {
            Location point = start.clone().add(direction.clone().multiply(along));
            beru.getWorld().spawnParticle(Particle.DUST, point, 2,
                    0.06, 0.06, 0.06, 0.0, along % 0.44 < 0.22 ? blue : ice);
            beru.getWorld().spawnParticle(Particle.SCULK_SOUL, point, 1,
                    0.025, 0.025, 0.025, 0.005);
            if (((int) (along * 5.0)) % 5 == 0) {
                beru.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, point, 1,
                        0.025, 0.025, 0.025, 0.005);
            }
        }
        beru.getWorld().playSound(start, Sound.ENTITY_WARDEN_SONIC_CHARGE, 1.0f, 1.35f);
        if (clearDistance + 0.9 < distance) return;
        beru.getWorld().playSound(targetPoint, Sound.ENTITY_WARDEN_SONIC_BOOM, 0.8f, 1.25f);
        damageAbyssTarget(beru, target, 6.0);
        Vector knockback = target.getLocation().toVector()
                .subtract(beru.getLocation().toVector()).setY(0.0);
        if (knockback.lengthSquared() > 0.0001) {
            target.setVelocity(target.getVelocity().add(
                    knockback.normalize().multiply(0.48).setY(0.22)));
        }
        Location impact = target.getLocation().add(0.0, 1.0, 0.0);
        target.getWorld().spawnParticle(Particle.DUST, impact, 48,
                0.55, 0.75, 0.55, 0.0, blue);
        target.getWorld().spawnParticle(Particle.SCULK_SOUL, impact,
                36, 0.55, 0.8, 0.55, 0.07);
        target.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, impact,
                24, 0.4, 0.6, 0.4, 0.045);
    }

    private void tickAbyssIgris(Player owner, Wither igris, LivingEntity target, int ticks) {
        long now = System.currentTimeMillis();
        double maxHealth = igris.getMaxHealth();
        boolean enraged = igris.getHealth() <= maxHealth * 0.5;
        XAttribute.of("attack_damage").ifPresent(attribute -> {
            AttributeInstance damage = igris.getAttribute(attribute.get());
            if (damage != null) damage.setBaseValue(enraged ? 26.0 : 22.0);
        });
        XAttribute.of("movement_speed").ifPresent(attribute -> {
            AttributeInstance speed = igris.getAttribute(attribute.get());
            if (speed != null) speed.setBaseValue(enraged ? 0.45 : 0.38);
        });
        if (ticks % 20 == 0) {
            spawnSummonAura(igris, Particle.SCULK_SOUL, Particle.SOUL_FIRE_FLAME, 0.9);
        }
        if (target == null || !isAbyssEnemy(owner, target)) return;
        double distanceSquared = igris.getLocation().distanceSquared(target.getLocation());
        if (distanceSquared <= 4.5 * 4.5) {
            if (abyssIgrisMeleeCooldowns.getOrDefault(igris.getUniqueId(), 0L) <= now) {
                useIgrisMelee(igris, target, enraged);
                abyssIgrisMeleeCooldowns.put(igris.getUniqueId(), now + 1_500L);
            }
            return;
        }
        if (!canUseAbyssAbility(owner.getUniqueId(), now)) return;
        if (distanceSquared <= 5.5 * 5.5
                && abyssIgrisSlamCooldowns.getOrDefault(igris.getUniqueId(), 0L) <= now) {
            haltAbyssHorizontalMomentum(igris);
            useIgrisSlam(owner, igris);
            abyssIgrisSlamCooldowns.put(igris.getUniqueId(), now + (enraged ? 6_000L : 9_000L));
            recordAbyssAbility(owner.getUniqueId(), now, false);
            return;
        }
        if (distanceSquared <= 5.5 * 5.5
                && abyssIgrisBarrageCooldowns.getOrDefault(igris.getUniqueId(), 0L) <= now) {
            useIgrisBarrage(igris, target, enraged);
            abyssIgrisBarrageCooldowns.put(igris.getUniqueId(), now + (enraged ? 5_500L : 7_000L));
            recordAbyssAbility(owner.getUniqueId(), now, false);
            return;
        }
        if (distanceSquared <= 5.5 * 5.5
                && abyssIgrisCleaveCooldowns.getOrDefault(igris.getUniqueId(), 0L) <= now) {
            useIgrisCleave(owner, igris, target, enraged);
            abyssIgrisCleaveCooldowns.put(igris.getUniqueId(),
                    now + (enraged ? 5_000L : 6_000L));
            recordAbyssAbility(owner.getUniqueId(), now, false);
            return;
        }
        if (distanceSquared <= 14.0 * 14.0 && distanceSquared > 5.5 * 5.5
                && abyssIgrisRushCooldowns.getOrDefault(igris.getUniqueId(), 0L) <= now) {
            useIgrisRush(igris, target);
            abyssIgrisRushCooldowns.put(igris.getUniqueId(), now + 7_000L);
            recordAbyssAbility(owner.getUniqueId(), now, false);
            return;
        }
        if (distanceSquared <= 32.0 * 32.0
                && abyssIgrisBeamCooldowns.getOrDefault(igris.getUniqueId(), 0L) <= now) {
            useIgrisBeam(owner, igris, target, enraged);
            preserveAbyssBeamMomentum(igris);
            abyssIgrisBeamCooldowns.put(igris.getUniqueId(),
                    now + (enraged ? 5_500L : 6_000L));
            recordAbyssAbility(owner.getUniqueId(), now, false);
            return;
        }
        if (distanceSquared <= 18.0 * 18.0
                && abyssIgrisNovaCooldowns.getOrDefault(igris.getUniqueId(), 0L) <= now) {
            haltAbyssHorizontalMomentum(igris);
            useIgrisNova(owner, igris, enraged);
            abyssIgrisNovaCooldowns.put(igris.getUniqueId(),
                    now + (enraged ? 8_500L : 10_000L));
            recordAbyssAbility(owner.getUniqueId(), now, false);
            return;
        }
        if (distanceSquared <= 12.0 * 12.0
                && abyssIgrisShriekCooldowns.getOrDefault(igris.getUniqueId(), 0L) <= now) {
            useIgrisShriek(owner, igris);
            abyssIgrisShriekCooldowns.put(igris.getUniqueId(),
                    now + (enraged ? 11_000L : 13_000L));
            recordAbyssAbility(owner.getUniqueId(), now, false);
        }
    }

    private void useIgrisBarrage(Wither igris, LivingEntity target, boolean enraged) {
        Location center = target.getLocation().add(0.0, 1.0, 0.0);
        Vector towardTarget = target.getLocation().toVector()
                .subtract(igris.getLocation().toVector()).setY(0.0);
        if (towardTarget.lengthSquared() < 0.0001) towardTarget = new Vector(0.0, 0.0, 1.0);
        towardTarget.normalize();
        Vector side = new Vector(-towardTarget.getZ(), 0.0, towardTarget.getX());
        Particle.DustOptions blue = new Particle.DustOptions(
                org.bukkit.Color.fromRGB(25, 55, 190), 1.8f);
        Particle.DustOptions black = new Particle.DustOptions(
                org.bukkit.Color.fromRGB(2, 2, 8), 1.4f);
        World world = igris.getWorld();
        for (int strike = 0; strike < 5; strike++) {
            double offset = (strike - 2) * 0.32;
            Location impact = center.clone().add(side.clone().multiply(offset));
            for (int step = 0; step < 12; step++) {
                double angle = Math.PI * step / 11.0;
                Location point = impact.clone().add(side.clone().multiply(Math.cos(angle) * 0.75))
                        .add(0.0, Math.sin(angle) * 0.65, 0.0);
                world.spawnParticle(Particle.DUST, point, 2, 0.04, 0.05, 0.04,
                        0.0, step % 2 == 0 ? blue : black);
            }
            world.spawnParticle(Particle.SCULK_SOUL, impact, 10,
                    0.25, 0.35, 0.25, 0.04);
            world.spawnParticle(Particle.SQUID_INK, impact, 6,
                    0.2, 0.25, 0.2, 0.025);
        }
        world.playSound(center, Sound.ENTITY_PLAYER_ATTACK_SWEEP,
                1.1f, enraged ? 0.55f : 0.75f);
        world.playSound(center, Sound.ENTITY_WITHER_HURT, 0.8f, 0.65f);
        damageAbyssTarget(igris, target, enraged ? 6.0 : 5.0);
    }

    private void useIgrisMelee(Wither igris, LivingEntity target, boolean enraged) {
        damageAbyssTarget(igris, target, enraged ? 5.5 : 4.5);
        Location impact = target.getLocation().add(0.0, 1.0, 0.0);
        Particle.DustOptions crimson = new Particle.DustOptions(
                org.bukkit.Color.fromRGB(15, 35, 115), 1.4f);
        for (int step = 0; step < 22; step++) {
            double angle = Math.PI * step / 21.0;
            Location point = impact.clone().add(Math.cos(angle) * 1.35,
                    Math.sin(angle) * 0.85, 0.0);
            igris.getWorld().spawnParticle(Particle.DUST, point, 2,
                    0.04, 0.05, 0.04, 0.0, crimson);
            igris.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, point, 1,
                    0.035, 0.045, 0.035, 0.005);
        }
        igris.getWorld().spawnParticle(Particle.SQUID_INK, impact, 12,
                0.35, 0.5, 0.35, 0.04);
        igris.getWorld().spawnParticle(Particle.SCULK_SOUL, impact,
                20, 0.45, 0.6, 0.45, 0.05);
        igris.getWorld().playSound(target.getLocation(),
                Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.0f, 0.7f);
        igris.getWorld().playSound(target.getLocation(),
                Sound.ENTITY_WITHER_HURT, 0.8f, 0.65f);
    }

    private void useIgrisCleave(Player owner, Wither igris, LivingEntity target,
                                boolean enraged) {
        Location impact = target.getLocation().add(0.0, 1.0, 0.0);
        Particle.DustOptions red = new Particle.DustOptions(
                org.bukkit.Color.fromRGB(15, 35, 115), 1.7f);
        Particle.DustOptions ember = new Particle.DustOptions(
                org.bukkit.Color.fromRGB(2, 2, 8), 1.1f);
        for (int step = 0; step < 30; step++) {
            double angle = Math.PI * step / 29.0;
            Location point = impact.clone().add(Math.cos(angle) * 1.7,
                    Math.sin(angle), 0.0);
            igris.getWorld().spawnParticle(Particle.DUST, point, 2,
                    0.035, 0.045, 0.035, 0.0, step % 2 == 0 ? red : ember);
            igris.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, point, 1,
                    0.025, 0.035, 0.025, 0.005);
        }
        igris.getWorld().spawnParticle(Particle.SQUID_INK, impact, 16,
                0.4, 0.55, 0.4, 0.04);
        igris.getWorld().spawnParticle(Particle.SCULK_SOUL, impact,
                30, 0.4, 0.6, 0.4, 0.06);
        igris.getWorld().playSound(impact, Sound.ENTITY_PLAYER_ATTACK_SWEEP,
                1.0f, enraged ? 0.55f : 0.75f);
        damageAbyssTarget(igris, target, enraged ? 5.5 : 4.5);
    }

    private void useIgrisBeam(Player owner, Wither igris, LivingEntity target,
                              boolean enraged) {
        Location start = igris.getEyeLocation();
        Location targetEye = target.getEyeLocation();
        if (start.distanceSquared(targetEye) < 0.01) return;
        Vector direction = targetEye.toVector().subtract(start.toVector()).normalize();
        double distance = Math.min(32.0, start.distance(targetEye));
        RayTraceResult blockHit = igris.getWorld().rayTraceBlocks(start, direction, distance);
        double clearDistance = blockHit == null ? distance
                : Math.min(distance, blockHit.getHitPosition().distance(start.toVector()));
        boolean blocked = clearDistance + 0.9 < distance;
        Particle.DustOptions violet = new Particle.DustOptions(
                org.bukkit.Color.fromRGB(15, 35, 115), 1.8f);
        Particle.DustOptions pale = new Particle.DustOptions(
                org.bukkit.Color.fromRGB(2, 2, 8), 1.4f);
        for (double along = 0.0; along <= clearDistance; along += 0.32) {
            Location point = start.clone().add(direction.clone().multiply(along));
            igris.getWorld().spawnParticle(Particle.DUST, point, 3,
                    0.16, 0.16, 0.16, 0.0, along % 1.0 < 0.32 ? pale : violet);
            if (((int) (along * 3.0)) % 3 == 0) {
                igris.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, point, 1,
                        0.08, 0.08, 0.08, 0.01);
            }
        }
        igris.getWorld().playSound(start, Sound.ENTITY_WITHER_SHOOT,
                1.0f, enraged ? 0.65f : 0.85f);
        if (!blocked && isAbyssEnemy(owner, target)) {
            damageAbyssTarget(igris, target, enraged ? 5.5 : 4.5);
            target.getWorld().spawnParticle(Particle.DUST,
                    target.getLocation().add(0.0, 1.0, 0.0), 40,
                    0.45, 0.65, 0.45, 0.0, violet);
        }
    }

    private void useIgrisSlam(Player owner, Wither igris) {
        Location center = igris.getLocation().clone().add(0.0, 0.2, 0.0);
        igris.getWorld().playSound(center, Sound.ENTITY_WARDEN_SONIC_BOOM, 1.2f, 0.55f);
        igris.getWorld().spawnParticle(Particle.DUST,
                center.clone().add(0.0, 1.0, 0.0), 80,
                1.2, 1.2, 1.2, 0.0,
                new Particle.DustOptions(org.bukkit.Color.fromRGB(8, 24, 80), 2.0f));
        igris.getWorld().spawnParticle(Particle.SCULK_SOUL, center,
                56, 2.5, 0.8, 2.5, 0.05);
        for (Entity nearby : igris.getNearbyEntities(5.5, 3.5, 5.5)) {
            if (nearby instanceof LivingEntity target && isAbyssEnemy(owner, target)) {
                damageAbyssTarget(igris, target, 5.0);
            }
        }
    }

    private void useIgrisRush(Wither igris, LivingEntity target) {
        Vector towardTarget = target.getLocation().toVector()
                .subtract(igris.getLocation().toVector());
        if (towardTarget.lengthSquared() < 0.01) return;
        Vector direction = towardTarget.normalize();
        Location start = igris.getLocation().add(0.0, 1.0, 0.0);
        World world = igris.getWorld();
        Particle.DustOptions blue = new Particle.DustOptions(
                org.bukkit.Color.fromRGB(12, 35, 115), 1.8f);
        for (double along = 0.0; along <= 5.0; along += 0.2) {
            Location point = start.clone().add(direction.clone().multiply(along));
            world.spawnParticle(Particle.DUST, point, 5,
                    0.14, 0.18, 0.14, 0.0, blue);
            world.spawnParticle(Particle.SQUID_INK, point, 2,
                    0.08, 0.12, 0.08, 0.01);
        }
        igris.setVelocity(direction.multiply(0.9));
        damageAbyssTarget(igris, target, 5.0);
        target.getWorld().spawnParticle(Particle.SQUID_INK,
                target.getLocation().add(0.0, 1.0, 0.0), 34,
                0.45, 0.6, 0.45, 0.04);
        world.playSound(start, Sound.ENTITY_WITHER_SHOOT, 1.0f, 1.2f);
    }

    private void useIgrisNova(Player owner, Wither igris, boolean enraged) {
        Location center = igris.getLocation().clone().add(0.0, 0.15, 0.0);
        World world = igris.getWorld();
        Particle.DustOptions crimson = new Particle.DustOptions(
                org.bukkit.Color.fromRGB(12, 28, 95), 1.75f);
        Particle.DustOptions ember = new Particle.DustOptions(
                org.bukkit.Color.fromRGB(2, 2, 8), 1.15f);
        double[] radii = {1.5, 3.0, 4.8, 6.6};
        for (int ring = 0; ring < radii.length; ring++) {
            double radius = radii[ring];
            int points = 40 + ring * 12;
            for (int pointIndex = 0; pointIndex < points; pointIndex++) {
                double angle = Math.PI * 2.0 * pointIndex / points;
                Location point = center.clone().add(
                        Math.cos(angle) * radius, 0.12, Math.sin(angle) * radius);
                world.spawnParticle(Particle.DUST, point, 1, 0.035, 0.055, 0.035,
                        0.0, ring % 2 == 0 ? crimson : ember);
                if (pointIndex % 2 == 0) {
                    world.spawnParticle(Particle.SOUL_FIRE_FLAME, point, 1,
                            0.04, 0.12, 0.04, 0.025);
                }
                if (pointIndex % 4 == 0) {
                    world.spawnParticle(Particle.SQUID_INK, point, 2,
                            0.08, 0.08, 0.08, 0.015);
                }
            }
        }
        world.spawnParticle(Particle.SQUID_INK, center.clone().add(0.0, 1.0, 0.0),
                80, 1.1, 0.7, 1.1, 0.045);
        world.spawnParticle(Particle.SCULK_SOUL, center.clone().add(0.0, 1.0, 0.0),
                120, 1.25, 0.85, 1.25, 0.08);
        world.playSound(center, Sound.ENTITY_WITHER_SHOOT, 1.3f,
                enraged ? 0.5f : 0.7f);
        world.playSound(center, Sound.ENTITY_ENDER_DRAGON_GROWL, 0.7f, 0.85f);
        for (Entity nearby : igris.getNearbyEntities(6.8, 3.0, 6.8)) {
            if (!(nearby instanceof LivingEntity target) || !isAbyssEnemy(owner, target)) continue;
            damageAbyssTarget(igris, target, 5.0);
            Location impact = target.getLocation().add(0.0, 1.0, 0.0);
            world.spawnParticle(Particle.DUST, impact, 48, 0.45, 0.6, 0.45, 0.0,
                    crimson);
            world.spawnParticle(Particle.SOUL_FIRE_FLAME, impact,
                    28, 0.55, 0.75, 0.55, 0.045);
        }
    }

    private void useIgrisShriek(Player owner, Wither igris) {
        Location center = igris.getLocation().add(0.0, 1.5, 0.0);
        igris.getWorld().playSound(center, Sound.ENTITY_WARDEN_SONIC_BOOM, 1.0f, 0.7f);
        igris.getWorld().spawnParticle(Particle.DUST, center, 64,
                0.9, 0.8, 0.9, 0.0,
                new Particle.DustOptions(org.bukkit.Color.fromRGB(8, 24, 80), 1.8f));
        igris.getWorld().spawnParticle(Particle.SCULK_SOUL, center,
                30, 1.2, 0.8, 1.2, 0.035);
        for (Entity nearby : igris.getNearbyEntities(12.0, 8.0, 12.0)) {
            if (nearby instanceof LivingEntity target && isAbyssEnemy(owner, target)) {
                damageAbyssTarget(igris, target, 4.5);
            }
        }
    }

    private void damageAbyssTarget(LivingEntity attacker, LivingEntity target, double damage) {
        UUID ownerId = abyssWardenOwners.get(attacker.getUniqueId());
        Player owner = ownerId == null ? null : Bukkit.getPlayer(ownerId);
        if (owner == null || !isAbyssEnemy(owner, target)) return;
        abyssDamageOverrides.put(attacker.getUniqueId(), damage);
        if (attacker instanceof Wither) {
            abyssIgrisWitherEffectAt.put(target.getUniqueId(), System.currentTimeMillis() + 1_200L);
        }
        try {
            target.damage(1.0, attacker);
        } finally {
            abyssDamageOverrides.remove(attacker.getUniqueId());
        }
    }

    private LivingEntity findNearestEnemy(Player owner, LivingEntity warden, double range) {
        LivingEntity closest = null;
        double closestDistance = range * range;
        for (Entity entity : warden.getNearbyEntities(range, range, range)) {
            if (!(entity instanceof LivingEntity living) || !isAbyssEnemy(owner, living)) continue;
            double distance = living.getLocation().distanceSquared(warden.getLocation());
            if (distance < closestDistance) {
                closest = living;
                closestDistance = distance;
            }
        }
        return closest;
    }

    private boolean isAbyssEnemy(Player owner, Entity target) {
        if (target == null || !target.isValid() || target.isDead()
                || target.equals(owner) || !target.getWorld().equals(owner.getWorld())
                || isTrusted(owner, target)) return false;
        UUID targetOwner = abyssWardenOwners.get(target.getUniqueId());
        if (owner.getUniqueId().equals(targetOwner)) return false;
        if (target.getUniqueId().equals(abyssTargets.get(owner.getUniqueId()))) return true;
        if (target instanceof Player) return true;
        return targetOwner != null && !targetOwner.equals(owner.getUniqueId());
    }

    private boolean isAbyssProtected(UUID ownerId, Entity target) {
        if (target.getUniqueId().equals(ownerId)) return true;
        Set<UUID> trusted = trustedPlayers.get(ownerId);
        return trusted != null && trusted.contains(target.getUniqueId());
    }

    private boolean isMaceUser(Player player) {
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        ItemStack offHand = player.getInventory().getItemInOffHand();
        return mainHand.getType() == Material.MACE || offHand.getType() == Material.MACE;
    }

    private void leapAbyssalWarden(Warden warden, LivingEntity target, boolean commanded) {
        if (!warden.getWorld().equals(target.getWorld())) return;
        Vector leap = target.getLocation().toVector()
                .subtract(warden.getLocation().toVector()).normalize();
        warden.setVelocity(leap.multiply(commanded ? 1.2 : 0.85).setY(commanded ? 0.9 : 0.72));
        Location origin = warden.getLocation().add(0, 1, 0);
        warden.getWorld().playSound(origin, Sound.ENTITY_WARDEN_AGITATED, 0.9f, 1.2f);
        warden.getWorld().spawnParticle(Particle.SCULK_SOUL, origin, 22, 0.6, 0.8, 0.6, 0.08);
        warden.getWorld().spawnParticle(Particle.DUST, origin, 32, 0.5, 0.7, 0.5, 0.0,
                new Particle.DustOptions(org.bukkit.Color.fromRGB(8, 24, 80), 1.6f));
    }

    private void teleportAbyssWardenToOwner(Warden warden, Player owner) {
        Location origin = warden.getLocation();
        spawnAbyssTeleportEffect(origin);
        Location destination = findAbyssEmergenceNear(owner.getLocation());
        if (destination == null) return;
        spawnAbyssTeleportEffect(destination);
        teleportAbyssWarden(warden, destination, owner);
    }

    private boolean teleportAbyssWardenToTarget(Warden warden, LivingEntity target) {
        if (!warden.getWorld().equals(target.getWorld())) return false;
        UUID wardenId = warden.getUniqueId();
        long now = System.currentTimeMillis();
        if (abyssWardenTeleportCooldowns.getOrDefault(wardenId, 0L) > now) return false;

        Location destination = null;
        for (int attempt = 0; attempt < 8; attempt++) {
            double angle = Math.PI * 2 * attempt / 8;
            Location candidate = target.getLocation().clone().add(
                    Math.cos(angle) * 3.0, 0, Math.sin(angle) * 3.0);
            if (isAbyssSpawnClear(candidate)) {
                destination = candidate;
                break;
            }
        }
        if (destination == null) return false;
        Location origin = warden.getLocation();
        spawnAbyssTeleportEffect(origin);
        if (!warden.teleport(destination)) return false;
        warden.setVelocity(new Vector(0, 0, 0));
        warden.setTarget(target);
        abyssWardenTargets.put(wardenId, target.getUniqueId());
        updateAbyssWardenChunkTicket(warden);
        spawnAbyssTeleportEffect(destination);
        abyssWardenTeleportCooldowns.put(wardenId,
                now + abyssWardenTeleportCooldownSeconds * 1000L);
        return true;
    }

    private void teleportAbyssIgrisToOwner(LivingEntity igris, Player owner) {
        if (abyssWardenTeleportCooldowns.getOrDefault(igris.getUniqueId(), 0L)
                > System.currentTimeMillis()) return;
        Location origin = igris.getLocation();
        spawnAbyssTeleportEffect(origin);
        Location destination = owner.getLocation().clone().add(2.5, 1.5, 0.0);
        igris.teleport(destination);
        spawnAbyssTeleportEffect(destination);
        updateAbyssWardenChunkTicket(igris);
        abyssWardenTeleportCooldowns.put(igris.getUniqueId(),
                System.currentTimeMillis() + abyssWardenTeleportCooldownSeconds * 1000L);
    }

    private boolean teleportAbyssWarden(Warden warden, Location destination, Player owner) {
        UUID wardenId = warden.getUniqueId();
        long now = System.currentTimeMillis();
        long expiration = abyssWardenTeleportCooldowns.getOrDefault(wardenId, 0L);
        if (expiration > now) return false;
        beginAbyssWardenEmergence(warden, destination, owner);
        abyssWardenTeleportCooldowns.put(wardenId,
                now + abyssWardenTeleportCooldownSeconds * 1000L);
        return true;
    }

    private void clearAbyssWardenState(UUID wardenId) {
        abyssWardenOwners.remove(wardenId);
        abyssWardenTargets.remove(wardenId);
        abyssWardenTeleportCooldowns.remove(wardenId);
        abyssBeruSlamCooldowns.remove(wardenId);
        abyssBeruLanceCooldowns.remove(wardenId);
        abyssBeruSnareCooldowns.remove(wardenId);
        abyssBeruBurstCooldowns.remove(wardenId);
        abyssIgrisShriekCooldowns.remove(wardenId);
        abyssIgrisBeamCooldowns.remove(wardenId);
        abyssIgrisMeleeCooldowns.remove(wardenId);
        abyssIgrisSlamCooldowns.remove(wardenId);
        abyssIgrisNovaCooldowns.remove(wardenId);
        abyssIgrisCleaveCooldowns.remove(wardenId);
        abyssIgrisRushCooldowns.remove(wardenId);
        abyssIgrisBarrageCooldowns.remove(wardenId);
        abyssBeruRiftCooldowns.remove(wardenId);
        abyssDamageOverrides.remove(wardenId);
        abyssIgrisMaceHitWindows.remove(wardenId);
        abyssIgrisMaceCounterCooldowns.remove(wardenId);
        abyssWardenEmerging.remove(wardenId);
        abyssMembersDespawning.remove(wardenId);
        BukkitRunnable emergenceTask = abyssWardenEmergenceTasks.remove(wardenId);
        if (emergenceTask != null) emergenceTask.cancel();
        releaseAbyssWardenChunkTicket(wardenId);
    }

    private void markAbyssTarget(Player owner, LivingEntity target) {
        markAbyssTarget(owner, target, false);
    }

    private void markAbyssTarget(Player owner, LivingEntity target, boolean teleportMembers) {
        if (!isAbyssEnemy(owner, target)) return;
        UUID ownerId = owner.getUniqueId();
        abyssAggroActivated.add(ownerId);
        UUID targetId = target.getUniqueId();
        UUID previous = abyssTargets.put(ownerId, targetId);
        if (targetId.equals(previous) && !teleportMembers) return;
        Set<UUID> army = abyssWardenArmies.get(ownerId);
        if (army == null) return;
        for (UUID id : army) {
            Entity entity = Bukkit.getEntity(id);
            if (!(entity instanceof Mob mob) || !mob.isValid()
                    || abyssMembersDespawning.contains(id)) continue;
            abyssWardenTargets.put(id, targetId);
            mob.setTarget(target);
            if (teleportMembers) teleportAbyssMemberToTarget(mob, target);
        }
    }

    private void teleportAbyssMemberToTarget(Mob member, LivingEntity target) {
        Location destination;
        if (member instanceof Warden warden) {
            teleportAbyssWardenToTarget(warden, target);
        } else {
            Vector awayFromTarget = member.getLocation().toVector()
                    .subtract(target.getLocation().toVector()).setY(0);
            if (awayFromTarget.lengthSquared() < 0.01) awayFromTarget = new Vector(1, 0, 0);
            destination = target.getLocation().clone()
                    .add(awayFromTarget.normalize().multiply(2.5)).add(0, 1.5, 0);
            member.teleport(destination);
            updateAbyssWardenChunkTicket(member);
        }
    }

    private boolean activateJudgement(Player player) {
        float yaw = player.getLocation().getYaw();
        float pitch = player.getLocation().getPitch();
        LivingEntity target = findCrosshairLivingEntity(player, judgementRange);
        if (target == null) {
            player.sendMessage(ChatColor.RED + "Judgement requires a player in your crosshair.");
            return false;
        }
        if (!useAbility(player, judgementCooldowns, judgementCooldownSeconds, "Judgement",
                ChatColor.DARK_PURPLE, BarColor.PURPLE)) return false;
        Location destination = target.getLocation().clone().add(0, judgementHeight, 0);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 0.75f);
        player.getWorld().spawnParticle(org.bukkit.Particle.PORTAL,
                player.getLocation().add(0, 1, 0), 80, 0.5, 1, 0.5, 0.12);
        player.teleport(destination);
        Location landed = destination.clone();
        landed.setYaw(yaw);
        landed.setPitch(pitch);
        player.teleport(landed);
        player.getWorld().playSound(landed, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 0.75f);
        player.getWorld().spawnParticle(org.bukkit.Particle.REVERSE_PORTAL,
                landed.add(0, 1, 0), 100, 0.7, 1, 0.7, 0.08);
        return true;
    }

    private boolean activateJudgementLaunch(Player player) {
        if (!useAbility(player, judgementLaunchCooldowns, judgementLaunchCooldownSeconds,
                "Judgement Launch", ChatColor.DARK_PURPLE, BarColor.PURPLE)) return false;

        if (player.isGliding()) player.setGliding(false);
        player.setVelocity(new Vector(0.0, 2.8, 0.0));
        Location launchPoint = player.getLocation().clone().add(0, 1, 0);
        World world = player.getWorld();
        world.playSound(launchPoint, Sound.ENTITY_WARDEN_SONIC_BOOM, 1.2f, 0.8f);
        world.playSound(launchPoint, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 0.9f, 0.7f);
        world.spawnParticle(Particle.SONIC_BOOM, launchPoint, 1);
        world.spawnParticle(Particle.CLOUD, launchPoint, 40, 0.7, 0.6, 0.7, 0.16);
        world.spawnParticle(Particle.CRIT, launchPoint, 30, 0.5, 0.6, 0.5, 0.2);
        world.spawnParticle(Particle.END_ROD, launchPoint, 18, 0.35, 0.55, 0.35, 0.12);
        return true;
    }

    private void activateCosmicTeleport(Player player) {
        Location origin = player.getEyeLocation();
        Vector direction = origin.getDirection().normalize();
        RayTraceResult blockHit = player.getWorld().rayTraceBlocks(origin, direction, cosmicTeleportRange);
        RayTraceResult entityHit = player.getWorld().rayTraceEntities(
                origin, direction, cosmicTeleportRange, 0.8,
                entity -> entity instanceof LivingEntity && !entity.equals(player) && !entity.isDead()
        );
        Location destination;
        double blockDistance = blockHit == null ? cosmicTeleportRange
                : blockHit.getHitPosition().distance(origin.toVector());
        double entityDistance = entityHit == null ? cosmicTeleportRange
                : entityHit.getHitPosition().distance(origin.toVector());
        if (entityHit != null && entityDistance < blockDistance) {
            destination = entityHit.getHitPosition().toLocation(player.getWorld()).subtract(direction);
        } else if (blockHit != null) {
            destination = blockHit.getHitPosition().toLocation(player.getWorld()).subtract(direction);
        } else {
            destination = origin.clone().add(direction.multiply(cosmicTeleportRange));
        }
        float yaw = player.getLocation().getYaw();
        float pitch = player.getLocation().getPitch();
        player.getWorld().strikeLightningEffect(origin);
        player.getWorld().strikeLightningEffect(destination);
        player.teleport(destination);
        Location landed = destination.clone();
        landed.setYaw(yaw);
        landed.setPitch(pitch);
        player.teleport(landed);
    }

    private void activateBlackHole(Player player) {
        UUID playerId = player.getUniqueId();
        activeBlackHoles.add(playerId);
        Location origin = player.getEyeLocation();
        Vector direction = origin.getDirection().normalize();
        RayTraceResult hit = player.getWorld().rayTraceBlocks(origin, direction, 20);
        Location center = hit == null
                ? origin.clone().add(direction.multiply(20))
                : hit.getHitPosition().toLocation(player.getWorld());
        player.getWorld().playSound(center, Sound.BLOCK_BEACON_AMBIENT, 1.2f, 0.45f);
        new BukkitRunnable() {
            int ticks;
            @Override
            public void run() {
                if (ticks++ >= cosmicBlackHoleDurationTicks) {
                    activeBlackHoles.remove(playerId);
                    startAbilityCooldown(player, blackHoleCooldowns, cosmicBlackHoleCooldownSeconds,
                            "Cosmic Black Hole", ChatColor.DARK_PURPLE, BarColor.PURPLE);
                    cancel();
                    return;
                }
                for (int i = 0; i < 38; i++) {
                    double angle = i * Math.PI * 2 / 38 + ticks * 0.18;
                    double radius = cosmicBlackHoleRadius * (1.0 - (i % 7) * 0.035);
                    Location point = center.clone().add(
                            Math.cos(angle) * radius,
                            Math.sin(ticks * 0.14 + i) * 1.5,
                            Math.sin(angle) * radius);
                    center.getWorld().spawnParticle(org.bukkit.Particle.PORTAL, point,
                            2, 0.05, 0.05, 0.05, 0.02);
                    center.getWorld().spawnParticle(org.bukkit.Particle.WITCH, point,
                            1, 0.03, 0.03, 0.03, 0);
                }
                center.getWorld().spawnParticle(org.bukkit.Particle.DUST,
                        center, 30, 1.2, 1.2, 1.2, 0,
                        new org.bukkit.Particle.DustOptions(org.bukkit.Color.fromRGB(20, 0, 45), 2.2f));
                center.getWorld().spawnParticle(org.bukkit.Particle.SONIC_BOOM, center, 1);
                for (Entity entity : center.getWorld().getNearbyEntities(center,
                        cosmicBlackHoleRadius, cosmicBlackHoleRadius, cosmicBlackHoleRadius)) {
                    if (!(entity instanceof LivingEntity target) || target.equals(player)
                            || target.isDead() || isTrusted(player, target)) continue;
                    Vector pull = center.toVector().subtract(target.getLocation().toVector())
                            .multiply(cosmicBlackHolePull);
                    target.setVelocity(target.getVelocity().add(pull));
                    if (ticks % 20 == 0) {
                        center.getWorld().strikeLightningEffect(target.getLocation());
                        center.getWorld().spawnParticle(org.bukkit.Particle.ELECTRIC_SPARK,
                                target.getLocation().add(0, 1, 0), 30, 0.5, 1, 0.5, 0.08);
                        applyTrueDamage(target, player, cosmicBlackHoleDamage);
                    }
                }
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private LivingEntity findCrosshairLivingEntity(Player player, double distance) {
        Location origin = player.getEyeLocation();
        Vector direction = origin.getDirection().normalize();
        RayTraceResult entityHit = player.getWorld().rayTraceEntities(
                origin, direction, distance, 0.8,
                entity -> entity instanceof LivingEntity target
                        && !target.equals(player) && !target.isDead()
                        && !isTrusted(player, target));
        if (entityHit == null || !(entityHit.getHitEntity() instanceof LivingEntity target)) return null;
        RayTraceResult blockHit = player.getWorld().rayTraceBlocks(origin, direction, distance);
        if (blockHit != null
                && blockHit.getHitPosition().distance(origin.toVector())
                < entityHit.getHitPosition().distance(origin.toVector())) return null;
        return target;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        Player killer = event.getEntity().getKiller();
        if (killer == null) return;
        if (killer.getPersistentDataContainer().has(banOnKillKey, PersistentDataType.BYTE)) {
            banPlayer(killer, victim);
        }
        if (beamDeaths.contains(victim.getUniqueId())) return;
        ItemStack mace = killer.getInventory().getItemInMainHand();
        if (isMace(mace)) awardKill(killer, mace, victim);
    }

    private void awardKill(Player killer, ItemStack mace, LivingEntity victim) {
        if (!(victim instanceof Player)) return;
        int previousCount = kills(mace);
        int count = previousCount + 1;
        updateMace(mace, count);
        playUpgradeEffect(killer, count);
        if (count <= 5) {
            String[] unlocks = {"", "Dash and Wind Burst", "Density V", "Beam", "Knock-up", "kill bans"};
            killer.sendMessage(ChatColor.AQUA + "God Mace unlocked: " + unlocks[count] + "!");
        }
        if (previousCount >= 5 && victim instanceof Player player
                && !killer.getPersistentDataContainer().has(banOnKillKey, PersistentDataType.BYTE)) {
            banPlayer(killer, player, "Killed by a God Mace");
        }
    }

    private void banPlayer(Player killer, Player victim) {
        banPlayer(killer, victim, "Banned on kill");
    }

    private void banPlayer(Player killer, Player victim, String reason) {
        killer.getWorld().playSound(killer.getLocation(), Sound.ENTITY_WITHER_SPAWN, 1.0f, 0.8f);
        victim.getWorld().spawnParticle(org.bukkit.Particle.SONIC_BOOM,
                victim.getLocation().add(0, 1, 0), 1);
        Bukkit.getBanList(BanList.Type.NAME).addBan(victim.getName(), reason, null, killer.getName());
        victim.kickPlayer("You were banned by " + killer.getName() + ".");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMacePickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player picker) || !isMace(event.getItem().getItemStack())) return;
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (pickupAnnouncementsDisabled.contains(viewer.getUniqueId())) continue;
            viewer.sendTitle(ChatColor.DARK_GRAY + "" + ChatColor.BOLD + "RETURN BY DEATH",
                    ChatColor.GRAY + picker.getName() + " picked up the God Mace", 5, 50, 10);
            viewer.playSound(viewer.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.0f);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDashFallDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player
                && event.getCause() == EntityDamageEvent.DamageCause.FALL
                && fallProtectionLeases.containsKey(player.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onAbyssFallDamage(EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL
                && abyssWardenOwners.containsKey(event.getEntity().getUniqueId())) {
            event.setCancelled(true);
            event.getEntity().setFallDistance(0.0f);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onAbyssExplosionDamage(EntityDamageEvent event) {
        if (!abyssWardenOwners.containsKey(event.getEntity().getUniqueId())) return;
        EntityDamageEvent.DamageCause cause = event.getCause();
        if (cause == EntityDamageEvent.DamageCause.BLOCK_EXPLOSION
                || cause == EntityDamageEvent.DamageCause.ENTITY_EXPLOSION) {
            event.setDamage(event.getDamage() * 0.5);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onAetherBlock(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        Integer remaining = aetherBlocks.get(player.getUniqueId());
        if (remaining == null || remaining <= 0) return;
        event.setCancelled(true);
        if (remaining == 1) {
            aetherBlocks.remove(player.getUniqueId());
            player.sendMessage(ChatColor.AQUA + "Aether Guard absorbed its final hit.");
        } else {
            aetherBlocks.put(player.getUniqueId(), remaining - 1);
        }
        player.getWorld().spawnParticle(org.bukkit.Particle.END_ROD,
                player.getLocation().add(0, 1, 0), 20, 0.5, 0.8, 0.5, 0.02);
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 1.8f);
    }

    @EventHandler
    public void onLegendaryWeaponInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR
                && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player player = event.getPlayer();
        ItemStack held = event.getItem();
        if (held == null) return;
        if (held.hasItemMeta()
                && held.getItemMeta().getPersistentDataContainer().has(singularityShardKey, PersistentDataType.BYTE)) {
            event.setCancelled(true);
            activateSingularityFold(player);
            return;
        }
        if (isAbyssShard(held)) {
            if (event.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) return;
            event.setCancelled(true);
            renameAbyssShard(held);
            if (player.isSneaking()) recallAbyssArmy(player);
            else activateAbyss(player);
            return;
        }
        if (isMace(held) && held.getItemMeta().getPersistentDataContainer()
                .getOrDefault(maceStageKey, PersistentDataType.INTEGER, 0) >= 6) {
            event.setCancelled(true);
            int chain = chainSelections.getOrDefault(player.getUniqueId(), 1);
            if (canUseChainAbility(player, chain, chainCooldownSeconds)
                    && activateChain(player, chain)) {
                chainSelections.put(player.getUniqueId(), chain == 3 ? 1 : chain + 1);
            }
            return;
        }
        if (isLegendaryWeapon(held, "aether")) {
            event.setCancelled(true);
            if (player.isSneaking()) {
                if (activeAetherLocks.contains(player.getUniqueId())) {
                    player.sendMessage(ChatColor.YELLOW + "Aether Restoration is already active.");
                    return;
                }
                long expiration = healCooldowns.getOrDefault(player.getUniqueId(), 0L);
                long remaining = expiration - System.currentTimeMillis();
                if (remaining > 0) {
                    showCooldownBar(player, "Aether Restoration", ChatColor.LIGHT_PURPLE,
                            BarColor.PURPLE, expiration,
                            aetherRestorationCooldownSeconds * 1000L);
                } else {
                    activateAetherHeal(player);
                }
            } else if (aetherBlocks.containsKey(player.getUniqueId())) {
                player.sendMessage(ChatColor.YELLOW + "Aether Guard is already active.");
            } else if (canUseAbility(player, aetherCooldowns, aetherGuardCooldownSeconds,
                    "Aether Guard",
                    ChatColor.AQUA, BarColor.BLUE)) {
                activateAetherBlock(player);
            }
        } else if (isLegendaryWeapon(held, "judgement")) {
            event.setCancelled(true);
            if (player.isSneaking()) activateJudgementLaunch(player);
            else activateJudgement(player);
        } else if (isLegendaryWeapon(held, "cosmic")) {
            event.setCancelled(true);
            if (player.isSneaking()) {
                if (activeBlackHoles.contains(player.getUniqueId())) {
                    player.sendMessage(ChatColor.YELLOW + "Cosmic Black Hole is already active.");
                } else if (canUseAbility(player, blackHoleCooldowns,
                        cosmicBlackHoleCooldownSeconds, "Cosmic Black Hole",
                        ChatColor.DARK_PURPLE, BarColor.PURPLE)) {
                    activateBlackHole(player);
                }
            } else if (useAbility(player, teleportCooldowns, cosmicTeleportCooldownSeconds,
                    "Cosmic Teleport",
                    ChatColor.LIGHT_PURPLE, BarColor.PURPLE)) activateCosmicTeleport(player);
        }
    }

    private void dash(Player player) {
        protectFallDamageUntilGrounded(player);
        Vector dashImpulse = player.getEyeLocation().getDirection().normalize().multiply(dashSpeed);
        player.setVelocity(player.getVelocity().add(dashImpulse));
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_BREEZE_WIND_BURST, 1.0f, 1.25f);
        new BukkitRunnable() {
            int ticks;
            int groundedTicks;
            Location previous = player.getLocation();
            final Location dashStart = player.getLocation().clone();
            boolean capped;

            @Override
            public void run() {
                if (!player.isOnline() || ++ticks > 1200
                        || !player.getWorld().equals(dashStart.getWorld())) {
                    cancel();
                    return;
                }
                Location current = player.getLocation();
                if (!capped && current.distanceSquared(dashStart) >= dashDistance * dashDistance) {
                    capped = true;
                }
                if (!capped) {
                    Vector path = current.toVector().subtract(previous.toVector());
                    int points = Math.max(1, (int) Math.ceil(path.length() / 0.35));
                    for (int i = 0; i <= points; i++) {
                        Location trail = previous.clone()
                                .add(path.clone().multiply((double) i / points));
                        particle(trail, "CLOUD", 2);
                        particle(trail, "ELECTRIC_SPARK", 1);
                    }
                }
                previous = current;
                if (player.isOnGround()) {
                    if (++groundedTicks >= 3) {
                        cancel();
                    }
                } else {
                    groundedTicks = 0;
                }
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private void protectFallDamageUntilGrounded(Player player) {
        UUID playerId = player.getUniqueId();
        fallProtectionLeases.merge(playerId, 1, Integer::sum);
        new BukkitRunnable() {
            int ticks;
            int groundedTicks;

            @Override
            public void run() {
                if (!player.isOnline() || ++ticks > 1200) {
                    releaseFallProtection(playerId);
                    cancel();
                    return;
                }
                if (player.isOnGround()) {
                    if (++groundedTicks >= 3) {
                        releaseFallProtection(playerId);
                        cancel();
                    }
                } else {
                    groundedTicks = 0;
                }
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private void releaseFallProtection(UUID playerId) {
        fallProtectionLeases.computeIfPresent(playerId,
                (id, leases) -> leases <= 1 ? null : leases - 1);
    }

    private void playUpgradeEffect(Player player, int count) {
        Location center = player.getLocation().add(0, 1, 0);
        player.getWorld().playSound(center, Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.0f + Math.min(count, 5) * 0.12f);
        new BukkitRunnable() {
            int tick;

            @Override
            public void run() {
                if (!player.isOnline() || tick >= 8) {
                    cancel();
                    return;
                }
                double radius = 0.4 + tick * 0.16;
                for (int i = 0; i < 16; i++) {
                    double angle = (Math.PI * 2 * i / 16) + tick * 0.3;
                    Location point = center.clone().add(Math.cos(angle) * radius, tick * 0.13,
                            Math.sin(angle) * radius);
                    particle(point, "ENCHANT", 2);
                    if (i % 2 == 0) particle(point, "SOUL_FIRE_FLAME", 1);
                }
                tick++;
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private void startBeam(Player player, ItemStack mace) {
        if (!charging.add(player.getUniqueId())) {
            player.sendMessage(ChatColor.RED + "Your beam is already charging.");
            return;
        }
        activeBeams.add(player.getUniqueId());
        player.sendMessage(ChatColor.AQUA + "Charging beam...");
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_WARDEN_SONIC_CHARGE, 0.8f, 1.2f);
        new BukkitRunnable() {
            int ticks;
            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || !mace.equals(player.getInventory().getItemInMainHand())) {
                    charging.remove(player.getUniqueId());
                    finishBeamCooldown(player);
                    cancel();
                    return;
                }
                Location charge = player.getEyeLocation().add(player.getEyeLocation().getDirection().multiply(0.8));
                particle(charge, "ASH", 8);
                particle(charge, "ELECTRIC_SPARK", 6);
                double radius = 0.3 + ticks * 0.07;
                for (int i = 0; i < 12; i++) {
                    double angle = ticks * 0.55 + i * Math.PI / 6;
                    Location spiral = charge.clone().add(Math.cos(angle) * radius, Math.sin(angle) * radius, 0);
                    particle(spiral, "ELECTRIC_SPARK", 2);
                    if (i % 3 == 0) particle(spiral, "WHITE_ASH", 1);
                }
                if (++ticks >= 10) {
                    charging.remove(player.getUniqueId());
                    fireBeam(player, mace);
                    cancel();
                }
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private void fireBeam(Player player, ItemStack mace) {
        Set<UUID> hit = new HashSet<>();
        org.bukkit.Particle.DustOptions whiteDust = new org.bukkit.Particle.DustOptions(
                org.bukkit.Color.fromRGB(245, 248, 255), 0.8f);
        org.bukkit.Particle.DustOptions grayDust = new org.bukkit.Particle.DustOptions(
                org.bukkit.Color.fromRGB(135, 140, 150), 0.65f);
        org.bukkit.Particle.DustOptions darkDust = new org.bukkit.Particle.DustOptions(
                org.bukkit.Color.fromRGB(55, 58, 65), 0.8f);
        new BukkitRunnable() {
            private int ticks;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead()
                        || !mace.equals(player.getInventory().getItemInMainHand()) || ticks >= 5) {
                    finishBeamCooldown(player);
                    cancel();
                    return;
                }

                Location start = player.getEyeLocation();
                Vector direction = start.getDirection().normalize();
                double distance = 24;
                RayTraceResult blockHit = player.getWorld().rayTraceBlocks(start, direction, distance);
                if (blockHit != null) {
                    distance = Math.max(0, blockHit.getHitPosition().distance(start.toVector()) - 0.05);
                }
                if (ticks == 0) {
                    player.getWorld().playSound(start, Sound.ENTITY_WARDEN_SONIC_BOOM, 1.0f, 0.8f);
                }

                Vector reference = Math.abs(direction.getY()) > 0.95
                        ? new Vector(1, 0, 0) : new Vector(0, 1, 0);
                Vector side = direction.clone().crossProduct(reference).normalize();
                Vector up = direction.clone().crossProduct(side).normalize();
                int sample = 0;
                for (double d = 0; d <= distance; d += 0.28, sample++) {
                    Location point = start.clone().add(direction.clone().multiply(d));
                    player.getWorld().spawnParticle(org.bukkit.Particle.DUST, point, 1, 0, 0, 0, 0, whiteDust);
                    if (sample % 2 == 0) {
                        particle(point, "SMOKE", 1);
                        particle(point, "ASH", 1);
                    }

                    double angle = d * 2.7 - ticks * 0.9;
                    Vector ribbonOffset = side.clone().multiply(Math.cos(angle) * 0.42)
                            .add(up.clone().multiply(Math.sin(angle) * 0.42));
                    Location paleRibbon = point.clone().add(ribbonOffset);
                    Location darkRibbon = point.clone().subtract(ribbonOffset);
                    player.getWorld().spawnParticle(org.bukkit.Particle.DUST, paleRibbon,
                            1, 0, 0, 0, 0, grayDust);
                    player.getWorld().spawnParticle(org.bukkit.Particle.DUST, darkRibbon,
                            1, 0, 0, 0, 0, darkDust);
                    if (sample % 4 == 0) particle(paleRibbon, "END_ROD", 1);

                    if (d % 2.8 < 0.28) {
                        for (int i = 0; i < 10; i++) {
                            double ringAngle = Math.PI * 2 * i / 10 + ticks * 0.35;
                            Location ringPoint = point.clone()
                                    .add(side.clone().multiply(Math.cos(ringAngle) * 0.72))
                                    .add(up.clone().multiply(Math.sin(ringAngle) * 0.72));
                            player.getWorld().spawnParticle(org.bukkit.Particle.DUST, ringPoint,
                                    1, 0, 0, 0, 0, i % 2 == 0 ? whiteDust : grayDust);
                        }
                    }
                }
                if (distance > 0) {
                    Location pulse = start.clone().add(direction.clone().multiply(Math.min(distance, 4 + ticks * 4.5)));
                    player.getWorld().spawnParticle(org.bukkit.Particle.SONIC_BOOM, pulse, 1);
                    particle(pulse, "ELECTRIC_SPARK", 10);
                }

                RayTraceResult entityHit;
                while (distance > 0 && (entityHit = player.getWorld().rayTraceEntities(
                        start, direction, distance, 0.8,
                        entity -> entity instanceof LivingEntity target && !entity.equals(player)
                                && !target.isDead() && !hit.contains(target.getUniqueId()))) != null) {
                    if (!(entityHit.getHitEntity() instanceof LivingEntity target)
                            || !hit.add(target.getUniqueId())) continue;
                    Location impact = target.getLocation().add(0, target.getHeight() / 2, 0);
                    particle(impact, "ELECTRIC_SPARK", 35);
                    particle(impact, "WHITE_ASH", 18);
                    particle(impact, "SMOKE", 8);
                    for (int i = 0; i < 16; i++) {
                        double angle = Math.PI * 2 * i / 16;
                        Location ringPoint = impact.clone()
                                .add(side.clone().multiply(Math.cos(angle) * 0.9))
                                .add(up.clone().multiply(Math.sin(angle) * 0.9));
                        player.getWorld().spawnParticle(org.bukkit.Particle.DUST, ringPoint,
                                1, 0, 0, 0, 0, i % 2 == 0 ? whiteDust : grayDust);
                    }
                    player.getWorld().spawnParticle(org.bukkit.Particle.SONIC_BOOM, impact, 1);
                    UUID id = target.getUniqueId();
                    beamDeaths.add(id);
                    try {
                        applyTrueDamage(target, player, beamDamage);
                    } finally {
                        beamDeaths.remove(id);
                    }
                    if (target.isDead() && target instanceof Player) {
                        awardKill(player, mace, target);
                    }
                }
                ticks++;
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private void finishBeamCooldown(Player player) {
        activeBeams.remove(player.getUniqueId());
        startAbilityCooldown(player, beamCooldowns, 30, "Sonic Beam",
                ChatColor.AQUA, BarColor.BLUE);
    }

    private void particle(Location location, String name, int count) {
        XParticle.of(name).ifPresent(p -> location.getWorld().spawnParticle(p.get(), location, count, 0.03, 0.03, 0.03, 0));
    }

    private boolean activateChain(Player player, int chain) {
        if (activeChains.contains(player.getUniqueId())) return false;
        Location origin = player.getEyeLocation();
        Vector direction = origin.getDirection().normalize();
        double range = chainRange;
        RayTraceResult blockHit = player.getWorld().rayTraceBlocks(origin, direction, range);
        RayTraceResult entityHit = player.getWorld().rayTraceEntities(
                origin, direction, range, 0.8,
                entity -> entity instanceof Player target && !target.equals(player)
                        && !target.isDead() && !isTrusted(player, target));
        double blockDistance = blockHit == null ? range
                : blockHit.getHitPosition().distance(origin.toVector());
        double entityDistance = entityHit == null ? range
                : entityHit.getHitPosition().distance(origin.toVector());
        if (entityHit != null && entityDistance < blockDistance
                && entityHit.getHitEntity() instanceof Player target) {
            beginChain(player, target, null, chain);
            protectFallDamageUntilGrounded(target);
            player.playSound(origin, Sound.BLOCK_CHAIN_PLACE, 1.0f, 0.8f);
            target.playSound(target.getLocation(), Sound.BLOCK_CHAIN_HIT, 0.9f, 0.85f);
            BukkitRunnable pullTask = new BukkitRunnable() {
                int ticks;

                @Override
                public void run() {
                    if (!player.isOnline() || player.isDead()
                            || !target.isOnline() || target.isDead()
                            || !player.getWorld().equals(target.getWorld())
                            || ++ticks > 100) {
                        finishChain(player.getUniqueId(), true);
                        cancel();
                        return;
                    }
                    if (target.isGliding()) target.setGliding(false);
                    Vector pull = player.getLocation().add(0, 1, 0).toVector()
                            .subtract(target.getLocation().add(0, target.getHeight() / 2, 0).toVector());
                    double distance = pull.length();
                    if (distance <= 2.4) {
                        target.setVelocity(new Vector(0.0, 0.0, 0.0));
                        player.playSound(player.getLocation(), Sound.BLOCK_CHAIN_HIT, 0.9f, 1.2f);
                        finishChain(player.getUniqueId(), true);
                        cancel();
                        return;
                    }
                    Vector desiredVelocity = pull.normalize()
                            .multiply(Math.min(chainPullSpeed, distance * 0.35));
                    target.setVelocity(desiredVelocity);
                    if (ticks % 8 == 0) {
                        target.playSound(target.getLocation(), Sound.BLOCK_CHAIN_STEP, 0.7f, 1.25f);
                    }
                }
            };
            chainPullTasks.put(player.getUniqueId(), pullTask);
            pullTask.runTaskTimer(this, 1L, 1L);
            return true;
        }
        if (blockHit == null || blockHit.getHitBlock() == null) {
            player.sendMessage(ChatColor.RED + "Aim at a player or block within "
                    + String.format(java.util.Locale.ROOT, "%.0f", chainRange) + " blocks.");
            return false;
        }
        Location hit = blockHit.getHitPosition().toLocation(player.getWorld());
        Block block = blockHit.getHitBlock();
        BlockFace face = blockHit.getHitBlockFace();
        Vector normal = face == null ? direction.clone().multiply(-1)
                : face.getDirection();
        Location safe = hit.clone().add(normal.multiply(1.25));
        if (face == BlockFace.UP) {
            safe.setY(block.getY() + 1.0);
            safe.setX(block.getX() + 0.5);
            safe.setZ(block.getZ() + 0.5);
        } else if (face == BlockFace.DOWN) {
            safe.setY(block.getY() - player.getHeight());
        } else {
            safe.setY(hit.getY() - player.getEyeHeight());
        }
        if (!safe.getBlock().isPassable()
                || !safe.clone().add(0, 1, 0).getBlock().isPassable()) {
            Location aboveBlock = block.getLocation().add(0.5, 1, 0.5);
            if (!aboveBlock.getBlock().isPassable()
                    || !aboveBlock.clone().add(0, 1, 0).getBlock().isPassable()) {
                player.sendMessage(ChatColor.RED + "There is no safe space to grapple to.");
                return false;
            }
            safe = aboveBlock;
        }
        Location hookDestination = safe;
        if (hasElytraEquipped(player)) {
            flingWithElytra(player, null, hookDestination, hit, chain);
            return true;
        }
        beginChain(player, null, hookDestination, chain, hit);
        protectFallDamageUntilGrounded(player);
        player.playSound(origin, Sound.BLOCK_CHAIN_PLACE, 1.0f, 0.8f);
        player.playSound(hit, Sound.BLOCK_CHAIN_HIT, 0.9f, 0.85f);
        BukkitRunnable pullTask = new BukkitRunnable() {
            int ticks;
            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || ++ticks > 100
                        || !player.getWorld().equals(hookDestination.getWorld())) {
                    finishChain(player.getUniqueId(), true);
                    cancel();
                    return;
                }
                Vector pull = hookDestination.toVector().subtract(player.getLocation().toVector());
                double distance = pull.length();
                if (distance <= 1.5) {
                    Vector leap = pull.normalize().multiply(0.55).setY(0.9);
                    player.setVelocity(player.getVelocity().multiply(0.2).add(leap));
                    player.playSound(player.getLocation(), Sound.BLOCK_CHAIN_HIT, 0.9f, 1.2f);
                    finishChain(player.getUniqueId(), true);
                    cancel();
                    return;
                }
                Vector desiredVelocity = pull.normalize().multiply(chainPullSpeed);
                player.setVelocity(desiredVelocity);
                if (ticks % 8 == 0) {
                    player.playSound(player.getLocation(), Sound.BLOCK_CHAIN_STEP, 0.7f, 1.25f);
                }
            }
        };
        chainPullTasks.put(player.getUniqueId(), pullTask);
        pullTask.runTaskTimer(this, 1L, 1L);
        return true;
    }

    private boolean hasElytraEquipped(Player player) {
        ItemStack chestplate = player.getInventory().getChestplate();
        return chestplate != null && chestplate.getType() == Material.ELYTRA;
    }

    private void flingWithElytra(Player player, LivingEntity target, Location fixedEnd,
                                 Location visualEnd, int chain) {
        beginChain(player, target, fixedEnd, chain, visualEnd);
        protectFallDamageUntilGrounded(player);
        Location destination = target == null ? fixedEnd
                : target.getLocation().add(0, target.getHeight() / 2, 0);
        Vector fling = destination.toVector().subtract(player.getLocation().toVector());
        if (fling.lengthSquared() > 0.0001) {
            if (fling.getY() < 0.18) fling.setY(0.18);
            player.setVelocity(fling.normalize().multiply(1.75));
        }
        player.playSound(player.getLocation(), Sound.BLOCK_CHAIN_PLACE, 1.0f, 0.8f);
        player.playSound(destination, Sound.BLOCK_CHAIN_HIT, 0.9f, 0.85f);
        BukkitRunnable flingTask = new BukkitRunnable() {
            int ticks;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || ++ticks >= 8) {
                    finishChain(player.getUniqueId(), true);
                    cancel();
                }
            }
        };
        chainPullTasks.put(player.getUniqueId(), flingTask);
        flingTask.runTaskTimer(this, 1L, 1L);
    }

    private void beginChain(Player player, LivingEntity hookedEntity, Location fixedEnd, int chain) {
        beginChain(player, hookedEntity, fixedEnd, chain, null);
    }

    private void beginChain(Player player, LivingEntity hookedEntity, Location fixedEnd,
                            int chain, Location visualEnd) {
        UUID playerId = player.getUniqueId();
        activeChains.add(playerId);
        activeChainTypes.put(playerId, chain);
        BossBar bar = Bukkit.createBossBar(
                ChatColor.YELLOW + "Grappling Hook", BarColor.YELLOW, BarStyle.SOLID);
        bar.setProgress(1.0);
        bar.addPlayer(player);
        activeChainBars.put(playerId, bar);
        drawChain(player, hookedEntity, fixedEnd, visualEnd);
    }

    private void finishChain(UUID playerId, boolean startCooldown) {
        if (!activeChains.remove(playerId)) return;
        BukkitRunnable pullTask = chainPullTasks.remove(playerId);
        if (pullTask != null && !pullTask.isCancelled()) pullTask.cancel();
        BukkitRunnable renderTask = chainRenderTasks.remove(playerId);
        if (renderTask != null && !renderTask.isCancelled()) renderTask.cancel();
        clearActiveChainBar(playerId);
        Integer chain = activeChainTypes.remove(playerId);
        if (startCooldown && chain != null) {
            startChainCooldown(playerId, chain, chainCooldownSeconds);
        }
    }

    private void clearActiveChainBar(UUID playerId) {
        BossBar bar = activeChainBars.remove(playerId);
        if (bar != null) {
            bar.removeAll();
            bar.setVisible(false);
        }
    }

    private Location chainStartLocation(Player player) {
        Location eye = player.getEyeLocation();
        Vector direction = eye.getDirection().normalize();
        Vector right = new Vector(-direction.getZ(), 0, direction.getX());
        if (right.lengthSquared() > 0.0001) right.normalize().multiply(0.25);
        return eye.add(direction.multiply(0.25)).add(right).subtract(0, 0.4, 0);
    }

    private void drawChain(Player player, LivingEntity hookedEntity, Location fixedEnd,
                           Location visualEnd) {
        UUID playerId = player.getUniqueId();
        BukkitRunnable renderTask = new BukkitRunnable() {
            int ticks;

            @Override
            public void run() {
                if (!activeChains.contains(playerId)) {
                    cancel();
                    return;
                }
                if (!player.isOnline() || player.isDead() || ++ticks > 120
                        || (hookedEntity != null && (!hookedEntity.isValid()
                        || hookedEntity.isDead()
                        || !player.getWorld().equals(hookedEntity.getWorld())))) {
                    finishChain(playerId, true);
                    cancel();
                    return;
                }
                Location start = chainStartLocation(player);
                Location end;
                if (hookedEntity == null) {
                    end = visualEnd == null ? fixedEnd : visualEnd;
                } else {
                    end = hookedEntity.getLocation().add(0, hookedEntity.getHeight() / 2, 0);
                    Vector towardStart = start.toVector().subtract(end.toVector());
                    if (towardStart.lengthSquared() > 0.0001) {
                        double surfaceOffset = Math.min(0.35, towardStart.length());
                        end.add(towardStart.normalize().multiply(surfaceOffset));
                    }
                }
                if (end == null || !start.getWorld().equals(end.getWorld())) {
                    finishChain(playerId, true);
                    cancel();
                    return;
                }
                Vector line = end.toVector().subtract(start.toVector());
                double length = line.length();
                if (length < 0.05) return;
                Vector direction = line.normalize();
                int particleCount = Math.max(1, (int) Math.ceil(length * 5));
                for (int index = 0; index <= particleCount; index++) {
                    Location point = start.clone().add(
                            direction.clone().multiply(length * index / particleCount));
                    start.getWorld().spawnParticle(Particle.BLOCK, point, 1,
                            0, 0, 0, 0, chainParticleMaterial.createBlockData());
                }
            }
        };
        chainRenderTasks.put(playerId, renderTask);
        renderTask.runTaskTimer(this, 1L, 1L);
    }

    private void showVowIntroduction(Player target) {
        new BukkitRunnable() {
            private int line;

            @Override
            public void run() {
                if (!target.isOnline()) {
                    pendingVows.remove(target.getUniqueId());
                    cancel();
                    return;
                }
                if (line >= VOW_INTRO_LINES.size()) {
                    target.sendTitle(ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "PLACE OF CREATION",
                            ChatColor.GRAY + "Choose your fate.", 5, 50, 10);
                    target.playSound(target.getLocation(),
                            Sound.ENTITY_WARDEN_AMBIENT, 0.8f, 0.55f);
                    target.playSound(target.getLocation(),
                            Sound.BLOCK_END_PORTAL_SPAWN, 0.55f, 0.75f);
                    sendVowChoices(target);
                    cancel();
                    return;
                }
                target.sendTitle(ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "PLACE OF CREATION",
                        ChatColor.GRAY + VOW_INTRO_LINES.get(line), 8, 48, 12);
                target.playSound(target.getLocation(),
                        line == 0 ? Sound.BLOCK_SCULK_SHRIEKER_SHRIEK
                                : Sound.ENTITY_WARDEN_HEARTBEAT,
                        line == 0 ? 0.75f : 0.65f,
                        0.55f + line * 0.08f);
                target.playSound(target.getLocation(),
                        Sound.BLOCK_END_PORTAL_SPAWN, 0.35f, 0.7f + line * 0.06f);
                line++;
            }
        }.runTaskTimer(this, 0L, 70L);
    }

    private void sendVowChoices(Player target) {
        TextComponent prompt = new TextComponent("Will you bind your fate? ");
        prompt.setColor(net.md_5.bungee.api.ChatColor.DARK_PURPLE);
        TextComponent yes = new TextComponent("[ YES ]");
        yes.setColor(net.md_5.bungee.api.ChatColor.GREEN);
        yes.setBold(true);
        yes.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/vow yes"));
        TextComponent separator = new TextComponent("     ");
        TextComponent no = new TextComponent("[ NO ]");
        no.setColor(net.md_5.bungee.api.ChatColor.RED);
        no.setBold(true);
        no.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/vow no"));
        target.spigot().sendMessage(prompt, yes, separator, no);
    }

    private void showVowAcceptance(Player target) {
        target.playSound(target.getLocation(), Sound.ENTITY_WARDEN_ROAR, 0.8f, 0.55f);
        new BukkitRunnable() {
            private int line;

            @Override
            public void run() {
                if (!target.isOnline() || line >= VOW_ACCEPTANCE_LINES.size()) {
                    cancel();
                    return;
                }
                target.sendTitle(ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "PLACE OF CREATION",
                        ChatColor.GRAY + VOW_ACCEPTANCE_LINES.get(line), 5, 45, 10);
                target.playSound(target.getLocation(),
                        line == 0 ? Sound.BLOCK_END_PORTAL_SPAWN
                                : Sound.ENTITY_WARDEN_HEARTBEAT,
                        line == 0 ? 0.8f : 0.7f,
                        line == 0 ? 0.55f : 0.65f);
                target.playSound(target.getLocation(),
                        Sound.BLOCK_SCULK_SHRIEKER_SHRIEK, 0.3f, 0.8f + line * 0.1f);
                line++;
            }
        }.runTaskTimer(this, 0L, 70L);
    }

    private void knockUp(Player player) {
        Location center = player.getLocation().clone();
        player.getWorld().playSound(center, Sound.ENTITY_WARDEN_SONIC_BOOM, 1.0f, 0.65f);
        player.getWorld().spawnParticle(org.bukkit.Particle.SONIC_BOOM, center.clone().add(0, 1, 0), 1);
        for (Entity entity : player.getWorld().getNearbyEntities(center, 10, 10, 10)) {
            if (!(entity instanceof LivingEntity target) || entity.equals(player) || target.isDead()
                    || entity.getLocation().distanceSquared(center) > 100) continue;
            Location targetCenter = target.getLocation().add(0, target.getHeight() / 2, 0);
            target.getWorld().spawnParticle(org.bukkit.Particle.SONIC_BOOM, targetCenter, 1);
            target.getWorld().playSound(targetCenter, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 0.7f, 0.8f);
            particle(targetCenter, "ELECTRIC_SPARK", 12);
            if (target instanceof Player victim && victim.isGliding()) victim.setGliding(false);
            Vector velocity = target.getVelocity();
            target.setVelocity(new Vector(velocity.getX(), Math.max(1.55, velocity.getY()),
                    velocity.getZ()));
            target.setFallDistance(0);
            applyTrueDamage(target, player, knockUpDamage);
            XPotion.matchXPotion("SLOW_FALLING").ifPresent(p -> {
                new BukkitRunnable() {
                    int ticks;
                    @Override
                    public void run() {
                        if (!target.isValid() || target.isDead() || (++ticks > 10 && target.isOnGround())) {
                            var effect = target.getPotionEffect(p.buildPotionEffect(40, 1).getType());
                            if (effect != null && effect.getAmplifier() == 1 && effect.getDuration() <= 40) {
                                target.removePotionEffect(p.buildPotionEffect(40, 1).getType());
                            }
                            cancel();
                            return;
                        }
                        target.addPotionEffect(p.buildPotionEffect(40, 1));
                    }
                }.runTaskTimer(this, 10L, 1L);
            });
        }
        new BukkitRunnable() {
            int tick;
            @Override
            public void run() {
                double radius = tick * 0.5;
                for (int i = 0; i < 24; i++) {
                    double angle = 2 * Math.PI * i / 24 + tick * 0.15;
                    Location point = center.clone().add(Math.cos(angle) * radius, 0.2 + tick * 0.08, Math.sin(angle) * radius);
                    particle(point, "SOUL_FIRE_FLAME", 1);
                    if (i % 4 == 0) particle(point, "ELECTRIC_SPARK", 1);
                }
                if (++tick > 20) cancel();
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private void applyTrueDamage(LivingEntity target, Player source, double damage) {
        if (damage <= 0) return;
        DamageSource damageSource = DamageSource.builder(DamageType.SONIC_BOOM)
                .withCausingEntity(source)
                .withDirectEntity(source)
                .withDamageLocation(target.getLocation())
                .build();
        target.damage(damage, damageSource);
    }

    private void applyAbyssCappedDamage(EntityDamageEvent event, double damage) {
        event.setDamage(damage);
        EntityDamageEvent.DamageModifier[] mitigations = {
                EntityDamageEvent.DamageModifier.ARMOR,
                EntityDamageEvent.DamageModifier.BLOCKING,
                EntityDamageEvent.DamageModifier.MAGIC
        };
        for (EntityDamageEvent.DamageModifier mitigation : mitigations) {
            if (event.isApplicable(mitigation)) event.setDamage(mitigation, 0.0);
        }
    }

    private String formatHearts(double damage) {
        double hearts = damage / 2;
        String formatted = hearts % 1 == 0
                ? String.format(java.util.Locale.ROOT, "%.0f", hearts)
                : String.format(java.util.Locale.ROOT, "%.1f", hearts);
        return formatted + (hearts == 1 ? " heart" : " hearts");
    }

    private void applyNickname(Player player, String nickname) {
        player.setDisplayName(nickname);
        player.setPlayerListName(nickname);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onAbyssCombat(EntityDamageByEntityEvent event) {
        Entity damager = event.getDamager();
        if (damager instanceof Player player
                && event.getEntity() instanceof LivingEntity victim
                && isAbyssShard(player.getInventory().getItemInMainHand())
                && abyssWardenOwners.containsKey(victim.getUniqueId())) {
            event.setCancelled(true);
            handleAbyssShardStrike(player, victim);
            return;
        }
        if (damager instanceof WitherSkull skull
                && skull.getShooter() instanceof Wither shooter
                && abyssWardenOwners.containsKey(shooter.getUniqueId())) {
            event.setCancelled(true);
            return;
        }
        if (damager instanceof LivingEntity attacker) {
            UUID ownerId = abyssWardenOwners.get(attacker.getUniqueId());
            if (ownerId != null) {
                Player owner = Bukkit.getPlayer(ownerId);
                if (owner == null || !isAbyssEnemy(owner, event.getEntity())
                        || isAbyssProtected(ownerId, event.getEntity())
                        || ownerId.equals(abyssWardenOwners.get(event.getEntity().getUniqueId()))) {
                    event.setCancelled(true);
                    return;
                }
                Double override = abyssDamageOverrides.remove(attacker.getUniqueId());
                double defaultDamage = attacker instanceof Warden
                        ? abyssWardenMeleeDamage : 5.0;
                applyAbyssCappedDamage(event, override == null
                        ? Math.min(event.getDamage(), defaultDamage) : override);
                if (attacker instanceof Wither) {
                    abyssIgrisWitherEffectAt.put(event.getEntity().getUniqueId(),
                            System.currentTimeMillis() + 1_200L);
                }
            }
        }
        UUID victimOwner = abyssWardenOwners.get(event.getEntity().getUniqueId());
        if (victimOwner != null) {
            if (isAbyssProtected(victimOwner, damager)
                    || victimOwner.equals(abyssWardenOwners.get(damager.getUniqueId()))) {
                event.setCancelled(true);
                return;
            }
            if (damager instanceof Player player
                    && event.getEntity() instanceof LivingEntity summon
                    && (isMaceWeapon(player.getInventory().getItemInMainHand())
                    || isMaceWeapon(player.getInventory().getItemInOffHand()))) {
                double maximumMaceDamage = summon.getMaxHealth() / 4.0;
                if (event.getFinalDamage() > maximumMaceDamage) {
                    applyAbyssCappedDamage(event, maximumMaceDamage);
                }
                if (summon instanceof Wither igris && event.getFinalDamage() > 0) {
                    recordIgrisMaceHit(igris);
                }
            }
        }
        Entity aggroSource = damager;
        if (damager instanceof Projectile projectile
                && projectile.getShooter() instanceof Entity shooter) {
            aggroSource = shooter;
        }
        if (aggroSource instanceof Player owner
                && event.getEntity() instanceof LivingEntity victim
                && abyssWardenArmies.containsKey(owner.getUniqueId())
                && isAbyssCombatTarget(owner, victim)) {
            markAbyssTarget(owner, victim);
        } else if (event.getEntity() instanceof Player owner
                && abyssWardenArmies.containsKey(owner.getUniqueId())) {
            if (aggroSource instanceof LivingEntity attacker
                    && isAbyssCombatTarget(owner, attacker)) {
                markAbyssTarget(owner, attacker);
            }
        }
    }

    private boolean isAbyssCombatTarget(Player owner, LivingEntity target) {
        return target.isValid() && !target.isDead()
                && !target.equals(owner)
                && !isTrusted(owner, target)
                && !owner.getUniqueId().equals(abyssWardenOwners.get(target.getUniqueId()));
    }

    private void recordIgrisMaceHit(Wither igris) {
        UUID igrisId = igris.getUniqueId();
        long now = System.currentTimeMillis();
        AbyssMaceHitWindow previous = abyssIgrisMaceHitWindows.get(igrisId);
        int hits = previous == null || now - previous.startedAt() > 5_000L
                ? 1 : previous.hits() + 1;
        if (hits < 3) {
            abyssIgrisMaceHitWindows.put(igrisId, new AbyssMaceHitWindow(hits, now));
            return;
        }
        abyssIgrisMaceHitWindows.remove(igrisId);
        if (abyssIgrisMaceCounterCooldowns.getOrDefault(igrisId, 0L) > now) return;
        abyssIgrisMaceCounterCooldowns.put(igrisId, now + 8_000L);
        useIgrisMaceCounter(igris);
    }

    private void useIgrisMaceCounter(Wither igris) {
        UUID ownerId = abyssWardenOwners.get(igris.getUniqueId());
        Player owner = ownerId == null ? null : Bukkit.getPlayer(ownerId);
        if (owner == null) return;

        Location center = igris.getLocation().clone().add(0, 1, 0);
        World world = igris.getWorld();
        world.playSound(center, Sound.ENTITY_WARDEN_SONIC_BOOM, 1.2f, 0.6f);
        world.spawnParticle(Particle.SONIC_BOOM, center, 1);
        world.spawnParticle(Particle.SQUID_INK, center, 56,
                1.4, 1.0, 1.4, 0.06);
        world.spawnParticle(Particle.SCULK_SOUL, center, 72,
                1.6, 1.1, 1.6, 0.1);
        for (Entity nearby : igris.getNearbyEntities(8.0, 6.0, 8.0)) {
            if (!(nearby instanceof LivingEntity target) || !isAbyssEnemy(owner, target)) continue;
            damageAbyssTarget(igris, target, 6.0);
            Vector knockback = target.getLocation().toVector()
                    .subtract(igris.getLocation().toVector());
            if (knockback.lengthSquared() < 0.01) knockback = new Vector(1, 0, 0);
            target.setVelocity(target.getVelocity().add(
                    knockback.normalize().multiply(1.05).setY(0.65)));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onAbyssWardenTarget(EntityTargetLivingEntityEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || event.getTarget() == null) return;
        UUID ownerId = abyssWardenOwners.get(mob.getUniqueId());
        if (ownerId == null) return;
        Player owner = Bukkit.getPlayer(ownerId);
        LivingEntity target = event.getTarget();
        boolean isCommandedEnemy = owner != null
                && !abyssWardenEmerging.contains(mob.getUniqueId())
                && !abyssMembersDespawning.contains(mob.getUniqueId())
                && target.getUniqueId().equals(abyssWardenTargets.get(mob.getUniqueId()))
                && isAbyssEnemy(owner, target)
                && !isAbyssProtected(ownerId, target);
        if (isCommandedEnemy) return;
        if (mob instanceof Warden warden) warden.clearAnger(target);
        event.setCancelled(true);
        if (target.equals(mob.getTarget())) mob.setTarget(null);
    }

    private void handleAbyssShardStrike(Player player, LivingEntity member) {
        UUID ownerId = abyssWardenOwners.get(member.getUniqueId());
        if (!player.getUniqueId().equals(ownerId)) {
            player.sendMessage(ChatColor.RED + "Only the summoner can dismiss these Abyss summons.");
            return;
        }
        long now = System.currentTimeMillis();
        AbyssShardHit previous = abyssShardHits.get(player.getUniqueId());
        if (previous != null && previous.memberId().equals(member.getUniqueId())
                && previous.expiresAt() >= now) {
            abyssShardHits.remove(player.getUniqueId());
            dismissAbyssMember(player, member);
            return;
        }
        abyssShardHits.put(player.getUniqueId(),
                new AbyssShardHit(member.getUniqueId(), now + 2_500L));
        player.playSound(member.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 0.7f);
        player.sendMessage(ChatColor.DARK_PURPLE
                + "Strike the summon again with the Abyss shard to dismiss it.");
    }

    private void dismissAbyssMember(Player owner, LivingEntity member) {
        UUID memberId = member.getUniqueId();
        if (!abyssMembersDespawning.add(memberId)) return;
        abyssWardenTargets.remove(memberId);
        abyssWardenEmerging.remove(memberId);
        BukkitRunnable emergenceTask = abyssWardenEmergenceTasks.remove(memberId);
        if (emergenceTask != null) emergenceTask.cancel();
        if (member instanceof Mob mob) {
            mob.setTarget(null);
            mob.setAI(false);
            mob.setAware(false);
            mob.setGravity(false);
            mob.setInvulnerable(true);
            mob.setVelocity(new Vector(0.0, 0.0, 0.0));
        }
        Location origin = member.getLocation().clone();
        World world = member.getWorld();
        world.playSound(origin, Sound.ENTITY_ENDERMAN_TELEPORT, 0.9f, 0.65f);
        if (member instanceof Warden warden) {
            setAbyssWardenPose(warden, Pose.DIGGING, true);
            float yaw = origin.getYaw();
            float pitch = origin.getPitch();
            new BukkitRunnable() {
                int tick;

                @Override
                public void run() {
                    if (!warden.isValid() || tick >= 16) {
                        warden.remove();
                        clearAbyssWardenState(memberId);
                        cancel();
                        return;
                    }
                    warden.setAI(false);
                    warden.setGravity(false);
                    warden.setTarget(null);
                    warden.setVelocity(new Vector(0.0, 0.0, 0.0));
                    Location sinking = origin.clone();
                    sinking.setY(origin.getY() - Math.min(2.4, (tick + 1) * 0.15));
                    sinking.setYaw(yaw);
                    sinking.setPitch(pitch);
                    warden.teleport(sinking);
                    setAbyssWardenPose(warden, Pose.DIGGING, true);
                    if (tick % 2 == 0) {
                        world.spawnParticle(Particle.SCULK_SOUL,
                                sinking.clone().add(0.0, 0.9, 0.0),
                                12, 0.45, 0.55, 0.45, 0.04);
                        world.spawnParticle(Particle.SQUID_INK,
                                sinking, 10, 0.5, 0.2, 0.5, 0.03);
                    }
                    tick++;
                }
            }.runTaskTimer(this, 0L, 1L);
        } else if (member instanceof Wither wither) {
            wither.addPotionEffect(new org.bukkit.potion.PotionEffect(
                    org.bukkit.potion.PotionEffectType.INVISIBILITY, 30, 0, false, false));
            new BukkitRunnable() {
                int tick;

                @Override
                public void run() {
                    if (!wither.isValid() || tick >= 12) {
                        wither.remove();
                        clearAbyssWardenState(memberId);
                        cancel();
                        return;
                    }
                    Location center = wither.getLocation().add(0.0, 1.0, 0.0);
                    world.spawnParticle(Particle.SQUID_INK, center,
                            Math.max(2, 18 - tick), 0.45, 0.65, 0.45, 0.035);
                    world.spawnParticle(Particle.DUST, center, 8,
                            0.4, 0.6, 0.4, 0.0,
                            new Particle.DustOptions(org.bukkit.Color.fromRGB(15, 45, 145), 1.5f));
                    tick++;
                }
            }.runTaskTimer(this, 0L, 1L);
        }
        owner.getWorld().playSound(owner.getLocation(),
                Sound.BLOCK_SCULK_SHRIEKER_SHRIEK, 0.8f, 0.7f);
        owner.sendMessage(ChatColor.DARK_PURPLE + member.getName()
                + " is returning to the Abyss.");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onAbyssWitherEffect(EntityPotionEffectEvent event) {
        if (event.getNewEffect() == null
                || !event.getNewEffect().getType().equals(org.bukkit.potion.PotionEffectType.WITHER)) {
            return;
        }
        Long expiresAt = abyssIgrisWitherEffectAt.get(event.getEntity().getUniqueId());
        if (expiresAt == null) return;
        if (expiresAt <= System.currentTimeMillis()) {
            abyssIgrisWitherEffectAt.remove(event.getEntity().getUniqueId());
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onAbyssWitherExplosion(EntityExplodeEvent event) {
        if (event.getEntity() instanceof Wither wither
                && abyssWardenOwners.containsKey(wither.getUniqueId())) {
            event.blockList().clear();
            return;
        }
        if (event.getEntity() instanceof WitherSkull skull
                && skull.getShooter() instanceof Wither wither
                && abyssWardenOwners.containsKey(wither.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onAbyssDarkness(EntityPotionEffectEvent event) {
        if (!(event.getEntity() instanceof Player player)
                || event.getNewEffect() == null
                || !event.getNewEffect().getType().equals(org.bukkit.potion.PotionEffectType.DARKNESS)) return;
        for (UUID wardenId : abyssWardenOwners.keySet()) {
            Entity entity = Bukkit.getEntity(wardenId);
            if (entity instanceof Warden warden && warden.isValid()
                    && warden.getWorld().equals(player.getWorld())
                    && warden.getLocation().distanceSquared(player.getLocation()) <= 400) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        Player converter = event.getPlayer();
        ItemStack dropped = event.getItemDrop().getItemStack();
        if (dropped.getType() != Material.WRITTEN_BOOK
                && dropped.getType() != Material.WRITABLE_BOOK) return;
        String name = artifactBookTitle(dropped);
        ItemStack reward = switch (name) {
            case "aether" -> createLegendaryWeapon("aether");
            case "singularity", "amethyst" -> createShard("singularity");
            case "abyss", "echo" -> createShard("abyss");
            default -> null;
        };
        if (reward == null) return;
        Item item = event.getItemDrop();
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!item.isValid() || item.isDead()) {
                    cancel();
                    return;
                }
                Location location = item.getLocation();
                for (Map.Entry<Location, Double> platform : artifactPlatforms.entrySet()) {
                    Location center = platform.getKey();
                    double dx = location.getX() - center.getX();
                    double dz = location.getZ() - center.getZ();
                    if (!location.getWorld().equals(center.getWorld())
                            || location.getBlockY() != center.getBlockY()
                            || dx * dx + dz * dz > platform.getValue() * platform.getValue()) continue;
                    item.remove();
                    Location outputLocation = converter.isOnline()
                            ? converter.getLocation() : location;
                    World outputWorld = outputLocation.getWorld();
                    Item rewardDrop = outputWorld.dropItem(outputLocation, reward);
                    rewardDrop.setPickupDelay(0);
                    rewardDrop.setOwner(converter.getUniqueId());
                    outputWorld.playSound(outputLocation, Sound.BLOCK_END_PORTAL_SPAWN,
                            0.9f, 1.15f);
                    outputWorld.spawnParticle(Particle.REVERSE_PORTAL,
                            outputLocation.clone().add(0.0, 0.5, 0.0), 40,
                            0.4, 0.6, 0.4, 0.08);
                    cancel();
                    return;
                }
            }
        }.runTaskTimer(this, 1L, 1L);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        String nickname = player.getPersistentDataContainer().get(nicknameKey, PersistentDataType.STRING);
        if (nickname != null) applyNickname(player, ChatColor.translateAlternateColorCodes('&', nickname));
        for (ItemStack item : player.getInventory().getContents()) renameAbyssShard(item);
        renameAbyssShard(player.getInventory().getItemInOffHand());
    }

    private void restoreHealth(Player player) {
        Double original = player.getPersistentDataContainer().get(originalHealthKey, PersistentDataType.DOUBLE);
        if (original == null) return;
        XAttribute.of("max_health").ifPresent(attribute -> {
            AttributeInstance maxHealth = player.getAttribute(attribute.get());
            if (maxHealth == null) return;
            maxHealth.setBaseValue(original);
            if (player.getHealth() > maxHealth.getValue()) player.setHealth(maxHealth.getValue());
            player.getPersistentDataContainer().remove(originalHealthKey);
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        charging.remove(event.getPlayer().getUniqueId());
        fallProtectionLeases.remove(event.getPlayer().getUniqueId());
        activeAetherLocks.remove(event.getPlayer().getUniqueId());
        activeAetherStorms.remove(event.getPlayer().getUniqueId());
        abyssShardHits.remove(event.getPlayer().getUniqueId());
        pendingVows.remove(event.getPlayer().getUniqueId());
        clearCooldownBar(event.getPlayer().getUniqueId());
        restoreHealth(event.getPlayer());
    }
}