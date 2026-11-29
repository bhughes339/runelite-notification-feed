package com.notificationfeed;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import java.awt.Color;
import org.junit.Test;

public class HighlighterTest
{
	private static Highlighter.Highlight compile(String patterns, HighlightMatchType type)
	{
		return Highlighter.compile(patterns, type, Color.WHITE, Color.RED);
	}

	@Test
	public void wildcardMatchesWholeMessageCaseInsensitive()
	{
		Highlighter.Highlight h = compile("*is now IDLE*", HighlightMatchType.WILDCARD);
		assertNotNull(h);
		assertTrue(h.matches("Zezima is now idle!"));
		assertFalse(h.matches("Zezima is busy"));

		Highlighter.Highlight exact = compile("you are idle", HighlightMatchType.WILDCARD);
		assertNotNull(exact);
		assertTrue(exact.matches("You are idle"));
		assertFalse(exact.matches("You are idle!"));
	}

	@Test
	public void wildcardEscapesRegexCharacters()
	{
		Highlighter.Highlight h = compile("(1.5)*", HighlightMatchType.WILDCARD);
		assertNotNull(h);
		assertTrue(h.matches("(1.5) left"));
		assertFalse(h.matches("1x5 left"));
	}

	@Test
	public void regexMatchesAnywhere()
	{
		Highlighter.Highlight h = compile("hp \\d+", HighlightMatchType.REGEX);
		assertNotNull(h);
		assertTrue(h.matches("Your HP 12 is low"));
		assertFalse(h.matches("Your HP is low"));
	}

	@Test
	public void multiplePatternsOnePerLine()
	{
		Highlighter.Highlight h = compile("*idle*\n\n  *low hp*  ", HighlightMatchType.WILDCARD);
		assertNotNull(h);
		assertTrue(h.matches("You are now idle"));
		assertTrue(h.matches("You have low HP!"));
		assertFalse(h.matches("Something else"));
	}

	@Test
	public void invalidRegexLinesAreSkipped()
	{
		assertNull(compile("(unclosed", HighlightMatchType.REGEX));

		Highlighter.Highlight h = compile("(unclosed\nidle", HighlightMatchType.REGEX);
		assertNotNull(h);
		assertTrue(h.matches("You are idle"));
	}

	@Test
	public void emptyPatternIsDisabled()
	{
		assertNull(compile("", HighlightMatchType.WILDCARD));
		assertNull(compile("  \n ", HighlightMatchType.REGEX));
		assertNull(compile(null, HighlightMatchType.REGEX));
	}
}
