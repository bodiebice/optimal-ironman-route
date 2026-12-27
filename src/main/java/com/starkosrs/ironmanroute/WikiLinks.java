package com.starkosrs.ironmanroute;

import okhttp3.HttpUrl;

final class WikiLinks
{
	private static final HttpUrl WIKI = HttpUrl.get("https://oldschool.runescape.wiki/w/");

	private WikiLinks()
	{
	}

	/**
	 * @param page a page title as the wiki writes it, optionally with a #section
	 */
	static String toUrl(String page)
	{
		String[] parts = page.replace(' ', '_').split("#", 2);
		HttpUrl.Builder url = WIKI.newBuilder().addPathSegments(parts[0]);
		if (parts.length > 1)
		{
			url.fragment(parts[1]);
		}
		return url.build().toString();
	}
}
