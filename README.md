# Optimal Ironman Route

A RuneLite plugin that puts the OSRS Wiki's
[optimal quest guide for ironmen](https://oldschool.runescape.wiki/w/Optimal_quest_guide/Ironman) in your
sidebar. It covers the quests and everything the guide tells you to do between them: shopping, diary tasks,
training, and items to save for later.

This is an unofficial plugin. It isn't made or endorsed by Jagex, RuneLite, the OSRS Wiki, Quest Helper or
Shortest Path.

## Features

- The full route in the sidebar, opened at your current step
- Quests, levels, diaries and some unlocks tick automatically. You tick the rest, like "buy 4 silver bars"
- XP left for each training goal, and which quest it's for
- A list of items to keep, and what they're for
- Search across the whole route, including finished steps
- Links to the wiki and [Quest Helper](https://runelite.net/plugin-hub/show/quest-helper)
- Directions with [Shortest Path](https://runelite.net/plugin-hub/show/shortest-path)
- An overlay with your current step, which you can turn off in the settings
- Progress saved per character

### Starting on an existing account

Right-click the step you're on and choose *I'm up to here*. This ticks the side tasks in every earlier step.
Quests, levels and diaries you haven't finished stay unticked, so you can see what you skipped.

### Items to keep

Items show up in this tab when you tick off the task that collects them, or finish the quest that rewards
them. They're grouped by the next quest that needs them, with the amount it needs. Hover over an item's icon to
see its other uses.

Green means you have enough, orange means you have some, and red means you have none. This counts your
inventory, worn items, and your bank as of the last time you opened it. Group storage, your house and other
storage aren't counted.

Items that depend on luck or a choice you make aren't listed.

### Directions

Click the pin next to a quest or task to get a path to it, and click it again to stop. The path clears when you
arrive or tick the task off. Pins in the Wilderness are labelled.

Turn on *Continue to the next stop* in the settings to get a path to the next task each time you finish one.
It won't replace a path from you or another plugin, and it won't send you into the Wilderness.

Some things don't have a pin: training, full diaries, tasks you can do anywhere, and quests on islands you have
to sail to. For directions during a quest, turn on *Use 'Shortest Path' plugin* in Quest Helper's settings.

### Quest Helper

The *Quest Helper* button opens its panel, and you search for the quest from there. Opening the quest directly
will work once [Quest Helper #2756](https://github.com/Zoinkwiz/quest-helper/pull/2756) is released.

## Development

You need Java 11.

```bash
./gradlew run    # start RuneLite with the plugin
./gradlew test
```

See [TESTING.md](TESTING.md) for setup and what to check in-game.

### Updating the guide

The guide is bundled in `guide.json`. To update it from the wiki:

```bash
python3 tools/build_guide.py
./gradlew test
```

The script prints any tasks that were removed, and stops if it finds something on the page it can't parse.
Reworded tasks keep their ids, so nobody loses progress.

Two things need checking by hand afterwards:

- **Locations** come from the wiki pages each task links to, and are sometimes wrong. List them with `--places`
  and put fixes in [tools/destinations.py](tools/destinations.py).
- **Items to keep** are written by hand in [tools/keep.py](tools/keep.py). `--keeps` lists them next to the
  guide text, followed by lines that might mention one that's missing.

## Credits and license

The guide text is from [Optimal quest guide/Ironman](https://oldschool.runescape.wiki/w/Optimal_quest_guide/Ironman)
by the OSRS Wiki's contributors, under [CC BY-NC-SA 3.0](https://creativecommons.org/licenses/by-nc-sa/3.0/).

Thanks to Zoinkwiz for [Quest Helper](https://github.com/Zoinkwiz/quest-helper) and Skretzo for
[Shortest Path](https://github.com/Skretzo/shortest-path).

The code is [BSD 2-Clause](LICENSE). See [NOTICE](NOTICE) for details.
