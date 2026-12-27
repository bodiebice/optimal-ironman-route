#!/usr/bin/env python3
"""Convert the OSRS Wiki's ironman optimal quest guide into the plugin's guide.json.

    python3 tools/build_guide.py                 # fetch the live wiki page
    python3 tools/build_guide.py --input x.json  # reuse a saved API response
    python3 tools/build_guide.py --pages p.json  # keep the linked wiki pages in p.json for the next run
    python3 tools/build_guide.py --places        # also list where every task leads, to check by eye
    python3 tools/build_guide.py --keeps         # also list the items to keep, to check by eye

Players' ticks are stored against task ids, so ids have to survive wiki edits. Each run reads the
existing guide.json and carries an id over when a task in the same step still reads the same, or
nearly the same. Only standard library modules are used.
"""

import argparse
import difflib
import hashlib
import html
import json
import re
import sys
import urllib.request
from pathlib import Path

import destinations
import keep

PAGE = "Optimal quest guide/Ironman"
API = (
    "https://oldschool.runescape.wiki/api.php?action=query&prop=revisions"
    "&titles=Optimal_quest_guide/Ironman&rvprop=content|ids|timestamp&rvslots=main"
    "&format=json&formatversion=2"
)
USER_AGENT = "optimal-ironman-route-guide-builder/1.0"
OUTPUT = (
    Path(__file__).resolve().parent.parent
    / "src/main/resources/com/optimalironmanroute/guide.json"
)

# A reworded task keeps its id when it is at least this similar to the old wording.
SAME_TASK_RATIO = 0.6

# Recipe for Disaster subquests: wiki page suffix -> (tracker, Quest Helper's name for it).
RFD = {
    "Another Cook's Quest": ("RFD_START", "RFD - Start"),
    "Freeing the Goblin generals": ("RFD_GOBLINS", "RFD - Wartface & Bentnoze"),
    "Freeing the Mountain Dwarf": ("RFD_DWARF", "RFD - Mountain Dwarf"),
    "Freeing Evil Dave": ("RFD_EVIL_DAVE", "RFD - Evil Dave"),
    "Freeing Pirate Pete": ("RFD_PIRATE_PETE", "RFD - Pirate Pete"),
    "Freeing the Lumbridge Guide": ("RFD_LUMBRIDGE_GUIDE", "RFD - Lumbridge Guide"),
    "Freeing Skrach Uglogwee": ("RFD_SKRACH", "RFD - Skrach Uglogwee"),
    "Freeing Sir Amik Varze": ("RFD_SIR_AMIK", "RFD - Sir Amik Varze"),
    "Freeing King Awowogei": ("RFD_AWOWOGEI", "RFD - King Awowogei"),
}

DIARY_REGIONS = [
    "Ardougne", "Desert", "Falador", "Fremennik", "Kandarin", "Karamja", "Kourend & Kebos",
    "Lumbridge & Draynor", "Morytania", "Varrock", "Western Provinces", "Wilderness",
]

# Steps whose first column is not simply a quest. Keyed by data-rowid.
# goals: what the plugin can check. tracked: whether those goals alone decide the step.
OVERRIDES = {
    "Stronghold of Security": {
        "goals": [{"type": "TRACKER", "name": "STRONGHOLD_THIRD_FLOOR"}],
        "tracked": True,
        "helper": "Stronghold of Security",
    },
    "Start Barcrawl": {
        "title": "Unlock Barbarian Assault teleport and start the Barcrawl",
        "goals": [{"type": "QUEST", "name": "Alfred Grimhand's Barcrawl"}],
        "tracked": False,
        "helper": "Alfred Grimhand's Barcrawl",
    },
    "Anti-dragon shield": {
        "goals": [{"type": "QUEST", "name": "Dragon Slayer I"}],
        "tracked": False,
        "helper": "Dragon Slayer I",
    },
    "Varrock Museum": {"goals": [], "tracked": False},
    "Natural history quiz": {"goals": [], "tracked": False},
    "Crafting Guild Balloon": {
        "goals": [{"type": "TRACKER", "name": "BALLOON_CRAFTING_GUILD"}],
        "tracked": True,
        "helper": "Balloon Transport - Crafting Guild",
    },
    "Varrock Balloon": {
        "goals": [{"type": "TRACKER", "name": "BALLOON_VARROCK"}],
        "tracked": True,
        "helper": "Balloon Transport - Varrock",
    },
    "Knight Waves Training Grounds": {
        "goals": [{"type": "TRACKER", "name": "KNIGHT_WAVES"}],
        "tracked": True,
        "helper": "Knight Waves Training Grounds",
    },
    "All Easy Achievement Diaries": {
        "goals": [
            {"type": "TRACKER", "name": "DIARY_%s_EASY" % re.sub(r"\W+", "_", r).upper()}
            for r in DIARY_REGIONS
        ],
        "tracked": True,
    },
}


