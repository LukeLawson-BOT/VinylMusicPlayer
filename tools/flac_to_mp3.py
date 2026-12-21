"""Double-click to convert FLAC files, or run with file/folder arguments."""
import argparse
import os
from pathlib import Path
import queue
import re
from mutagen import MutagenError
from mutagen.flac import FLAC
from mutagen.id3 import ID3, APIC, COMM, TXXX, USLT, Frames
import shutil
import subprocess
import sys
import tempfile
import threading


QUALITY = {
    "Highest quality  ·  V0": ["-q:a", "0"],
    "Smaller files  ·  V2": ["-q:a", "2"],
    "Fixed bitrate  ·  320 kbps": ["-b:a", "320k"],
}


def encoder():
    if path := shutil.which("ffmpeg"):
        return path
    for folder in (os.getenv("LOCALAPPDATA"), Path.home() / "AppData/Local"):
        if folder:
            local = Path(folder) / "Programs/turbodownloader/resources/bin/ffmpeg.exe"
            if local.is_file():
                return str(local)
    return None


def copy_tags(src, output):
    source = FLAC(src)
    tags = ID3()
    fields = {
        "title": "TIT2", "artist": "TPE1", "album": "TALB", "albumartist": "TPE2",
        "genre": "TCON", "composer": "TCOM", "conductor": "TPE3", "remixer": "TPE4",
        "date": "TDRC", "year": "TDRC", "originaldate": "TDOR", "copyright": "TCOP",
        "organization": "TPUB", "label": "TPUB", "isrc": "TSRC", "bpm": "TBPM",
        "lyricist": "TEXT", "language": "TLAN", "grouping": "TIT1", "subtitle": "TIT3",
        "tracknumber": "TRCK", "discnumber": "TPOS", "encodedby": "TENC",
    }
    lyrics = []
    values = {}
    # Keep original Vorbis fields as well, including repeated values and full dates.
    for key, value in source.tags or []:
        name = re.sub(r"[\s_-]", "", key.lower())
        values.setdefault(name, []).append(value)
        desc = key
        index = 1
        while "TXXX:" + desc in tags:
            index += 1
            desc = f"{key} [{index}]"
        tags.add(TXXX(encoding=1, desc=desc, text=[value]))
        if name.startswith(("lyrics", "syncedlyrics", "synchronizedlyrics",
                            "unsyncedlyrics", "unsynchronizedlyrics", "lrc")) and value.strip():
            lyrics.append(value)
    for name, frame in fields.items():
        if name not in values or frame in tags:
            continue
        text = values[name]
        if name in ("tracknumber", "discnumber") and "/" not in text[0]:
            unit = name[:-6]
            total = values.get(unit + "total") or values.get("total" + unit + "s")
            if total:
                text = [text[0] + "/" + total[0]]
        tags.add(Frames[frame](encoding=1, text=text))
    if "comment" in values:
        tags.add(COMM(encoding=1, lang="eng", desc="", text=values["comment"]))
    # Vinyl reads the first USLT as text, including inline LRC timestamps.
    lyrics.sort(key=lambda text: not re.search(r"\[\d+:\d\d", text))
    if lyrics:
        tags.add(USLT(encoding=1, lang="eng", desc="", text=lyrics[0]))
    for i, pic in enumerate(source.pictures):
        desc = pic.desc
        while "APIC:" + desc in tags:
            desc += f" [{i+1}]"
        tags.add(APIC(encoding=1, mime=pic.mime, type=pic.type, desc=desc, data=pic.data))
    tags.save(output, v2_version=3)
    if lyrics and ID3(output).getall("USLT")[0].text != lyrics[0]:
        raise ValueError("Embedded lyrics did not survive conversion")


