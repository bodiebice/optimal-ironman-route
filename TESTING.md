# Testing Optimal Ironman Route

The plugin isn't on the Plugin Hub yet, so to test it you start a development copy of RuneLite from this
folder, with the plugin built in. It works the same way on Windows and macOS.

It uses the same settings, profiles and hub plugins as your normal RuneLite. Close that one first.

## 1. Install Java 11

**Windows**, in PowerShell:

```powershell
winget install EclipseAdoptium.Temurin.11.JDK
```

Or download the `.msi` from [Adoptium](https://adoptium.net/temurin/releases/?version=11&os=windows) and keep
the default options.

**macOS**, in Terminal, with [Homebrew](https://brew.sh):

```bash
brew install --cask temurin@11
```

Or download the `.pkg` from [Adoptium](https://adoptium.net/temurin/releases/?version=11&os=mac): `aarch64` for
Apple silicon, `x64` for Intel.

Then open a **new** window and run `java -version`. It should say `11`.

## 2. Get the code

With [Git](https://git-scm.com/downloads), on either system:

```bash
git clone https://github.com/bodiebice/optimal-ironman-route.git
cd optimal-ironman-route
```

While the repository is private, you need to be invited to it and signed in to GitHub.

Without Git, choose **Code > Download ZIP** on GitHub, unpack it, and open PowerShell or Terminal in the
unpacked folder.

To test a branch, such as one from a pull request, run `git switch <branch>`, or pick the branch on GitHub
before downloading the ZIP.

## 3. Start RuneLite with the plugin

**Windows:**

```powershell
.\gradlew.bat run
```

**macOS:**

```bash
./gradlew run
```

The first start downloads Gradle and RuneLite, so it takes longer. Leave the window open while you play:
closing it closes RuneLite.

## 4. Log in

With a Jagex account, the first time:

1. Click the Jagex accounts button in RuneLite's sidebar, then *Add Jagex Account*, and sign in.
2. Select your character in that panel.
3. Click *Play Now* on the login screen.

After that, only steps 2 and 3 are needed. RuneLite's own instructions are in
[Using Jagex Accounts](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts).

## 5. Install the plugins it works with

Directions need **Shortest Path**, and the *Quest Helper* buttons need **Quest Helper**. Install both from the
Plugin Hub inside RuneLite, if you don't have them yet.

## What to test

Open **Optimal Ironman Route** in the sidebar.

**Progress**
- [ ] Finished quests, levels and diaries are ticked by themselves, a few seconds after logging in.
- [ ] Ticking a task, *Undo*, and right-clicking a step to choose *I'm up to here* do what they say.
- [ ] Ticks are still there after a restart, and another character has its own.

**Directions**
- [ ] Clicking a pin shows a path, and the sidebar says where it leads.
- [ ] On arrival, the path and the line in the sidebar both go away.
- [ ] With *Continue to the next stop* on, ticking the task after arriving starts a path to the next place,
      if the next task has one.
- [ ] After replacing the path with one of your own in Shortest Path, ticking a task leaves yours alone.
- [ ] It never leads into the Wilderness without a click on a pin.

**The rest**
- [ ] *Items to keep* shows what you have, after opening your bank once.
- [ ] A level to train shows the experience left.
- [ ] The box on the game screen appears when you log in, and goes away when you turn it off in the plugin's settings.
- [ ] Turning the plugin off and on again gives no errors, and leaves no box or path behind.

When something is wrong, note the step you were on, what you expected and what happened. The log is
`.runelite/logs/client.log` in your user folder.

## Updating and removing

Run `git pull`, or download the ZIP again, and start it as before. To remove it, delete the folder. Nothing is
added to your normal RuneLite except the plugin's saved settings and ticks.

## If it doesn't start

| Message | What to do |
| --- | --- |
| `Unable to locate a Java Runtime`, or `JAVA_HOME is not set and no 'java' command could be found` | Install Java 11, then open a new window. |
| `JAVA_HOME is set to an invalid directory` | Point `JAVA_HOME` to where Java 11 is, or remove it. |
| `java -version` says something other than 11 | Set `JAVA_HOME` for this window, as below. |
| `permission denied: ./gradlew` on macOS | Run `sh gradlew run`. |

Using Java 11 when you have several versions, on macOS:

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 11)
```

On Windows, with the folder name that is there:

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-11..."
```
