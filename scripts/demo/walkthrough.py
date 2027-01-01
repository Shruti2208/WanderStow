"""Drive the public app on a clean, disposable English-language Android emulator."""

from datetime import date, timedelta
import os
from pathlib import Path
import re
import shlex
import subprocess
import time
import xml.etree.ElementTree as ET

APP = "com.shruti.wanderstow"
TRIP = "Lake District Weekend"
DESTINATION = "Grasmere"
PLACE = "Lakeside picnic stop"
NOTE = "Clouds lifted at the tarn. We stopped by the water for lunch."
REMOTE_XML = "/data/local/tmp/wanderstow-walkthrough.xml"


def adb(*args):
    return subprocess.check_output(
        ["adb", "-s", os.environ["ANDROID_SERIAL"], *map(str, args)],
        text=True, timeout=45,
    ).strip()


def shell(*args):
    return adb("shell", shlex.join(map(str, args)))


def screen():
    shell("uiautomator", "dump", REMOTE_XML)
    return list(ET.fromstring(adb("exec-out", "cat", REMOTE_XML)).iter("node"))


def labels(nodes):
    return sorted({value for node in nodes for value in
                   (node.get("text"), node.get("content-desc")) if value})


def match(nodes, label, contains=False):
    expected = label.casefold()

    def matches(value):
        value = value.casefold()
        return expected in value if contains else expected == value

    return [node for node in nodes if any(matches(node.get(key, "")) for key in ("text", "content-desc"))]


def wait_for(label, *, contains=False, timeout=15):
    deadline = time.monotonic() + timeout
    while True:
        nodes = screen()
        matches = match(nodes, label, contains)
        if matches:
            return matches[-1]
        if time.monotonic() >= deadline:
            raise AssertionError(f"Missing {label!r}. Visible: {labels(nodes)}")


