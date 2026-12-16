#!/usr/bin/env python3
"""Generate the letter audio-descriptions bundled with the app.

Catalan: Matxa-TTS v2 (BSC-LT/matxa-tts-v2-ca-multiaccent-graphemes) ONNX
end-to-end model, Balearic female voice approved by Jaume. NOTE: the sample
files were labelled the other way round; the female voice is speaker id 1
(the file mostra-ema-matxa-quim.mp3), scales [temperature=0.667,
length_scale=1.05], grapheme ids interspersed with pad id 0. Matxa is
non-commercial use only; see README.

Spanish: /opt/hatch/bin/tts (Muse speech synthesis), default voice, es.

Usage:
  generate_audio.py --matxa-model /path/matxa_v2_wavenext.onnx \
      [--only ca|es] [--force] [--verify]
  generate_audio.py --encode-only [--only ca|es] [--verify]

Run it with a Python that has onnxruntime + numpy for the Catalan part.
Outputs (single canonical layout, matching README + Gradle `decodeAudio`):
  app/src/main/assets/audio/{ca,es}_<letter>.mp3   working copies
  app/audio-src/{ca,es}_<letter>.mp3.b64           base64 text for the repo
(cedilla/enye named ca_cedilla / es_enye). Every run (re)encodes the .b64
files from the MP3s, including skipped/existing ones, so the two never drift.
--encode-only skips synthesis and only refreshes the .b64 files.
--verify additionally checks every expected MP3: ffprobe decodes it, its
duration is reasonable, ffmpeg volumedetect shows it is not silence, and
the .b64 decodes back byte-for-byte to the MP3.
"""
import argparse
import base64
import re
import pathlib
import subprocess
import sys
import wave

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from letters_data import build, audio_text  # noqa: E402

ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = ROOT / "app/src/main/assets/audio"
B64_OUT = ROOT / "app/audio-src"  # committed as text; Gradle decodeAudio reads this

# Matxa v2 grapheme vocabulary (matcha/text/symbols.py, v2-graphemes branch)
_PUNCT = ';:,.!?¡¿—…"«»“”()- '
_LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"
_IPA = ("ɑɐɒæɓʙβɔɕçɗɖðʤəɘɚɛɜɝɞɟʄɡɠɢʛɦɧħɥʜɨɪʝɭɬɫɮʟɱɯɰŋɳɲɴøɵɸθœɶʘɹɺɾɻʀʁɽʂʃʈʧʉʊʋⱱʌɣɤʍχʎʏʑʐʒʔʡʕʢǀǁǂǃˈˌːˑʼʴʰʱʲʷˠˤ˞↓↑→↗↘'̩'ᵻ")
_ACCENTED = "àáèéìíòóùú·üïöñ’#´"
SYMBOLS = ["_"] + list(_PUNCT) + list(_LETTERS) + list(_IPA) + list(_ACCENTED)
S2I = {s: i for i, s in enumerate(SYMBOLS)}


def matxa_wav(session, text, speaker=1):
    import numpy as np
    clean = " ".join(text.lower().split())
    missing = [c for c in clean if c not in S2I]
    if missing:
        raise ValueError(f"characters not in Matxa vocab: {missing} in {text!r}")
    seq = []
    for c in clean:
        seq += [0, S2I[c]]
    seq.append(0)
    _, wav = session.run(None, {
        "x": np.array([seq], dtype=np.int64),
        "x_lengths": np.array([len(seq)], dtype=np.int64),
        "scales": np.array([0.667, 1.05], dtype=np.float32),
        "spks": np.array([speaker], dtype=np.int64),
    })
    return wav.reshape(-1)