# Quests in the route that Quest Helper has no guide for.
NO_HELPER = {"Learning the Ropes", "Mudfoot's Big Adventure"}

# Rows whose bullets are things to do, although the wiki doesn't wrap them in {{Checklist}}.
UNWRAPPED_CHECKLISTS = {"Recipe for Disaster/Freeing the Goblin generals"}


def fail(message):
    sys.exit("build_guide: " + message)


# --------------------------------------------------------------------------------------------
# Wikitext -> spans. A span is {"t": text} or {"t": text, "p": wiki page}.
# --------------------------------------------------------------------------------------------

def ordinal(n):
    return "%d%s" % (n, {1: "st", 2: "nd", 3: "rd"}.get(n if n < 20 else n % 10, "th"))


def expand_template(match):
    parts = [p.strip() for p in match.group(1).split("|")]
    name = parts[0].replace("_", " ").lower()
    args = [p for p in parts[1:] if not re.match(r"^\w+\s*=", p)]
    named = dict(re.split(r"\s*=\s*", p, maxsplit=1) for p in parts[1:] if re.match(r"^\w+\s*=", p))

    if name == "scp":
        if len(args) > 1:
            return "%s [[%s]]" % (args[1], args[0])
        # Without link=yes this is only an icon, and the skill's name follows it.
        return "[[%s]]" % args[0] if named.get("link") == "yes" else ""
    if name == "coins":
        return args[0] + " coins"
    if name == "floornumber":
        uk = int(named["uk"])
        us = "%s floor" % ordinal(uk + 1)
        return "%s (UK: %s)" % (us, "ground floor" if uk == 0 else ordinal(uk) + " floor")
    if name == "plink":
        return "[[%s|%s]]" % (args[0], named.get("txt", args[0]))
    fail("unknown template {{%s}}; teach expand_template about it" % match.group(1))


LINK = re.compile(r"\[\[([^\[\]|]+)(?:\|([^\[\]]*))?\]\](\w*)")


def to_spans(text):
    text = re.sub(r"<!--.*?-->", "", text, flags=re.S)
    text = re.sub(r"<br\s*/?>", " ", text)
    text = re.sub(r"\[\[File:([^\]|]+)\.\w+[^\]]*\]\]", lambda m: m.group(1).lower(), text)
    text = re.sub(r"\{\{([^{}]*)\}\}", expand_template, text)
    text = re.sub(r"'{2,}", "", text)
    text = html.unescape(re.sub(r"</?\w+[^>]*>", "", text))
    # An icon template can leave "on [[Agility]]" without its space, or with two.
    text = re.sub(r"(\w)(\[\[)", r"\1 \2", text)
    text = re.sub(r"[\s\u200e]+", " ", text).strip()

    spans, pos = [], 0

    def add(value, page=None):
        if not value:
            return
        if page:
            spans.append({"t": value, "p": page})
        elif spans and "p" not in spans[-1]:
            spans[-1]["t"] += value
        else:
            spans.append({"t": value})

    for m in LINK.finditer(text):
        add(text[pos:m.start()])
        page = m.group(1).strip()
        label = (m.group(2) if m.group(2) is not None else m.group(1)).strip() + m.group(3)
        add(label, page[0].upper() + page[1:])
        pos = m.end()
    add(text[pos:])

    plain = plain_text(spans)
    if re.search(r"\[\[|\]\]|\{\{|\}\}|\{\||\|\}", plain):
        fail("markup left over in: " + plain)
    return spans


