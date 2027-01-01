package com.notificationfeed;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class ExpireTimeTest
{
	@Test
	public void convertsSecondsToMinutesRoundingUp()
	{
		assertEquals(0, NotificationFeedPlugin.toMinutes(0));
		assertEquals(1, NotificationFeedPlugin.toMinutes(1));
		assertEquals(1, NotificationFeedPlugin.toMinutes(60));
		assertEquals(2, NotificationFeedPlugin.toMinutes(61));
		assertEquals(60, NotificationFeedPlugin.toMinutes(3600));
	}
}
