"""What each line of the guide says to hold on to, and what for.

The guide says this in sentences, so the table below was written by hand from them. Only what the guide
says to get for a later step is listed: not what is used up in the same step, and not what depends on luck
or on a choice, such as "if you receive any herbs".
"""

import re

LATER = "later"  # The guide only says "future quests".

# Words that hint at something to keep, to find lines that KEEP may miss after the guide changes.
GETTING = re.compile(r"\b(additional|another|buy|collect|extra|gather|get|grab|keep|mine|obtain|pick|purchase|save|second|take)\b", re.I)

RFD = "Recipe for Disaster: "
COOK, GOBLINS, DWARF, PETE, GUIDE, SKRACH, AMIK, AWOWOGEI = (RFD + part for part in (
    "Another Cook's Quest", "Freeing the Goblin generals", "Freeing the Mountain Dwarf", "Freeing Pirate Pete",
    "Freeing the Lumbridge Guide", "Freeing Skrach Uglogwee", "Freeing Sir Amik Varze", "Freeing King Awowogei",
))
MEP2 = "Mourning's End Part II"
BONES_1 = "Rag and Bone Man I"
BONES_2 = "Rag and Bone Man II"
DIARY = "Easy Falador Diary"

# Keyed by task id, or for a note by how it starts. Each entry is the item's wiki page (with "#version" when
# it has several, and "=name" to call it something else), how many the guide says to get, and the uses: step
# titles or task ids. A use that takes more than one is written as (use, amount), going by the items on the
# quest's wiki page. An item with a single use needs all of them there.
KEEP = {
    "busswv": [("Raw rat meat", 1, "Druidic Ritual"), ("Bones", 1, "gt1lfj")],
    "p5dkrg": [("Logs", 17, ("Daddy's Home", 10), ("Tree Gnome Village", 6), "Monk's Friend")],
    "ubkexk": [("Bucket of milk", 1, "Gertrude's Cat")],
    "0bhpy1": [("Feather", None, "Client of Kourend"), ("Raw chicken", 1, "Druidic Ritual")],
    "kx7cx7": [("Onion", 1, "Witch's Potion")],
    "e58n6q": [("Leather gloves", 1, LATER)],
    "lmop9l": [("Garlic", 4, "Vampyre Slayer", "Fishing Contest", "Desert Treasure I", "While Guthix Sleeps")],
    "hbpk3m": [("Eye of newt", 1, COOK)],
    "tllcit": [("Raw sardine", 1, "Gertrude's Cat"), ("Fishing bait", 1, GOBLINS)],
    "itp05l": [("Cheese", 6, "Witch's House", ("Ratcatchers", 4), MEP2), ("Raw beef", 1, "Druidic Ritual")],
    "f0yd54": [("Wizard hat=Black wizard hat", 1, "Shadow of the Storm")],
    "k26ugt": [("Bones", 25, "Demon Slayer")],
    "Keep the sawmill coupons": [("Sawmill coupon (wood plank)", None, "Daddy's Home")],
    "twes0l": [("White apron", 1, MEP2)],
    "ojem9y": [("Rope", 2, "Plague City", "Waterfall Quest")],
    "7b6lb1": [("Silk", 3, "Easy Ardougne Diary", LATER), ("Pink skirt", 1, "Prince Ali Rescue")],
    "ibsao9": [("Steel nails", 150, ("Dragon Slayer I", 90), ("Horror from the Deep", 60))],
    "Save the stew reward": [("Stew", 1, "The Queen of Thieves"), ("Chocolate cake", 1, "A Tail of Two Cats")],
    "25 Planks": [("Plank", 25, LATER)],
    "50 Mithril nails": [("Mithril nails", 50, LATER)],
    "5 Steel bars": [("Steel bar", 5, "Prying Times", ("In Aid of the Myreque", 2), ("One Small Favour", 4),
                      ("Desert Treasure I", 6))],
    "10 Oak planks": [("Oak plank", 10, "Cold War")],
    "8 bolts of cloth": [("Bolt of cloth", 1, "Making Friends with My Arm")],
    "e3bll7": [("Rune essence", 71, ("Priest in Peril", 50), ("Wanted!", 20), ("The Slug Menace", 20), "Garden of Tranquillity")],
    "5nyjwx": [("Air rune", 6, "Waterfall Quest"), ("Water rune", 6, "Waterfall Quest"), ("Earth rune", 6, "Waterfall Quest")],
    "1va4jc": [("Snape grass", 3, ("8uuc6x", 2), "Fairytale I - Growing Pains")],
    "x5s7po": [("Jug", 1, "Monk's Friend")],
    "znvs2s": [("Bread", 2, "Merlin's Crystal", "Below Ice Mountain")],
    "obh5ug": [("Silver bar", 4, "Nature Spirit", "Shadow of the Storm", "Creature of Fenkenstrain", DIARY)],
    "oigydl": [("Rat poison", 1, "Ratcatchers")],
    "o4zrah": [("Candle#Lit", 1, "rzujw9")],
    "loi5rl": [("Flax", 1, MEP2)],
    "qy814n": [("Dwellberries", 4, "Plague City", ("The Curse of Arrav", 3))],
    "8uuc6x": [("Hangover cure", 2, "Plague City", "Skippy and the Mogres")],
    "i7km1w": [("Sickle mould", 1, "Nature Spirit")],
    "v9rvg1": [("Cup of tea", 1, "The Dig Site")],
    "Keep both priest gown items": [("Priest gown (top)=Priest gown (top)", 1, "Shadow of the Storm"),
                                    ("Priest gown (bottom)=Priest gown (bottom)", 1, "Shadow of the Storm")],
    "j7o78q": [("Bird snare", 1, "93ql19")],
    "iveuz9": [("Swamp paste", 1, "Sea Slug")],
    "mdsuuh": [
        ("Bronze bar", 14, "Observatory Quest", "Prince Ali Rescue", "One Small Favour", ("The Tourist Trap", 3),
         ("tgouli", 7), MEP2),  # The wire for Freeing Pirate Pete and Shilo Village is made in tgouli too.
        ("Copper ore", 4, "Doric's Quest"), ("Iron ore", 2, "Doric's Quest"),
    ],
    "The antique lamp can only": [("Antique lamp (easy)", 1, "Holy Grail")],
    "vsow96": [("Tuna", 1, "Family Crest")],
    "Keep one swordfish": [("Swordfish", 1, "Family Crest")],
    "g24zl1": [("Ball of wool", 12, "Enlightened Journey", SKRACH, ("Prince Ali Rescue", 3), "Monkey Madness I", ("Regicide", 4),
                "Making History", MEP2)],
    "bc92ey": [("Papyrus", 12, "The Golem", ("Enlightened Journey", 3), ("Legends' Quest", 3), "While Guthix Sleeps")],
    "9ukrme": [("Vial of water", None, LATER)],
    "in39na": [("Iron axe", 1, MEP2)],
    "puv7d8": [("Premade blurb' sp.", 1, "Death Plateau")],
    "Keep the mithril seeds": [("Mithril seeds", None, "Song of the Elves")],
    "5tlc1a": [("Bucket of wax", 1, "Troll Romance")],
    "v3eaec": [("Clay", 10, LATER)],
    "03kswe": [("Raw bear meat", 1, "Druidic Ritual")],
    "8a1pwe": [("Ammo mould", 1, "Dwarf Cannon"), ("Nulodion's notes", 1, "Dwarf Cannon")],
    "27fto3": [
        ("Candle lantern", 1, LATER),
        ("Molten glass", 10, "Observatory Quest", "Horror from the Deep", "Wanted!", ("Desert Treasure I", 6),
         "The Fremennik Exiles"),
    ],
    "mh1kx0": [("Red vine worm", 3, "Fishing Contest", "Fairytale I - Growing Pains", "Wanted!")],
    "7zm1ez": [("Cabbage", 1, "Black Knights' Fortress"), ("Iron chainbody", 1, "Black Knights' Fortress")],
    "5j2e7s": [("Unfired bowl", 1, "Dragon Slayer I")],
    "wsin7l": [("Bronze med helm", 2, "Black Knights' Fortress", MEP2)],
    "Keep the gold ring": [("Gold ring", 1, MEP2), ("Emerald", 1, "Legends' Quest")],
    "46qgbi": [("Greenman's ale", 1, COOK), ("Rotten tomato", 2, COOK, MEP2)],
    "7lop6y": [("Pot", 8, "191kfa")],
    "g2jxom": [("Superantipoison#1 dose", None, "Scorpion Catcher")],
    "qy0p2s": [("Silver sickle", 1, "Nature Spirit")],
    "fhbsiz": [("Cadava berries", 1, "Making Friends with My Arm"), ("Redberries", 6, LATER)],
    "zz2e5n": [("Pie dish", None, LATER)],
    "pwlm60": [("Raw trout", "20-30", "Death Plateau")],
    "qb3oad": [("Bag of salt", 1, "Icthlarin's Little Helper")],
    "ddtwuq": [("Ram skull", 1, BONES_1)],
    "5j8qo8": [("Bear ribs", 1, BONES_1), ("Bear fur", 1, "Mourning's End Part I")],
    "kl6vrr": [("Giant bat wing", 1, BONES_1)],
    "5vy76v": [("Grimy snake weed", 2, "Zogre Flesh Eaters", "Legends' Quest")],
    "45lfh7": [("Grimy ardrigal", 1, "Legends' Quest")],
    "5kbhns": [("Grimy volencia moss", 1, "Fairytale I - Growing Pains")],
    "kg1r50": [("Monkey paw", 1, BONES_1)],
    "qw446p": [("Grimy rogue's purse", 1, "Zogre Flesh Eaters")],
    "82jod0": [("Bread", 15, ("Death Plateau", 10), "Enakhra's Lament", GOBLINS, (PETE, 3))],
    "nwfayt": [("Empty sack", 10, ("060wj6", 2), ("Enlightened Journey", 8))],
    "060wj6": [("Potatoes#10=Potatoes(10)", 2, "Enlightened Journey", MEP2)],
    "191kfa": [("Pot of vinegar", 8, BONES_1)],
    "pupwu8": [("Goblin skull", 1, BONES_1)],
    "41nysk": [("Unicorn bone", 1, BONES_1), ("Unicorn horn", 1, "Ratcatchers")],
    "ydkt2t": [("Giant rat bone", 1, BONES_1)],
    "duix0o": [("Big frog leg", 1, BONES_1)],
    "04utmt": [("Swamp tar", 6, "Cold War", "Eagles' Peak", "Forgettable Tale...", "Horror from the Deep",
                "Tears of Guthix", "Troll Romance")],
    "You can begin by killing bats": [("Bat wing", 1, BONES_2)],
    "You'll need an iron bar": [("Iron bar", 2, "The Knight's Sword")],
    "a76ryl": [("Seagull wing", 1, BONES_2)],
    "hg0x4j": [("Raw cod", 3, PETE), ("Raw shark", 1, "The Fremennik Trials"), ("Raw swordfish", 1, "Medium Ardougne Diary")],
    "bsyvzo": [("Terrorbird wing", 1, BONES_2)],
    "nkdj4f": [("Gnome spice", 1, GOBLINS), ("Orange", 1, GOBLINS), ("Vodka", 3, ("Bone Voyage", 2), "Eadgar's Ruse")],
    "z4q13s": [("Jogre bone", 1, BONES_2), ("Jogre bones", None, "Tai Bwo Wannai Trio")],
    "1r7wz6": [("Rabbit bone", 1, BONES_2)],
    "9mxx57": [("Charcoal", 1, "The Dig Site")],
    "gsbx0d": [("Pestle and mortar", 1, "The Dig Site")],
    "24zfn0": [("Vial", 4, "The Dig Site", "The Golem", "The Hand in the Sand", "Land of the Goblins")],
    "hxssz9": [("Rope", 2, "The Dig Site")],
    "z7f2b1": [("Chisel", 1, "The Golem")],
    "p640t5": [("Fruit blast", 1, COOK)],
    "aj0zkp": [("Coal", 12, ("Elemental Workshop I", 4), ("Elemental Workshop II", 8))],
    "jyu96w": [("Sapphire", 2, "Tears of Guthix", "Making History")],
    "Travel to Varlamore for this quest": [("Iron spear", 1, "Tai Bwo Wannai Trio")],
    "fbwxfs": [("Blue dye", 7, GOBLINS, ("Ghosts Ahoy", 3), LATER)],
    "9vodak": [("Orange dye", 2, LATER)],
    "0wvshv": [("Yellow dye", 8, ("Ghosts Ahoy", 3), LATER)],
    "kdwxz4": [("Red dye", 8, ("Ghosts Ahoy", 3), LATER)],
    "dg2fsr": [("Green dye", 1, LATER)],
    "vbyk6z": [("Purple dye", 2, LATER)],
    "6h0ev6": [("Oak longbow", 1, "Ghosts Ahoy")],
    "3f63kf": [("Cave goblin skull", 1, BONES_2)],
    "Keep the ring of life": [("Ring of life", 1, "The Curse of Arrav")],
    "Make sure to keep a set of polished buttons": [("Polished buttons", 1, "Animal Magnetism")],
    "5cfxh7": [("Sapphire lantern", 1, "Tears of Guthix")],
    "sircmr": [("Bucket of milk", 7, "Ghosts Ahoy", "A Tail of Two Cats", "Ratcatchers", DWARF, GUIDE, AMIK, MEP2)],
    "ifytvv": [("Pot of flour", 7, ("1shic7", 3), "Prince Ali Rescue", DWARF, GUIDE, MEP2)],
    "7ruibu": [("Egg", 3, DWARF, GUIDE, MEP2)],
    "hh0xvv": [("Cake tin", 3, GUIDE, "Troll Romance", MEP2)],
    "6kt6in": [("Grapes", None, "Monkey Madness II")],
    "1izncd": [("Pot of cream", 1, AMIK)],
    "mip9nh": [("Spice", 1, "Desert Treasure I")],
    "zwjjvr": [("Redberry pie", 3, "The Knight's Sword", "The Giant Dwarf", "Prying Times")],
    "Completion of this quest grants you the Smithing level": [("Iron bar", 16, LATER), ("Blurite bar", 1, DIARY)],
    "1lrwib": [("Ugthanki dung", 4, ("My Arm's Big Adventure", 3), "Forgettable Tale...")],
    "Train to 30 Woodcutting for the willow log": [
        ("Willow logs", 1, "Enakhra's Lament"), ("Bucket of sap", 1, "The Eyes of Glouphrie")],
    "When talking to Kaylee": [("Wizard's mind bomb", 1, "Dragon Slayer I")],
    "iwe6z0": [("Dramen branch", 1, AMIK)],
    "musa5o": [("Rat bone", 1, BONES_2)],
    "48ws0t": [("Zombie bone", 1, BONES_2)],
    "d9kd8c": [("Ecto-token", 20, "Animal Magnetism")],
    "pat05c": [("Nettle tea", 1, "Skippy and the Mogres")],
    "tgouli": [("Bronze wire", 4, (PETE, 3), "Shilo Village")],
    "z1ho6o": [("Experiment bone", 1, BONES_2)],
    "ozqf3r": [("Swamp paste", 11, "The Slug Menace", ("Dragon Slayer II", 10), MEP2)],
    "9c6ajf": [("Baby dragon bone", 1, BONES_2), ("Babydragon bones", 1, MEP2)],
    "xclhzr": [("Undead cow ribs", 1, BONES_2)],
    "They also drop mind talismans": [("Mind talisman", 1, DIARY)],
    "4s05n3": [("Steel warhammer", 1, "In Search of the Myreque")],
    "If you don't intend to brew more": [("Dwarven stout(m)", 1, "Making Friends with My Arm")],
    "2rmeeq": [("Wolf bone", 1, BONES_2), ("Ogre ribs", 1, BONES_2)],
    "x1ora4": [("Skull (item)", 1, MEP2)],
    "Keep the Ogre bow": [("Ogre bow", 1, SKRACH)],
    "Keep the black prism": [("Black prism", 1, "Shilo Village")],
    "74foog": [("Zogre bone", 1, BONES_2)],
    "tzehak": [("Potato cactus", 1, MEP2)],
    "o5wmm3": [("Desert lizard bone", 1, BONES_2)],
    "92nros": [("Jackal bone", 1, BONES_2)],
    "loif6c": [("Snake spine", 1, BONES_2)],
    "ocquxo": [("Vulture wing", 1, BONES_2)],
    "j6tc06": [("Dagannoth ribs", 1, BONES_2)],
    "4vzflb": [("Werewolf bone", 1, BONES_2)],
    "nnvapk": [("Ghoul bone", 1, BONES_2)],
    "sgp6bj": [("Moss giant bone", 1, BONES_2), ("Fire giant bone", 1, BONES_2)],
    "rc1a9e": [("Troll bone", 1, BONES_2)],
    "msqq82": [("Goutweed", 2, "Dream Mentor", "Dragon Slayer II")],
    "rbouon": [("Elemental ore", 2, "Elemental Workshop II")],
    "05ayo9": [("Monkey talisman", 1, "Monkey Madness II")],
    "1665ox": [("Greegree=Greegree", 3, AWOWOGEI)],
    "7mzmiu": [("Mogre bone", 1, BONES_2)],
    "moj14t": [("Ice giant ribs", 1, BONES_2)],
    "Mine an additional piece of granite": [("Granite#500g=Granite", 1, "King's Ransom")],
    "sxekbm": [("Vanilla pod", 1, AMIK)],
    "duaj3n": [("White berries", 1, MEP2)],
    "veufgf": [("Barrel of naphtha", 1, "Mourning's End Part I")],
}

