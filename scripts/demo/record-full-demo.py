#!/usr/bin/env python3
"""Capture the complete scripted walkthrough and stage it with the GitHub Pages site."""

import argparse
from hashlib import sha256
from html import escape
import io
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile
import time
from urllib.parse import urlparse

import walkthrough

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
RECORDER = ROOT / "docs/skills/android-ui-demo/scripts/record-demo.sh"
MEDIA = "wanderstow-demo"
CHAPTERS = (
    ("planning", "Create a Grasmere trip, choose the travel dates, and set a reminder."),
    ("itinerary_and_packing", "Plan a walk to Easedale Tarn and mark a rain jacket as packed."),
    ("explore", "Find Grasmere in Explore, filter saved pins on the map, and start the trip download."),
    ("offline_map", "Save a pin offline, then find the reminder to download the full driving area in Google Maps."),
    ("field", "Use simulated GPS to record a walk, pause, resume, and save the journey."),
    ("journeys", "Import a fictional GPX track, find it by name, and export a copy."),
    ("journal", "Save a note and a campsite photo to the trip's journal while offline."),
    ("backup", "Switch the app's appearance, then create and restore a local backup."),
    ("widget", "Add the Next trip widget and open the trip from the home screen."),
    ("wide_layout", "Select the trip in the wide, two-pane layout."),
    ("archive", "Archive the completed trip and reopen its photo journal."),
)


def run(*args):
    subprocess.run(args, check=True)


def duration_ms(video):
    value = subprocess.check_output([
        "ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", video,
    ], text=True)
    return round(float(value.strip()) * 1000)


def timestamp(milliseconds):
    seconds, fraction = divmod(milliseconds, 1000)
    minutes, seconds = divmod(seconds, 60)
    hours, minutes = divmod(minutes, 60)
    return f"{hours:02}:{minutes:02}:{seconds:02}.{fraction:03}"


def cover_credit():
    """Use the same public attribution attached to the app's cached demo cover."""
    key = sha256(walkthrough.DESTINATION.lower().encode()).hexdigest()
    raw = subprocess.run(
        ["adb", "-s", os.environ["ANDROID_SERIAL"], "exec-out", "run-as", walkthrough.APP,
         "cat", f"cache/openverse-trip-covers/{key}"], capture_output=True, check=False,
    )
    if raw.returncode or len(raw.stdout) < 10:
        return ""
    source = io.BytesIO(raw.stdout)
    values = []
    for _ in range(5):
        length = int.from_bytes(source.read(2), "big")
        values.append(source.read(length).decode("utf-8"))
    title, author, source_url, licence, licence_url = values
    for url in (source_url, licence_url):
        if urlparse(url).scheme not in ("https", "http"):
            raise ValueError("Unexpected cover attribution URL")
    return (
        f' Recorded cover <a href="{escape(source_url)}">{escape(title)}</a> by {escape(author)}, '
        f'cropped in the app, <a href="{escape(licence_url)}">{escape(licence)}</a>.'
    )


def stage_site(output, clips, work_dir):
    playlist = work_dir / "takes.txt"
    playlist.write_text("".join(f"file {clip.name}\n" for clip, _ in clips))
    shutil.copytree(ROOT / "docs", output, ignore=shutil.ignore_patterns(".DS_Store"))
    video = output / "media" / f"{MEDIA}.mp4"
    run("ffmpeg", "-nostdin", "-v", "error", "-y", "-f", "concat", "-safe", "1", "-i", playlist,
        "-map", "0:v:0", "-c", "copy", "-movflags", "+faststart", video)
    caption_file = output / "media" / f"{MEDIA}.en.vtt"
    elapsed = 0
    captions = ["WEBVTT\n\n"]
    for clip, caption in clips:
        duration = duration_ms(clip)
        start = elapsed + 200
        end = min(elapsed + duration - 100, start + 6500)
        if end <= start:
            raise ValueError(f"Recording is too short: {clip.name}")
        captions.append(f"{timestamp(start)} --> {timestamp(end)} line:82%\n{caption}\n\n")
        elapsed += duration
    if abs(duration_ms(video) - elapsed) > 200:
        raise ValueError("Assembled video duration differs from the chapter timestamps")
    caption_file.write_text("".join(captions))

    page = output / "index.html"
    html = page.read_text()
    description = (
        "Follow a fictional Lake District trip through planning, offline maps and pins, GPS recording, "
        "GPX exchange, the photo journal, backup, the Next trip widget, and the archived trip journal."
    )
    html, descriptions = re.subn(r"(?<=<div>\n          <p>)Follow a fictional[^<]+", description, html)
    minutes, seconds = divmod(round(elapsed / 1000), 60)
    html, durations = re.subn(r"\d+:\d{2}(?= · Silent with English captions)", f"{minutes}:{seconds:02}", html)
    if (descriptions, durations) != (1, 1):
        raise ValueError("The showcase's demo description or duration marker is missing")
    credit = cover_credit()
    if credit:
        html = html.replace("Maps by <a", f"{credit.strip()} Maps by <a", 1)
    for asset in (video, caption_file):
        revision = sha256(asset.read_bytes()).hexdigest()[:16]
        html = html.replace(f'media/{asset.name}"', f'media/{asset.name}?v={revision}"')
    page.write_text(html)


def record(output):
    walkthrough.setup(HERE)
    with tempfile.TemporaryDirectory(prefix="wanderstow-demo-") as temporary:
        work_dir = Path(temporary)
        clips = []
        for name, caption in CHAPTERS:
            if name == "offline_map":
                # Let the real trip-pack download finish without recording a long progress screen.
                walkthrough.wait_for("Open offline map", timeout=150)
            if name == "wide_layout":
                walkthrough.shell("wm", "density", 300)
                walkthrough.shell("wm", "user-rotation", "lock", 1)
                walkthrough.launch()
                walkthrough.wait_for("Active trips")
            clip = work_dir / f"{name}.mp4"
            print(f"Recording {name}", flush=True)
            run("bash", RECORDER, os.environ["ANDROID_SERIAL"], clip, sys.executable, __file__, "--chapter", name)
            clips.append((clip, caption))
            if name == "wide_layout":
                walkthrough.shell("wm", "user-rotation", "lock", 0)
                walkthrough.shell("wm", "density", 420)
        stage_site(output, clips, work_dir)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    target = parser.add_mutually_exclusive_group(required=True)
    target.add_argument("--site", type=Path, help="Unused directory for the complete Pages artifact")
    target.add_argument("--chapter", choices=[name for name, _ in CHAPTERS], help=argparse.SUPPRESS)
    args = parser.parse_args()
    if not os.environ.get("ANDROID_SERIAL", "").startswith("emulator-"):
        parser.error("Set ANDROID_SERIAL to a disposable Android emulator with the debug app installed")
    if args.chapter:
        getattr(walkthrough, args.chapter)()
        time.sleep(1.5)
    else:
        if args.site.exists():
            parser.error("Choose an unused output directory")
        walkthrough.launch()
        walkthrough.wait_for("Sample trip")
        record(args.site.resolve())


if __name__ == "__main__":
    main()
