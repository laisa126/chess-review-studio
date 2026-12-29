#!/usr/bin/env python3
"""Generate the app's board sounds from a single CC0 recording.

Source recording: "chess pieces.wav" by simone_ds (Freesound sound 366065),
published under CC0 1.0. The recording contains separate real chess-piece
impacts with varying force. This script cuts nine clean impacts, removes
low rumble and tail hiss, and layers selected impacts into the move,
capture, castle, check, promote, select and illegal cues. Two variants of
most cues are generated so repeated moves do not always replay an identical
sample.

Example:
    python3 android/scripts/generate-board-sounds.py \
        --source /path/to/simone_ds_chess_pieces_preview.mp3

Requires numpy, scipy and soundfile. The source MP3 is Freesound's official
high-quality preview of the CC0 recording; the script does not download it.
"""

from __future__ import annotations

import argparse
from pathlib import Path

import numpy as np
import soundfile as sf
from scipy.signal import butter, sosfilt

# Impact onsets in seconds, measured from the source recording. The cuts
# start 2 ms before each onset so the natural attack is preserved.
ONSETS = {
    "A": 1.1489,
    "B": 2.5752,
    "C": 5.5872,
    "D": 8.1228,
    "E": 12.2063,
    "F": 14.4788,
    "G": 16.3114,
    "H": 18.7202,
    "I": 21.2604,
}


