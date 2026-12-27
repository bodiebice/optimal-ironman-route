package com.starkosrs.ironmanroute.guide;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import lombok.Getter;

/**
 * One line of a step: a task to tick off when it has an id, otherwise a note or a heading.
 */
@Getter
public class GuideItem
{
	@Nullable
	private String id;
	private int depth;
	private boolean bullet;
	@Nullable
	private Goal goal;
	@Nullable
	private Destination to;
	/** What this line says to hold on to for later steps. */
	private List<KeepItem> keep = Collections.emptyList();
	private List<Span> spans;

	public boolean isTask()
	{
		return id != null;
	}

	public String getText()
	{
		return spans.stream().map(Span::getText).collect(Collectors.joining());
	}
}
