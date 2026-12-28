package com.notificationfeed;

import static org.junit.Assert.assertEquals;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;

public class FeedRendererTest
{
	private static FeedRenderer.Block layout(TimestampStyle timestampStyle, boolean separateTimestamp)
	{
		NotificationFeedConfig config = new NotificationFeedConfig()
		{
			@Override
			public TimestampStyle timestampStyle()
			{
				return timestampStyle;
			}
		};
		Graphics2D g = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
		FeedRenderer renderer = new FeedRenderer(config, new Customizations(null, null));
		return renderer.layout(Collections.singletonList(new FeedEntry("Idle", 0, 1)), g::getFontMetrics, 200, 0, 0,
			separateTimestamp).getBlocks().get(0);
	}

	@Test
	public void separateTimestampGetsItsOwnLine()
	{
		assertEquals(Collections.singletonList("Idle"), layout(TimestampStyle.RELATIVE, false).getLines());
		assertEquals(Arrays.asList("", "Idle"), layout(TimestampStyle.RELATIVE, true).getLines());
	}

	@Test
	public void noBlankLineWithoutTimestamp()
	{
		assertEquals(Collections.singletonList("Idle"), layout(TimestampStyle.NONE, true).getLines());
	}
}
