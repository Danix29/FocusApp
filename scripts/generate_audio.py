"""Synthesizes FocusLock's original casino music and sound effects into res/raw."""

import math
import random
import struct
import wave
from pathlib import Path

RATE = 22_050
OUTPUT = Path(__file__).resolve().parent.parent / "app/src/main/res/raw"
BEAT = 60 / 96  # slow lounge swing


def frequency(midi: int) -> float:
    return 440.0 * 2 ** ((midi - 69) / 12)


def add_tone(buffer: list[float], start: float, length: float, midi: int, volume: float,
             decay: float, harmonics: tuple[float, ...] = (1.0,)) -> None:
    """Mixes a decaying note into the buffer, wrapping around so loops are seamless."""
    first = int(start * RATE)
    total = int(length * RATE)
    base = 2 * math.pi * frequency(midi) / RATE
    for i in range(total):
        envelope = min(1.0, i / (0.008 * RATE)) * math.exp(-decay * i / RATE) * min(1.0, (total - i) / (0.02 * RATE))
        sample = sum(level * math.sin(base * (n + 1) * i) for n, level in enumerate(harmonics))
        buffer[(first + i) % len(buffer)] += volume * envelope * sample


def add_noise(buffer: list[float], start: float, length: float, volume: float, decay: float,
              rng: random.Random) -> None:
    first = int(start * RATE)
    previous = 0.0
    for i in range(int(length * RATE)):
        white = rng.uniform(-1, 1)
        buffer[(first + i) % len(buffer)] += volume * math.exp(-decay * i / RATE) * (white - previous)
        previous = white


def save(name: str, buffer: list[float]) -> None:
    peak = max(1.0, max(abs(s) for s in buffer))
    frames = b"".join(struct.pack("<h", int(s / peak * 30_000)) for s in buffer)
    with wave.open(str(OUTPUT / f"{name}.wav"), "wb") as file:
        file.setnchannels(1)
        file.setsampwidth(2)
        file.setframerate(RATE)
        file.writeframes(frames)


def lounge_loop() -> list[float]:
    rng = random.Random(7)
    # Dm9 - G13 - Cmaj9 - A7, twice. Each entry: chord voicing and walking bass.
    bars = [
        ((53, 57, 60, 64), (38, 41, 45, 44)),
        ((53, 57, 59, 64), (43, 41, 38, 37)),
        ((52, 55, 59, 62), (36, 40, 43, 46)),
        ((49, 55, 57, 61), (45, 43, 40, 39)),
    ] * 2
    buffer = [0.0] * int(len(bars) * 4 * BEAT * RATE)
    for index, (chord, bass) in enumerate(bars):
        bar = index * 4 * BEAT
        for offset, length in ((0.0, 1.4), (1.66, 0.6)):  # piano comping
            for note in chord:
                add_tone(buffer, bar + offset * BEAT, length * BEAT, note, 0.09, 2.5, (1.0, 0.35, 0.12))
        for beat, note in enumerate(bass):
            add_tone(buffer, bar + beat * BEAT, BEAT * 0.95, note, 0.32, 3.0, (1.0, 0.4))
        for beat in range(4):  # brushed cymbal with swung off-beats
            add_noise(buffer, bar + beat * BEAT, 0.12, 0.035, 30, rng)
            if beat % 2:
                add_noise(buffer, bar + (beat + 0.66) * BEAT, 0.08, 0.025, 45, rng)
    melody = {4: ((0, 76, 1.5), (2, 74, 1), (3, 72, 1)), 5: ((0, 71, 2.5),),
              6: ((0.66, 67, 1), (2, 72, 1.8)), 7: ((0, 73, 1), (1.66, 69, 2))}
    for index, notes in melody.items():
        for beat, note, length in notes:
            add_tone(buffer, (index * 4 + beat) * BEAT, length * BEAT, note, 0.12, 1.8, (1.0, 0.0, 0.2))
    return buffer


def card_swish() -> list[float]:
    buffer = [0.0] * int(0.14 * RATE)
    add_noise(buffer, 0.0, 0.13, 0.5, 28, random.Random(1))
    return buffer


def chip_click() -> list[float]:
    buffer = [0.0] * int(0.2 * RATE)
    for start, note in ((0.0, 103), (0.055, 108)):
        add_tone(buffer, start, 0.09, note, 0.6, 60, (1.0, 0.5))
    return buffer


def jingle(notes: tuple[int, ...], step: float) -> list[float]:
    buffer = [0.0] * int((len(notes) * step + 0.5) * RATE)
    for index, note in enumerate(notes):
        add_tone(buffer, index * step, 0.45, note, 0.5, 6, (1.0, 0.3, 0.1))
    return buffer


if __name__ == "__main__":
    OUTPUT.mkdir(parents=True, exist_ok=True)
    save("music_lounge", lounge_loop())
    save("sfx_card", card_swish())
    save("sfx_chip", chip_click())
    save("sfx_win", jingle((72, 76, 79, 84), 0.09))
    save("sfx_lose", jingle((67, 63, 60), 0.16))
