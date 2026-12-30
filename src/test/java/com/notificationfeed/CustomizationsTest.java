package com.notificationfeed;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import com.google.gson.Gson;
import java.awt.Color;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import net.runelite.http.api.RuneLiteAPI;
import org.junit.Test;

public class CustomizationsTest
{
	private static final Gson GSON = RuneLiteAPI.GSON;

	private static Customizations of(Customization... customizations)
	{
		Customizations result = new Customizations(null, GSON);
		result.apply(Arrays.asList(customizations));
		return result;
	}

	private static boolean matches(String pattern, MatchType type, String message)
	{
		return of(Customization.create(pattern).withMatchType(type)).find(message) != null;
	}

	@Test
	public void globMatchesWholeMessageCaseInsensitive()
	{
		assertTrue(matches("*is now IDLE*", MatchType.GLOB, "Zezima is now idle!"));
		assertFalse(matches("*is now IDLE*", MatchType.GLOB, "Zezima is busy"));
		assertTrue(matches("you are idle", MatchType.GLOB, "You are idle"));
		assertFalse(matches("you are idle", MatchType.GLOB, "You are idle!"));
	}

	@Test
	public void globTreatsOnlyWildcardsAsSpecial()
	{
		assertTrue(matches("HP: ?0", MatchType.GLOB, "HP: 10"));
		assertFalse(matches("HP: ?0", MatchType.GLOB, "HP: 100"));
		assertTrue(matches("[Zezima] (1.5)*", MatchType.GLOB, "[Zezima] (1.5) left"));
		assertFalse(matches("(1.5)*", MatchType.GLOB, "1x5 left"));
	}

	@Test
	public void regexMatchesAnywhere()
	{
		assertTrue(matches("hp \\d+", MatchType.REGEX, "Your HP 12 is low"));
		assertFalse(matches("hp \\d+", MatchType.REGEX, "Your HP is low"));
	}

	@Test
	public void blankInvalidAndDisabledNeverMatch()
	{
		assertFalse(matches("", MatchType.REGEX, "Idle"));
		assertFalse(matches("  ", MatchType.GLOB, "Idle"));
		assertFalse(matches("(unclosed", MatchType.REGEX, "(unclosed"));
		assertNull(of(Customization.create("*").withEnabled(false)).find("Idle"));
	}

	@Test
	public void topmostMatchWins()
	{
		Customization color = Customization.create("*low*").withTextRgb(1);
		Customization ignore = Customization.create("*").withIgnore(true);
		Customizations customizations = of(color, ignore);
		assertEquals(color, customizations.find("Prayer is low"));
		assertFalse(customizations.isIgnored("Prayer is low"));
		assertTrue(customizations.isIgnored("Idle"));
	}

	@Test
	public void findsLaterDuplicates()
	{
		Customization idle = Customization.create("*idle*");
		assertEquals(Collections.singleton(2), Customizations.findDuplicates(Arrays.asList(
			idle, Customization.create("*low*"), Customization.create(" *IDLE* ").withIgnore(true))));
		assertEquals(new HashSet<>(Arrays.asList(1, 2)), Customizations.findDuplicates(Arrays.asList(idle, idle, idle)));
	}

	@Test
	public void ignoresFiltersThatAreNotDuplicates()
	{
		Customization idle = Customization.create("idle");
		Customization regex = idle.withMatchType(MatchType.REGEX);
		assertTrue(Customizations.findDuplicates(Arrays.asList(idle, regex)).isEmpty());
		assertTrue(Customizations.findDuplicates(Arrays.asList(idle.withEnabled(false), idle, idle.withEnabled(false))).isEmpty());
		assertTrue(Customizations.findDuplicates(Arrays.asList(idle.withPattern(""), idle.withPattern(" "))).isEmpty());
		assertTrue(Customizations.findDuplicates(Arrays.asList(regex.withPattern("("), regex.withPattern("("))).isEmpty());
		assertTrue(Customizations.findDuplicates(Arrays.asList(regex.withPattern("\\d"), regex.withPattern("\\D"))).isEmpty());
	}

	@Test
	public void survivesJsonRoundTrip()
	{
		List<Customization> saved = Arrays.asList(
			Customization.create("[a] \"b\"").withBackgroundRgb(new Color(1, 2, 3, 4).getRGB()),
			new Customization(false, "x|y", MatchType.REGEX, true, Color.RED.getRGB(), null));
		assertEquals(saved, Customizations.parse(GSON, GSON.toJson(saved)));
	}

	@Test
	public void toleratesBadJson()
	{
		assertTrue(Customizations.parse(GSON, null).isEmpty());
		assertTrue(Customizations.parse(GSON, "").isEmpty());
		assertTrue(Customizations.parse(GSON, "{nope").isEmpty());
		Customization partial = Customizations.parse(GSON, "[null, {\"enabled\": true}]").get(0);
		assertEquals("", partial.getPattern());
		assertNotNull(partial.getMatchType());
	}

	@Test
	public void convertsHighlightLines()
	{
		List<Customization> converted = Customizations.fromHighlight("*idle*\n\n *low hp* ", "WILDCARD", Color.WHITE, Color.RED);
		assertEquals(Arrays.asList(
			new Customization(true, "*idle*", MatchType.GLOB, false, Color.WHITE.getRGB(), Color.RED.getRGB()),
			new Customization(true, "*low hp*", MatchType.GLOB, false, Color.WHITE.getRGB(), Color.RED.getRGB())), converted);
		assertEquals(MatchType.REGEX, Customizations.fromHighlight("a|b", "REGEX", null, null).get(0).getMatchType());
		assertTrue(Customizations.fromHighlight("", "WILDCARD", Color.WHITE, Color.RED).isEmpty());
		assertTrue(Customizations.fromHighlight(null, null, null, null).isEmpty());
	}

	@Test
	public void convertsIgnoredLines()
	{
		List<Customization> converted = Customizations.fromIgnored("*idle*\n\n [Zezima] hi ");
		assertEquals(Arrays.asList(
			new Customization(true, "*idle*", MatchType.GLOB, true, null, null),
			new Customization(true, "[Zezima] hi", MatchType.GLOB, true, null, null)), converted);
		Customizations customizations = of(converted.toArray(new Customization[0]));
		assertTrue(customizations.isIgnored("You are now IDLE!"));
		assertTrue(customizations.isIgnored("[Zezima] hi"));
		assertFalse(customizations.isIgnored("[Zezima] hi there"));
		assertTrue(Customizations.fromIgnored("").isEmpty());
	}
}
