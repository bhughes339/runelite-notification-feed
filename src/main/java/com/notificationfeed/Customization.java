package com.notificationfeed;

import java.awt.Color;
import javax.annotation.Nullable;
import lombok.Value;
import lombok.With;

/**
 * A user-defined rule that hides or recolors the notifications matching a pattern. Saved as JSON, so
 * renaming a field loses users' saved values.
 */
@Value
@With
public class Customization
{
	boolean enabled;
	String pattern;
	MatchType matchType;
	/**
	 * Hide matching notifications. The colors are unused when set.
	 */
	boolean ignore;
	/**
	 * ARGB text color, or null to use the feed's normal color.
	 */
	@Nullable
	Integer textRgb;
	/**
	 * ARGB background color, or null to use the feed's normal color.
	 */
	@Nullable
	Integer backgroundRgb;

	static Customization create(String pattern)
	{
		return new Customization(true, pattern, MatchType.GLOB, false, null, null);
	}

	Color textColorOr(Color fallback)
	{
		return textRgb != null ? new Color(textRgb, true) : fallback;
	}

	Color backgroundColorOr(Color fallback)
	{
		return backgroundRgb != null ? new Color(backgroundRgb, true) : fallback;
	}
}