def plain_text(spans):
    return "".join(s["t"] for s in spans)


# --------------------------------------------------------------------------------------------
# Table rows -> steps
# --------------------------------------------------------------------------------------------

def split_cells(row):
    """Split a table row into cells. A cell starts with | at the start of a line, outside templates."""
    cells, depth = [], 0
    for line in row.split("\n"):
        stripped = line.strip()
        if depth == 0 and stripped.startswith("|") and not stripped.startswith("|}"):
            cells.append(stripped[1:])
        elif cells:
            cells[-1] += "\n" + line
        depth += line.count("{{") - line.count("}}")
        if depth < 0:
            fail("unbalanced templates in row: " + row[:80])
    return [re.sub(r'^\s*data-sort-value="[^"]*"\s*\|', "", c).strip() for c in cells]


def parse_content(cell, bullets_are_tasks=False):
    """The 'additional steps' column: checklist bullets become tasks, everything else is a note."""
    items, in_checklist = [], False
    for raw in cell.split("\n"):
        line = raw.strip()
        if line.lower().startswith("{{checklist|"):
            in_checklist = True
            line = line[len("{{checklist|"):].strip()
        closes = in_checklist and line.count("}}") > line.count("{{")
        if closes:
            line = line[: line.rindex("}}")].strip()
        if line:
            bullet = re.match(r"^(\*+)\s*(.*)$", line)
            spans = to_spans(bullet.group(2) if bullet else line)
            if spans:
                items.append({
                    "task": bool(bullet) and (in_checklist or bullets_are_tasks),
                    "depth": len(bullet.group(1)) - 1 if bullet else 0,
                    "bullet": bool(bullet),
                    "spans": spans,
                })
        if closes:
            in_checklist = False
    if in_checklist:
        fail("checklist never closed: " + cell[:80])

    for i, item in enumerate(items):
        has_children = i + 1 < len(items) and items[i + 1]["bullet"] and items[i + 1]["depth"] > item["depth"]
        # "While in Draynor Village:" introduces its sub-tasks; it is not something to tick off.
        if item["task"] and has_children and plain_text(item["spans"]).endswith(":"):
            item["task"] = False
    return items


def quest_goal(page):
    return {"type": "QUEST", "name": page}


def describe(row_id, title_cell):
    """Work out what a step is from its first column."""
    links = [m.group(1).strip() for m in LINK.finditer(title_cell)]
    title = plain_text(to_spans(title_cell))
    step = {"title": title, "kind": "QUEST", "page": links[0] if links else None}

    diary = re.match(r"^(Easy|Medium|Hard|Elite) (.+) Diary$", title)
    if row_id in OVERRIDES:
        step["kind"] = "UNLOCK" if title.startswith("Unlock:") else "DIARY" if "Diaries" in title else "MINIQUEST"
        step["title"] = re.sub(r"\s*\(miniquest\)$", "", title)
        step.update(OVERRIDES[row_id])
    elif diary:
        tier, region = diary.groups()
        if region not in DIARY_REGIONS:
            fail("unknown diary region " + region)
        tracker = "DIARY_%s_%s" % (re.sub(r"\W+", "_", region).upper(), tier.upper())
        step.update(kind="DIARY", goals=[{"type": "TRACKER", "name": tracker}], tracked=True,
                    helper="%s %s Diary" % (region, tier))
    elif links and links[0].startswith("Recipe for Disaster"):
        part = re.split(r"[/#]", links[0])[1]
        step["title"] = "Recipe for Disaster: " + part
        if part == "Defeating the Culinaromancer":
            step.update(goals=[quest_goal("Recipe for Disaster")], tracked=True, helper="RFD - Finale")
        elif part in RFD:
            tracker, helper = RFD[part]
            step.update(goals=[{"type": "TRACKER", "name": tracker}], tracked=True, helper=helper)
        else:
            fail("unknown Recipe for Disaster part " + part)
    elif title.startswith("Partially complete:"):
        # Finishing the quest proves it, but nothing tells us when the partial goal was reached.
        step.update(kind="PARTIAL", goals=[quest_goal(links[0])], tracked=False, helper=links[0])
    elif len(links) == 1:
        if title.endswith("(miniquest)"):
            step.update(kind="MINIQUEST", title=title[: -len("(miniquest)")].strip())
        step.update(goals=[quest_goal(links[0])], tracked=True, helper=links[0])
    else:
        fail("cannot classify step %r (%r)" % (row_id, title_cell))
    if step.get("helper") in NO_HELPER:
        del step["helper"]
    return step


