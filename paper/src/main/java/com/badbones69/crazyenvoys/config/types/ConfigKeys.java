package com.badbones69.crazyenvoys.config.types;

import ch.jalu.configme.Comment;
import ch.jalu.configme.SettingsHolder;
import ch.jalu.configme.configurationdata.CommentsConfiguration;
import ch.jalu.configme.properties.Property;
import ch.jalu.configme.properties.PropertyInitializer;
import com.badbones69.crazyenvoys.api.enums.State;
import com.badbones69.crazyenvoys.config.beans.GuiProperty;
import java.util.List;
import static ch.jalu.configme.properties.PropertyInitializer.*;
import static ch.jalu.configme.properties.PropertyInitializer.newBeanProperty;

public class ConfigKeys implements SettingsHolder {

    protected ConfigKeys() {}

    @Override
    public void registerComments(CommentsConfiguration conf) {
        String[] header = {
                "Support: https://discord.gg/badbones-s-live-chat-182615261403283459",
                "Github: https://github.com/Crazy-Crew",
                "",
                "Issues: https://github.com/Crazy-Crew/CrazyEnvoys/issues",
                "Features: https://github.com/Crazy-Crew/CrazyEnvoys/issues",
                ""
        };

        String[] deprecation = {
                "",
                "Warning: This section is subject to change so it is considered deprecated.",
                "This is your warning before the change happens.",
                ""
        };

        conf.setComment("root", header);
    }

    @Comment({
            "Choose the language you prefer to use on your server!",
            "",
            "Currently Available:",
            " > en-US ( English )",
            "",
            "If you do not see your language above, You can contribute by modifying the current en-US.yml",
            "https://github.com/Crazy-Crew/CrazyEnvoys/blob/main/paper/src/main/resources/locale/en-US.yml",
            "Submit your finalized config using https://bin.bloom.host/ and send it to us in https://discord.gg/badbones-s-live-chat-182615261403283459",
            ""
    })
    public static final Property<String> locale_file = PropertyInitializer.newProperty("root.language", "en-US");

    @Comment({
            "A list of available hologram plugins:",
            " -> DecentHolograms",
            " -> FancyHologramsV3",
            " -> FancyHolograms",
            " -> CMI",
            " -> None",
            "",
            "If the option is set to blank, it'll pick whatever plugin it feels like picking.",
            "Set the value to None if you do not want any."
    })
    public static final Property<String> hologram_plugin = newProperty("root.hologram-plugin", "");

    @Comment({
            "This option will tell the plugin to send all messages as action bars or messages in chat.",
            "",
            "send_message -> sends messages in chat.",
            "send_actionbar -> sends messages in actionbar.",
            ""
    })
    public static final Property<State> message_state = newBeanProperty(State.class, "root.message-state", State.send_message);

    @Comment("The command prefix you want shown in front of commands!")
    public static final Property<String> command_prefix = PropertyInitializer.newProperty("root.command_prefix", "<dark_gray>[<light_purple>CrazyEnvoys<dark_gray>]: ");

    @Comment("The console prefix you want shown when the logging messages show up!")
    public static final Property<String> console_prefix = PropertyInitializer.newProperty("root.console_prefix" ,"<dark_gray>[<red>CrazyEnvoys<dark_gray>] ");

    @Comment("Envoys will act as chests with items inside instead of adding to inventory.")
    public static final Property<Boolean> envoy_menu_open = PropertyInitializer.newProperty("envoys.open-chest.toggle", false);

    @Comment("Settings related to the menu opened when right clicking an envoy. Requires the option above to be true!")
    public static final Property<GuiProperty> envoy_menu = newBeanProperty(GuiProperty.class, "envoys.open-chest.menu", new GuiProperty("<red>Envoy Drops", 27));

    @Comment("Whether a block should fall when an envoy spawns.")
    public static final Property<Boolean> envoy_falling_block_toggle = newProperty("envoys.falling-blocks.toggle", true);

    @Comment("The block type falling when an envoy spawns.")
    public static final Property<String> envoy_falling_block_type = newProperty("envoys.falling-blocks.type", "beacon");

    @Comment("How high should the block spawn when an envoy spawns?")
    public static final Property<Integer> envoy_falling_height = newProperty("envoys.falling-blocks.height", 15);

    @Comment({
            "Whether to always spawn the max amount of crates possible set below, If the option is false. Spawn locations set using /envoy edit will instead spawn.",
            "Note: You should only use this if random-locations is false."
    })
    public static final Property<Boolean> envoys_max_drops_toggle = newProperty("envoys.generation.max-drops-toggle", false);

