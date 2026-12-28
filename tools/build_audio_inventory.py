#!/usr/bin/env python3
from __future__ import annotations

import csv
import hashlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOUND_ROOT = ROOT / "src/main/resources/assets/frozendawn/sounds"
OUTPUT = ROOT / "docs/audio/SHIPPED_AUDIO_INVENTORY.tsv"


def generated_voice_paths() -> set[str]:
    manifest = ROOT / "tools/audio_sources/generated_voice/polly_manifest.tsv"
    paths: set[str] = set()
    for line in manifest.read_text().splitlines():
        if not line or line.startswith("#"):
            continue
        paths.add(line.split("\t", 1)[0])
    return paths


VOICE_PATHS = generated_voice_paths()
INTERFACE_PATHS = {
    "ui/orsa_awakening_ring.ogg",
    "ui/orsa_boot_sting.ogg",
    "ui/orsa_boot_sting_replay.ogg",
    "ui/suit/leak_hiss.ogg",
    "ui/suit/oxygen_beep.ogg",
}
OWNER_INTERFACE_PATHS = {
    "item/surveyor_lens_tick.ogg",
}


def classify(path: str) -> tuple[str, str, str]:
    if path.startswith("block/barometer/"):
        return ("barometer_alarm_procedural", "tools/audio_sources/barometer/SOURCES.md", "Frozen Dawn original")
    if path.startswith("ambient/cyclone/thunder/"):
        return ("cyclone_thunder_recorded_cc0", "tools/audio_sources/cyclone_thunder/SOURCES.md", "CC0-derived")
    if path.startswith("ambient/cyclone/"):
        return ("cyclone_recorded_cc0", "tools/audio_sources/cyclone/SOURCES.md", "CC0-derived")
    if path in {"ambient/eva_emergency_breathing.ogg", "ambient/eva_emergency_breathing_fast.ogg"}:
        return (
            "emergency_eva_cc0_mix",
            "tools/audio_sources/emergency_eva/SOURCES.md",
            "CC0-derived",
        )
    if path in {"ambient/eva_emergency_fan.ogg", "ui/suit/emergency_regulator.ogg", "ui/suit/emergency_shutdown.ogg"}:
        return ("emergency_eva_hardware_procedural", "tools/audio_sources/emergency_eva/HARDWARE.md", "Frozen Dawn original")
    if path in {"ui/suit/atmospheric_breach_whoosh.ogg", "ui/suit/atmospheric_breach_alarm.ogg"}:
        return ("atmospheric_breach_procedural", "tools/audio_sources/atmospheric_breach/SOURCES.md", "Frozen Dawn original")
    if path in VOICE_PATHS:
        return (
            "generated_voice",
            "tools/audio_sources/generated_voice/NOTICE.md",
            "CC BY-SA 4.0",
        )
    if path in OWNER_INTERFACE_PATHS:
        return (
            "interface_owner_audio",
            "ASSETS.md",
            "Frozen Dawn original",
        )
    if path in INTERFACE_PATHS:
        return (
            "interface_procedural",
            "tools/audio_sources/interface/SOURCES.md",
            "Frozen Dawn original",
        )

    prefix_groups = (
        (("ambient/wind_early_forest",), "phase_one_soft_wind_cc0", "tools/audio_sources/phase_one_soft_wind/SOURCES.md", "CC0-derived"),
        (("ambient/wind_phase_one_",), "phase_one_wind_cc0", "tools/audio_sources/phase_one_wind/SOURCES.md", "CC0-derived"),
        (("entity/blind_architect/",), "blind_architect_cc0", "tools/audio_sources/blind_architect/SOURCES.md", "CC0-derived"),
        (("entity/architect/",), "architect_procedural", "tools/audio_sources/architect/SOURCES.md", "Frozen Dawn original"),
        (("entity/rimebound/",), "rimebound_procedural", "tools/audio_sources/rimebound/SOURCES.md", "Frozen Dawn original"),
        (("block/stillpoint_core/",), "stillpoint_procedural", "tools/audio_sources/stillpoint_core/SOURCES.md", "Frozen Dawn original"),
        (("block/plumb_line/",), "plumb_line_procedural", "tools/audio_sources/plumb_line/SOURCES.md", "Frozen Dawn original"),
        (("entity/master_architect/", "entity/thae_iven_heart/", "entity/hearth/", "music/master_architect/", "music/heart/", "ui/thaeven_"), "master_thae_iven_owner", "tools/audio_sources/master_architect/SOURCES.md", "Frozen Dawn original"),
        (("entity/aggregate/",), "aggregate_mixed", "tools/audio_sources/aggregate/SOURCES.md", "CC0-derived"),
        (("entity/frostwrithe/",), "frostwrithe_mixed", "tools/audio_sources/frostwrithe/SOURCES.md", "CC0-derived"),
        (("player/hearthrot/", "ambient/hearthrot_rasp.ogg"), "hearthrot_mixed", "tools/audio_sources/hearthrot/SOURCES.md", "CC0-derived and original"),
        (("entity/remnant/",), "remnant_mixed", "tools/audio_sources/remnant/SOURCES.md", "CC0-derived and original"),
        (("entity/resonant/",), "resonant_mixed", "tools/audio_sources/resonant/SOURCES.md", "CC0-derived"),
        (("entity/undone_architect/",), "undone_architect_mixed", "tools/audio_sources/undone_architect/SOURCES.md", "CC0 and source-site terms"),
        (("ambient/bloom/", "block/bloom_core/", "entity/bloom_spore/", "entity/bloombound_undone/", "music/bloom/"), "bloom_mixed", "tools/audio_sources/bloom/SOURCES.md", "Inherited source terms and original"),
        (("entity/archivist/",), "archivist_mixed", "tools/audio_sources/archivist/SOURCES.md", "CC0, CC BY 4.0, and original"),
        (("entity/undone/",), "undone_owner_audio", "tools/audio_sources/undone/SOURCES.md", "Frozen Dawn original"),
        (("ambient/wind_post_maeve_",), "post_maeve_wind_procedural", "tools/audio_sources/post_maeve_wind/SOURCES.md", "Frozen Dawn original"),
        (("blocks/reactor/geiger_",), "hearthstone_geiger_cc0", "tools/audio_sources/hearthstone/SOURCES.md", "CC0-derived"),
(("blocks/sfr/",), "sfr_reactor_procedural", "tools/generate_sfr_sounds.sh", "Frozen Dawn original"),
        (("blocks/hyperion/",), "hyperion_storage_procedural", "tools/audio_sources/hyperion/SOURCES.md", "Frozen Dawn original"),
        (("item/sever_lash/",), "sever_lash_procedural", "tools/audio_sources/sever_lash/SOURCES.md", "Frozen Dawn original"),
        (("item/terminus/",), "terminus_procedural", "tools/audio_sources/terminus/SOURCES.md", "Frozen Dawn original"),
        (("blocks/vault/",), "terminus_procedural", "tools/audio_sources/terminus/SOURCES.md", "Frozen Dawn original"),
        (("blocks/icarus/",), "icarus_reactor_procedural", "tools/generate_icarus_sounds.sh", "Frozen Dawn original"),
        (("blocks/reactor/",), "hearthstone_reactor_procedural", "tools/audio_sources/hearthstone/SOURCES.md", "Frozen Dawn original"),
        (("entity/shepherd/", "block/cs1_dock/"), "shepherd_procedural", "tools/audio_sources/shepherd/SOURCES.md", "Frozen Dawn original"),
        (("block/descent/",), "descent_melody_procedural", "tools/audio_sources/descent/SOURCES.md", "Frozen Dawn original"),
        (("ambient/descent/",), "descent_icicle_mixed", "tools/audio_sources/descent/SOURCES.md", "CC0-derived and original"),
    )
    for prefixes, group, evidence, license_name in prefix_groups:
        if path.startswith(prefixes):
            return group, evidence, license_name

    if path.startswith("block/oxygen_gauge/"):
        return "room_oxygen_warnings", "tools/audio_sources/room_oxygen/SOURCES.md", "CC0-derived" if path.endswith("critical.ogg") else "Frozen Dawn original"
    if path.startswith("block/airlock/"):
        return "airlock_machinery_recorded", "tools/audio_sources/airlock/SOURCES.md", "CC0-derived"
    if path.startswith("block/sweep_turret/"):
        return "sweep_turret_mixed", "tools/audio_sources/sweep_turret/SOURCES.md", "Frozen Dawn original" if "/fire_" in path and not path.endswith("stop.ogg") or path.endswith("/soul.ogg") else "CC0-derived"
    original_prefixes = (
        "ambient/",
        "blocks/",
        "music/phase",
        "music/the_summer_solstice_2077.ogg",
        "radio/",
        "terminal/",
    )
    if path.startswith(original_prefixes):
        return "baseline_owner_audio", "ASSETS.md", "Frozen Dawn original"

    raise ValueError(f"No provenance classification for {path}")


def main() -> None:
    rows = []
    for source in sorted(SOUND_ROOT.rglob("*.ogg")):
        relative = source.relative_to(SOUND_ROOT).as_posix()
        group, evidence, license_name = classify(relative)
        rows.append(
            {
                "runtime_path": f"assets/frozendawn/sounds/{relative}",
                "sha256": hashlib.sha256(source.read_bytes()).hexdigest(),
                "provenance_group": group,
                "evidence": evidence,
                "license": license_name,
            }
        )

    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    with OUTPUT.open("w", newline="") as handle:
        writer = csv.DictWriter(
            handle,
            fieldnames=rows[0].keys(),
            delimiter="\t",
            lineterminator="\n",
        )
        writer.writeheader()
        writer.writerows(rows)
    print(f"Wrote {len(rows)} shipped audio records to {OUTPUT.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