# Where the uses don't add up to what the guide says to get.
UNEVEN = {
    "Steel bar",  # The rest have to come from elsewhere.
    "Rune essence",  # Wanted! gives them back, so that The Slug Menace can use them.
    "Papyrus",  # The guide has some to spare, since they can tear in Legends' Quest.
    "Swamp paste",  # The Slug Menace doesn't use it up.
}

# Ids that count as the item too, besides those with the same name on its wiki page. By wiki page.
ALSO = {
    "White apron": [7957],  # The one from Pirate's Treasure itself.
    "Cup of tea": [712],  # The one from the tea stall.
    "Clay": [1761],  # Soft clay, which the guide says to turn it into.
    "Superantipoison": [183, 181, 2448],  # More doses.
    "Granite": [6981, 6983],  # Any size.
    "Greegree": [4026, 4027, 4024, 4025, 4029, 4030],  # Those from the three bones the guide collects.
}


def parse_title(entry):
    """The page, version and given name in an entry's title."""
    title, _, name = entry.partition("=")
    page, _, version = title.partition("#")
    return page, version, name


def pages():
    return {parse_title(entry[0])[0] for entries in KEEP.values() for entry in entries}


def describe(title, places):
    """An item's name, page and ids, from its wiki infobox."""
    page, version, name = parse_title(title)
    page, text = places.text(page)
    if not text:
        raise ValueError("no wiki page for %r" % title)
    box = re.search(r"\{\{Infobox Item(.*?)\n\}\}", text, re.S)
    fields = dict(re.findall(r"^\|\s*(\w+)\s*=[ \t]*(.*?)\s*$", box.group(1), re.M)) if box else {}
    number = "1"
    if version:
        number = next(k[len("version"):] for k, v in fields.items() if k.startswith("version") and v == version)
    own_name = fields.get("name" + number) or fields.get("name") or page
    # Lit and unlit, polished and unpolished: another version counts when it has the same name.
    same = [number] + [k[2:] for k in fields if re.match(r"^id\d+$", k) and k[2:] != number and not version
                       and fields.get("name" + k[2:], own_name) == own_name]
    ids = [i for n in same for i in (fields.get("id" + n) or fields.get("id") or "").split(",") if i.strip()]
    ids = list(dict.fromkeys([int(i) for i in ids] + ALSO.get(page, [])))
    if not ids:
        raise ValueError("no item id for %r" % title)
    return {"name": name or own_name, "page": page, "ids": ids}


