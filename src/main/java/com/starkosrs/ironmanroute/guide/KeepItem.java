package com.starkosrs.ironmanroute.guide;

import java.util.Collections;
import java.util.List;
import lombok.Getter;

/**
 * An item that a line of the guide says to hold on to for later steps.
 */
@Getter
public class KeepItem
{
	private String name;
	/** The item's wiki page. */
	private String page;
	/** Ids of every form of the item in the game, such as lit and unlit. The first is the one to picture. */
	private List<Integer> ids = Collections.emptyList();
	/** What it's for, in the guide's order. */
	private List<KeepUse> uses = Collections.emptyList();
}