def tap(node):
    left, top, right, bottom = map(int, re.findall(r"\d+", node.attrib["bounds"]))
    shell("input", "tap", (left + right) // 2, (top + bottom) // 2)
    time.sleep(.35)


def click(label, *, contains=False, timeout=15):
    tap(wait_for(label, contains=contains, timeout=timeout))


def optional(label, *, contains=False):
    matches = match(screen(), label, contains)
    if matches:
        tap(matches[-1])
        return True
    return False


def scroll():
    width, height = map(int, re.search(r"(\d+)x(\d+)$", shell("wm", "size")).groups())
    shell("input", "swipe", width // 2, int(height * .84), width // 2, int(height * .37), 520)
    time.sleep(.25)


def section(label):
    for _ in range(6):
        nodes = screen()
        hits = match(nodes, label)
        if hits:
            tap(hits[-1])
            return
        scroll()
    raise AssertionError(f"Could not scroll to {label!r}. Visible: {labels(nodes)}")


def key(name):
    shell("input", "keyevent", name)
    time.sleep(.35)


def type_text(value):
    shell("input", "text", value.replace(" ", "%s"))


def fill(label, value):
    for attempt in range(3):
        click(label)
        if attempt:
            shell("input", "keycombination", "KEYCODE_CTRL_LEFT", "KEYCODE_A")
        type_text(value)
        key("BACK")
        nodes = screen()
        if match(nodes, value, contains=True):
            return
    raise AssertionError(f"Could not enter {value!r} in {label!r}. Visible: {labels(nodes)}")


def launch():
    shell("am", "force-stop", APP)
    result = shell("am", "start", "-W", "-n", f"{APP}/.MainActivity")
    if "Error" in result:
        raise RuntimeError(result)


def open_trip():
    click("View trip")
    wait_for(TRIP)


def choose_date(field, day, displayed_month):
    click(field)
    while (displayed_month.year, displayed_month.month) < (day.year, day.month):
        click("Change to next month")
        displayed_month = (displayed_month.replace(day=28) + timedelta(days=4)).replace(day=1)
    click(f"{day:%B} {day.day}, {day.year}", contains=True)
    click("Use date")


def save_document():
    click("Save", contains=False)


def downloads():
    nodes = screen()
    roots = match(nodes, "Show roots")
    if roots:
        tap(roots[-1])
        click("Downloads")


def setup(fixtures):
    shell("wm", "size", "1080x2400")
    shell("wm", "density", 420)
    shell("wm", "user-rotation", "lock", 0)
    shell("svc", "power", "stayon", "true")
    key("WAKEUP")
    shell("wm", "dismiss-keyguard")
    shell("settings", "put", "system", "screen_off_timeout", 1800000)
    shell("cmd", "connectivity", "airplane-mode", "disable")
    shell("svc", "wifi", "enable")
    for permission in ("ACCESS_COARSE_LOCATION", "ACCESS_FINE_LOCATION", "POST_NOTIFICATIONS"):
        shell("pm", "grant", APP, f"android.permission.{permission}")
    shell("mkdir", "-p", "/sdcard/Download", "/sdcard/Pictures")
    adb("push", fixtures / "Grasmere-lakeshore.gpx", "/sdcard/Download/")
    photo = "/sdcard/Pictures/Grasmere-camp.jpg"
    adb("push", fixtures / "Grasmere-camp.jpg", photo)
    shell("content", "call", "--uri", "content://media", "--method", "scan_file", "--arg", photo)


def planning():
    launch()
    click("New trip")
    fill("Trip name", TRIP)
    fill("Destination", DESTINATION)
    today = date.fromisoformat(shell("date", "+%F"))
    start = today + timedelta(days=3)
    choose_date("Start date", start, today)
    choose_date("End date", start + timedelta(days=2), start)
    click("Save trip")
    open_trip()
    section("Set reminder")
    click("Save reminder")
    wait_for("Scheduled for", contains=True)


def itinerary_and_packing():
    launch()
    open_trip()
    start = date.fromisoformat(shell("date", "+%F")) + timedelta(days=3)
    section("Itinerary")
    click("Add item")
    fill("Title", "Walk to Easedale Tarn")
    if match(screen(), "Date"):
        choose_date("Date", start, start)
    fill("Notes (optional)", "Pack lunch for the waterfalls.")
    click("Save item")
    wait_for("Walk to Easedale Tarn")
    key("BACK")
    section("Packing list")
    click("Add item")
    fill("Name", "Rain jacket")
    click("Save item")
    click("Mark Rain jacket as packed")
    wait_for("Packed")


def explore():
    launch()
    click("Explore")
    optional("By name")
    fill("Place name", DESTINATION)
    click("Search")
    click("Add to trip", contains=True, timeout=35)
    click(TRIP)
    wait_for(f"Saved to {TRIP}")
    click("Map")
    click("Choose an active trip")
    click(TRIP)
    wait_for(f"Trip: {TRIP}")
    click("Campsites")
    wait_for("No saved pins match this filter.")
    click("All")
    launch()
    open_trip()
    click("Download trip")
    wait_for("Downloading", contains=True)
    time.sleep(1)


def offline_map():
    shell("cmd", "connectivity", "airplane-mode", "enable")
    shell("svc", "wifi", "disable")
    for _ in range(15):
        if "Active default network: none" in shell("dumpsys", "connectivity"):
            break
        time.sleep(.5)
    else:
        raise AssertionError("Android still has an active network")
    launch()
    open_trip()
    click("Open offline map")
    wait_for("Interactive map")
    key("BACK")
    section("Saved places")
    click("Add place")
    click("Drop a pin")
    wait_for("Viewing the downloaded trip map")
    tap(wait_for("Interactive map"))
    click("Use pin")
    fill("Place name", PLACE)
    click("Save place")
    wait_for(PLACE)
    launch()
    open_trip()
    section("Saved places")
    wait_for(PLACE)
    wait_for(f"Get directions to {PLACE} in Google Maps")
    wait_for("Before going offline, download a map in Google Maps that covers your whole driving route.", contains=True)


def field():
    launch()
    click("Field")
    click("Start recording")
    for longitude, latitude in [(-3.0501, 54.4632), (-3.0508, 54.4635), (-3.0515, 54.4637)]:
        adb("emu", "geo", "fix", longitude, latitude, 78, 8)
        time.sleep(1.2)
    section("Pause")
    wait_for("Journey paused")
    section("Resume")
    for longitude, latitude in [(-3.0520, 54.4640), (-3.0528, 54.4643), (-3.0536, 54.4645)]:
        adb("emu", "geo", "fix", longitude, latitude, 78, 8)
        time.sleep(1.2)
    section("Stop and save")
    wait_for("Journey saved")


def journeys():
    section("Saved journeys")
    click("Import GPX")
    downloads()
    click("Grasmere-lakeshore.gpx")
    optional("Open")
    wait_for("Imported 1 track.")
    section("Search by name or date")
    type_text("Grasmere")
    key("BACK")
    wait_for("Grasmere")
    section("Grasmere Lakeshore")
    section("Export GPX")
    downloads()
    save_document()
    wait_for("GPX saved.")


def journal():
    launch()
    click("Journal")
    click(TRIP)
    click("Add note")
    fill("Note", NOTE)
    fill("Location tag (optional)", PLACE)
    click("Add photo")
    nodes = screen()
    photo = next((node for node in nodes if re.search(r"photo (taken|from)|Grasmere", node.get("content-desc", ""), re.I)), None)
    if photo is None:
        raise AssertionError(f"Demo photo missing from picker. Visible: {labels(nodes)}")
    tap(photo)
    for node in screen():
        if re.fullmatch(r"Add \(?1\)?", node.get("text", ""), re.I):
            tap(node)
            break
    click("Save note")
    wait_for(NOTE)
    wait_for("Journal photo 1")


def backup():
    launch()
    click("Settings")
    click("Dark")
    time.sleep(1)
    click("Light")
    backup_name = f"WanderStow-{shell('date', '+%F')}.zip"
    section("Create backup")
    downloads()
    save_document()
    wait_for("Backup saved.")
    click("Restore from backup")
    downloads()
    click(backup_name)
    optional("Open")
    click("Restore")
    wait_for("Backup restored.")


def widget():
    key("HOME")
    shell("input", "swipe", 540, 1350, 540, 1350, 850)
    click("Widgets")
    if optional("Search", contains=True):
        type_text("WanderStow")
    # Expand the result by its subtitle because the search field also says WanderStow.
    click("Next trip")
    click("Next trip widget,", contains=True)
    click("Add")
    click(TRIP, contains=True)
    wait_for("Back to trips")


def wide_layout():
    click(TRIP)
    wait_for("Back to trips")
    wait_for("Active trips")


def archive():
    launch()
    click(f"More options for {TRIP}")
    click("Edit trip")
    section("Archive trip")
    click("Archive")
    click("Archived trips")
    wait_for(TRIP)
    click("Journal")
    click(TRIP)
    wait_for(NOTE)
    wait_for("Journal photo 1")
