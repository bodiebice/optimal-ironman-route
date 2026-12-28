# Testing

This runs a development copy of RuneLite with the plugin built in. It shares settings and profiles with your
normal RuneLite, so close that first.

## Setup

Install Java 11:

```bash
winget install EclipseAdoptium.Temurin.11.JDK    # Windows
brew install --cask temurin@11                   # macOS
```

Open a new terminal, check that `java -version` says 11, then:

```bash
git clone https://github.com/bodiebice/optimal-ironman-route.git
cd optimal-ironman-route
./gradlew run    # .\gradlew.bat run in PowerShell
```

The first run takes a while because it downloads Gradle and RuneLite.

To log in with a Jagex account, follow
[RuneLite's instructions](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts). Install Quest Helper
and Shortest Path from the Plugin Hub to test the features that use them.

## Checklist

**Progress**
- [ ] Finished quests, levels and diaries tick a few seconds after logging in
- [ ] Ticking, *Undo* and *I'm up to here* work
- [ ] Ticks survive a restart, and each character has its own

**Directions**
- [ ] Clicking a pin shows a path, and the sidebar shows where it goes
- [ ] The path and the sidebar line clear on arrival
- [ ] With *Continue to the next stop* on, ticking the task starts a path to the next one, if it has a location
- [ ] It never continues into the Wilderness by itself
- [ ] Ticking a task doesn't clear a path you set yourself in Shortest Path

**Everything else**
- [ ] *Items to keep* shows the right counts after opening the bank
- [ ] Training steps show the XP left
- [ ] The overlay shows on login and hides when turned off
- [ ] Turning the plugin off and on leaves no overlay or path behind, and no errors in the log

The log is at `.runelite/logs/client.log` in your user folder.

## Wrong Java version

If you have several versions of Java, set `JAVA_HOME` before running:

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 11)                           # macOS
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-11..."             # PowerShell, use your folder name
```
