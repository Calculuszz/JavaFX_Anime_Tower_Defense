"""Generate original musical BGM (3 tracks) and SFX (10 sounds) as WAV files.

All audio is procedurally synthesized with pure Python (math/struct/wave),
100% original and copyright-free.
"""
import math
import os
import random
import struct
import sys
import wave


def write_wav(path, samples, rate=44100):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(rate)
        frames = bytearray()
        for s in samples:
            clamped = max(-1.0, min(1.0, s))
            frames += struct.pack("<h", int(clamped * 32767))
        w.writeframes(bytes(frames))


def note_freq(midi):
    return 440.0 * (2.0 ** ((midi - 69) / 12.0))


def osc_triangle(phase):
    return 2.0 * abs(2.0 * (phase - math.floor(phase + 0.5))) - 1.0


def osc_square(phase, duty=0.5):
    return 1.0 if (phase - math.floor(phase)) < duty else -1.0


def synth_bgm(melody, bass, bpm, rate=22050, lead_wave="tri", bass_gain=0.22, lead_gain=0.26):
    """Render a seamless looping melody + bassline track."""
    beat_sec = 60.0 / bpm
    total_beats = sum(d for _, d in melody)
    total_samples = int(total_beats * beat_sec * rate)
    buf = [0.0] * total_samples

    # Render melody
    t_beat = 0.0
    for midi, dur in melody:
        start = int(t_beat * beat_sec * rate)
        length = int(dur * beat_sec * rate)
        if midi is not None:
            f = note_freq(midi)
            for i in range(length):
                idx = start + i
                if idx >= total_samples:
                    break
                t = i / rate
                env = min(1.0, i / (0.015 * rate)) * math.exp(-t * 2.2)
                ph = f * t
                if lead_wave == "sq":
                    val = 0.65 * osc_square(ph, 0.35) + 0.35 * math.sin(2 * math.pi * ph)
                else:
                    val = 0.65 * osc_triangle(ph) + 0.35 * math.sin(2 * math.pi * ph * 2) * 0.3
                buf[idx] += val * env * lead_gain
        t_beat += dur

    # Render bass
    t_beat = 0.0
    for midi, dur in bass:
        start = int(t_beat * beat_sec * rate)
        length = int(dur * beat_sec * rate)
        if midi is not None:
            f = note_freq(midi)
            for i in range(length):
                idx = start + i
                if idx >= total_samples:
                    break
                t = i / rate
                env = min(1.0, i / (0.01 * rate)) * math.exp(-t * 1.8)
                val = 0.7 * math.sin(2 * math.pi * f * t) + 0.3 * osc_triangle(f * t)
                buf[idx] += val * env * bass_gain
        t_beat += dur

    # Gentle fade at very ends to guarantee zero loop click
    fade = int(0.01 * rate)
    for i in range(fade):
        k = i / fade
        buf[i] *= k
        buf[total_samples - 1 - i] *= k
    return buf


