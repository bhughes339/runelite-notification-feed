package com.notificationfeed;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class IgnoreTest
{
	@Test
	public void appendsMessageOnItsOwnLine()
	{
		assertEquals("new", NotificationFeedPlugin.appendLine("", "new"));
		assertEquals("*idle*\nnew", NotificationFeedPlugin.appendLine("*idle*", "new"));
		assertEquals("*idle*\nnew", NotificationFeedPlugin.appendLine("*idle*\n", "new"));
	}

	@Test
	public void removesAllMatchingEntries()
	{
		NotificationFeed feed = new NotificationFeed();
		feed.add("a", 1, false, 0, 10);
		feed.add("b", 2, false, 0, 10);
		feed.add("a", 3, false, 0, 10);
		feed.removeIf("a"::equals);
		assertEquals(1, feed.snapshot(4, 0, 10).size());
		assertEquals("b", feed.snapshot(4, 0, 10).get(0).getMessage());
	}
}
