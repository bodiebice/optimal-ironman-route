"""Work out where each step and task of the guide takes place, from the wiki's map data."""

import json
import math
import re
import time
import urllib.parse
import urllib.request

API = "https://oldschool.runescape.wiki/api.php"

# What a page is about, most specific first. Items, monsters and quests don't say where to go.
SPECIFIC = {"NPC", "Shop", "Scenery"}
GENERAL = {"Location", "Activity"}

# Map points further apart than this are different places, not one spread-out place.
SAME_PLACE = 40
# How close one of a page's several places must be to the area the task is about.
NEARBY = 120

# Regions too large to walk "to"; a link to one only says roughly where a task is.
TOO_BIG = {
    "Asgarnia", "Desert", "Feldip Hills", "Fremennik Province", "Great Kourend", "Kandarin", "Karamja",
    "Kharidian Desert", "Kourend", "Misthalin", "Morytania", "River Lum", "Tirannwn", "Varlamore",
    "Wilderness",
}

# Where tasks and steps take place when the pages they link to say otherwise, or say nothing. Keyed by
# the id in guide.json, or for an introduction such as "While in Lumbridge:" by its text. The value is
# the wiki page to use instead, a place of its own as (name, x, y, plane), or None for no directions.
DINING_ROOM = ("Lumbridge Castle dining room", 3208, 3222, 0)
CORRECTIONS = {
    # Steps
    "oy29mo": "Barbarian Village",  # Stronghold of Security
    "b4tksh": "Varrock Museum",
    "cbtksx": "Barbarian Outpost",
    "asyrou": "Guildmaster",
    "1wcrl3": "Cook (Lumbridge)",
    "isbskp": DINING_ROOM,
    "xr24g7": DINING_ROOM,
    "42h99r": DINING_ROOM,
    "1wdmft": DINING_ROOM,
    "8vibsm": DINING_ROOM,
    "p9rmqr": "Varrock Museum",
    "ry5htk": ("Entrana balloon", 2810, 3356, 0),
    "fxjxgr": ("Entrana balloon", 2810, 3356, 0),
    "paj71b": "Knight Waves Training Ground",
    "m6dwhu": DINING_ROOM,  # The wiki gives the dining room of the quest's cutscene.
    "7cg5ph": DINING_ROOM,
    "nkwd7x": ("Burgh de Rott inn trapdoor", 3490, 3232, 0),
    "7x3a80": ("Lunar Isle mine", 2142, 3944, 0),
    "lh3mou": None,  # Tutorial Island
    # Only reached by sailing there yourself, which no directions cover.
    "r0rs2z": None,
    "bx277f": None,
    "1lfgk8": None,
    # Tasks
    "4uad98": "Abigale",
    "uz73so": None,
    "yb31wp": ("Regulus Cento", 3281, 3413, 0),
    "eh6uaz": "Old Man Yarlo",
    "yej648": ("Stone circle south of Varrock", 3227, 3370, 0),
    "mjrmre": ("Mage of Zamorak", 3107, 3555, 0),
    "wdcmvn": ("Mage of Zamorak", 3259, 3386, 0),
    "oa6mc0": "King Bolren",
    "5tqzj9": ("Ceril Carnillean", 2566, 3270, 0),
    "63vsai": "Edmond",
    "58awrs": "Lever (Ardougne)",  # The task links to the lever at the other end, deep in the Wilderness.
    "rvrf40": ("Karamja Volcano", 2857, 3169, 0),
    "lk76ac": ("Captain Barnaby", 2768, 3227, 0),
    "e4d0pf": "Falador hairdresser",
    "sdmf0w": "Black Knights' Fortress (location)",
    "fhbsiz": None,
    "hg0x4j": "Frankie's Fishing Emporium",
    "eziayv": ("Keldagrim entrance", 2842, 10129, 0),
    "rzujw9": ("Temple of Ikov", 2677, 3405, 0),
    "xb5tyv": ("Warrens General Store", 1775, 10148, 0),
    "hmrnl1": ("Keldagrim baker's stall", 2892, 10211, 0),
    "zwjjvr": "Cooking range (Lumbridge Castle)",
    "r10hxk": None,
    "90ri8j": None,
    "whb0nt": ("Mind Altar", 2981, 3513, 0),
    "sgp6bj": ("Brimhaven Dungeon", 2744, 3155, 0),
    # Introductions
    "Before the Lumber yard step:": None,
    "Before visiting the Nature Grotto, stop at Canifis:": "Canifis",
    "When travelling to Karamja for the Fisher Realm step:": None,
}


def fetch_pages(titles, user_agent):
    """Wikitext by title, plus the titles that were redirected."""
    titles, pages, aliases = sorted(titles), {}, {}
    for start in range(0, len(titles), 50):
        body = urllib.parse.urlencode({
            "action": "query", "prop": "revisions", "rvprop": "content", "rvslots": "main", "redirects": 1,
            "format": "json", "formatversion": 2, "titles": "|".join(titles[start:start + 50]),
        }).encode()
        request = urllib.request.Request(API, body, {"User-Agent": user_agent})
        with urllib.request.urlopen(request, timeout=60) as reply:
            query = json.load(reply)["query"]
        for alias in query.get("normalized", []) + query.get("redirects", []):
            aliases[alias["from"]] = alias["to"]
        for page in query["pages"]:
            if "revisions" in page:
                pages[page["title"]] = page["revisions"][0]["slots"]["main"]["content"]
        time.sleep(0.3)
    return {"pages": pages, "alias": aliases}


def distance(a, b):
    return max(abs(a[0] - b[0]), abs(a[1] - b[1]))