def write_mp3(samples, path, rate=22050):
    import numpy as np
    pcm = (np.clip(samples, -1, 1) * 32767).astype("<i2")
    tmp = path.with_suffix(".wav")
    with wave.open(str(tmp), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(rate)
        w.writeframes(pcm.tobytes())
    subprocess.run(["ffmpeg", "-y", "-v", "error", "-i", str(tmp),
                    "-codec:a", "libmp3lame", "-q:a", "4", str(path)], check=True)
    tmp.unlink()


def encode_b64(mp3_path):
    """Write app/audio-src/<name>.mp3.b64 (76-col wrapped, MIME-decodable)."""
    B64_OUT.mkdir(parents=True, exist_ok=True)
    data = base64.b64encode(mp3_path.read_bytes()).decode("ascii")
    wrapped = "\n".join(data[i:i + 76] for i in range(0, len(data), 76)) + "\n"
    out = B64_OUT / (mp3_path.name + ".b64")
    out.write_text(wrapped, encoding="ascii")
    return out


def verify(expected):
    """expected: list of MP3 paths. Returns list of failure strings."""
    failures = []
    for path in expected:
        problems = []
        if not path.exists():
            failures.append(f"{path.name}: MISSING")
            continue
        probe = subprocess.run(
            ["ffprobe", "-v", "error", "-show_entries", "format=duration",
             "-of", "csv=p=0", str(path)], capture_output=True, text=True)
        try:
            duration = float(probe.stdout.strip())
        except ValueError:
            duration = 0.0
        if probe.returncode or not (2.0 <= duration <= 30.0):
            problems.append(f"duration={duration:.2f}s")
        vol = subprocess.run(
            ["ffmpeg", "-i", str(path), "-af", "volumedetect",
             "-f", "null", "-"], capture_output=True, text=True)
        mean = re.search(r"mean_volume: (-?[\d.]+) dB", vol.stderr)
        peak = re.search(r"max_volume: (-?[\d.]+) dB", vol.stderr)
        mean_db = float(mean.group(1)) if mean else -999.0
        peak_db = float(peak.group(1)) if peak else -999.0
        if mean_db <= -50.0 or peak_db <= -20.0:
            problems.append(f"mean={mean_db:.1f}dB max={peak_db:.1f}dB (silence?)")
        b64 = B64_OUT / (path.name + ".b64")
        if not b64.exists():
            problems.append("missing .b64")
        elif base64.b64decode(b64.read_text()) != path.read_bytes():
            problems.append(".b64 does not decode to the MP3")
        status = "FAIL " + ", ".join(problems) if problems else "ok"
        print(f"verify {path.name}: {duration:.2f}s mean={mean_db:.1f}dB "
              f"max={peak_db:.1f}dB {status}")
        if problems:
            failures.append(f"{path.name}: " + ", ".join(problems))
    return failures


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--matxa-model",
                    help="required only when Catalan audio must be synthesized")
    ap.add_argument("--only", choices=["ca", "es"])
    ap.add_argument("--force", action="store_true",
                    help="re-synthesize even if the MP3 already exists")
    ap.add_argument("--encode-only", action="store_true",
                    help="do not synthesize; only refresh app/audio-src/*.b64")
    ap.add_argument("--verify", action="store_true",
                    help="verify duration/volume/b64 round-trip afterwards")
    args = ap.parse_args()
    OUT.mkdir(parents=True, exist_ok=True)
    data = build()
    session = None
    expected = []
    for entry in data["letters"]:
        for lang in ("ca", "es"):
            if args.only and lang != args.only:
                continue
            name = entry[f"audio_{lang}"]
            if not name:
                continue
            path = OUT / f"{name}.mp3"
            expected.append(path)
            if args.encode_only:
                if not path.exists():
                    sys.exit(f"--encode-only but {path} does not exist; "
                             "run without --encode-only to synthesize it")
                print("encode", encode_b64(path).name)
                continue
            if path.exists() and not args.force:
                print("skip", path.name, "->", encode_b64(path).name)
                continue
            text = audio_text(entry, lang)
            if lang == "ca":
                if session is None:
                    if not args.matxa_model:
                        sys.exit("--matxa-model is required to synthesize "
                                 "Catalan audio")
                    import onnxruntime as ort
                    session = ort.InferenceSession(
                        args.matxa_model, providers=["CPUExecutionProvider"])
                write_mp3(matxa_wav(session, text), path)
            else:
                subprocess.run(
                    ["/opt/hatch/bin/tts", "speak", "--language", "es",
                     "--output", str(path), "--text-stdin"],
                    input=text, text=True, check=True)
            print("wrote", path.name, path.stat().st_size, "bytes |", text[:60])
            print("encode", encode_b64(path).name)
    if args.verify:
        failures = verify(expected)
        if failures:
            sys.exit("verification FAILED:\n" + "\n".join(failures))
        print(f"verification OK: {len(expected)} files")


if __name__ == "__main__":
    main()
