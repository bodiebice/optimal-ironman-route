package com.starkosrs.ironmanroute.guide;

import com.google.gson.annotations.SerializedName;
import javax.annotation.Nullable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * A run of guide text, which links to a wiki page when {@link #page} is set.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class Span
{
	@SerializedName("t")
	private String text;
	@Nullable
	@SerializedName("p")
	private String page;
}