    @Comment("The max amount of crates that will spawn.")
    public static final Property<Integer> envoys_max_drops = newProperty("envoys.generation.max-drops-amount", 20);

    @Comment("The min amount of crates that will spawn.")
    public static final Property<Integer> envoys_min_drops = newProperty("envoys.generation.min-drops-amount", 7);

    @Comment({
            "This option will spawn a random number of envoys between min-drops-amount and max-drops-amount.",
            "Note: You must set max-drops-toggle to false otherwise this will not function."
    })
    public static final Property<Boolean> envoys_random_drops = newProperty("envoys.generation.random-drops", true);

    @Comment({
            "This option will spawn envoys at complete random",
            "Note: You need to use /envoy center at wherever you want the center to be.",
            "Second Note: You may have to tweak the options above."
    })
    public static final Property<Boolean> envoys_random_locations = newProperty("envoys.generation.random-locations.toggle", true);

    @Comment("The maximum distance the envoys will fall from the center.")
    public static final Property<Integer> envoys_max_radius = newProperty("envoys.generation.random-locations.max-radius", 300);

    @Comment("The minimum distance from the middle the envoys will fall from the center.")
    public static final Property<Integer> envoys_min_radius = newProperty("envoys.generation.random-locations.min-radius", 20);

    @Comment({
            "The blocks that envoys will not land on. Set to [] to allow every block.",
            "You can use block ids i.e. dirt_path, or block tags with a # in front i.e. '#minecraft:leaves'",
            "Block Tags: https://minecraft.wiki/w/Block_tag_(Java_Edition)",
            "Note: Only used by random-locations."
    })
    public static final Property<List<String>> envoys_blacklisted_blocks = newListProperty("envoys.generation.random-locations.blacklisted-blocks", List.of(
            "water",
            "lily_pad",
            "lava",
            "chorus_plant",
            "kelp_plant",
            "tall_grass",
            "chorus_flower",
            "sunflower",
            "iron_bars",
            "light_weighted_pressure_plate",
            "iron_trapdoor",
            "oak_trapdoor",
            "oak_fence",
            "oak_fence_gate",
            "acacia_fence",
            "birch_fence",
            "dark_oak_fence",
            "jungle_fence",
            "nether_brick_fence",
            "spruce_fence",
            "acacia_fence_gate",
            "birch_fence_gate",
            "dark_oak_fence_gate",
            "jungle_fence_gate",
            "spruce_fence_gate",
            "glass_pane",
            "stone_slab"
    ));

    @Comment("If all drop locations should be broadcast when an envoy starts.")
    public static final Property<Boolean> envoys_locations_broadcast = newProperty("envoys.broadcast", false);

    @Comment({
            "This option decides whether to run envoys at an interval or on a schedule.",
            "Note: If the option is false, It will only start via a command or a player's flare."
    })
    public static final Property<Boolean> envoys_run_time_toggle = newProperty("envoys.schedule.run-time.toggle", true);

    @Comment("This option decides how long the envoy event should last.")
    public static final Property<String> envoys_run_time = newProperty("envoys.schedule.run-time.value", "5m");

    @Comment("This option decides if the envoy event has a cooldown i.e 59 minutes or activates at a specific time of day.")
    public static final Property<Boolean> envoys_countdown = newProperty("envoys.schedule.countdown.toggle", true);

    @Comment("The time till the envoy event will happen again.")
    public static final Property<String> envoys_cooldown = newProperty("envoys.schedule.countdown.time", "1h");

    @Comment("A specified time of the day that an envoy will happen. Please use 1-12 for hours and 0-59 for minutes.")
    public static final Property<String> envoys_time = newProperty("envoys.schedule.countdown.timestamp", "2:00 AM");

    @Comment("If the envoy event should spawn if the server is empty.")
    public static final Property<Boolean> envoys_ignore_empty_server = newProperty("envoys.schedule.ignore-empty-server", true);

    @Comment("If the envoy event should require a minimum number of players. This option is no longer required for the flare requirements.")
    public static final Property<Boolean> envoys_minimum_players_toggle = newProperty("envoys.required-players.default.toggle", false);

    @Comment("The minimum amount of players needed to start an envoy.")
    public static final Property<Integer> envoys_minimum_players_amount = newProperty("envoys.required-players.default.amount", 12);

    @Comment("If the flare should require a minimum amount of players.")
    public static final Property<Boolean> envoys_flare_minimum_players_toggle = newProperty("flare.required-players.toggle", false);

