package com.starkosrs.ironmanroute.guide;

import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import lombok.Getter;

/**
 * One row of the wiki's guide: an objective, such as a quest or a level, and what to do around it.
 */
@Getter
public class GuideStep
{
	public enum Kind
	{
		QUEST,
		MINIQUEST,
		PARTIAL,
		DIARY,
		UNLOCK,
		TRAIN
	}

	private String id;
	private Kind kind;
	private String title;
	private String page;
	@Nullable
	private String location;
	/** Quest Helper's name for its matching helper, or null when it has none. */
	@Nullable
	private String helper;
	/**
	 * Whether the game can tell when the objective is met. When false, the goals (if any) only prove
	 * that it must have been, e.g. a finished quest proves the partial completion before it.
	 */
	private boolean tracked;
	/** The quest or diary that needs the level, for training. */
	@Nullable
	@SerializedName("for")
	private String neededFor;
	/** Where to begin, such as a quest's start. */
	@Nullable
	private Destination to;
	private List<Goal> goals = Collections.emptyList();
	private List<GuideItem> items = Collections.emptyList();

	/** The line that introduces an item, such as "While in Port Sarim:", or null when it stands on its own. */
	@Nullable
	public GuideItem getIntroduction(GuideItem item)
	{
		int depth = item.getDepth();
		for (int i = items.indexOf(item) - 1; i >= 0; i--)
		{
			GuideItem above = items.get(i);
			if (above.isBullet() && above.getDepth() >= depth)
			{
				continue;
			}
			if (!above.isTask() && above.getText().endsWith(":"))
			{
				return above;
			}
			if (!above.isBullet())
			{
				return null;
			}
			depth = above.getDepth();
		}
		return null;
	}
}