def parse_map(body):
    """The point a {{Map}} template marks: (x, y, plane), or several when it has separate pins."""
    fields = [f.strip() for f in body.split("|")[1:]]
    named = {}
    points = []
    for field in fields:
        option = re.match(r"^(\w+)\s*=\s*(.*)$", field)
        if option:
            named[option.group(1).lower()] = option.group(2).strip()
            continue
        pin = re.match(r"^(?:x:)?(\d{3,5})[,:]\s*(?:y:)?(\d{3,5})(.*)$", field)
        if pin:
            plane = re.search(r"plane:(\d)", pin.group(3))
            points.append((int(pin.group(1)), int(pin.group(2)), int(plane.group(1)) if plane else None))
    default = int(named["plane"]) if named.get("plane", "").isdigit() else 0
    if not points and named.get("x", "").isdigit() and named.get("y", "").isdigit():
        points = [(int(named["x"]), int(named["y"]), None)]
    points = [(x, y, default if p is None else p) for x, y, p in points]
    if named.get("mtype") in ("polygon", "line") and points:
        middle = (sum(p[0] for p in points) // len(points), sum(p[1] for p in points) // len(points))
        points = [middle + (points[0][2],)]
    return points


def in_wilderness(point):
    x, y, _ = point
    return 2944 <= x < 3392 and (3523 <= y < 3968 or 9920 <= y < 10368)


def clusters(points):
    """One point for each separate place."""
    found = []
    for point in points:
        if all(distance(point, other) > SAME_PLACE for other in found):
            found.append(point)
    return found


def correction_pages():
    return {c for c in CORRECTIONS.values() if isinstance(c, str)}


class Places:
    def __init__(self, data):
        self.pages = data["pages"]
        self.alias = data["alias"]

    def text(self, title):
        title = title.split("#")[0]
        for _ in range(4):
            title = self.alias.get(title, title)
        return title, self.pages.get(title, "")

    def kind(self, title):
        box = re.search(r"\{\{Infobox ([A-Za-z ]+?)\s*[|\n]", self.text(title)[1])
        return box.group(1) if box else None

    def points(self, title):
        """Every separate place in the page's infobox."""
        text = self.text(title)[1]
        found = []
        for line in re.findall(r"^\|\s*map\d*\s*=(.*(?:\n(?!\|\s*\w+\s*=|\}\}$).*)*)", text, re.M):
            for body in re.findall(r"\{\{[Mm]ap((?:[^{}]|\{\{[^{}]*\}\})*)\}\}", line):
                found += parse_map(body)
        return clusters(found)

    def quest_start(self, title):
        start = re.search(r"^\|\s*startmap\s*=\s*(\d+),\s*(\d+)(?:,\s*plane:(\d))?", self.text(title)[1], re.M)
        return (int(start.group(1)), int(start.group(2)), int(start.group(3) or 0)) if start else None

    def corrected(self, key):
        """The place CORRECTIONS gives for a step or task, or None for no directions."""
        correction = CORRECTIONS[key]
        if isinstance(correction, str):
            points = self.points(correction)
            if len(points) != 1:
                raise ValueError("%s has %d places on the wiki; give coordinates for %s" % (correction, len(points), key))
            return correction, points[0]
        return correction and (correction[0], correction[1:])

    def resolve(self, titles, area):
        """The best place among the pages a task mentions, as (title, point), or None.

        A person or shop beats the town around it. When a page has several places, such as someone who
        moves during a quest, the one in the area the task is about is meant; without one, none is.
        """
        for kinds in (SPECIFIC, GENERAL):
            for title in titles:
                if self.kind(title) not in kinds or self.text(title)[0] in TOO_BIG:
                    continue
                points = self.points(title)
                near = area + [p for t in titles if t != title and self.kind(t) in GENERAL for p in self.points(t)[:1]]
                if len(points) > 1:
                    ranked = sorted((min((distance(p, a) for a in near), default=math.inf), p) for p in points)
                    points = [ranked[0][1]] if ranked[0][0] <= NEARBY else []
                if points:
                    return title, points[0]
        return None


def describe(place):
    """A (title, point) as it is stored in guide.json."""
    if place is None:
        return None
    title, (x, y, plane) = place
    name = re.sub(r"\s*\([^()]*\)$", "", title.split("#")[0]).rstrip(".")
    if in_wilderness((x, y, plane)):
        name += " (Wilderness)"
    return {"name": name, "x": x, "y": y, "plane": plane}


def add_destinations(steps, places):
    """Set "to" on each step and item that has a place to go to. Needs their ids."""
    unused = set(CORRECTIONS)

    def place_for(key, found):
        if key in CORRECTIONS:
            unused.discard(key)
            return places.corrected(key)
        return found

    for step in steps:
        page = step["page"] or ""
        # Training can be done anywhere, and a diary's tasks are all over its region.
        if step["kind"] not in ("TRAIN", "DIARY"):
            start = places.quest_start(page)
            step["to"] = describe(place_for(step["id"], (re.sub("^Partially complete: ", "", step["title"]) + " start", start) if start else None))
        region = [p for name in (step.get("location") or "").split("/") for p in places.points(name.strip())[:1]]
        introduced = []  # Places of the introductions the current item is under, by depth.
        last = []
        for item in step["items"]:
            text = "".join(s["t"] for s in item["spans"])
            introduction = not item["task"] and item["bullet"] and text.endswith(":")
            if not item["task"] and not introduction:
                continue
            introduced = introduced[: item["depth"]]
            area = [p for p in introduced if p] + last or region
            found = places.resolve([s["p"] for s in item["spans"] if "p" in s], area)
            found = place_for(item["id"] if item["task"] else text, found)
            introduced += [None] * (item["depth"] - len(introduced)) + [found and found[1]]
            if found:
                last = [found[1]]
            item["to"] = describe(found)
    return unused