def generate_bgms(sound_dir):
    # 1. Menu BGM: Dreamy anime fantasy theme (A minor -> F -> C -> G)
    menu_melody = [
        (69, 1), (72, 1), (76, 1.5), (74, 0.5),
        (72, 1), (71, 1), (69, 2),
        (65, 1), (69, 1), (72, 1.5), (76, 0.5),
        (74, 2), (71, 2),
        (72, 1), (76, 1), (79, 1.5), (76, 0.5),
        (74, 1), (72, 1), (71, 2),
        (69, 1), (71, 1), (72, 1), (74, 1),
        (76, 3), (None, 1),
    ]
    menu_bass = [
        (45, 2), (52, 2), (45, 2), (52, 2),
        (41, 2), (48, 2), (43, 2), (50, 2),
        (48, 2), (55, 2), (43, 2), (50, 2),
        (41, 2), (43, 2), (45, 4),
    ]
    write_wav(os.path.join(sound_dir, "bgm_menu.wav"),
              synth_bgm(menu_melody, menu_bass, bpm=108, lead_wave="tri"), rate=22050)

    # 2. Battle BGM: Energetic heroic defense theme (136 BPM)
    battle_melody = [
        (64, 0.5), (67, 0.5), (71, 1), (72, 0.5), (71, 0.5), (69, 1),
        (67, 0.5), (69, 0.5), (71, 1), (64, 1), (None, 1),
        (69, 0.5), (72, 0.5), (76, 1), (74, 0.5), (72, 0.5), (71, 1),
        (74, 1), (71, 1), (67, 1.5), (None, 0.5),
        (76, 0.5), (74, 0.5), (72, 1), (71, 0.5), (72, 0.5), (74, 1),
        (72, 0.5), (71, 0.5), (69, 1), (67, 1), (64, 1),
        (66, 0.5), (69, 0.5), (71, 1), (74, 1), (71, 1),
        (76, 2.5), (None, 1.5),
    ]
    battle_bass = [
        (40, 1), (47, 1), (40, 1), (47, 1),
        (43, 1), (50, 1), (40, 1), (47, 1),
        (45, 1), (52, 1), (45, 1), (52, 1),
        (43, 1), (50, 1), (43, 2),
        (48, 1), (55, 1), (43, 1), (50, 1),
        (45, 1), (52, 1), (40, 2),
        (42, 1), (47, 1), (47, 1), (47, 1),
        (40, 2), (47, 2),
    ]
    write_wav(os.path.join(sound_dir, "bgm_battle.wav"),
              synth_bgm(battle_melody, battle_bass, bpm=136, lead_wave="sq", lead_gain=0.20), rate=22050)

    # 3. Boss BGM: Intense dramatic D minor theme (152 BPM)
    boss_melody = [
        (62, 0.5), (62, 0.5), (69, 1), (68, 0.5), (69, 0.5), (70, 1),
        (69, 0.5), (65, 0.5), (64, 1), (62, 1), (None, 1),
        (74, 0.5), (74, 0.5), (73, 1), (74, 0.5), (76, 0.5), (77, 1),
        (76, 0.5), (74, 0.5), (73, 1), (69, 2),
        (70, 0.5), (69, 0.5), (67, 1), (65, 0.5), (67, 0.5), (69, 1),
        (64, 0.5), (65, 0.5), (67, 1), (69, 1), (61, 1),
        (62, 0.5), (65, 0.5), (69, 0.5), (74, 0.5), (73, 1), (74, 1),
        (74, 2.5), (None, 1.5),
    ]
    boss_bass = [
        (38, 0.5), (38, 0.5), (50, 0.5), (38, 0.5), (38, 0.5), (38, 0.5), (46, 1),
        (38, 0.5), (38, 0.5), (45, 1), (38, 2),
        (38, 0.5), (38, 0.5), (49, 1), (41, 1), (45, 1),
        (45, 0.5), (45, 0.5), (49, 1), (45, 2),
        (46, 1), (43, 1), (41, 1), (45, 1),
        (40, 1), (43, 1), (45, 1), (37, 1),
        (38, 1), (41, 1), (45, 1), (38, 1),
        (38, 2), (45, 2),
    ]
    write_wav(os.path.join(sound_dir, "bgm_boss.wav"),
              synth_bgm(boss_melody, boss_bass, bpm=152, lead_wave="sq", lead_gain=0.22, bass_gain=0.28), rate=22050)