def convert(ffmpeg, src, dest, quality):
    dest.parent.mkdir(parents=True, exist_ok=True)
    if dest.exists():
        return "Already exists"
    with tempfile.TemporaryDirectory(dir=dest.parent) as tmp:
        output = Path(tmp) / "encoded.mp3"
        result = subprocess.run([
            ffmpeg, "-nostdin", "-hide_banner", "-loglevel", "error", "-xerror",
            "-i", str(src), "-map", "0:a:0", "-map_metadata", "-1",
            "-c:a", "libmp3lame", *quality, "-id3v2_version", "0",
            str(output),
        ], capture_output=True, encoding="utf-8", errors="replace",
            creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
        if result.returncode or not output.is_file() or not output.stat().st_size:
            raise ValueError(result.stderr.strip() or "Encoder produced no audio")
        copy_tags(src, output)
        # Publish only complete files and never replace an existing destination.
        if os.name == "nt":
            output.rename(dest)
        else:
            os.link(output, dest)
    return "Converted"


def batch(inputs, output, quality, log):
    ffmpeg = encoder()
    if not ffmpeg:
        raise ValueError("Install FFmpeg with libmp3lame and add it to PATH.")
    jobs = {}
    for path in inputs:
        path = Path(path).resolve()
        folder = path.is_dir()
        base = path if folder else path.parent
        root = Path(output).resolve() if output else base / "MP3"
        for src in sorted(path.rglob("*")) if folder else [path]:
            if src.is_file() and src.suffix.lower() == ".flac":
                jobs[src] = root / src.relative_to(base).with_suffix(".mp3")
    if not jobs:
        raise ValueError("No FLAC files found.")
    done = failed = before = after = 0
    for index, (src, dest) in enumerate(jobs.items(), 1):
        log(f"{index}/{len(jobs)}   {src.name}")
        try:
            status = convert(ffmpeg, src, dest, quality)
            if status == "Converted":
                done += 1
                before += src.stat().st_size
                after += dest.stat().st_size
            log(f"{status}   {dest}")
        except (OSError, ValueError, MutagenError) as error:
            failed += 1
            log(f"Failed   {error}")
    log(f"Converted {done}   ·   Skipped {len(jobs)-done-failed}   ·   Failed {failed}")
    if before:
        log(f"{before / 1e6:.2f} MB → {after / 1e6:.2f} MB")
    return failed


def window():
    import tkinter as tk
    from tkinter import filedialog, ttk
    from tkinter.scrolledtext import ScrolledText

    root = tk.Tk()
    root.title("FLAC to MP3")
    root.minsize(570, 405)
    frame = ttk.Frame(root, padding=18)
    frame.pack(fill="both", expand=True)
    frame.columnconfigure(1, weight=1)
    frame.rowconfigure(5, weight=1)
    inputs = []
    selection = tk.StringVar(value="Choose tracks or an album folder")
    output = tk.StringVar()
    quality = tk.StringVar(value=next(iter(QUALITY)))
    messages = queue.Queue()

    def choose(folder):
        paths = [filedialog.askdirectory()] if folder else filedialog.askopenfilenames(
            filetypes=[("FLAC audio", "*.flac *.FLAC")])
        if paths and paths[0]:
            inputs[:] = paths
            selection.set(Path(paths[0]).name if len(paths) == 1 else f"{len(paths)} files")

    def run():
        if not inputs:
            choose(False)
        if not inputs:
            return
        start.configure(state="disabled")
        text.delete("1.0", "end")
        args = (inputs.copy(), output.get().strip(), QUALITY[quality.get()])

        def worker():
            try:
                batch(*args, messages.put)
            except Exception as error:
                messages.put(str(error))
            finally:
                messages.put(None)

        threading.Thread(target=worker).start()
        poll()

    def poll():
        while not messages.empty():
            message = messages.get_nowait()
            if message is None:
                start.configure(state="normal")
                return
            text.insert("end", message + "\n")
            text.see("end")
        root.after(100, poll)

    ttk.Label(frame, text="FLAC to MP3", font=("Segoe UI", 18, "bold")).grid(
        row=0, columnspan=3, sticky="w", pady=(0, 12))
    ttk.Button(frame, text="Choose files", command=lambda: choose(False)).grid(row=1, column=0)
    ttk.Label(frame, textvariable=selection, width=28).grid(row=1, column=1, padx=10, sticky="ew")
    ttk.Button(frame, text="Choose folder", command=lambda: choose(True)).grid(row=1, column=2)
    ttk.Label(frame, text="Quality").grid(row=2, column=0, sticky="w")
    ttk.Combobox(frame, values=list(QUALITY), textvariable=quality, state="readonly").grid(
        row=2, column=1, columnspan=2, sticky="ew", padx=(10, 0), pady=12)
    ttk.Label(frame, text="Save to").grid(row=3, column=0, sticky="w")
    ttk.Entry(frame, textvariable=output).grid(row=3, column=1, padx=10, sticky="ew")
    ttk.Button(frame, text="Browse", command=lambda: output.set(
        filedialog.askdirectory() or output.get())).grid(row=3, column=2, sticky="ew")
    ttk.Label(frame, text="Leave blank to create an MP3 subfolder. Originals and existing files stay intact.").grid(
        row=4, columnspan=3, sticky="w", pady=10)
    text = ScrolledText(frame, width=62, height=9, wrap="word")
    text.grid(row=5, columnspan=3, sticky="nsew")
    start = ttk.Button(frame, text="Convert to MP3", command=run)
    start.grid(row=6, columnspan=3, sticky="ew", pady=(14, 0))
    root.mainloop()


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("inputs", nargs="*")
    parser.add_argument("-o", "--output")
    parser.add_argument("-q", "--quality", choices=["V0", "V2", "320"], default="V0")
    options = parser.parse_args()
    if options.inputs:
        if sys.stdout:
            sys.stdout.reconfigure(errors="replace")
        preset = list(QUALITY.values())[["V0", "V2", "320"].index(options.quality)]
        try:
            raise SystemExit(int(bool(batch(options.inputs, options.output, preset, print))))
        except (OSError, ValueError, MutagenError) as exc:
            parser.error(str(exc))
    else:
        window()