class SoundBuilder:
    def __init__(self, source: Path) -> None:
        audio, self.sample_rate = sf.read(source, always_2d=True)
        if self.sample_rate != 48_000:
            raise ValueError(f"Expected a 48 kHz source, got {self.sample_rate} Hz")

        # A gentle 60 Hz high-pass removes handling rumble while leaving the
        # wooden body of each impact intact. The brighter and duller variants
        # are used only for the check accent and illegal cue.
        self.clean = self._filter(audio, 60, "highpass")
        self.bright = self._filter(audio, 500, "highpass")
        self.dull = self._filter(audio, 650, "lowpass")

    def _filter(self, audio: np.ndarray, frequency: int, kind: str) -> np.ndarray:
        order = 2 if kind == "highpass" else 4
        sos = butter(order, frequency, btype=kind, fs=self.sample_rate, output="sos")
        return sosfilt(sos, audio, axis=0)

    def impact(self, key: str, bright: bool = False, dull: bool = False) -> np.ndarray:
        audio = self.bright if bright else self.dull if dull else self.clean
        start = int((ONSETS[key] - 0.002) * self.sample_rate)
        return audio[start : start + int(0.5 * self.sample_rate)].copy()

    def stretch(self, audio: np.ndarray, factor: float) -> np.ndarray:
        positions = np.linspace(0, len(audio) - 1, int(len(audio) * factor))
        source_positions = np.arange(len(audio))
        return np.column_stack(
            [np.interp(positions, source_positions, audio[:, ch]) for ch in range(2)]
        )

    def compose(
        self, layers: list[tuple[np.ndarray, float, float]], duration: float
    ) -> np.ndarray:
        output = np.zeros((int(duration * self.sample_rate), 2))
        for audio, delay, gain in layers:
            start = int(delay * self.sample_rate)
            end = min(len(output), start + len(audio))
            if end > start:
                output[start:end] += audio[: end - start] * gain
        return output

    def finish(
        self, audio: np.ndarray, peak_ceiling: float, rms50_target: float
    ) -> np.ndarray:
        output = audio.copy()
        sample_rate = self.sample_rate

        # A 1.2 ms fade prevents a digital click at the file boundary without
        # softening the piece attack. The release is a raised cosine.
        fade_in = int(0.0012 * sample_rate)
        output[:fade_in] *= np.linspace(0, 1, fade_in)[:, None]
        release = int(0.018 * sample_rate)
        output[-release:] *= (0.5 + 0.5 * np.cos(np.linspace(0, np.pi, release)))[:, None]
        output -= np.mean(output, axis=0)

        # Gentle downward expansion after the transient suppresses preview
        # MP3/room hiss in the tail. The first 12 ms are untouched.
        mono = np.mean(output, axis=1)
        block = max(1, int(0.003 * sample_rate))
        blocks = np.sqrt(np.mean(mono[: len(mono) // block * block].reshape(-1, block) ** 2, axis=1))
        gains = np.clip((blocks - 0.0015) / (0.010 - 0.0015), 0.16, 1.0)
        gains[:4] = 1.0
        gains = np.convolve(np.pad(gains, (3, 3), mode="edge"), np.ones(7) / 7, mode="valid")
        repeated = np.repeat(gains, block)
        output[: len(repeated)] *= repeated[:, None]

        peak = np.max(np.abs(output))
        if peak == 0:
            raise ValueError("Generated a silent board sound")

        # Match perceived loudness (50 ms RMS) between takes of the same cue,
        # but never let the gain push a short transient over the peak ceiling.
        rms50 = np.sqrt(np.mean(output[: int(0.050 * sample_rate)] ** 2))
        gain = min(peak_ceiling / peak, rms50_target / rms50)
        return output * gain


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source", required=True, type=Path, help="Path to the CC0 source MP3")
    parser.add_argument(
        "--output-dir",
        type=Path,
        default=Path(__file__).resolve().parents[1] / "app/src/main/res/raw",
        help="Directory for generated WAV files",
    )
    args = parser.parse_args()

    builder = SoundBuilder(args.source)
    impact = builder.impact
    a, b, c, d, e, f, g, h, i = (impact(key) for key in "ABCDEFGHI")
    i_bright = builder.impact("I", bright=True)
    illegal_impact = builder.stretch(builder.impact("A", dull=True), 1.45)[
        : int(0.125 * builder.sample_rate)
    ]

    # Each clip is (filename, audio, peak ceiling, 50 ms RMS target).
    clips: list[tuple[str, np.ndarray, float, float]] = [
        ("board_move.wav", builder.compose([(a, 0.0, 1.0)], 0.150), 0.84, 0.082),
        ("board_move_2.wav", builder.compose([(b, 0.0, 1.0)], 0.150), 0.84, 0.082),
        ("board_move_3.wav", builder.compose([(e, 0.0, 1.0)], 0.145), 0.84, 0.082),
        ("board_move_4.wav", builder.compose([(g, 0.0, 1.0)], 0.165), 0.84, 0.082),
        ("board_select.wav", builder.compose([(c, 0.0, 1.0)], 0.110), 0.42, 0.045),
        ("board_select_2.wav", builder.compose([(i, 0.0, 1.0)], 0.110), 0.42, 0.045),
        (
            "board_capture.wav",
            builder.compose([(h, 0.0, 1.0), (a, 0.045, 0.38)], 0.190),
            0.88,
            0.075,
        ),
        (
            "board_capture_2.wav",
            builder.compose([(d, 0.0, 1.0), (c, 0.055, 0.45)], 0.195),
            0.88,
            0.075,
        ),
        (
            "board_castle.wav",
            builder.compose([(b, 0.0, 0.92), (f, 0.105, 0.78)], 0.255),
            0.84,
            0.084,
        ),
        (
            "board_castle_2.wav",
            builder.compose([(a, 0.0, 0.92), (e, 0.115, 0.82)], 0.275),
            0.84,
            0.084,
        ),
        (
            "board_check.wav",
            builder.compose([(h, 0.0, 1.0), (i_bright, 0.026, 0.42)], 0.180),
            0.88,
            0.075,
        ),
        (
            "board_check_2.wav",
            builder.compose([(d, 0.0, 1.0), (b, 0.062, 0.42)], 0.205),
            0.88,
            0.075,
        ),
        (
            "board_promote.wav",
            builder.compose([(g, 0.0, 0.78), (b, 0.082, 0.92)], 0.225),
            0.84,
            0.065,
        ),
        (
            "board_promote_2.wav",
            builder.compose([(c, 0.0, 0.82), (a, 0.092, 0.95)], 0.245),
            0.84,
            0.065,
        ),
        (
            "board_illegal.wav",
            builder.compose([(illegal_impact, 0.0, 1.0)], 0.185),
            0.62,
            0.140,
        ),
    ]

    args.output_dir.mkdir(parents=True, exist_ok=True)
    for filename, audio, peak_ceiling, rms50_target in clips:
        finished = builder.finish(audio, peak_ceiling, rms50_target)
        path = args.output_dir / filename
        sf.write(path, finished, builder.sample_rate, subtype="PCM_16")
        print(f"Wrote {path}")


if __name__ == "__main__":
    main()
