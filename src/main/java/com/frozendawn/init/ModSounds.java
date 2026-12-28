package com.frozendawn.init;

import com.frozendawn.FrozenDawn;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, FrozenDawn.MOD_ID);

    private static DeferredHolder<SoundEvent, SoundEvent> register(String id) {
        return SOUNDS.register(id, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, id)));
    }

    public static final DeferredHolder<SoundEvent, SoundEvent> SHEPHERD_BLIP = register("entity.shepherd.blip");
    public static final DeferredHolder<SoundEvent, SoundEvent> CS1_DOCK_BOOT = register("block.cs1_dock.boot");
    public static final DeferredHolder<SoundEvent, SoundEvent> CS1_DOCK_REFUSE = register("block.cs1_dock.refuse");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLIND_ARCHITECT_CLICK = register("entity.blind_architect.click");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLIND_ARCHITECT_IDLE = register("entity.blind_architect.idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLIND_ARCHITECT_SEARCH = register("entity.blind_architect.search");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLIND_ARCHITECT_LOCK = register("entity.blind_architect.lock");
    public static final DeferredHolder<SoundEvent, SoundEvent> AIRLOCK_DOOR_OPEN = register("block.airlock.door_open");
    public static final DeferredHolder<SoundEvent, SoundEvent> AIRLOCK_DOOR_CLOSE = register("block.airlock.door_close");
    public static final DeferredHolder<SoundEvent, SoundEvent> AIRLOCK_PUMP_FILL = register("block.airlock.pump_fill");
    public static final DeferredHolder<SoundEvent, SoundEvent> AIRLOCK_PUMP_RECOVER = register("block.airlock.pump_recover");
    public static final DeferredHolder<SoundEvent, SoundEvent> AIRLOCK_READY = register("block.airlock.ready");
    public static final DeferredHolder<SoundEvent, SoundEvent> AIRLOCK_EVACUATED = register("block.airlock.evacuated");
    public static final DeferredHolder<SoundEvent, SoundEvent> AIRLOCK_REFUSE = register("block.airlock.refuse");
    public static final DeferredHolder<SoundEvent, SoundEvent> AIRLOCK_INTERRUPTED = register("block.airlock.interrupted");
    public static final DeferredHolder<SoundEvent, SoundEvent> AIRLOCK_VALVE = register("block.airlock.valve");

    public static final DeferredHolder<SoundEvent, SoundEvent> WIND_PHASE_ONE = register("ambient.wind_phase_one");
    public static final DeferredHolder<SoundEvent, SoundEvent> WIND_EARLY_FOREST = register("ambient.wind_early_forest");

    public static final DeferredHolder<SoundEvent, SoundEvent> WIND_LIGHT = SOUNDS.register("ambient.wind_light",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "ambient.wind_light")));

    public static final DeferredHolder<SoundEvent, SoundEvent> WIND_STRONG = SOUNDS.register("ambient.wind_strong",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "ambient.wind_strong")));
    public static final DeferredHolder<SoundEvent, SoundEvent> WIND_POST_MAEVE_LIGHT =
            register("ambient.wind_post_maeve_light");
    public static final DeferredHolder<SoundEvent, SoundEvent> WIND_POST_MAEVE_STRONG =
            register("ambient.wind_post_maeve_strong");
    public static final DeferredHolder<SoundEvent, SoundEvent> CYCLONE_SNOW = register("ambient.cyclone.snow");
    public static final DeferredHolder<SoundEvent, SoundEvent> CYCLONE_ROAR = register("ambient.cyclone.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> CYCLONE_ROOM = register("ambient.cyclone.room");
    public static final DeferredHolder<SoundEvent, SoundEvent> CYCLONE_BUFFET = register("ambient.cyclone.buffet");
    public static final DeferredHolder<SoundEvent, SoundEvent> BAROMETER_CYCLONE_WARNING = register("block.barometer.cyclone_warning");
    public static final DeferredHolder<SoundEvent, SoundEvent> BAROMETER_CYCLONE_CATASTROPHIC = register("block.barometer.cyclone_catastrophic");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILLPOINT_CHARGE =
            register("block.stillpoint_core.charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILLPOINT_FORM =
            register("block.stillpoint_core.form");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILLPOINT_HUM =
            register("block.stillpoint_core.hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILLPOINT_ENTER =
            register("block.stillpoint_core.enter");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILLPOINT_EXIT =
            register("block.stillpoint_core.exit");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILLPOINT_USE =
            register("block.stillpoint_core.use");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILLPOINT_EXHAUST =
            register("block.stillpoint_core.exhaust");

    public static final DeferredHolder<SoundEvent, SoundEvent> SHELTER_CREAK = SOUNDS.register("ambient.shelter_creak",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "ambient.shelter_creak")));

    public static final DeferredHolder<SoundEvent, SoundEvent> FLAG_FLUTTER = SOUNDS.register("ambient.flag_flutter",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "ambient.flag_flutter")));

    public static final DeferredHolder<SoundEvent, SoundEvent> ALARM_BEACON = SOUNDS.register("blocks.alarm_beacon",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "blocks.alarm_beacon")));

    public static final DeferredHolder<SoundEvent, SoundEvent> REACTOR_KLAXON = register("blocks.reactor_klaxon");
    public static final DeferredHolder<SoundEvent, SoundEvent> REACTOR_HUM = register("blocks.reactor_hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> GEIGER_CLICK = register("ui.geiger_click");
    public static final DeferredHolder<SoundEvent, SoundEvent> GEIGER_DENSE = register("ui.geiger_dense");
    public static final DeferredHolder<SoundEvent, SoundEvent> DOSIMETER_CHIRP = register("ui.dosimeter_chirp");
    public static final DeferredHolder<SoundEvent, SoundEvent> DOSIMETER_ALARM = register("ui.dosimeter_alarm");
    public static final DeferredHolder<SoundEvent, SoundEvent> REACTOR_SCRAM = register("blocks.reactor_scram");
    public static final DeferredHolder<SoundEvent, SoundEvent> REACTOR_STARTUP = register("blocks.reactor_startup");
    public static final DeferredHolder<SoundEvent, SoundEvent> REACTOR_SHUTDOWN = register("blocks.reactor_shutdown");
    public static final DeferredHolder<SoundEvent, SoundEvent> REACTOR_MELTDOWN_ALERT = register("blocks.reactor_meltdown_alert");
    public static final DeferredHolder<SoundEvent, SoundEvent> HYPERION_HUM = register("blocks.hyperion_hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> HYPERION_CHIRP = register("blocks.hyperion_chirp");
    public static final DeferredHolder<SoundEvent, SoundEvent> HYPERION_WARNING = register("blocks.hyperion_warning");
    public static final DeferredHolder<SoundEvent, SoundEvent> HYPERION_WHINE = register("blocks.hyperion_whine");
    public static final DeferredHolder<SoundEvent, SoundEvent> HYPERION_QUENCH = register("blocks.hyperion_quench");
    public static final DeferredHolder<SoundEvent, SoundEvent> HYPERION_VENT = register("blocks.hyperion_vent");
    public static final DeferredHolder<SoundEvent, SoundEvent> HYPERION_AFTERMATH = register("blocks.hyperion_aftermath");
    public static final DeferredHolder<SoundEvent, SoundEvent> HYPERION_ALL_CLEAR = register("blocks.hyperion_all_clear");
    public static final DeferredHolder<SoundEvent, SoundEvent> HYPERION_RING_CLANG = register("blocks.hyperion_ring_clang");
    public static final DeferredHolder<SoundEvent, SoundEvent> SFR_CRYO = register("blocks.sfr_cryo");
    public static final DeferredHolder<SoundEvent, SoundEvent> SFR_IGNITION = register("blocks.sfr_ignition");
    public static final DeferredHolder<SoundEvent, SoundEvent> SFR_BURN = register("blocks.sfr_burn");
    public static final DeferredHolder<SoundEvent, SoundEvent> SFR_PUMP = register("blocks.sfr_pump");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_BOOM = register("blocks.icarus_boom");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_RUMBLE = register("blocks.icarus_rumble");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_VACUUM_THUD = register("blocks.icarus_vacuum_thud");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_RINGING = register("blocks.icarus_ringing");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUIT_ICARUS_RADIATION = register("ui.suit.icarus_radiation");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_FRAME_HUM = register("blocks.icarus_frame_hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_POWER_ON = register("blocks.icarus_power_on");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_STABILIZER_SPINUP = register("blocks.icarus_stabilizer_spinup");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_STABILIZER_WHINE = register("blocks.icarus_stabilizer_whine");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_SHIELD_FORM = register("blocks.icarus_shield_form");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_SHIELD_HUM = register("blocks.icarus_shield_hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_CORE_ROAR = register("blocks.icarus_core_roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_CORE_SONG = register("blocks.icarus_core_song");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_WIND_DOWN = register("blocks.icarus_wind_down");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_CORE_COLLAPSE = register("blocks.icarus_core_collapse");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_SHIELD_HIT = register("blocks.icarus_shield_hit");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_STABILIZER_SPUTTER = register("blocks.icarus_stabilizer_sputter");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_KLAXON = register("blocks.icarus_klaxon");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_STRAIN = register("blocks.icarus_strain");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_CORE_THUMP = register("blocks.icarus_core_thump");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_UI_CONFIRM = register("blocks.icarus_ui_confirm");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_CLIP_ARM = register("blocks.icarus_clip_arm");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_IGNITION_WHUMP = register("blocks.icarus_ignition_whump");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_INJECTOR_FEED = register("blocks.icarus_injector_feed");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_CAPSULE_DOCK = register("blocks.icarus_capsule_dock");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_IGNITION = register("blocks.icarus_ignition");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_CLIP_SLAM = register("blocks.icarus_clip_slam");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_COLE_COMPLETE = register("blocks.icarus_cole_complete");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_RUNNING = register("blocks.icarus_running");
    public static final DeferredHolder<SoundEvent, SoundEvent> REACTOR_RUNNING = register("blocks.reactor_running");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_ALARM_CAUTION = register("blocks.icarus_alarm_caution");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_ALARM_WARNING = register("blocks.icarus_alarm_warning");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICARUS_ALARM_CRITICAL = register("blocks.icarus_alarm_critical");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUIT_ICARUS_CAUTION = register("ui.suit.icarus_caution");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUIT_ICARUS_WARNING = register("ui.suit.icarus_warning");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUIT_ICARUS_CRITICAL = register("ui.suit.icarus_critical");
    public static final DeferredHolder<SoundEvent, SoundEvent> SFR_ALARM = register("blocks.sfr_alarm");
    public static final DeferredHolder<SoundEvent, SoundEvent> SFR_READY = register("blocks.sfr_ready");
    public static final DeferredHolder<SoundEvent, SoundEvent> SFR_IGNITED = register("blocks.sfr_ignited");
    public static final DeferredHolder<SoundEvent, SoundEvent> SFR_REFUSE = register("blocks.sfr_refuse");
    public static final DeferredHolder<SoundEvent, SoundEvent> SFR_DISRUPTION = register("blocks.sfr_disruption");
    public static final DeferredHolder<SoundEvent, SoundEvent> SFR_QUENCH = register("blocks.sfr_quench");
    public static final DeferredHolder<SoundEvent, SoundEvent> SFR_DMS_OFF = register("blocks.sfr_dms_off");
    public static final DeferredHolder<SoundEvent, SoundEvent> SFR_VALVE = register("blocks.sfr_valve");
    public static final DeferredHolder<SoundEvent, SoundEvent> SFR_SHUTDOWN = register("blocks.sfr_shutdown");
    public static final DeferredHolder<SoundEvent, SoundEvent> SFR_COLUMN = register("blocks.sfr_column");

    public static final DeferredHolder<SoundEvent, SoundEvent> TOWN_PA_CLEAR = SOUNDS.register("blocks.town_pa_clear",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "blocks.town_pa_clear")));

    public static final DeferredHolder<SoundEvent, SoundEvent> TOWN_PA_DEGRADED = SOUNDS.register("blocks.town_pa_degraded",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "blocks.town_pa_degraded")));

    public static final DeferredHolder<SoundEvent, SoundEvent> EVA_BREATHING = SOUNDS.register("ambient.eva_breathing",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "ambient.eva_breathing")));

    public static final DeferredHolder<SoundEvent, SoundEvent> EVA_EMERGENCY_BREATHING =
            register("ambient.eva_emergency_breathing");

    public static final DeferredHolder<SoundEvent, SoundEvent> EVA_EMERGENCY_BREATHING_FAST =
            register("ambient.eva_emergency_breathing_fast");

    public static final DeferredHolder<SoundEvent, SoundEvent> EVA_EMERGENCY_FAN =
            register("ambient.eva_emergency_fan");
    public static final DeferredHolder<SoundEvent, SoundEvent> EVA_EMERGENCY_REGULATOR =
            register("ui.suit.emergency_regulator");
    public static final DeferredHolder<SoundEvent, SoundEvent> EVA_EMERGENCY_SHUTDOWN =
            register("ui.suit.emergency_shutdown");

    public static final DeferredHolder<SoundEvent, SoundEvent> EVA_SUFFOCATE = SOUNDS.register("ambient.eva_suffocate",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "ambient.eva_suffocate")));
    public static final DeferredHolder<SoundEvent, SoundEvent> SUIT_PUNCTURE_WARNING =
            register("ui.suit.puncture_warning");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUIT_OXYGEN_CRITICAL =
            register("ui.suit.oxygen_critical");
    public static final DeferredHolder<SoundEvent, SoundEvent> OXYGEN_GAUGE_STRAINED = register("block.oxygen_gauge.strained");
    public static final DeferredHolder<SoundEvent, SoundEvent> OXYGEN_GAUGE_CRITICAL = register("block.oxygen_gauge.critical");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUIT_ATMOSPHERIC_BREACH = register("ui.suit.atmospheric_breach");
    public static final DeferredHolder<SoundEvent, SoundEvent> ATMOSPHERIC_BREACH_ALARM = register("ui.suit.atmospheric_breach_alarm");
    public static final DeferredHolder<SoundEvent, SoundEvent> ATMOSPHERIC_BREACH_WHOOSH = register("ui.suit.atmospheric_breach_whoosh");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUIT_OXYGEN_BEEP =
            register("ui.suit.oxygen_beep");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUIT_LEAK_HISS =
            register("ui.suit.leak_hiss");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUIT_EMERGENCY_EVA_ACTIVE =
            register("ui.suit.emergency_eva_active");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUIT_EMERGENCY_EVA_CONDITION =
            register("ui.suit.emergency_eva_condition");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUIT_EMERGENCY_EVA_AMBIENT =
            register("ui.suit.emergency_eva_ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUIT_EMERGENCY_EVA_SERVICE_CRITICAL =
            register("ui.suit.emergency_eva_service_critical");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUIT_EMERGENCY_EVA_HANDOFF =
            register("ui.suit.emergency_eva_handoff");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUIT_EMERGENCY_RESERVE =
            register("ui.suit.emergency_reserve");
    public static final DeferredHolder<SoundEvent, SoundEvent>
            SUIT_BIOLOGICAL_ACTIVITY_WARNING =
            register("ui.suit.biological_activity_warning");
    public static final DeferredHolder<SoundEvent, SoundEvent>
            SUIT_HEARTHROT_CONTAMINATION =
            register("ui.suit.hearthrot_contamination");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEARTHROT_RASP =
            register("ambient.hearthrot_rasp");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEARTHROT_COUGH_ONE =
            register("player.hearthrot.cough_one");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEARTHROT_COUGH_TWO =
            register("player.hearthrot.cough_two");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEARTHROT_COUGH_THREE =
            register("player.hearthrot.cough_three");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEARTHROT_WHEEZE =
            register("player.hearthrot.wheeze");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEARTHROT_BREATH_CATCH =
            register("player.hearthrot.breath_catch");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEARTHROT_CRYSTALLIZE =
            register("player.hearthrot.crystallize");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEARTHROT_HURT_CRACK_ONE =
            register("player.hearthrot.hurt_crack_one");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEARTHROT_HURT_CRACK_TWO =
            register("player.hearthrot.hurt_crack_two");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEARTHROT_HURT_CRACK_THREE =
            register("player.hearthrot.hurt_crack_three");

    public static final DeferredHolder<SoundEvent, SoundEvent> SANITY_WHISPER = SOUNDS.register("ambient.sanity_whisper",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "ambient.sanity_whisper")));

    public static final DeferredHolder<SoundEvent, SoundEvent> SANITY_FOOTSTEP = SOUNDS.register("ambient.sanity_footstep",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "ambient.sanity_footstep")));

    public static final DeferredHolder<SoundEvent, SoundEvent> SANITY_THUD = SOUNDS.register("ambient.sanity_thud",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "ambient.sanity_thud")));

    public static final DeferredHolder<SoundEvent, SoundEvent> GEOTHERMAL_TREMOR = SOUNDS.register("ambient.geothermal_tremor",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "ambient.geothermal_tremor")));

    public static final DeferredHolder<SoundEvent, SoundEvent> GEOTHERMAL_QUAKE = SOUNDS.register("ambient.geothermal_quake",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "ambient.geothermal_quake")));

    // --- Menu Music ---
    public static final DeferredHolder<SoundEvent, SoundEvent> MENU_MUSIC = SOUNDS.register("music.menu",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "music.menu")));
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_MUSIC_GHOST = register(
            "music.master_architect.ghost");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_MUSIC_TETHERS = register(
            "music.master_architect.tethers");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_MUSIC_LAST_WALL = register(
            "music.master_architect.last_wall");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_MUSIC_MIND = register(
            "music.master_architect.mind");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_MUSIC_ORREN = register(
            "music.master_architect.orren");
    public static final DeferredHolder<SoundEvent, SoundEvent> THAE_IVEN_HEART_MUSIC = register(
            "music.thae_iven_heart");

    // Curated melancholy gameplay music.
    public static final DeferredHolder<SoundEvent, SoundEvent> SAD_MOOG_CITY_2 = register("music.sad.moog_city_2");
    public static final DeferredHolder<SoundEvent, SoundEvent> SAD_MUTATION = register("music.sad.mutation");
    public static final DeferredHolder<SoundEvent, SoundEvent> SAD_DREITON = register("music.sad.dreiton");
    public static final DeferredHolder<SoundEvent, SoundEvent> SAD_HAUNT_MUSKIE = register("music.sad.haunt_muskie");
    public static final DeferredHolder<SoundEvent, SoundEvent> SAD_TASWELL = register("music.sad.taswell");
    public static final DeferredHolder<SoundEvent, SoundEvent> SAD_CLARK = register("music.sad.clark");
    public static final DeferredHolder<SoundEvent, SoundEvent> SAD_DRY_HANDS = register("music.sad.dry_hands");
    public static final DeferredHolder<SoundEvent, SoundEvent> SAD_LIVING_MICE = register("music.sad.living_mice");
    public static final DeferredHolder<SoundEvent, SoundEvent> SAD_MICE_ON_VENUS = register("music.sad.mice_on_venus");
    public static final DeferredHolder<SoundEvent, SoundEvent> SAD_MINECRAFT = register("music.sad.minecraft");
    public static final DeferredHolder<SoundEvent, SoundEvent> SAD_ONE_MORE_DAY = register("music.sad.one_more_day");
    public static final DeferredHolder<SoundEvent, SoundEvent> SAD_OXYGENE = register("music.sad.oxygene");
    public static final DeferredHolder<SoundEvent, SoundEvent> SAD_SUBWOOFER_LULLABY = register("music.sad.subwoofer_lullaby");
    public static final DeferredHolder<SoundEvent, SoundEvent> SAD_SWEDEN = register("music.sad.sweden");
    public static final DeferredHolder<SoundEvent, SoundEvent> SAD_WET_HANDS = register("music.sad.wet_hands");
    public static final DeferredHolder<SoundEvent, SoundEvent> PHASE3_FROSTBITTEN = register("music.phase3_frostbitten");
    public static final DeferredHolder<SoundEvent, SoundEvent> PHASE5_IGLOO = register("music.phase5_igloo");
    public static final DeferredHolder<SoundEvent, SoundEvent> PHASE6_SUB_ZERO = register("music.phase6_sub_zero");

    // --- Frostbitten Mob ---
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTBITTEN_AMBIENT = SOUNDS.register("entity.frostbitten.ambient",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.frostbitten.ambient")));

    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTBITTEN_HURT = SOUNDS.register("entity.frostbitten.hurt",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.frostbitten.hurt")));

    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTBITTEN_DEATH = SOUNDS.register("entity.frostbitten.death",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.frostbitten.death")));

    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTBITTEN_THROW = SOUNDS.register("entity.frostbitten.throw",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.frostbitten.throw")));

    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTBITTEN_EMERGE = SOUNDS.register("entity.frostbitten.emerge",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.frostbitten.emerge")));

    // --- Rimebound ---
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_AMBIENT =
            register("entity.rimebound.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_HURT =
            register("entity.rimebound.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_ATTACK =
            register("entity.rimebound.attack");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_RESONANCE_AMBIENT =
            register("entity.rimebound.resonance_ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_RESONANCE_HURT =
            register("entity.rimebound.resonance_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_RESONANCE_DEATH =
            register("entity.rimebound.resonance_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_RESONANCE_ATTACK =
            register("entity.rimebound.resonance_attack");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_DEATH =
            register("entity.rimebound.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_CONTRACTION =
            register("entity.rimebound.contraction");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_BURROW =
            register("entity.rimebound.burrow");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_ERUPTION =
            register("entity.rimebound.eruption");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_LANCE_WINDUP =
            register("entity.rimebound.lance_windup");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_LANCE =
            register("entity.rimebound.lance");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_LANCE_EMBED =
            register("entity.rimebound.lance_embed");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_SHELL_CRACK =
            register("entity.rimebound.shell_crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_SHELL_SHATTER =
            register("entity.rimebound.shell_shatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_ARMOR =
            register("entity.rimebound.armor");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_FREEZE_WINDUP =
            register("entity.rimebound.freeze_windup");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_FREEZE =
            register("entity.rimebound.freeze");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_LEAP =
            register("entity.rimebound.leap");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_FIRE_SCREAM =
            register("entity.rimebound.fire_scream");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_ENCASE =
            register("entity.rimebound.encase");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_SOLIDIFY =
            register("entity.rimebound.solidify");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIMEBOUND_BREAK_FREE =
            register("entity.rimebound.break_free");

    // --- Resonant ---
    public static final DeferredHolder<SoundEvent, SoundEvent> RESONANT_KNOCK =
            register("entity.resonant.knock");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESONANT_PHASE =
            register("entity.resonant.phase");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESONANT_PULSE_WINDUP =
            register("entity.resonant.pulse_windup");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESONANT_PULSE =
            register("entity.resonant.pulse");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESONANT_BREACH =
            register("entity.resonant.breach");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESONANT_GRAB =
            register("entity.resonant.grab");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESONANT_RELEASE =
            register("entity.resonant.release");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESONANT_HURT =
            register("entity.resonant.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESONANT_DEATH =
            register("entity.resonant.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESONANT_DEATH_COLLAPSE =
            register("entity.resonant.death_collapse");

    // --- Remnant ---
    public static final DeferredHolder<SoundEvent, SoundEvent> REMNANT_LATCH =
            register("entity.remnant.latch");
    public static final DeferredHolder<SoundEvent, SoundEvent> REMNANT_WALL_PRESSURE =
            register("entity.remnant.wall_pressure");
    public static final DeferredHolder<SoundEvent, SoundEvent> REMNANT_WALL_SHIFT =
            register("entity.remnant.wall_shift");
    public static final DeferredHolder<SoundEvent, SoundEvent> REMNANT_GRAB =
            register("entity.remnant.grab");
    public static final DeferredHolder<SoundEvent, SoundEvent> REMNANT_AMBIENT =
            register("entity.remnant.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> REMNANT_HURT =
            register("entity.remnant.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> REMNANT_DEATH =
            register("entity.remnant.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> REMNANT_COLLAPSE =
            register("entity.remnant.collapse");
    public static final DeferredHolder<SoundEvent, SoundEvent> REMNANT_FALSE_RADIO =
            register("entity.remnant.false_radio");
    public static final DeferredHolder<SoundEvent, SoundEvent> REMNANT_RADIO_ROOM =
            register("entity.remnant.radio_room");
    public static final DeferredHolder<SoundEvent, SoundEvent> REMNANT_RADIO_WARM =
            register("entity.remnant.radio_warm");
    public static final DeferredHolder<SoundEvent, SoundEvent> REMNANT_RADIO_ALONE =
            register("entity.remnant.radio_alone");
    public static final DeferredHolder<SoundEvent, SoundEvent> REMNANT_RADIO_FORGIVE =
            register("entity.remnant.radio_forgive");
    public static final DeferredHolder<SoundEvent, SoundEvent> REMNANT_FALSE_HEATER =
            register("entity.remnant.false_heater");

    // --- Frostmite Mob ---
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTMITE_AMBIENT = SOUNDS.register("entity.frostmite.ambient",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.frostmite.ambient")));

    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTMITE_HURT = SOUNDS.register("entity.frostmite.hurt",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.frostmite.hurt")));

    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTMITE_DEATH = SOUNDS.register("entity.frostmite.death",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.frostmite.death")));

    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTMITE_STEP = SOUNDS.register("entity.frostmite.step",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.frostmite.step")));

    // --- Frostwrithe colony ---
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTWRITHE_MOVEMENT =
            register("entity.frostwrithe.movement");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTWRITHE_ASSEMBLE =
            register("entity.frostwrithe.assemble");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTWRITHE_SHELL =
            register("entity.frostwrithe.shell");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTWRITHE_SHED =
            register("entity.frostwrithe.shed");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTWRITHE_DISASSEMBLE =
            register("entity.frostwrithe.disassemble");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTWRITHE_REGROUP =
            register("entity.frostwrithe.regroup");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTWRITHE_BODY_CHECK =
            register("entity.frostwrithe.body_check");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTWRITHE_CLIMB =
            register("entity.frostwrithe.climb");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTWRITHE_BRIDGE =
            register("entity.frostwrithe.bridge");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTWRITHE_OVERRUN =
            register("entity.frostwrithe.overrun");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTWRITHE_TERMINAL =
            register("entity.frostwrithe.terminal");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTWRITHE_IMITATE_ARCHITECT =
            register("entity.frostwrithe.imitate_architect");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTWRITHE_IMITATE_HOLLOW =
            register("entity.frostwrithe.imitate_hollow");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTWRITHE_IMITATE_FROSTBITTEN =
            register("entity.frostwrithe.imitate_frostbitten");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTWRITHE_IMITATE_RETURNED =
            register("entity.frostwrithe.imitate_returned");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTWRITHE_IMITATE_UNDONE =
            register("entity.frostwrithe.imitate_undone");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTWRITHE_IMITATE_BLOOMBOUND =
            register("entity.frostwrithe.imitate_bloombound");
    public static final DeferredHolder<SoundEvent, SoundEvent>
            FROSTWRITHE_IMITATE_UNDONE_ARCHITECT =
            register("entity.frostwrithe.imitate_undone_architect");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTWRITHE_IMITATE_RIMEBOUND =
            register("entity.frostwrithe.imitate_rimebound");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTWRITHE_IMITATE_RESONANT =
            register("entity.frostwrithe.imitate_resonant");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTWRITHE_IMITATE_REMNANT =
            register("entity.frostwrithe.imitate_remnant");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTWRITHE_IMITATE_ARCHIVIST =
            register("entity.frostwrithe.imitate_archivist");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROSTWRITHE_IMITATE_MIMIC =
            register("entity.frostwrithe.imitate_mimic");

    // --- Aggregate ---
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_AMBIENT =
            register("entity.aggregate.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_ROAR =
            register("entity.aggregate.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_DISCHARGE_CHARGE =
            register("entity.aggregate.discharge_charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_DISCHARGE_BURST =
            register("entity.aggregate.discharge_burst");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_AWAKEN =
            register("entity.aggregate.awaken");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_HURT =
            register("entity.aggregate.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_SWEEP =
            register("entity.aggregate.sweep");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_SLAM_WINDUP =
            register("entity.aggregate.slam_windup");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_SLAM =
            register("entity.aggregate.slam");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_LURCH =
            register("entity.aggregate.lurch");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_REALLOCATION =
            register("entity.aggregate.reallocation");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_SHEDDING =
            register("entity.aggregate.shedding");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_DEATH =
            register("entity.aggregate.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_DEATH_LINEAGE =
            register("entity.aggregate.death_lineage");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_TRAIT_RIMEBOUND =
            register("entity.aggregate.trait_rimebound");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_TRAIT_RESONANT =
            register("entity.aggregate.trait_resonant");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_TRAIT_REMNANT =
            register("entity.aggregate.trait_remnant");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_TRAIT_FROSTWRITHE =
            register("entity.aggregate.trait_frostwrithe");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_TRAIT_ARCHITECT =
            register("entity.aggregate.trait_architect");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_FRAGMENT_HURT =
            register("entity.aggregate.fragment_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_FRAGMENT_BREAK =
            register("entity.aggregate.fragment_break");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_DEPOSIT_TTS =
            register("ui.suit.aggregate_deposit");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_OSSUARY_TTS =
            register("ui.suit.aggregate_ossuary");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_GESTATION_TTS =
            register("ui.suit.aggregate_gestation");
    public static final DeferredHolder<SoundEvent, SoundEvent> AGGREGATE_RESOLVED_TTS =
            register("ui.suit.aggregate_resolved");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILLPOINT_FIELD_TTS =
            register("ui.suit.stillpoint_field");

    // --- Hollow Mob ---
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_AMBIENT = SOUNDS.register("entity.hollow.ambient",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.hollow.ambient")));

    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_HURT = SOUNDS.register("entity.hollow.hurt",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.hollow.hurt")));

    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_DEATH = SOUNDS.register("entity.hollow.death",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.hollow.death")));

    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_GRAB = SOUNDS.register("entity.hollow.grab",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.hollow.grab")));

    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_ENTOMB = SOUNDS.register("entity.hollow.entomb",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.hollow.entomb")));

    // --- Returned Mob ---
    public static final DeferredHolder<SoundEvent, SoundEvent> RETURNED_AMBIENT = SOUNDS.register("entity.returned.ambient",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.returned.ambient")));

    public static final DeferredHolder<SoundEvent, SoundEvent> RETURNED_HURT = SOUNDS.register("entity.returned.hurt",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.returned.hurt")));

    public static final DeferredHolder<SoundEvent, SoundEvent> RETURNED_DEATH = SOUNDS.register("entity.returned.death",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.returned.death")));

    public static final DeferredHolder<SoundEvent, SoundEvent> RETURNED_STEP = SOUNDS.register("entity.returned.step",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.returned.step")));

    /** A killed Returned resident rings a slowed copy of the player's respawn ring where it falls (payoff spec 5a). */
    public static final DeferredHolder<SoundEvent, SoundEvent> RETURNED_REPLACEMENT_RING = SOUNDS.register(
            "entity.returned.replacement_ring",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.returned.replacement_ring")));

    // --- The Undone ---
    public static final DeferredHolder<SoundEvent, SoundEvent> UNDONE_AMBIENT_ONE =
            register("entity.undone.ambient_one");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNDONE_AMBIENT_TWO =
            register("entity.undone.ambient_two");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNDONE_AMBIENT_THREE =
            register("entity.undone.ambient_three");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNDONE_FAILED_WORD =
            register("entity.undone.failed_word");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNDONE_ATTACK =
            register("entity.undone.attack");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNDONE_HURT =
            register("entity.undone.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNDONE_GRASP_CAST =
            register("entity.undone.grasp_cast");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNDONE_GRASP_HOLD =
            register("entity.undone.grasp_hold");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNDONE_GRASP_BREAK =
            register("entity.undone.grasp_break");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNDONE_DEATH =
            register("entity.undone.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNDONE_STEP =
            register("entity.undone.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUIT_UNDONE_CONTACT =
            register("ui.suit.undone_contact");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUIT_BLOOM_CONTACT =
            register("ui.suit.bloom_contact");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOM_DRONE =
            register("ambient.bloom.drone");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOM_CRACK =
            register("ambient.bloom.crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOM_SHIMMER =
            register("ambient.bloom.shimmer");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOM_MUSIC_ROOTS =
            register("music.bloom.roots");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOM_MUSIC_HOLLOW =
            register("music.bloom.hollow");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOM_MUSIC_PALE =
            register("music.bloom.pale");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOM_CORE_PULSE =
            register("block.bloom_core.pulse");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOM_CORE_BREAK =
            register("block.bloom_core.break");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOMBOUND_UNDONE_AMBIENT_ONE =
            register("entity.bloombound_undone.ambient_one");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOMBOUND_UNDONE_AMBIENT_TWO =
            register("entity.bloombound_undone.ambient_two");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOMBOUND_UNDONE_ATTACK =
            register("entity.bloombound_undone.attack");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOMBOUND_UNDONE_HURT =
            register("entity.bloombound_undone.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOMBOUND_UNDONE_DEATH =
            register("entity.bloombound_undone.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOM_SPORE_AMBIENT =
            register("entity.bloom_spore.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOM_SPORE_STEP =
            register("entity.bloom_spore.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOM_SPORE_CONTACT =
            register("entity.bloom_spore.contact");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOM_SPORE_DEATH =
            register("entity.bloom_spore.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOM_SPORE_COLLAPSE =
            register("entity.bloom_spore.collapse");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOM_SPORE_GROWTH_START =
            register("entity.bloom_spore.growth_start");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOM_SPORE_CORPSE_STRIKE =
            register("entity.bloom_spore.corpse_strike");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOM_SPORE_CORPSE_BREAK =
            register("entity.bloom_spore.corpse_break");

    // --- The Archivist ---
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHIVIST_PACK =
            register("entity.archivist.pack");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHIVIST_SORT =
            register("entity.archivist.sort");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHIVIST_STEP =
            register("entity.archivist.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHIVIST_DEATH =
            register("entity.archivist.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHIVIST_AMBIENT =
            register("entity.archivist.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHIVIST_HURT =
            register("entity.archivist.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHIVIST_SOB =
            register("entity.archivist.sob");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHIVIST_SCREAM =
            register("entity.archivist.scream");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHIVIST_MARKED =
            register("entity.archivist.marked");

    // --- The Undone Architect ---
    public static final DeferredHolder<SoundEvent, SoundEvent>
            UNDONE_ARCHITECT_AMBIENT =
            register("entity.undone_architect.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent>
            UNDONE_ARCHITECT_HURT =
            register("entity.undone_architect.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent>
            UNDONE_ARCHITECT_DEATH =
            register("entity.undone_architect.death");
    public static final DeferredHolder<SoundEvent, SoundEvent>
            UNDONE_ARCHITECT_ATTACK =
            register("entity.undone_architect.attack");
    public static final DeferredHolder<SoundEvent, SoundEvent>
            UNDONE_ARCHITECT_ACCRETE =
            register("entity.undone_architect.accrete");

    // --- Mimic Mob ---
    public static final DeferredHolder<SoundEvent, SoundEvent> MIMIC_HURT = SOUNDS.register("entity.mimic.hurt",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.mimic.hurt")));

    public static final DeferredHolder<SoundEvent, SoundEvent> MIMIC_DEATH = SOUNDS.register("entity.mimic.death",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.mimic.death")));

    public static final DeferredHolder<SoundEvent, SoundEvent> MIMIC_ATTACK = SOUNDS.register("entity.mimic.attack",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.mimic.attack")));

    public static final DeferredHolder<SoundEvent, SoundEvent> MIMIC_STARE = SOUNDS.register("entity.mimic.stare",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.mimic.stare")));

    // --- Architect Mob ---
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHITECT_SHOOT =
            register("entity.architect.shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHITECT_MINE = SOUNDS.register("entity.architect.mine",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.architect.mine")));
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHITECT_AMBIENT = SOUNDS.register("entity.architect.ambient",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.architect.ambient")));
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHITECT_OBSERVE = SOUNDS.register("entity.architect.observe",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.architect.observe")));
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHITECT_WATCHED = SOUNDS.register("entity.architect.watched",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.architect.watched")));
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHITECT_DRINK = SOUNDS.register("entity.architect.drink",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.architect.drink")));
    public static final DeferredHolder<SoundEvent, SoundEvent> BLIND_ARCHITECT_HURT = register("entity.blind_architect.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLIND_ARCHITECT_DEATH = register("entity.blind_architect.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHITECT_HURT = SOUNDS.register("entity.architect.hurt",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.architect.hurt")));
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHITECT_DEATH = SOUNDS.register("entity.architect.death",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.architect.death")));
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHITECT_ICE_PLACE = SOUNDS.register("entity.architect.ice_place",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.architect.ice_place")));
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHITECT_LAND = SOUNDS.register("entity.architect.land",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "entity.architect.land")));
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_CAST = register(
            "entity.master_architect.cast");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_STAFF = register(
            "entity.master_architect.staff");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_FRACTURE = register(
            "entity.master_architect.fracture");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_THERMAL_SEVER = register(
            "entity.master_architect.thermal_sever");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_LAST_WALL = register(
            "entity.master_architect.last_wall");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_CONSTRUCTION = register(
            "entity.master_architect.construction");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_THERMAL_PULSE = register(
            "entity.master_architect.thermal_pulse");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_STORM_MAINTAIN = register(
            "entity.master_architect.storm_maintain");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_AMBIENT = register(
            "entity.master_architect.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_HURT = register(
            "entity.master_architect.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_DEATH = register(
            "entity.master_architect.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_DETONATE = register(
            "entity.master_architect.detonate");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_TETHER_DEFLECT = register(
            "entity.master_architect.tether_deflect");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_TETHER_STRAIN = register(
            "entity.master_architect.tether_strain");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_TETHER_DEPLOY = register(
            "entity.master_architect.tether_deploy");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_TETHER_WAIL = register(
            "entity.master_architect.tether_wail");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_OBSTRUCTION_SMASH = register(
            "entity.master_architect.obstruction_smash");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_FLOOD_BEGIN = register(
            "entity.master_architect.flood_begin");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_FLOOD_MOTE = register(
            "entity.master_architect.flood_mote");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_CORE_REVEAL = register(
            "entity.master_architect.core_reveal");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_FLOOD_HIT = register(
            "entity.master_architect.flood_hit");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_FLOOD_RETURN = register(
            "entity.master_architect.flood_return");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_MIND_DEATH_WAIL = register(
            "entity.master_architect.mind_death_wail");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_MIND_HEAL_ESCALATE = register(
            "entity.master_architect.mind_heal_escalate");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_MIND_SCAN_TTS = register(
            "ui.master_architect.mind_scan");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_TELEMETRY_MISMATCH_TTS = register(
            "ui.master_architect.telemetry_mismatch");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_TELEMETRY_RESTORED_TTS = register(
            "ui.master_architect.telemetry_restored");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_THERMAL_CHARGE = register(
            "entity.master_architect.thermal_charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_THERMAL_COMMIT = register(
            "entity.master_architect.thermal_commit");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_THERMAL_CANCEL = register(
            "entity.master_architect.thermal_cancel");
    public static final DeferredHolder<SoundEvent, SoundEvent> CYCLONE_THUNDER_CLOSE = register("ambient.cyclone.thunder_close");
    public static final DeferredHolder<SoundEvent, SoundEvent> CYCLONE_THUNDER_MID = register("ambient.cyclone.thunder_mid");
    public static final DeferredHolder<SoundEvent, SoundEvent> CYCLONE_THUNDER_DISTANT = register("ambient.cyclone.thunder_distant");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_THUNDERSNOW_CLOSE = register(
            "entity.master_architect.thundersnow_close");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_THUNDERSNOW_MID = register(
            "entity.master_architect.thundersnow_mid");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_THUNDERSNOW_DISTANT = register(
            "entity.master_architect.thundersnow_distant");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_ARC_CRACKLE = register(
            "entity.master_architect.arc_crackle");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_INFRASOUND = register(
            "entity.master_architect.infrasound");
    public static final DeferredHolder<SoundEvent, SoundEvent> THAE_IVEN_HEART_FORMATION = register(
            "entity.thae_iven_heart.formation");
    public static final DeferredHolder<SoundEvent, SoundEvent> THAE_IVEN_HEART_ECHO_APPEAR = register(
            "entity.thae_iven_heart.echo_appear");
    public static final DeferredHolder<SoundEvent, SoundEvent> THAE_IVEN_HEART_ECHO_ACKNOWLEDGE = register(
            "entity.thae_iven_heart.echo_acknowledge");
    public static final DeferredHolder<SoundEvent, SoundEvent> THAE_IVEN_HEART_ECHO_SCREAM = register(
            "entity.thae_iven_heart.echo_scream");
    public static final DeferredHolder<SoundEvent, SoundEvent> THAE_IVEN_HEART_ECHO_BREAK = register(
            "entity.thae_iven_heart.echo_break");
    public static final DeferredHolder<SoundEvent, SoundEvent> THAE_IVEN_HEART_COLLAPSE = register(
            "entity.thae_iven_heart.collapse");
    public static final DeferredHolder<SoundEvent, SoundEvent> THAE_IVEN_HEART_MAEVE_ERASURE = register(
            "entity.thae_iven_heart.maeve_erasure");
    public static final DeferredHolder<SoundEvent, SoundEvent>
            THAE_IVEN_HEART_COLLAPSE_RESPONSE = register(
            "entity.thae_iven_heart.collapse_response");
    public static final DeferredHolder<SoundEvent, SoundEvent> THAE_IVEN_HEART_MAEVE_DEATH_WAIL = register(
            "entity.thae_iven_heart.maeve_death_wail");
    public static final DeferredHolder<SoundEvent, SoundEvent> THAE_IVEN_HEART_MAEVE_OMEN_ONE = register(
            "entity.thae_iven_heart.maeve_omen_one");
    public static final DeferredHolder<SoundEvent, SoundEvent> THAE_IVEN_HEART_MAEVE_OMEN_TWO = register(
            "entity.thae_iven_heart.maeve_omen_two");
    public static final DeferredHolder<SoundEvent, SoundEvent> THAE_IVEN_HEART_MAEVE_OMEN_THREE = register(
            "entity.thae_iven_heart.maeve_omen_three");
    public static final DeferredHolder<SoundEvent, SoundEvent> THAE_IVEN_HEART_MAEVE_BREAK = register(
            "entity.thae_iven_heart.maeve_break");
    public static final DeferredHolder<SoundEvent, SoundEvent> LAST_WITNESS_FORGE = register(
            "entity.thae_iven_heart.last_witness_forge");
    public static final DeferredHolder<SoundEvent, SoundEvent> LAST_WITNESS_CONVERGE = register(
            "entity.thae_iven_heart.last_witness_converge");
    public static final DeferredHolder<SoundEvent, SoundEvent> LAST_WITNESS_SAVE = register(
            "entity.thae_iven_heart.last_witness_save");
    public static final DeferredHolder<SoundEvent, SoundEvent> THAE_IVEN_HEART_SWARM_WAIL = register(
            "entity.thae_iven_heart.swarm_wail");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEART_SUCCESSOR_ASSEMBLE = register(
            "entity.heart_successor.assemble");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEART_SUCCESSOR_CONDUCT = register(
            "entity.heart_successor.conduct");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEART_SUCCESSOR_HEAL = register(
            "entity.heart_successor.heal");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEART_SUCCESSOR_STAGGER = register(
            "entity.heart_successor.stagger");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEART_SUCCESSOR_SNAP = register(
            "entity.heart_successor.snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEART_SUCCESSOR_DEATH = register(
            "entity.heart_successor.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEART_SUCCESSOR_VOICE_WHY = register(
            "entity.heart_successor.voice_why");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEART_SUCCESSOR_VOICE_COLD = register(
            "entity.heart_successor.voice_cold");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEART_SUCCESSOR_VOICE_HELLO = register(
            "entity.heart_successor.voice_hello");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEART_SUCCESSOR_VOICE_KEVIN = register(
            "entity.heart_successor.voice_kevin");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEART_SUCCESSOR_VOICE_DONT = register(
            "entity.heart_successor.voice_dont");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_AURA_DEATH = register(
            "entity.master_architect.aura_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_AURA_TEMPERATURE_TTS = register(
            "ui.master_architect.aura_temperature");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASTER_ARCHITECT_AURA_FIGHT_TTS = register(
            "ui.master_architect.aura_fight");

    // --- Terminal Boot ---
    public static final DeferredHolder<SoundEvent, SoundEvent> TERMINAL_BOOT_ORSA = register("terminal.boot_orsa");
    public static final DeferredHolder<SoundEvent, SoundEvent> ORSA_AWAKENING_VOICE = register("ui.orsa_awakening_voice");
    public static final DeferredHolder<SoundEvent, SoundEvent> ORSA_AWAKENING_RING = register("ui.orsa_awakening_ring");
    public static final DeferredHolder<SoundEvent, SoundEvent> ORSA_AWAKENING_VOICE_REPLAY = register("ui.orsa_awakening_voice_replay");
    public static final DeferredHolder<SoundEvent, SoundEvent> ORSA_BOOT_STING_REPLAY = register("ui.orsa_boot_sting_replay");
    public static final DeferredHolder<SoundEvent, SoundEvent> THAEVEN_CONTACT = register("ui.thaeven_contact");
    public static final DeferredHolder<SoundEvent, SoundEvent> THAEVEN_ORSHA = register("ui.thaeven_orsha");
    public static final DeferredHolder<SoundEvent, SoundEvent> THAEVEN_RESOLVE = register("ui.thaeven_resolve");
    public static final DeferredHolder<SoundEvent, SoundEvent> THAEVEN_INTERRUPT = register("ui.thaeven_interrupt");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEARTH_BOUNDARY_WARNING = register(
            "entity.hearth.boundary_warning");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEARTH_BOUNDARY_ORSATHAE = register(
            "entity.hearth.orsathae");
    public static final List<DeferredHolder<SoundEvent, SoundEvent>> BLACKGLASS_SEGMENTS = List.of(
            register("terminal.blackglass_segment_01"),
            register("terminal.blackglass_segment_02"),
            register("terminal.blackglass_segment_03"),
            register("terminal.blackglass_segment_04"),
            register("terminal.blackglass_segment_05"),
            register("terminal.blackglass_segment_06"),
            register("terminal.blackglass_segment_07"),
            register("terminal.blackglass_segment_08")
    );

    // --- Camp Radio ---
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_STATIC_BURST = register("radio.static_burst");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_STATIC_MEDIUM = register("radio.static_medium");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_STATIC_AMBIENT = register("radio.static_ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_STATIC_HEAVY = register("radio.static_heavy");
    public static final DeferredHolder<SoundEvent, SoundEvent> PLUMB_LINE_PULSE = register("block.plumb_line.pulse");
    public static final DeferredHolder<SoundEvent, SoundEvent> PLUMB_LINE_SCAN = register("block.plumb_line.scan");
    public static final DeferredHolder<SoundEvent, SoundEvent> PLUMB_LINE_COMPLETE = register("block.plumb_line.complete");
    public static final DeferredHolder<SoundEvent, SoundEvent> PLUMB_LINE_ABORT = register("block.plumb_line.abort");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_SIGNAL_LOCK = register("radio.signal_lock");
    public static final DeferredHolder<SoundEvent, SoundEvent> SURVEYOR_LENS_TICK = register("item.surveyor_lens.tick");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEVER_LASH_START = register("item.sever_lash.start");
    public static final DeferredHolder<SoundEvent, SoundEvent> PROXIMITY_TRACKER_PING = register("item.proximity_tracker.ping");
    public static final DeferredHolder<SoundEvent, SoundEvent> PROXIMITY_TRACKER_RETURN = register("item.proximity_tracker.return");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARC_FENCE_HUM = register("block.arc_fence.hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARC_FENCE_ZAP = register("block.arc_fence.zap");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWEEP_TURRET_FIRE = register("block.sweep_turret.fire");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWEEP_TURRET_SERVO = register("block.sweep_turret.servo");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWEEP_TURRET_SOUL = register("block.sweep_turret.soul");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWEEP_TURRET_WARNING = register("block.sweep_turret.warning");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWEEP_TURRET_LOCK = register("block.sweep_turret.lock");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWEEP_TURRET_HIT = register("block.sweep_turret.hit");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWEEP_TURRET_FIRE_STOP = register("block.sweep_turret.fire_stop");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWEEP_TURRET_OVERHEAT = register("block.sweep_turret.overheat");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEVER_LASH_HUM = register("item.sever_lash.hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEVER_LASH_CRACK = register("item.sever_lash.crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEVER_LASH_SIZZLE = register("item.sever_lash.sizzle");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEVER_LASH_VENT = register("item.sever_lash.vent");
    /** The Terminus wind-up: a low tone rising over two seconds, heard to 24 blocks. */
    public static final DeferredHolder<SoundEvent, SoundEvent> TERMINUS_WINDUP = SOUNDS.register("item.terminus.windup",
            () -> SoundEvent.createFixedRangeEvent(ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "item.terminus.windup"), 8f));
    public static final DeferredHolder<SoundEvent, SoundEvent> VAULT_GRIND = SOUNDS.register("block.vault.grind",
            () -> SoundEvent.createFixedRangeEvent(ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "block.vault.grind"), 24));
    public static final DeferredHolder<SoundEvent, SoundEvent> VAULT_PULSE = SOUNDS.register("block.vault.pulse",
            () -> SoundEvent.createFixedRangeEvent(ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "block.vault.pulse"), 16));
    public static final DeferredHolder<SoundEvent, SoundEvent> VAULT_FUSE = SOUNDS.register("block.vault.fuse",
            () -> SoundEvent.createFixedRangeEvent(ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "block.vault.fuse"), 16));
    public static final DeferredHolder<SoundEvent, SoundEvent> VAULT_WRONG = SOUNDS.register("block.vault.wrong",
            () -> SoundEvent.createFixedRangeEvent(ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "block.vault.wrong"), 32));
    public static final DeferredHolder<SoundEvent, SoundEvent> VAULT_SHELL = SOUNDS.register("block.vault.shell",
            () -> SoundEvent.createFixedRangeEvent(ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "block.vault.shell"), 32));
    public static final DeferredHolder<SoundEvent, SoundEvent> VAULT_CUSTODIAN_DEATH = SOUNDS.register("block.vault.custodian_death",
            () -> SoundEvent.createFixedRangeEvent(ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "block.vault.custodian_death"), 32));
    public static final DeferredHolder<SoundEvent, SoundEvent> VAULT_PURGE = SOUNDS.register("block.vault.purge",
            () -> SoundEvent.createFixedRangeEvent(ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "block.vault.purge"), 32));
    public static final DeferredHolder<SoundEvent, SoundEvent> VAULT_ANNOUNCEMENT = SOUNDS.register("block.vault.announcement",
            () -> SoundEvent.createFixedRangeEvent(ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "block.vault.announcement"), 16));
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_MARTIAN_COMMAND_MESSAGE = register("radio.martian_command_message");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_CUTOFF = register("radio.cutoff");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_TOWER = register("radio.voice.tower");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_SIGNAL = register("radio.voice.signal");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_AT = register("radio.voice.at");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_COORDINATES = register("radio.voice.coordinates");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_NEGATIVE = register("radio.voice.negative");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_X_COORD = register("radio.voice.x_coord");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_Z_COORD = register("radio.voice.z_coord");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_ZERO = register("radio.voice.zero");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_ONE = register("radio.voice.one");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_TWO = register("radio.voice.two");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_THREE = register("radio.voice.three");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_FOUR = register("radio.voice.four");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_FIVE = register("radio.voice.five");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_SIX = register("radio.voice.six");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_SEVEN = register("radio.voice.seven");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_EIGHT = register("radio.voice.eight");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_NINE = register("radio.voice.nine");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_HUNDRED = register("radio.voice.hundred");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_THOUSAND = register("radio.voice.thousand");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_ORSA = register("radio.voice.orsa");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_FIELD_UNIT = register("radio.voice.field_unit");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_REPEAT = register("radio.voice.repeat");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_UNABLE = register("radio.voice.unable");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_VOICE_NO_LOCK = register("radio.voice.no_lock");
    /** The Scribe scratching on its slate; reuses the vanilla cartography scribble. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SCRIBE_WRITE = register("entity.architect.scribe_write");
    /** Scribe idle layer over the normal Architect ambient: runs of stylus strokes. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SCRIBE_STROKES = register("entity.architect.scribe_strokes");
    /** Scribe hurt layer over the normal Architect cry: its slate cracking. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SCRIBE_SLATE_CRACK = register("entity.architect.scribe_slate_crack");
    /** Pyro idle layer over the normal Architect ambient: banked embers crackling. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PYRO_EMBERS = register("entity.architect.pyro_embers");
    /** Pyro hurt layer over the normal Architect cry: water hissing on coals. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PYRO_HISS = register("entity.architect.pyro_hiss");
    /** Pyro death: soul fire catches, climbs and carries it up. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PYRO_ARCHITECT_DEATH = register("entity.architect.pyro_death");
    /** The descent's instruments (CH-46): heard only up close, to 8 blocks, never over the room. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DESCENT_MUSIC_BOX = descent("block.descent.music_box");
    public static final DeferredHolder<SoundEvent, SoundEvent> DESCENT_MAUNDER = descent("block.descent.maunder");
    public static final DeferredHolder<SoundEvent, SoundEvent> DESCENT_FAMINE = descent("block.descent.famine");
    public static final DeferredHolder<SoundEvent, SoundEvent> DESCENT_LATE_ANTIQUE = descent("block.descent.late_antique");
    public static final DeferredHolder<SoundEvent, SoundEvent> DESCENT_BRONZE_AGE = descent("block.descent.bronze_age");
    public static final DeferredHolder<SoundEvent, SoundEvent> DESCENT_FOUR_KILOYEAR = descent("block.descent.four_kiloyear");
    public static final DeferredHolder<SoundEvent, SoundEvent> DESCENT_EIGHT_KILOYEAR = descent("block.descent.eight_kiloyear");
    public static final DeferredHolder<SoundEvent, SoundEvent> DESCENT_YOUNGER_DRYAS = descent("block.descent.younger_dryas");
    public static final DeferredHolder<SoundEvent, SoundEvent> DESCENT_GLACIAL_MAXIMUM = descent("block.descent.glacial_maximum");
    /** Chamber zero's icicle (CH-45); only the dev command plays it until the chamber is built. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DESCENT_ICICLE = descent("ambient.descent.icicle");

    private static DeferredHolder<SoundEvent, SoundEvent> descent(String id) {
        return SOUNDS.register(id, () -> SoundEvent.createFixedRangeEvent(
                ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, id), 8f));
    }
}