    @Comment("The minimum amount of players needed to use a flare.")
    public static final Property<Integer> envoys_flare_minimum_players_amount = newProperty("flare.required-players.amount", 6);

    @Comment("The name of the flare item.")
    public static final Property<String> envoys_flare_item_name = newProperty("flare.item.name", "<bold><gray>(<dark_red>!<gray>)</bold> <red>Flare");

    @Comment("The material of the flare item.")
    public static final Property<String> envoys_flare_item_type = newProperty("flare.item.type", "redstone_torch");

    @Comment("If the flare will glow.")
    public static final Property<Boolean> envoys_flare_item_glowing = newProperty("flare.item.glowing", false);

    @Comment("The lore of the flare item.")
    public static final Property<List<String>> envoys_flare_item_lore = newListProperty("flare.item.lore", List.of(
            "<gray>Right click me to",
            "<gray>start an envoy event."
    ));

    @Comment("The custom model data of the item.")
    public static final Property<Integer> envoys_flare_model_data = newProperty("flare.item.custom-model-data", -1);

    @Comment("If they are limited to use flares only in specified regions.")
    public static final Property<Boolean> envoys_flare_world_guard_toggle = newProperty("flare.support.worldguard.toggle", false);

    @Comment("The name of the regions you can use flares in.")
    public static final Property<List<String>> envoys_flare_world_guard_regions = newListProperty("flare.support.worldguard.regions", List.of(
            "Warzone"
    ));

    @Comment("Broadcast a message when a player picks up an envoy.")
    public static final Property<Boolean> envoys_announce_player_pickup = newProperty("envoys.announce-player-pickup", true);

    @Comment("If the player should wait before being able to grab another envoy.")
    public static final Property<Boolean> envoys_grab_cooldown_toggle = newProperty("envoys.grab-cooldown.toggle", false);

    @Comment("The amount of time a player has to wait before grabbing another envoy.")
    public static final Property<String> envoys_grab_cooldown_timer = newProperty("envoys.grab-cooldown.time", "15s");

    @Comment("If there should be a grace period when an envoy spawns. What this means is the player will have to wait a certain amount of time.")
    public static final Property<Boolean> envoys_grace_period_toggle = newProperty("envoys.grace-period.toggle", false);

    @Comment("The time they have to wait to claim the envoy.")
    public static final Property<Integer> envoys_grace_period_timer = newProperty("envoys.grace-period.timer", 120);

    @Comment("The message shown above the envoy when the grace period is over.")
    public static final Property<String> envoys_grace_period_unlocked = newProperty("envoys.grace-period.message", "<red>Ready to claim.");

    @Comment("The unit of time to show at the end of the countdown since it's in seconds. The space is required!")
    public static final Property<String> envoys_grace_period_time_unit = newProperty("envoys.grace-period.time-unit", " seconds.");

    @Comment("If the broadcast messages are only in specific worlds.")
    public static final Property<Boolean> envoys_world_messages = newProperty("envoys.world-messages.toggle", false);

    @Comment("The worlds you wish to have messages show up in.")
    public static final Property<List<String>> envoys_allowed_worlds = newListProperty("envoys.world-messages.worlds", List.of(
            "world"
    ));

    @Comment("Pick what time stamps the warning messages will appear at.")
    public static final Property<List<String>> envoys_warnings = newListProperty("envoys.warnings", List.of(
            "30m",
            "15m",
            "10m",
            "1m",
            "30s",
            "20s",
            "10s",
            "5s",
            "3s",
            "1s"
    ));

    @Comment("Pick which messages are influenced by the ignore functionality (/envoy ignore)")
    public static final Property<Boolean> envoys_ignore_behaviour_ended = newProperty("envoys.ignore-behaviour.ended", false);
    public static final Property<Boolean> envoys_ignore_behaviour_warning = newProperty("envoys.ignore-behaviour.warning", false);
    public static final Property<Boolean> envoys_ignore_behaviour_not_enough_players = newProperty("envoys.ignore-behaviour.not-enough-players", false);
    public static final Property<Boolean> envoys_ignore_behaviour_no_spawn_locations_found = newProperty("envoys.ignore-behaviour.no-spawn-locations-found", false);
    public static final Property<Boolean> envoys_ignore_behaviour_started = newProperty("envoys.ignore-behaviour.started", false);
    public static final Property<Boolean> envoys_ignore_behaviour_started_player = newProperty("envoys.ignore-behaviour.started-player", false);
    public static final Property<Boolean> envoys_ignore_behaviour_envoys_remaining = newProperty("envoys.ignore-behaviour.envoys-remaining", true);
}