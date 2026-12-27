# Optimal Ironman Route

A RuneLite plugin that walks you through the OSRS Wiki's
[optimal quest guide for ironmen](https://oldschool.runescape.wiki/w/Optimal_quest_guide/Ironman),
including the parts around the quests: what to buy while you're in town, which diary tasks to do on
the way, and which items to keep for later.

Unofficial: not made or endorsed by Jagex, RuneLite, the OSRS Wiki, Quest Helper or Shortest Path.

## What it does

- Shows the whole route in the sidebar, with the step you're on open at the top.
- Ticks quests, levels, diaries and unlocks by itself. Things the game can't confirm, such as
  "buy 4 silver bars", are yours to tick.
- Keeps a step open until its side tasks are done too, not only its quest.
- Saves progress separately for each account.
- Searches the whole route, including steps you've finished.
- Opens quests in [Quest Helper](https://runelite.net/plugin-hub/show/quest-helper), and items, people
  and places on the wiki.
- Shows the way to the next quest or side task with
  [Shortest Path](https://runelite.net/plugin-hub/show/shortest-path): click the pin next to it.
- Lists the items to keep, under the quest that needs them next.
- Shows the experience left for each level to train, and the quest it's for.
- Can show the current step in a box on the game screen (off by default, in the plugin's settings).

**Already partway through?** Right-click the step you're on and choose *I'm up to here*. It ticks the
side tasks before that step. Quests, levels and diaries you haven't done stay open, so you can see what
you skipped.

### Items to keep

When you tick off a task that collects something for later, or finish a quest that rewards it, the item
appears in the *Items to keep* tab, under the quest that needs it next. The number is how many that quest
needs. Hover over the picture to see what else to keep some for. Once the quest is done, the item moves to the
next one, and it leaves after the last. What is on the list goes by your ticks.

Under each item it says whether you have it: green when you have enough for that quest on you or in your bank, orange when
you have some, red when you have none. The game only shows the bank while it's open, so it goes by the last
time you opened it, also after a restart. Items stored elsewhere, such as group storage or your house, aren't
found.

Items that depend on luck or on a choice aren't listed. Where the guide only says
"future quests", the item stays under *Later quests*.

### Quest Helper

*Quest Helper* opens that plugin's panel, where you search for the quest. Jumping straight to the quest
needs [Quest Helper #2756](https://github.com/Zoinkwiz/quest-helper/pull/2756); this plugin already sends
the message it adds, so it will work once that is released.

### Shortest Path

A pin appears next to a quest's location until you start the quest, and next to each task that happens in
one place. Click it again to stop. The directions end when you arrive or tick the task off, and a path set
by you or another plugin is left alone. A place in the Wilderness has "(Wilderness)" after its name.

To be led along the route, turn on *Continue to the next stop* in the plugin's settings. While you're
following directions, ticking a task off or finishing the quest then starts directions to the next thing in
the guide. It waits when that has no place of its own, and never leads into the Wilderness without a click.

There is no pin for training, whole diaries, tasks you can do anywhere, or quests that start on an island
you have to sail to. For directions during a quest, turn on *Use 'Shortest Path' plugin* in Quest Helper's
settings.

## Running it

[TESTING.md](TESTING.md) explains how to run and test the plugin on Windows and macOS. In short, with Java 11:

```bash
./gradlew run    # RuneLite with the plugin loaded
./gradlew test
```

## Updating the guide

The guide is bundled with the plugin, so a wiki edit can't break it. To pick up changes:

```bash
python3 tools/build_guide.py
./gradlew test
```

The script lists tasks that were removed. Reworded tasks keep their ids, so players keep their ticks.
It stops with an error when the page contains something it doesn't understand.

Destinations come from the maps on the wiki pages a task links to. That is sometimes the wrong place, so
after an update list them with `--places` and look over the new ones. Corrections go in
[tools/destinations.py](tools/destinations.py).

The items to keep are written by hand in [tools/keep.py](tools/keep.py), because the guide mentions them in
sentences. After an update, `--keeps` lists them next to the guide's text, and then the lines that may
mention one that's missing.

## Plugin Hub rules

[AGENTS.md](AGENTS.md) holds RuneLite's rules for hub plugins, and `PluginHubRulesTest` fails the build if
the code uses something they forbid. The plugin makes no network requests, reads and writes no files,
sends nothing to the game, and doesn't touch other plugins' settings. Links open in your browser,
Quest Helper opens only when you click, and so do directions unless you turn on *Continue to the next stop*.

## Credits and license

- The guide is [Optimal quest guide/Ironman](https://oldschool.runescape.wiki/w/Optimal_quest_guide/Ironman)
  by the contributors to the OSRS Wiki. Its text, in `guide.json`, stays under
  [CC BY-NC-SA 3.0](https://creativecommons.org/licenses/by-nc-sa/3.0/).
- [Quest Helper](https://github.com/Zoinkwiz/quest-helper) by Zoinkwiz and
  [Shortest Path](https://github.com/Skretzo/shortest-path) by Skretzo do the work behind their buttons.

The code is [BSD 2-Clause](LICENSE). [NOTICE](NOTICE) has the details.
