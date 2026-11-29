package com.notificationfeed;

import com.google.common.base.Splitter;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import javax.annotation.Nullable;
import javax.inject.Singleton;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;

/**
 * Matches notifications against the user's highlight rules. Patterns are compiled once when the
 * config changes so the overlay only has to run the precompiled matchers each frame.
 */
@Slf4j
@Singleton
public class Highlighter
{
	private static final Splitter LINE_SPLITTER = Splitter.on('\n').trimResults().omitEmptyStrings();

	private volatile List<Highlight> highlights = Collections.emptyList();

	public void load(NotificationFeedConfig config)
	{
		List<Highlight> loaded = new ArrayList<>(3);
		addIfValid(loaded, compile(config.highlight1Pattern(), config.highlight1MatchType(),
			config.highlight1TextColor(), config.highlight1BackgroundColor()));
		addIfValid(loaded, compile(config.highlight2Pattern(), config.highlight2MatchType(),
			config.highlight2TextColor(), config.highlight2BackgroundColor()));
		addIfValid(loaded, compile(config.highlight3Pattern(), config.highlight3MatchType(),
			config.highlight3TextColor(), config.highlight3BackgroundColor()));
		highlights = loaded;
	}

	public void clear()
	{
		highlights = Collections.emptyList();
	}

	/**
	 * @return the first highlight matching the message, in config order, or null if none match
	 */
	@Nullable
	public Highlight find(String message)
	{
		for (Highlight highlight : highlights)
		{
			if (highlight.matches(message))
			{
				return highlight;
			}
		}
		return null;
	}

	/**
	 * Compiles a highlight from one or more patterns, one per line. Lines that fail to compile are skipped.
	 *
	 * @return the highlight, or null if there are no valid patterns
	 */
	@Nullable
	static Highlight compile(String patterns, HighlightMatchType matchType, Color textColor, Color backgroundColor)
	{
		if (patterns == null)
		{
			return null;
		}

		List<Pattern> compiled = new ArrayList<>();
		for (String line : LINE_SPLITTER.split(patterns))
		{
			String regex = matchType == HighlightMatchType.REGEX ? line : wildcardToRegex(line);
			try
			{
				compiled.add(Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
			}
			catch (PatternSyntaxException e)
			{
				log.debug("Invalid highlight pattern: {}", line, e);
			}
		}
		return compiled.isEmpty() ? null : new Highlight(compiled, matchType, textColor, backgroundColor);
	}

	/**
	 * Converts a wildcard pattern to a regex that must match the whole message, where * matches anything.
	 */
	private static String wildcardToRegex(String wildcard)
	{
		StringBuilder sb = new StringBuilder();
		boolean first = true;
		for (String part : Splitter.on('*').split(wildcard))
		{
			if (!first)
			{
				sb.append(".*");
			}
			first = false;
			if (!part.isEmpty())
			{
				sb.append(Pattern.quote(part));
			}
		}
		return sb.toString();
	}

	private static void addIfValid(List<Highlight> list, @Nullable Highlight highlight)
	{
		if (highlight != null)
		{
			list.add(highlight);
		}
	}

	@Value
	static class Highlight
	{
		List<Pattern> patterns;
		HighlightMatchType matchType;
		Color textColor;
		Color backgroundColor;

		boolean matches(String message)
		{
			for (Pattern pattern : patterns)
			{
				// Wildcards match the whole message like the ignore list; regexes match anywhere unless anchored
				boolean matched = matchType == HighlightMatchType.REGEX
					? pattern.matcher(message).find()
					: pattern.matcher(message).matches();
				if (matched)
				{
					return true;
				}
			}
			return false;
		}
	}
}
