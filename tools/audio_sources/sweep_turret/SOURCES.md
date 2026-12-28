# ORSA ST-9 Sweep Turret sounds

Made for Task B0 of `docs/base-defense-plan.md`, 2026-12-22 (Pacific), by Frozen Dawn through Claude Code at the owner's
request. The shot is original synthesis and was approved first. The owner turned down the synthesized set around it, then
heard two takes of each of those sounds, one built on recordings and one synthesized, and picked the recordings
("All A").

No new recordings were added. These use CC0 1.0 recordings the repository already keeps, whose own ledgers name
each creator and licence:

| Recording | Creator | Ledger | Used in |
| --- | --- | --- | --- |
| `airlock/recordings/foley100/machine_03.ogg` | rubberduck | [airlock](../airlock/SOURCES.md) | servo |
| `airlock/recordings/rattle1.wav` | Brian MacIntosh (BMacZero) | airlock | servo |
| `airlock/recordings/squeakyclick1.wav` | Brian MacIntosh (BMacZero) | airlock | lock |
| `airlock/recordings/clank1.wav` | Brian MacIntosh (BMacZero) | airlock | lock, hit, fire_stop, overheat |
| `airlock/recordings/mechanical2.wav` | Brian MacIntosh (BMacZero) | airlock | overheat |
| `airlock/recordings/air_short.mp3` | wavecal22 | airlock | hit, fire_stop |
| `airlock/recordings/air_long.mp3` | wavecal22 | airlock | overheat |
| `resonant/metal_groan_cc0.mp3` | sfstudios | [resonant](../resonant/SOURCES.md) | overheat, warning |
| `room_oxygen/klaxon-584001-hq.mp3` | InfamousLazure | [room oxygen](../room_oxygen/SOURCES.md) | warning |

`fire_1`, `fire_2`, `fire_3` and `soul` use no recordings (`soul`, the Architect Soul's hum, was added 2026-12-27). The others layer the recordings, slowed or sped like tape, with
synthesized tones or noise, a small room echo and light saturation.

Reproduce with `python3 tools/generate_sweep_turret_sounds.py` (ffmpeg and oggenc). Every file is mono 44.1 kHz Vorbis,
`oggenc -q 5`, with fixed noise seeds. Hashes are in `docs/audio/SHIPPED_AUDIO_INVENTORY.tsv`. No sound event uses these
files until Task B6.