def remark(text):
    """Advice after a training goal, such as "(boost to 72)", as a note."""
    text = (text or "").strip().strip("()").strip()
    if not text:
        return []
    return [{"task": False, "depth": 0, "bullet": False, "spans": to_spans(text[0].upper() + text[1:])}]


def parse_guide(wikitext):
    try:
        table = wikitext[wikitext.index('data-tableid="OQG-Ironman"'):]
    except ValueError:
        fail("the guide table was not found; the page layout has changed")
    table = table[: table.index("\n|}")]
    # Training rows are templates that expand to a row of their own.
    table = re.sub(r"^\{\{Optimal quest/train\|(\w+)\|(\d+)\}\}[ \t]*(.*)$", r"|- train \1 \2 \3", table, flags=re.M)

    steps = []
    for row in re.split(r"^\|-", table, flags=re.M)[1:]:
        head, _, body = row.partition("\n")
        train = re.match(r"^ train (\w+) (\d+) (.*)$", head)
        combat = re.search(r"^! .*\|Train .*\[\[Combat\]\] to (\d+)\s*(?:\((.*)\))?", body, re.M)
        if train:
            skill, level = train.group(1), int(train.group(2))
            steps.append({
                "key": "train %s %d" % (skill, level), "kind": "TRAIN",
                "title": "Train %s to %d" % (skill.capitalize(), level), "page": skill.capitalize(),
                "goals": [{"type": "SKILL", "name": skill.upper(), "level": level}], "tracked": True,
                "items": remark(train.group(3)),
            })
        elif combat:
            level = int(combat.group(1))
            steps.append({
                "key": "train combat %d" % level, "kind": "TRAIN", "title": "Reach combat level %d" % level,
                "page": "Combat level", "goals": [{"type": "COMBAT", "level": level}], "tracked": True,
                "items": remark(combat.group(2)),
            })
        elif "data-rowid=" in head:
            # Two rows on the wiki are missing the closing quote.
            row_id = re.search(r'data-rowid="([^"\n]*)', head).group(1).strip()
            cells = split_cells(body)
            if len(cells) != 6:
                fail("expected 6 columns in %r, found %d" % (row_id, len(cells)))
            title_cell, _, _, _, content, location = cells
            step = describe(row_id, title_cell)
            step["key"] = row_id
            step["items"] = parse_content(content, row_id in UNWRAPPED_CHECKLISTS)
            place = plain_text(to_spans(location))
            if place:
                step["location"] = place
            steps.append(step)
        elif body.strip() and "Quest point cape" not in body:
            fail("unrecognised row: " + row[:120])
    return steps


# --------------------------------------------------------------------------------------------
# Automatic tasks and stable ids
# --------------------------------------------------------------------------------------------

def add_automatic_goals(steps):
    """Tick tasks that only start a quest, using the quest log.

    Deliberately narrow: the whole task must be one instruction to talk to someone. If it also says
    to buy, keep or visit something, the quest log can't show that was done, so it stays manual.
    """
    quests = {g["name"] for s in steps for g in s["goals"] if g["type"] == "QUEST"}
    lead = r"^(?:(?:After completion of|While in) [^,]+, )?"
    for step in steps:
        for item in step["items"]:
            text = plain_text(item["spans"])
            if not item["task"] or re.search(r"\. |;| and |, then ", text):
                continue
            for span in item["spans"]:
                if span.get("p") not in quests:
                    continue
                quest = re.escape(span["t"])
                starts = lead + r"[Ss]tart " + quest + r" by (?:talking|speaking) to [^,]+$"
                talks = lead + r"(?:[Tt]alk|[Ss]peak) to [^,]+ to start " + quest + r"\.?$"
                if re.match(starts, text) or re.match(talks, text):
                    item["goal"] = {"type": "QUEST_STARTED", "name": span["p"]}


