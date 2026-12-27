package com.badbones69.crazyenvoys.api;

import ch.jalu.configme.SettingsManager;
import com.Zrips.CMI.Modules.ModuleHandling.CMIModule;
import com.badbones69.crazyenvoys.CrazyEnvoys;
import com.badbones69.crazyenvoys.Methods;
import com.badbones69.crazyenvoys.api.enums.Files;
import com.badbones69.crazyenvoys.api.enums.Messages;
import com.badbones69.crazyenvoys.api.enums.PersistentKeys;
import com.badbones69.crazyenvoys.api.enums.other.Plugins;
import com.badbones69.crazyenvoys.api.events.EnvoyEndEvent;
import com.badbones69.crazyenvoys.api.events.EnvoyEndEvent.EnvoyEndReason;
import com.badbones69.crazyenvoys.api.events.EnvoyStartEvent;
import com.badbones69.crazyenvoys.api.events.EnvoyStartEvent.EnvoyStartReason;
import com.badbones69.crazyenvoys.api.objects.CoolDownSettings;
import com.badbones69.crazyenvoys.api.objects.EditorSettings;
import com.badbones69.crazyenvoys.api.objects.FlareSettings;
import com.badbones69.crazyenvoys.api.objects.LocationSettings;
import com.badbones69.crazyenvoys.api.objects.misc.Tier;
import com.badbones69.crazyenvoys.config.ConfigManager;
import com.badbones69.crazyenvoys.config.types.ConfigKeys;
import com.badbones69.crazyenvoys.listeners.timer.CountdownTimer;
import com.badbones69.crazyenvoys.support.claims.WorldGuardSupport;
import com.badbones69.crazyenvoys.support.holograms.HologramManager;
import com.badbones69.crazyenvoys.support.holograms.types.CMIHologramsSupport;
import com.badbones69.crazyenvoys.support.holograms.types.DecentHologramsSupport;
import com.badbones69.crazyenvoys.support.holograms.types.fancyholograms.FancyHologramsV2Support;
import com.badbones69.crazyenvoys.support.holograms.types.fancyholograms.FancyHologramsV3Support;
import com.badbones69.crazyenvoys.util.MiscUtils;
import com.ryderbelserion.fusion.core.api.enums.Level;
import com.ryderbelserion.fusion.paper.FusionPaper;
import com.ryderbelserion.fusion.paper.files.PaperFileManager;
import com.ryderbelserion.fusion.paper.files.types.PaperCustomFile;
import com.ryderbelserion.fusion.paper.builders.folia.FoliaScheduler;
import com.ryderbelserion.fusion.paper.builders.folia.Scheduler;
import com.ryderbelserion.fusion.paper.utils.ItemUtils;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.audience.Audience;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ItemType;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.PluginManager;
import org.jetbrains.annotations.NotNull;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class CrazyManager {

    private @NotNull final CrazyEnvoys plugin = CrazyEnvoys.get();

    private @NotNull final Server server = this.plugin.getServer();

    private @NotNull final PluginManager pluginManager = this.server.getPluginManager();

    private @NotNull final FusionPaper fusion = this.plugin.getFusion();

    private @NotNull final SettingsManager config = ConfigManager.getConfig();

    private @NotNull final PaperFileManager fileManager = this.plugin.getFileManager();

    private @NotNull final FlareSettings flareSettings = this.plugin.getFlareSettings();

    private @NotNull final EditorSettings editorSettings = this.plugin.getEditorSettings();

    private @NotNull final CoolDownSettings coolDownSettings = this.plugin.getCoolDownSettings();

    private @NotNull final LocationSettings locationSettings = this.plugin.getLocationSettings();
    
    private CountdownTimer countdownTimer;

    private ScheduledTask runTimeTask;
    private ScheduledTask coolDownTask;
    private Calendar nextEnvoy;
    private Calendar envoyTimeLeft;
    private boolean envoyActive = false;
    private boolean autoTimer = true;
    private WorldGuardSupport worldGuardSupportVersion;
    private HologramManager holograms;
    private Location center;
    private String centerString;

    private final Map<Block, Tier> activeEnvoys = new HashMap<>();
    private final Map<Location, ScheduledTask> activeSignals = new HashMap<>();

    private final Map<Entity, Block> fallingBlocks = new HashMap<>();

    private final List<Tier> tiers = new ArrayList<>();
    private final List<Tier> cachedChances = new ArrayList<>();
    private final Set<Material> blacklistedBlocks = new HashSet<>();
    private final List<UUID> ignoreMessages = new ArrayList<>();
    private final List<Calendar> warnings = new ArrayList<>();

    /**
     * Run this when you are starting up the server.
     */
    public void load() {
        loadEnvoys();
    }

    private void getEnvoyTime(Calendar cal) {
        String time = this.config.getProperty(ConfigKeys.envoys_time);

        int hour = Integer.parseInt(time.split(" ")[0].split(":")[0]);
        int min = Integer.parseInt(time.split(" ")[0].split(":")[1]);

        int calender = Calendar.AM;

        if (time.split(" ")[1].equalsIgnoreCase("PM")) calender = Calendar.PM;

        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.getTime(); // Without this makes the hours not change for some reason.
        cal.set(Calendar.MINUTE, min);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.AM_PM, calender);

        if (cal.before(Calendar.getInstance())) cal.set(Calendar.DAY_OF_MONTH, cal.get(Calendar.DAY_OF_MONTH) + 1);
    }

    /**
     * Run this when you need to reload the plugin or shut it down.
     */
    public void reload(boolean serverStop) {
        if (serverStop) {
            removeAllEnvoys(true);

            Files.users.getConfiguration().set("Next-Envoy", getNextEnvoy().getTimeInMillis());
            Files.users.save();

            this.locationSettings.clearSpawnLocations();

            this.coolDownSettings.clearCoolDowns();

            return;
        }

        ConfigManager.refresh();

        removeAllEnvoys(false);

        Files.users.getConfiguration().set("Next-Envoy", getNextEnvoy().getTimeInMillis());
        Files.users.save();

        this.locationSettings.clearSpawnLocations();

        this.coolDownSettings.clearCoolDowns();

        loadEnvoys();
    }

    private void loadEnvoys() {
        // Clear all spawn locations.
        this.locationSettings.clearSpawnLocations();

        this.blacklistedBlocks.clear();
        this.cachedChances.clear();

        final FileConfiguration users = Files.users.getConfiguration();

        this.envoyTimeLeft = Calendar.getInstance();

        // Populate the array list.
        this.locationSettings.populateMap();

        if (!this.locationSettings.getFailedLocations().isEmpty()) {
            this.fusion.log(Level.WARNING, "Failed to load {} locations and will reattempt in 10s.", this.locationSettings.getFailedLocations().size());
        }

        if (Calendar.getInstance().after(getNextEnvoy())) setEnvoyActive(false);

        loadCenter();

        if (this.config.getProperty(ConfigKeys.envoys_run_time_toggle)) {
            Calendar cal = Calendar.getInstance();

            if (this.config.getProperty(ConfigKeys.envoys_countdown)) {
                this.autoTimer = true;

                cal.setTimeInMillis(users.getLong("Next-Envoy"));

                if (Calendar.getInstance().after(cal)) cal.setTimeInMillis(getEnvoyCooldown().getTimeInMillis());
            } else {
                this.autoTimer = false;

                getEnvoyTime(cal);
            }

            this.nextEnvoy = cal;

            startEnvoyCountDown();

            resetWarnings();
        } else {
            this.nextEnvoy = Calendar.getInstance();
        }

        //================================== Tiers Load ==================================//
        this.tiers.clear();

        final Path dataPath = this.plugin.getDataPath();

        for (final Path path : this.fusion.getFilesByPath(dataPath.resolve("tiers"), ".yml")) {
            final Optional<PaperCustomFile> file = this.fileManager.getPaperFile(path);

            if (file.isEmpty()) continue;

            final PaperCustomFile customFile = file.get();

            final YamlConfiguration configuration = customFile.getConfiguration();

            final Tier tier = new Tier(
                    configuration.getBoolean("Settings.Claim-Permission", false),
                    configuration.getString("Settings.Claim-Permission-Name", ""),
                    configuration.getBoolean("Settings.Use-Chance", false),
                    configuration.getInt("Settings.Spawn-Chance", 30),
                    configuration.getBoolean("Settings.Bulk-Prizes.Toggle", false),
                    configuration.getBoolean("Settings.Bulk-Prizes.Random", false),
                    configuration.getInt("Settings.Bulk-Prizes.Max-Bulk", 1),
                    configuration.getBoolean("Settings.Hologram-Toggle", false),
                    configuration.getInt("Settings.Hologram-Range", 8),
                    configuration.getDouble("Settings.Hologram-Height", 1.5),
                    configuration.getStringList("Settings.Hologram"),
                    configuration,
                    path
                    );

            this.tiers.add(tier);

            cleanLocations();
        }

        // Loading the blacklisted blocks.
        loadBlacklistedBlocks();

        if (Plugins.worldguard.isEnabled() && Plugins.worldedit.isEnabled()) {
            this.worldGuardSupportVersion = new WorldGuardSupport();
        }

        loadHolograms();

        this.locationSettings.fixLocations();

        this.flareSettings.load();
    }

    /**
     * Load the blocks that random envoys will not land on.
     */
    private void loadBlacklistedBlocks() {
        for (final String value : this.config.getProperty(ConfigKeys.envoys_blacklisted_blocks)) {
            if (value.startsWith("#")) {
                final NamespacedKey key = NamespacedKey.fromString(value.substring(1));
                final Tag<Material> tag = key == null ? null : this.server.getTag(Tag.REGISTRY_BLOCKS, key, Material.class);

                if (tag == null) {
                    this.plugin.getComponentLogger().warn("The block tag {} in blacklisted-blocks does not exist.", value);

                    continue;
                }

                this.blacklistedBlocks.addAll(tag.getValues());

                continue;
            }

            final Material material = Material.matchMaterial(value);

            if (material == null || !material.isBlock()) {
                this.plugin.getComponentLogger().warn("The block {} in blacklisted-blocks does not exist.", value);

                continue;
            }

            this.blacklistedBlocks.add(material);
        }
    }

    /**
     * Load the holograms.
     */
    public void loadHolograms() {
        final String pluginName = this.config.getProperty(ConfigKeys.hologram_plugin).toLowerCase();

        switch (pluginName) {
            case "decentholograms" -> {
                if (!Plugins.decent_holograms.isEnabled()) return;

                if (this.holograms != null && this.holograms.getName().equalsIgnoreCase("DecentHolograms")) { // we don't need to do anything.
                    return;
                }

                this.holograms = new DecentHologramsSupport();
            }

            case "fancyholograms" -> {
                if (!Plugins.fancy_holograms.isEnabled()) return;

                this.holograms = new FancyHologramsV2Support();
            }

            case "fancyholograms-v3" -> {
                final Plugins hologram = Plugins.fancy_holograms;

                if (!hologram.isEnabled()) return;

                if (!hologram.isClassPresent("com.fancyinnovations.fancyholograms.api.FancyHolograms")) {
                    this.holograms = new FancyHologramsV2Support();

                    return;
                }

                this.holograms = new FancyHologramsV3Support();
            }

            case "cmi" -> {
                if (!Plugins.cmi.isEnabled() && !CMIModule.holograms.isEnabled()) return;

                this.holograms = new CMIHologramsSupport();
            }

            case "none" -> {}

            default -> {
                if (Plugins.decent_holograms.isEnabled()) {
                    if (this.holograms == null) {
                        this.holograms = new DecentHologramsSupport();
                    }

                    break;
                }

                if (Plugins.cmi.isEnabled() && !CMIModule.holograms.isEnabled()) {
                    this.holograms = new CMIHologramsSupport();

                    break;
                }

                final Plugins hologram = Plugins.fancy_holograms;

                if (hologram.isEnabled()) {
                    this.holograms = hologram.isClassPresent("com.fancyinnovations.fancyholograms.api.FancyHolograms") ? new FancyHologramsV3Support() : new FancyHologramsV2Support();
                }
            }
        }

        if (this.holograms == null) {
            List.of(
                    "There was no hologram plugin found on the server. If you are using CMI",
                    "Please make sure you enabled the hologram module in modules.yml",
                    "You can run /crazyenvoys reload if using CMI otherwise restart your server."
            ).forEach(line -> this.fusion.log(Level.WARNING, line));

            return;
        }

        this.fusion.log(Level.WARNING, "{} support has been enabled.", this.holograms.getName());
    }

    /**
     * Used when the plugin starts to control the count-down and when the event starts
     */
    public void startEnvoyCountDown() {
        cancelEnvoyCooldownTime();

        this.coolDownTask = new FoliaScheduler(this.plugin, Scheduler.global_scheduler) {
            @Override
            public void run() {
                if (!isEnvoyActive()) {
                    final Calendar cal = Calendar.getInstance();

                    cal.clear(Calendar.MILLISECOND);

                    // Ryder Start
                    int online = server.getOnlinePlayers().size();

                    if (online == 0 && config.getProperty(ConfigKeys.envoys_ignore_empty_server)) return;
                    // Ryder End
                    for (Calendar warn : getWarnings()) {
                        Calendar check = Calendar.getInstance();

                        check.setTimeInMillis(warn.getTimeInMillis());
                        check.clear(Calendar.MILLISECOND);

                        if (check.compareTo(cal) == 0) {
                            Messages.warning.broadcast(config.getProperty(ConfigKeys.envoys_ignore_behaviour_warning), Map.of(
                                    "{time}", getNextEnvoyTime()
                            ));
                        }
                    }

                    Calendar next = Calendar.getInstance();
                    next.setTimeInMillis(getNextEnvoy().getTimeInMillis());
                    next.clear(Calendar.MILLISECOND);

                    if (next.compareTo(cal) <= 0 && !isEnvoyActive()) {
                        if (config.getProperty(ConfigKeys.envoys_minimum_players_toggle)) {
                            if (online < config.getProperty(ConfigKeys.envoys_minimum_players_amount)) {
                                Messages.not_enough_players.broadcast(config.getProperty(ConfigKeys.envoys_ignore_behaviour_not_enough_players), Map.of(
                                        "{amount}", String.valueOf(online)
                                ));

                                setNextEnvoy(getEnvoyCooldown());

                                resetWarnings();

                                return;
                            }
                        }

                        if (config.getProperty(ConfigKeys.envoys_random_locations) && center.getWorld() == null) {
                            fusion.log(Level.WARNING, "The envoy center world cannot be found, the envoy has been cancelled. Center: {}", centerString);

                            setNextEnvoy(getEnvoyCooldown());

                            resetWarnings();

                            return;
                        }

                        EnvoyStartEvent event = new EnvoyStartEvent(autoTimer ? EnvoyStartReason.AUTO_TIMER : EnvoyStartReason.SPECIFIED_TIME);

                        pluginManager.callEvent(event);

                        if (!event.isCancelled()) startEnvoyEvent(null);
                    }
                }
            }
        }.runAtFixedRate( 20, 20);
    }

    /**
     * @param block The location you want the tier from.
     * @return The tier that location is.
     */
    public Tier getTier(Block block) {
        return this.activeEnvoys.get(block);
    }

    /**
     * @return True if the envoy event is currently happening and false if not.
     */
    public boolean isEnvoyActive() {
        return this.envoyActive;
    }

    /**
     * Despawns all the active crates.
     */
    public void removeAllEnvoys(final boolean serverStop) {
        this.envoyActive = false;

        cleanLocations();

        for (Block block : getActiveEnvoys()) {
            if (!block.getChunk().isLoaded()) block.getChunk().load();

            block.setType(Material.AIR);

            stopSignalFlare(block.getLocation());
        }

        this.fallingBlocks.keySet().forEach(Entity :: remove);

        if (this.holograms != null) this.holograms.purge(serverStop);

        this.fallingBlocks.clear();
        this.activeEnvoys.clear();
    }

    public WorldGuardSupport getWorldGuardPluginSupport() {
        return this.worldGuardSupportVersion;
    }

    public final HologramManager getHolograms() {
        return this.holograms;
    }

    /**
     * @return All the envoys that are active.
     */
    public Set<Block> getActiveEnvoys() {
        return this.activeEnvoys.keySet();
    }

    /**
     * @param block The location you are checking.
     * @return Turn if it is and false if not.
     */
    public boolean isActiveEnvoy(Block block) {
        return this.activeEnvoys.containsKey(block);
    }

    /**
     * @param block The location you wish to add.
     */
    public void addActiveEnvoy(Block block, Tier tier) {
        this.activeEnvoys.put(block, tier);
    }

    /**
     * @param block The location you wish to remove.
     */
    public void removeActiveEnvoy(Block block) {
        this.activeEnvoys.remove(block);
    }

    /**
     * @return The next envoy time as a calendar.
     */
    public Calendar getNextEnvoy() {
        return this.nextEnvoy;
    }

    /**
     * @param cal A calendar that has the next time the envoy will happen.
     */
    public void setNextEnvoy(Calendar cal) {
        this.nextEnvoy = cal;
    }

    /**
     * @return The time till the next envoy.
     */
    public String getNextEnvoyTime() {
        String message = Methods.convertTimeToString(getNextEnvoy());

        if (message.equals("0" + Messages.second.getString())) message = Messages.on_going.getString();

        return message;
    }

    public String getNextEnvoyHourTime() {
        final Calendar calendar = getNextEnvoy();

        return LocalDateTime.ofInstant(calendar.toInstant(), ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm:ss", Locale.US));
    }

    /**
     * @return All falling blocks are currently going.
     */
    public Map<Entity, Block> getFallingBlocks() {
        return this.fallingBlocks;
    }

    /**
     * @param entity Remove a falling block from the list.
     */
    public void removeFallingBlock(Entity entity) {
        this.fallingBlocks.remove(entity);
    }

    /**
     * Call when you want to set the new warning.
     */
    public void resetWarnings() {
        this.warnings.clear();

        this.config.getProperty(ConfigKeys.envoys_warnings).forEach(time -> addWarning(makeWarning(time)));
    }

    /**
     * @param cal When adding a new warning.
     */
    public void addWarning(Calendar cal) {
        this.warnings.add(cal);
    }

    /**
     * @return All the current warnings.
     */
    public List<Calendar> getWarnings() {
        return this.warnings;
    }

    /**
     * @param time The new time for the warning.
     * @return The new time as a calendar
     */
    public Calendar makeWarning(String time) {
        Calendar cal = Calendar.getInstance();

        cal.setTimeInMillis(getNextEnvoy().getTimeInMillis());

        for (String i : time.split(" ")) {
            if (i.contains("d")) {
                cal.add(Calendar.DATE, -Integer.parseInt(i.replace("d", "")));
            } else if (i.contains("h")) {
                cal.add(Calendar.HOUR, -Integer.parseInt(i.replace("h", "")));
            } else if (i.contains("m")) {
                cal.add(Calendar.MINUTE, -Integer.parseInt(i.replace("m", "")));
            } else if (i.contains("s")) {
                cal.add(Calendar.SECOND, -Integer.parseInt(i.replace("s", "")));
            }
        }

        return cal;
    }

    /**
     * @return The time left in the current envoy event.
     */
    public String getEnvoyRunTimeLeft() {
        String message = Methods.convertTimeToString(this.envoyTimeLeft);

        if (message.equals("0" + Messages.second.getString())) message = Messages.not_running.getString();

        return message;
    }

    /**
     * Call when the run time needs canceled.
     */
    public void cancelEnvoyRunTime() {
        try {
            this.runTimeTask.cancel();
        } catch (Exception ignored) {}
    }

    /**
     * Call when the cool downtime needs canceled.
     */
    public void cancelEnvoyCooldownTime() {
        try {
            this.coolDownTask.cancel();
        } catch (Exception ignored) {}
    }

    public List<Block> generateSpawnLocations() {
        int maxSpawns;

        if (this.config.getProperty(ConfigKeys.envoys_max_drops_toggle)) {
            maxSpawns = this.config.getProperty(ConfigKeys.envoys_max_drops);
        } else if (this.config.getProperty(ConfigKeys.envoys_random_drops)) {
            // Generates a random number between the min and max settings
            maxSpawns = ThreadLocalRandom.current().nextInt(this.config.getProperty(ConfigKeys.envoys_max_drops) + 1 - this.config.getProperty(ConfigKeys.envoys_min_drops)) + this.config.getProperty(ConfigKeys.envoys_min_drops);
        } else {
            maxSpawns = this.config.getProperty(ConfigKeys.envoys_random_locations) ? this.config.getProperty(ConfigKeys.envoys_max_drops) : this.locationSettings.getActiveLocations().size();
        }

        if (maxSpawns > (Math.pow(this.config.getProperty(ConfigKeys.envoys_max_radius) * 2, 2) - Math.pow((this.config.getProperty(ConfigKeys.envoys_min_radius) * 2 + 1), 2))) {
            maxSpawns = (int) (Math.pow(this.config.getProperty(ConfigKeys.envoys_max_radius) * 2, 2) - Math.pow((this.config.getProperty(ConfigKeys.envoys_min_radius) * 2 + 1), 2));

            this.fusion.log(Level.WARNING, "Crate spawn amount is larger than the area that was provided. Spawning %s crates instead.", maxSpawns);
        }

        if (this.config.getProperty(ConfigKeys.envoys_random_locations)) {
            if (!testCenter()) return new ArrayList<>();

            List<Block> minimumRadiusBlocks = getBlocks(this.center.clone(), this.config.getProperty(ConfigKeys.envoys_min_radius));

            // The area may not hold enough valid blocks, so never search forever on the main thread.
            int attempts = maxSpawns * 100;

            while (this.locationSettings.getDropLocations().size() < maxSpawns && attempts-- > 0) {
                int maxRadius = this.config.getProperty(ConfigKeys.envoys_max_radius);
                Location location = this.center.clone();
                location.add(-(maxRadius) + ThreadLocalRandom.current().nextInt(maxRadius * 2), 0, -(maxRadius) + ThreadLocalRandom.current().nextInt(maxRadius * 2));
                location = location.getWorld().getHighestBlockAt(location).getLocation();

                if (!location.getChunk().isLoaded() && !location.getChunk().load()) continue;

                if (location.getBlockY() <= location.getWorld().getMinHeight() ||
                        minimumRadiusBlocks.contains(location.getBlock()) || minimumRadiusBlocks.contains(location.clone().add(0, 1, 0).getBlock()) ||
                        this.locationSettings.getDropLocations().contains(location.getBlock()) || this.locationSettings.getDropLocations().contains(location.clone().add(0, 1, 0).getBlock()) ||
                        this.blacklistedBlocks.contains(location.getBlock().getType())) continue;

                Block block = location.getBlock();

                if (block.getType() != Material.AIR) block = block.getLocation().add(0, 1, 0).getBlock();

                this.locationSettings.addDropLocations(block);
            }

            if (this.locationSettings.getDropLocations().size() < maxSpawns) {
                this.plugin.getComponentLogger().warn("Only {} of {} random locations were found, try a bigger max-radius or fewer blacklisted-blocks.", this.locationSettings.getDropLocations().size(), maxSpawns);
            }

            Files.users.getConfiguration().set("Locations.Spawned", getBlockList(locationSettings.getDropLocations()));
            Files.users.save();
        } else {
            if (this.config.getProperty(ConfigKeys.envoys_max_drops_toggle) || this.config.getProperty(ConfigKeys.envoys_random_drops)) {
                if (this.locationSettings.getSpawnLocations().size() <= maxSpawns) {
                    this.locationSettings.addAllDropLocations(this.locationSettings.getSpawnLocations());
                } else {
                    while (this.locationSettings.getDropLocations().size() < maxSpawns) {
                        Block block = this.locationSettings.getSpawnLocations().get(ThreadLocalRandom.current().nextInt(this.locationSettings.getSpawnLocations().size()));

                        this.locationSettings.addDropLocations(block);
                    }
                }
            } else {
                this.locationSettings.addAllDropLocations(this.locationSettings.getSpawnLocations());
            }
        }

        Messages.envoy_locations.broadcast(this.config.getProperty(ConfigKeys.envoys_locations_broadcast), "envoy.locations", Map.of(
                "{locations}", getStringBuilder().toString().translateEscapes()
        ));

        return this.locationSettings.getDropLocations();
    }

    @NotNull
    private StringBuilder getStringBuilder() {
        StringBuilder locations = new StringBuilder();

        int x = 1;

        for (final Block block : this.locationSettings.getDropLocations()) {
            final Map<String, String> placeholders = new HashMap<>();

            placeholders.put("{id}", String.valueOf(x));
            placeholders.put("{world}", block.getWorld().getName());
            placeholders.put("{x}", String.valueOf(block.getX()));
            placeholders.put("{y}", String.valueOf(block.getY()));
            placeholders.put("{z}", String.valueOf(block.getZ()));

            locations.append(Messages.location_format.getMessage(Audience.empty(), placeholders).translateEscapes());

            x += 1;
        }

        return locations;
    }

    /**
     * Starts the envoy event.
     *
     * @return true if the event started successfully and false if it had an issue.
     */
    public boolean startEnvoyEvent() {
        return startEnvoyEvent(null);
    }

    /**
     * Starts the envoy event.
     *
     * @return true if the event started successfully and false if it had an issue.
     */
    public boolean startEnvoyEvent(Player starter) {
        // Called before locations are generated due to it setting those locations to air and causing
        // crates to spawn in the ground when not using falling blocks.

        if (this.tiers.isEmpty()) {
            this.fusion.log(Level.ERROR, "<red>No tiers were found in the <yellow>tiers</yellow> folder, Please delete the folder to allow re-generating the examples.");

            return false;
        }

        removeAllEnvoys(false);

        List<Block> dropLocations = generateSpawnLocations();

        if (this.config.getProperty(ConfigKeys.envoys_random_drops) && isCenterUnloaded()) testCenter();

        if (dropLocations.isEmpty() || (this.config.getProperty(ConfigKeys.envoys_random_locations) && isCenterUnloaded())) {
            setNextEnvoy(getEnvoyCooldown());

            resetWarnings();

            EnvoyEndEvent event = new EnvoyEndEvent(EnvoyEndReason.NO_LOCATIONS_FOUND);

            this.pluginManager.callEvent(event);

            Messages.no_spawn_locations_found.broadcast(this.config.getProperty(ConfigKeys.envoys_ignore_behaviour_no_spawn_locations_found));

            return false;
        }

        for (UUID uuid : this.editorSettings.getEditors()) {
            Player player = this.server.getPlayer(uuid);

            this.editorSettings.removeFakeBlocks();

            if (player != null) {
                player.getInventory().removeItem(new ItemStack(Material.BEDROCK, 1));

                Messages.kicked_from_editor_mode.sendMessage(player);
            }
        }

        this.editorSettings.getEditors().clear();

        setEnvoyActive(true);

        int max = dropLocations.size();

        final Map<String, String> placeholders = new HashMap<>();

        placeholders.put("{amount}", String.valueOf(max));

        if (starter != null) {
            placeholders.put("{starter}", starter.getName());

            Messages.started_player.broadcast(this.config.getProperty(ConfigKeys.envoys_ignore_behaviour_started_player), placeholders);
        } else {
            Messages.started.broadcast(this.config.getProperty(ConfigKeys.envoys_ignore_behaviour_started), placeholders);
        }

        if (this.config.getProperty(ConfigKeys.envoys_grace_period_toggle)) {
            this.countdownTimer = new CountdownTimer(this.plugin, this.config.getProperty(ConfigKeys.envoys_grace_period_timer));

            this.countdownTimer.scheduleTimer();
        }

        for (Block block : dropLocations) {
            if (block == null) continue;

            // Spawn on the region scheduler so the block is placed on the thread that owns its
            // location (required on Folia). The location cleaner is scheduled first in removeAllEnvoys,
            // so this runs after the old blocks are set to air instead of being wiped by them.
            new FoliaScheduler(this.plugin, block.getLocation()) {
                @Override
                public void run() {
                    spawnEnvoy(block);
                }
            }.runNextTick();
        }

        this.runTimeTask = new FoliaScheduler(this.plugin, Scheduler.global_scheduler) {
            @Override
            public void run() {
                EnvoyEndEvent event = new EnvoyEndEvent(EnvoyEndReason.OUT_OF_TIME);

                pluginManager.callEvent(event);

                Messages.ended.broadcast(config.getProperty(ConfigKeys.envoys_ignore_behaviour_ended));

                endEnvoyEvent();
            }
        }.runDelayed(getTimeSeconds(this.config.getProperty(ConfigKeys.envoys_run_time)) * 20L);

        this.envoyTimeLeft = getEnvoyRunTimeCalendar();

        return true;
    }

    /**
     * Spawns a single envoy crate at the given block.
     * Must be run on the region that owns the block's location.
     *
     * @param block The block to spawn the crate at.
     */
    private void spawnEnvoy(final Block block) {
        boolean spawnFallingBlock = false;

        if (this.config.getProperty(ConfigKeys.envoy_falling_block_toggle)) {
            for (Entity entity : Methods.getNearbyEntities(block.getLocation(), 40, 40, 40)) {
                if (entity instanceof Player) {
                    spawnFallingBlock = true;

                    break;
                }
            }
        }

        if (spawnFallingBlock) {
            final Chunk chunk = block.getChunk();

            if (!chunk.isLoaded()) chunk.load();

            final int fallingHeight = this.config.getProperty(ConfigKeys.envoy_falling_height);

            final ItemType itemType = ItemUtils.getItemType(this.config.getProperty(ConfigKeys.envoy_falling_block_type).toLowerCase());

            if (itemType != null) {
                FallingBlock fallingBlock = block.getWorld().spawn(block.getLocation().add(.5, fallingHeight, .5), FallingBlock.class);
                fallingBlock.setBlockData(itemType.createItemStack().getType().createBlockData());

                fallingBlock.setDropItem(false);
                fallingBlock.setHurtEntities(false);

                this.fallingBlocks.put(fallingBlock, block);
            }
        } else {
            Tier tier = pickRandomTier();

            final Chunk chunk = block.getChunk();

            if (!chunk.isLoaded()) chunk.load();

            block.setType(tier.getPlacedBlockMaterial());

            if (tier.isHoloEnabled() && this.holograms != null) this.holograms.createHologram(block.getLocation(), tier, MiscUtils.toString(block.getLocation()));

            addActiveEnvoy(block, tier);

            this.locationSettings.addActiveLocation(block);

            if (tier.getSignalFlareToggle() && chunk.isLoaded()) startSignalFlare(block.getLocation(), tier);
        }
    }

    /**
     * Ends the envoy event.
     */
    public void endEnvoyEvent() {
        removeAllEnvoys(false);

        setEnvoyActive(false);

        cancelEnvoyRunTime();

        if (this.config.getProperty(ConfigKeys.envoys_run_time_toggle)) {
            setNextEnvoy(getEnvoyCooldown());

            resetWarnings();
        }

        this.coolDownSettings.clearCoolDowns();
    }

    /**
     * Get a list of all the tiers.
     *
     * @return List of all the tiers.
     */
    public List<Tier> getTiers() {
        return this.tiers;
    }

    /**
     * Get a tier from its name.
     *
     * @param tierName The name of the tier.
     * @return Returns a tier or will return null if not tier is found.
     */
    public Tier getTier(String tierName) {
        for (Tier tier : this.tiers) {
            if (tier.getName().equalsIgnoreCase(tierName)) return tier;
        }

        return null;
    }

    /**
     * @param loc The location the signals will be at.
     * @param tier The tier the signal is.
     */
    public void startSignalFlare(final Location loc, final Tier tier) {
        final ScheduledTask task = new FoliaScheduler(this.plugin, loc) {
            @Override
            public void run() {
                firework(loc.clone().add(.5, 0, .5), tier);
            }
        }.runAtFixedRate(getTimeSeconds(tier.getSignalFlareTimer()) * 20L, getTimeSeconds(tier.getSignalFlareTimer()) * 20L);

        this.activeSignals.put(loc, task);
    }

    /**
     * @param loc The location that the signal is stopping.
     */
    public void stopSignalFlare(Location loc) {
        try {
            this.activeSignals.get(loc).cancel();
        } catch (Exception ignored) {}

        this.activeSignals.remove(loc);
    }

    /**
     * @return The center location for the random crates.
     */
    public Location getCenter() {
        return this.center;
    }

    /**
     * Sets the center location for the random crates.
     *
     * @param loc The new center location.
     */
    public void setCenter(Location loc) {
        this.center = loc;

        this.centerString = Methods.getUnBuiltLocation(this.center);

        Files.users.getConfiguration().set("Center", this.centerString);
        Files.users.save();
    }

    /**
     * Check if a player is ignoring the messages.
     *
     * @param uuid The player's UUID.
     * @return True if they are ignoring them and false if not.
     */
    public boolean isIgnoringMessages(UUID uuid) {
        return this.ignoreMessages.contains(uuid);
    }

    /**
     * Make a player ignore the messages.
     *
     * @param uuid The player's UUID.
     */
    public void addIgnorePlayer(UUID uuid) {
        this.ignoreMessages.add(uuid);
    }

    /**
     * Make a player stop ignoring the messages.
     *
     * @param uuid The player's UUID.
     */
    public void removeIgnorePlayer(UUID uuid) {
        this.ignoreMessages.remove(uuid);
    }

    /**
     * Used to clean all spawn locations and set them back to air.
     */
    public void cleanLocations() {
        List<Block> locations = new ArrayList<>(this.locationSettings.getActiveLocations());

        if (this.config.getProperty(ConfigKeys.envoys_random_locations)) {
            locations.addAll(getLocationsFromStringList(Files.users.getConfiguration().getStringList("Locations.Spawned")));
        } else {
            locations.addAll(this.locationSettings.getSpawnLocations());
        }

        for (final Block block : locations) {
            if (block == null) continue;

            new FoliaScheduler(this.plugin, block.getLocation()) {
                @Override
                public void run() {
                    final Chunk chunk = block.getChunk();

                    if (!chunk.isLoaded()) {
                        chunk.load();
                    }

                    block.setType(Material.AIR);

                    stopSignalFlare(block.getLocation());

                    if (holograms != null) holograms.purge(false);
                }
            }.runNextTick();
        }

        this.locationSettings.clearActiveLocations();
        this.locationSettings.clearDropLocations();

        Files.users.getConfiguration().set("Locations.Spawned", new ArrayList<>());
        Files.users.save();
    }

    private boolean testCenter() {
        if (isCenterUnloaded()) { // Check to make sure the center exist and if not try to load it again.
            this.fusion.log(Level.WARNING, "Attempting to fix Center location that failed.");
            
            loadCenter();

            if (isCenterUnloaded()) { // If center still doesn't exist then it cancels the event.
                this.fusion.log(Level.WARNING, "Debug Start");
                this.fusion.log(Level.WARNING, "Center String: \"{}'", centerString);
                this.fusion.log(Level.WARNING, "Location Object: \"{}'", center.toString());
                this.fusion.log(Level.WARNING, "World Exist: \"{}'", center.getWorld() != null);
                this.fusion.log(Level.WARNING, "Debug End");
                this.fusion.log(Level.WARNING, "Failed to fix Center. Will try again next event.");

                return false;
            } else {
                this.fusion.log(Level.WARNING, "Center has been fixed and will continue event.");
            }
        }

        return true;
    }

    private void loadCenter() {
        FileConfiguration users = Files.users.getConfiguration();

        if (users.contains("Center")) {
            this.centerString = users.getString("Center");

            if (this.centerString != null) this.center = Methods.getBuiltLocation(centerString);
        } else {
            this.center = this.server.getWorlds().getFirst().getSpawnLocation();
        }

        if (this.center.getWorld() == null) {
            this.fusion.log(Level.WARNING, "Failed to fix Center. Will try again next event.");
        }
    }

    private boolean isCenterUnloaded() {
        return this.center.getWorld() == null;
    }

    private void setEnvoyActive(boolean toggle) {
        this.envoyActive = toggle;
    }

    private Calendar getEnvoyCooldown() {
        Calendar cal = Calendar.getInstance();

        if (this.config.getProperty(ConfigKeys.envoys_countdown)) {
            String time = this.config.getProperty(ConfigKeys.envoys_cooldown);

            cal = Methods.getTimeFromString(time);
        } else {
            getEnvoyTime(cal);
        }

        return cal;
    }

    private Calendar getEnvoyRunTimeCalendar() {
        String time = this.config.getProperty(ConfigKeys.envoys_run_time).toLowerCase();

        return Methods.getTimeFromString(time);
    }

    private void firework(Location loc, Tier tier) {
        List<Color> colors = tier.getFireworkColors();

        Firework firework = loc.getWorld().spawn(loc, Firework.class);

        FireworkMeta fireworkMeta = firework.getFireworkMeta();

        fireworkMeta.addEffects(FireworkEffect.builder().with(FireworkEffect.Type.BALL_LARGE).withColor(colors).trail(true).flicker(false).build());
        fireworkMeta.setPower(1);
        firework.setFireworkMeta(fireworkMeta);

        PersistentDataContainer container = firework.getPersistentDataContainer();

        container.set(PersistentKeys.no_firework_damage.getNamespacedKey(), PersistentDataType.BOOLEAN, true);
    }

    //TODO find a better away of doing this as it causes crashes with big radius.
    private List<Block> getBlocks(Location location, int radius) {
        Location locations2 = location.clone();
        location.add(-radius, 0, -radius);
        locations2.add(radius, 0, radius);
        List<Block> locations = new ArrayList<>();

        int topBlockX = (Math.max(location.getBlockX(), locations2.getBlockX()));
        int bottomBlockX = (Math.min(location.getBlockX(), locations2.getBlockX()));
        int topBlockZ = (Math.max(location.getBlockZ(), locations2.getBlockZ()));
        int bottomBlockZ = (Math.min(location.getBlockZ(), locations2.getBlockZ()));

        if (location.getWorld() != null) {
            for (int x = bottomBlockX; x <= topBlockX; x++) {
                for (int z = bottomBlockZ; z <= topBlockZ; z++) {
                    locations.add(location.getWorld().getHighestBlockAt(x, z));
                }
            }
        }

        return locations;
    }

    private int getTimeSeconds(String time) {
        int seconds = 0;

        for (String i : time.split(" ")) {
            if (i.contains("d")) {
                seconds += Integer.parseInt(i.replace("d", "")) * 86400;
            } else if (i.contains("h")) {
                seconds += Integer.parseInt(i.replace("h", "")) * 3600;
            } else if (i.contains("m")) {
                seconds += Integer.parseInt(i.replace("m", "")) * 60;
            } else if (i.contains("s")) {
                seconds += Integer.parseInt(i.replace("s", ""));
            }
        }

        return seconds;
    }

    private Tier pickRandomTier() {
        if (this.cachedChances.isEmpty()) {
            for (Tier tier : this.tiers) {
                for (int i = 0; i < tier.getSpawnChance(); i++) {
                    this.cachedChances.add(tier);
                }
            }
        }

        return this.cachedChances.get(ThreadLocalRandom.current().nextInt(this.cachedChances.size()));
    }

    /**
     * @param location The location that you want to check.
     */
    public boolean isLocation(Location location) {
        for (Block block : this.locationSettings.getSpawnLocations()) {
            if (block.getLocation().equals(location)) return true;
        }

        return false;
    }

    public CountdownTimer getCountdownTimer() {
        return this.countdownTimer;
    }

    // Get world location.
    private List<String> getBlockList(List<Block> stringList) {
        List<String> strings = new ArrayList<>();

        for (Block block : stringList) {
            strings.add(Methods.getUnBuiltLocation(block.getLocation()));
        }

        return strings;
    }

    private List<Block> getLocationsFromStringList(List<String> locationsList) {
        List<Block> locations = new ArrayList<>();

        for (String location : locationsList) {
            locations.add(Methods.getBuiltLocation(location).getBlock());
        }

        return locations;
    }
}