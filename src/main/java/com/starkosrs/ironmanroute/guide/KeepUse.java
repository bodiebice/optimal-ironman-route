package com.starkosrs.ironmanroute.guide;

import javax.annotation.Nullable;
import lombok.Getter;

/**
 * Something that a kept item is for.
 */
@Getter
public class KeepUse
{
	/** Id of the step or task that needs it, or null for later quests that the guide doesn't name. */
	@Nullable
	private String id;
	/** How many it needs, such as "3" or "20-30", or null when the guide doesn't say. */
	@Nullable
	private String amount;
}