def short_id(*parts):
    digest = int(hashlib.sha256("\x00".join(parts).encode()).hexdigest(), 16)
    out = ""
    for _ in range(6):
        digest, r = divmod(digest, 36)
        out += "0123456789abcdefghijklmnopqrstuvwxyz"[r]
    return out


def assign_ids(steps, previous):
    old_steps = {s["id"]: s for s in previous.get("steps", [])}
    seen = set()

    def claim(identifier, what):
        if identifier in seen:
            fail("duplicate id %s for %s" % (identifier, what))
        seen.add(identifier)
        return identifier

    lost = []
    for step in steps:
        step["id"] = claim(short_id("step", step["key"]), step["key"])
        tasks = [i for i in step["items"] if i["task"]]
        old = {
            i["id"]: plain_text(i["spans"])
            for i in old_steps.pop(step["id"], {}).get("items", []) if "id" in i
        }
        # Exact matches first, so a reworded task can't take the id of one that didn't change.
        for task in tasks:
            text = plain_text(task["spans"])
            match = next((k for k, v in old.items() if v == text), None)
            if match:
                task["id"] = claim(match, text)
                del old[match]
        for task in tasks:
            if "id" in task:
                continue
            text = plain_text(task["spans"])
            scored = [(difflib.SequenceMatcher(None, v, text).ratio(), k) for k, v in old.items()]
            best = max(scored, default=(0, None))
            if best[0] >= SAME_TASK_RATIO:
                task["id"] = claim(best[1], text)
                del old[best[1]]
        for n, task in enumerate(tasks):
            if "id" not in task:
                text = plain_text(task["spans"])
                identifier = short_id("task", step["key"], text)
                if identifier in seen or identifier in old:
                    identifier = short_id("task", step["key"], text, str(n))
                task["id"] = claim(identifier, text)
        lost += old.values()
    return lost, [s["title"] for s in old_steps.values()]


def output_step(step):
    out = {k: step[k] for k in ("id", "kind", "title", "page", "location", "helper", "tracked", "goals", "for", "to") if step.get(k) is not None}
    out["items"] = [
        {k: v for k, v in (("id", i.get("id")), ("depth", i["depth"]), ("bullet", i["bullet"]),
                           ("goal", i.get("goal")), ("to", i.get("to")), ("keep", i.get("keep")),
                           ("spans", i["spans"])) if v}
        for i in step["items"]
    ]
    return out


def required_levels(step, skill, places):
    """Every level of a skill that a quest's or diary's wiki page asks for."""
    text = places.text(step["page"] or "")[1]
    if step["kind"] == "DIARY":
        section = re.search(r"\n==\s*%s\s*==(.*?)(?=\n==[^=]|\Z)" % step["title"].split()[0], text, re.S)
    else:
        section = re.search(r"\{\{Quest details(.*?)(?=\n==[^=]|\Z)", text, re.S)
    levels = re.findall(r"\{\{SCP\|%s\|(\d+)" % skill, section.group(1), re.I) if section else []
    return {int(level) for level in levels}


def add_training_reasons(steps, places):
    """Set "for" on each skill to train: the first step after it that asks for that level."""
    unexplained = []
    for number, step in enumerate(steps):
        if step["kind"] != "TRAIN" or step["goals"][0]["type"] != "SKILL":
            continue
        goal = step["goals"][0]
        boost = re.search(r"[Bb]oost to (\d+)", " ".join(plain_text(i["spans"]) for i in step["items"]))
        level = int(boost.group(1)) if boost else goal["level"]
        step["for"] = next((s["title"] for s in steps[number + 1:]
                            if s["kind"] != "TRAIN" and level in required_levels(s, goal["name"], places)), None)
        if not step["for"]:
            unexplained.append(step["title"])
    return unexplained