def split(title, amount, uses):
    """How many each use takes, as (use, amount) pairs. The amount is None when the guide doesn't say."""
    if len(uses) == 1 or amount is None:
        return [(use, amount) for use in uses]
    pairs = [use if isinstance(use, tuple) else (use, 1) for use in uses if use != LATER]
    rest = amount - sum(number for _, number in pairs)
    if LATER in uses:
        pairs.append((LATER, rest))
    if (rest < 1 if LATER in uses else rest != 0) and title not in UNEVEN:
        raise ValueError("the uses of %s take %d more or less than the %d to get" % (title, abs(rest), amount))
    return pairs


def add_keeps(steps, places):
    """Set "keep" on each item that collects something for later. Needs their ids.

    Returns the lines worth a look: those about getting something that mention a later step, but aren't in KEEP.
    """
    order, by_title = {}, {}
    for step in steps:
        order[step["id"]] = len(order)
        # The last one, so that a quest done in two parts means its end.
        by_title[step["title"]] = step["id"]
        for item in step["items"]:
            if item["task"]:
                order[item["id"]] = len(order)

    unused, unlisted = set(KEEP), []
    for number, step in enumerate(steps):
        for item in step["items"]:
            text = "".join(s["t"] for s in item["spans"])
            key = item["id"] if item["task"] else next((k for k in KEEP if len(k) != 6 and text.startswith(k)), None)
            if key not in KEEP:
                later = {s["page"] for s in steps[number + 1:] if s["kind"] != "TRAIN"} - {step["page"]}
                if GETTING.search(text) and any(s.get("p") in later for s in item["spans"]):
                    unlisted.append("%s: %s" % (step["title"], text))
                continue
            unused.discard(key)
            item["keep"] = []
            for title, amount, *uses in KEEP[key]:
                entry = describe(title, places)
                entry["uses"] = []
                for use, needed in split(title, amount, uses):
                    # A use without an id is for later quests that the guide doesn't name.
                    use = {} if use == LATER else {"id": by_title.get(use, use)}
                    if use and order.get(use["id"], -1) <= order[item["id"] if item["task"] else step["id"]]:
                        raise ValueError("%s is kept for %s, which is not later in the guide" % (title, use["id"]))
                    if needed is not None:
                        use["amount"] = str(needed)
                    entry["uses"].append(use)
                entry["uses"].sort(key=lambda use: order[use["id"]] if "id" in use else len(order))
                item["keep"].append(entry)
    return unused, unlisted
