package com.optimalironmanroute;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.Assert;
import org.junit.Test;

/**
 * Fails the build when the plugin uses something the Plugin Hub rejects, or that would send it for extra
 * review. A text search can't prove compliance, but it catches the known problems before a reviewer does.
 *
 * @see <a href="https://github.com/runelite/runelite/wiki/Rejected-or-Rolled-Back-Features">the rules</a>
 */
public class PluginHubRulesTest
{
	private static final Pattern FORBIDDEN = Pattern.compile(String.join("|",
		// Language features and classes that hub plugins may not use
		"java\\.lang\\.reflect", "Class\\.forName", "setAccessible\\(", "\\.getDeclared\\w+\\(", "\\.getMethods?\\(",
		"ClassLoader", "MethodHandles", "sun\\.misc", "com\\.sun\\.jna", "\\bnative\\b", "ObjectInputStream", "ObjectOutputStream",
		"ProcessBuilder", "\\bRuntime\\b", "java\\.lang\\.management", "System\\.getenv", "\\.interrupt\\(", "Thread\\.sleep",
		"Desktop\\.", "LinkBrowser\\.open", "KeyboardFocusManager", "java\\.awt\\.Robot",
		"java\\.io\\.File", "java\\.nio\\.file", "JFileChooser", "Filepath",
		"HttpURLConnection", "java\\.net\\.", "new OkHttpClient", "new Gson",
		// Sends input to the game, or changes its menus or interfaces
		"menuAction\\(", "createMenuEntry", "(?<!\\.add|\\badd)MenuEntry", "hopToWorld", "setCanSendPackets", "runScript", "KeyEvent",
		"MouseManager", "KeyManager", "setHidden\\(", "ChatMessageManager",
		// Other plugins' settings are theirs
		"\"questhelper\"\\s*,\\s*\"(?!start\")", "pluginManager\\.(set|start|stop)"));

	@Test
	public void sourcesFollowTheRules() throws IOException
	{
		List<String> problems = new ArrayList<>();
		for (Path file : sources())
		{
			String code = Files.readString(file);
			Matcher matcher = FORBIDDEN.matcher(code);
			while (matcher.find())
			{
				problems.add(file.getFileName() + ": " + matcher.group());
			}
			if (!code.matches("(?s)package com\\.optimalironmanroute[.;].*"))
			{
				problems.add(file.getFileName() + ": unexpected package");
			}
		}
		Assert.assertEquals(List.of(), problems);
	}

	@Test
	public void hubFilesArePresent() throws IOException
	{
		Assert.assertTrue(Files.exists(Paths.get("LICENSE")));
		Assert.assertTrue("the guide needs attribution", Files.readString(Paths.get("NOTICE")).contains("NonCommercial-ShareAlike"));
		String properties = Files.readString(Paths.get("runelite-plugin.properties"));
		Assert.assertTrue(properties.contains("plugins=" + IronmanRoutePlugin.class.getName()));
		Assert.assertTrue("must not look official", properties.contains("Unofficial"));
	}

	private static List<Path> sources() throws IOException
	{
		try (Stream<Path> files = Files.walk(Paths.get("src/main/java")))
		{
			List<Path> sources = files.filter(f -> f.toString().endsWith(".java")).collect(Collectors.toList());
			Assert.assertFalse(sources.isEmpty());
			return sources;
		}
	}
}
