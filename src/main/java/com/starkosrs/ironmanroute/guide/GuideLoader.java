package com.starkosrs.ironmanroute.guide;

import com.google.gson.Gson;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import javax.inject.Inject;

/**
 * Reads the guide bundled with the plugin. It is built from the wiki by tools/build_guide.py.
 */
public class GuideLoader
{
	private static final String RESOURCE = "/com/starkosrs/ironmanroute/guide.json";

	private final Gson gson;

	@Inject
	public GuideLoader(Gson gson)
	{
		this.gson = gson;
	}

	public Guide load() throws IOException
	{
		try (InputStream in = GuideLoader.class.getResourceAsStream(RESOURCE))
		{
			if (in == null)
			{
				throw new IOException("missing resource " + RESOURCE);
			}
			return gson.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), Guide.class);
		}
	}
}