def linked_pages(steps):
    """Every wiki page that can say where a step or task takes place, or what it needs."""
    titles = {s["page"] for s in steps if s["page"]}
    for step in steps:
        titles.update(name.strip() for name in (step.get("location") or "").split("/"))
        titles.update(s["p"] for i in step["items"] for s in i["spans"] if "p" in s)
    return {t.split("#")[0] for t in titles | destinations.correction_pages() | keep.pages()} - {""}


def load_pages(steps, saved):
    if saved and saved.exists():
        return json.loads(saved.read_text(encoding="utf-8"))
    pages = destinations.fetch_pages(linked_pages(steps), USER_AGENT)
    if saved:
        saved.write_text(json.dumps(pages), encoding="utf-8")
    return pages


def main():
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--input", type=Path, help="saved response of the wiki API, instead of fetching it")
    parser.add_argument("--pages", type=Path, help="file to keep the linked wiki pages in; read instead of fetching")
    parser.add_argument("--places", action="store_true", help="list where every step and task leads")
    parser.add_argument("--keeps", action="store_true", help="list the items to keep, and lines that may miss one")
    parser.add_argument("--output", type=Path, default=OUTPUT)
    args = parser.parse_args()

    if args.input:
        response = json.loads(args.input.read_text(encoding="utf-8"))
    else:
        request = urllib.request.Request(API, headers={"User-Agent": USER_AGENT})
        with urllib.request.urlopen(request, timeout=30) as reply:
            response = json.load(reply)
    revision = response["query"]["pages"][0]["revisions"][0]

    steps = parse_guide(revision["slots"]["main"]["content"])
    add_automatic_goals(steps)
    previous = json.loads(args.output.read_text(encoding="utf-8")) if args.output.exists() else {}
    lost_tasks, lost_steps = assign_ids(steps, previous)
    places = destinations.Places(load_pages(steps, args.pages))
    unused = destinations.add_destinations(steps, places)
    unused_keeps, unlisted = keep.add_keeps(steps, places)
    unexplained = add_training_reasons(steps, places)

    guide = {
        "source": {
            "title": PAGE,
            "url": "https://oldschool.runescape.wiki/w/" + PAGE.replace(" ", "_"),
            "revision": revision["revid"],
            "date": revision["timestamp"][:10],
            "license": "CC BY-NC-SA 3.0",
            "licenseUrl": "https://creativecommons.org/licenses/by-nc-sa/3.0/",
        },
        "steps": [output_step(s) for s in steps],
    }
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(guide, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")

    items = [i for s in steps for i in s["items"]]
    print("revision %s (%s): %d steps, %d tasks (%d automatic), %d notes" % (
        revision["revid"], guide["source"]["date"], len(steps), sum(i["task"] for i in items),
        sum("goal" in i for i in items), sum(not i["task"] for i in items)))
    print("%d steps and %d tasks have a destination" % (
        sum(bool(s.get("to")) for s in steps), sum(bool(i.get("to")) for i in items)))
    if args.places:
        for step in steps:
            print("%s %s -> %s" % (step["id"], step["title"], step.get("to")))
            for item in step["items"]:
                if "to" in item:
                    print("    %s %s -> %s" % (item.get("id", "------"), plain_text(item["spans"])[:90], item["to"]))
    if args.keeps:
        titles = {s["id"]: s["title"] for s in steps}
        titles.update({i["id"]: s["title"] + " task" for s in steps for i in s["items"] if i["task"]})
        for step in steps:
            for item in step["items"]:
                if "keep" in item:
                    print("%s: %s" % (step["title"], plain_text(item["spans"])))
                    for k in item["keep"]:
                        print("    %s (%s) -> %s" % (k["name"], ", ".join(map(str, k["ids"])), ", ".join(
                            "%s x %s" % (u.get("amount", "?"), titles[u["id"]] if "id" in u else "later") for u in k["uses"])))
        for line in unlisted:
            print("not listed: " + line)
    for title in unexplained:
        print("no step asks for this level: " + title)
    for key in sorted(unused_keeps):
        print("item to keep no longer in the guide: " + key)
    for key in sorted(unused):
        print("destination correction no longer used: " + key)
    for title in lost_steps:
        print("step removed: " + title)
    for text in lost_tasks:
        print("task removed: " + text)


if __name__ == "__main__":
    main()