def generate_sfx(sound_dir):
    rate = 44100
    rng = random.Random(7)

    # 1. ui_click.wav
    n = int(rate * 0.08)
    write_wav(os.path.join(sound_dir, "ui_click.wav"), [
        math.sin(2 * math.pi * (880 if i / rate < 0.03 else 1320) * (i / rate))
        * math.exp(-(i / rate) * 40) * 0.5
        for i in range(n)
    ])

    # 2. unit_place.wav (crisp resonant pop + chime)
    n = int(rate * 0.18)
    write_wav(os.path.join(sound_dir, "unit_place.wav"), [
        (0.5 * math.sin(2 * math.pi * (320 + 600 * (i / rate)) * (i / rate))
         + 0.3 * math.sin(2 * math.pi * 660 * (i / rate)))
        * math.exp(-(i / rate) * 20) * 0.55
        for i in range(n)
    ])

    # 3. unit_attack.wav (short energetic slash/whoosh)
    n = int(rate * 0.11)
    write_wav(os.path.join(sound_dir, "unit_attack.wav"), [
        (0.55 * math.sin(2 * math.pi * (950 - 5200 * (i / rate)) * (i / rate))
         + 0.25 * (rng.random() * 2 - 1))
        * math.exp(-(i / rate) * 32) * 0.45
        for i in range(n)
    ])

    # 4. unit_skill.wav (sparkling magic burst)
    n = int(rate * 0.35)
    write_wav(os.path.join(sound_dir, "unit_skill.wav"), [
        (0.45 * math.sin(2 * math.pi * (523 + 1200 * (i / rate)) * (i / rate))
         + 0.35 * math.sin(2 * math.pi * (784 + 900 * (i / rate)) * (i / rate))
         + 0.2 * osc_triangle(1046 * (i / rate)))
        * math.exp(-(i / rate) * 8.5) * 0.5
        for i in range(n)
    ])

    # 5. unit_upgrade.wav (3-note ascending chime)
    n = int(rate * 0.36)
    freqs = [523.25, 659.25, 1046.5]
    samples = []
    for i in range(n):
        t = i / rate
        idx = min(2, int(t / 0.10))
        lt = t - idx * 0.10
        v = math.sin(2 * math.pi * freqs[idx] * lt) * math.exp(-lt * 12) * 0.5
        samples.append(v)
    write_wav(os.path.join(sound_dir, "unit_upgrade.wav"), samples)

    # 6. unit_sell.wav (double coin clink)
    n = int(rate * 0.22)
    samples = []
    for i in range(n):
        t = i / rate
        f = 1568 if t < 0.08 else 2093
        lt = t if t < 0.08 else t - 0.08
        samples.append(math.sin(2 * math.pi * f * lt) * math.exp(-lt * 22) * 0.45)
    write_wav(os.path.join(sound_dir, "unit_sell.wav"), samples)

    # 7. enemy_die.wav (descending pop)
    n = int(rate * 0.14)
    write_wav(os.path.join(sound_dir, "enemy_die.wav"), [
        math.sin(2 * math.pi * max(90, 520 - 2600 * (i / rate)) * (i / rate))
        * math.exp(-(i / rate) * 24) * 0.45
        for i in range(n)
    ])

    # 8. summon.wav (gacha rising shimmer + bright chord)
    n = int(rate * 0.65)
    samples = []
    for i in range(n):
        t = i / rate
        if t < 0.32:
            f = 440 + 1800 * t
            v = (0.5 * math.sin(2 * math.pi * f * t) + 0.3 * osc_triangle(f * 1.5 * t)) * (t / 0.32)
        else:
            lt = t - 0.32
            v = (math.sin(2 * math.pi * 523.25 * lt)
                 + math.sin(2 * math.pi * 659.25 * lt)
                 + math.sin(2 * math.pi * 783.99 * lt)
                 + math.sin(2 * math.pi * 1046.5 * lt)) * 0.25 * math.exp(-lt * 6.5)
        samples.append(v * 0.55)
    write_wav(os.path.join(sound_dir, "summon.wav"), samples)

    # 9. victory.wav (triumphant 4-note fanfare)
    notes = [(523.25, 0.14), (659.25, 0.14), (783.99, 0.14), (1046.5, 0.48)]
    samples = []
    for f, dur in notes:
        for i in range(int(rate * dur)):
            t = i / rate
            env = min(1.0, i / (0.01 * rate)) * math.exp(-t * 4.5)
            v = (0.6 * math.sin(2 * math.pi * f * t) + 0.3 * osc_triangle(f * 2 * t)) * env * 0.55
            samples.append(v)
    write_wav(os.path.join(sound_dir, "victory.wav"), samples)

    # 10. defeat.wav (somber descending minor cadence)
    notes = [(440.0, 0.22), (392.0, 0.22), (349.23, 0.22), (293.66, 0.55)]
    samples = []
    for f, dur in notes:
        for i in range(int(rate * dur)):
            t = i / rate
            env = min(1.0, i / (0.015 * rate)) * math.exp(-t * 4.0)
            v = (0.7 * math.sin(2 * math.pi * f * t) + 0.2 * osc_triangle(f * t)) * env * 0.5
            samples.append(v)
    write_wav(os.path.join(sound_dir, "defeat.wav"), samples)

    # 11. attack_sword.wav (metallic blade slash)
    n = int(rate * 0.14)
    write_wav(os.path.join(sound_dir, "attack_sword.wav"), [
        (0.50 * math.sin(2 * math.pi * (1450 - 7200 * (i / rate)) * (i / rate))
         + 0.30 * (rng.random() * 2 - 1)
         + 0.20 * math.sin(2 * math.pi * 2400 * (i / rate)))
        * math.exp(-(i / rate) * 26) * 0.52
        for i in range(n)
    ])

    # 12. attack_bow.wav (crisp bowstring twang + arrow zip)
    n = int(rate * 0.13)
    write_wav(os.path.join(sound_dir, "attack_bow.wav"), [
        (0.55 * osc_triangle((620 + 1800 * (i / rate)) * (i / rate))
         + 0.25 * math.sin(2 * math.pi * 1280 * (i / rate))
         + 0.15 * (rng.random() * 2 - 1))
        * math.exp(-(i / rate) * 28) * 0.45
        for i in range(n)
    ])

    # 13. attack_magic.wav (resonant arcane blast)
    n = int(rate * 0.20)
    write_wav(os.path.join(sound_dir, "attack_magic.wav"), [
        (0.45 * math.sin(2 * math.pi * (380 + 950 * (i / rate)) * (i / rate))
         + 0.35 * math.sin(2 * math.pi * (760 - 1100 * (i / rate)) * (i / rate))
         + 0.20 * (rng.random() * 2 - 1))
        * math.exp(-(i / rate) * 16) * 0.50
        for i in range(n)
    ])

    # 14. summon_mythic.wav (grand orchestral chime + heroic arpeggio)
    notes = [(523.25, 0.12), (659.25, 0.12), (783.99, 0.12), (1046.5, 0.14), (1318.5, 0.55)]
    samples = []
    for f, dur in notes:
        for i in range(int(rate * dur)):
            t = i / rate
            env = min(1.0, i / (0.008 * rate)) * math.exp(-t * 3.8)
            v = (0.50 * math.sin(2 * math.pi * f * t)
                 + 0.30 * math.sin(2 * math.pi * f * 1.5 * t)
                 + 0.20 * osc_triangle(f * 2 * t)) * env * 0.58
            samples.append(v)
    write_wav(os.path.join(sound_dir, "summon_mythic.wav"), samples)


def main():
    out = sys.argv[1] if len(sys.argv) > 1 else "src/main/resources/assets"
    sound_dir = os.path.join(out, "sounds")
    os.makedirs(sound_dir, exist_ok=True)
    generate_bgms(sound_dir)
    generate_sfx(sound_dir)
    print("All BGM and SFX generated in", sound_dir)


if __name__ == "__main__":
    main()
