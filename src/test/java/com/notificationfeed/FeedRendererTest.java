package com.notificationfeed;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Collections;
import net.runelite.client.config.FontType;
import org.junit.Test;

public class FeedRendererTest
{
	private static FeedRenderer.Block layout(TimestampStyle timestampStyle, boolean separateTimestamp)
	{
		return layout(timestampStyle, separateTimestamp, FontType.REGULAR);
	}

	private static FeedRenderer.Block layout(TimestampStyle timestampStyle, boolean separateTimestamp, FontType timestampFont)
	{
		return layout(timestampStyle, separateTimestamp, timestampFont, 1, 200);
	}

	private static FeedRenderer.Block layout(TimestampStyle timestampStyle, boolean separateTimestamp, FontType timestampFont,
		int count, int width)
	{
		NotificationFeedConfig config = new NotificationFeedConfig()
		{
			@Override
			public TimestampStyle timestampStyle()
			{
				return timestampStyle;
			}

			@Override
			public FontType timestampFont()
			{
				return timestampFont;
			}
		};
		Graphics2D g = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
		FeedRenderer renderer = new FeedRenderer(config, new Customizations(null, null));
		return renderer.layout(Collections.singletonList(new FeedEntry("Idle", 0, count)), g::getFontMetrics, width, 0, 0,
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

	@Test
	public void countIsRightAlignedOnTimestampRow()
	{
		FontType large = FontType.REGULAR.withSize(32);
		FeedRenderer.Block narrow = layout(TimestampStyle.TIME_24H, true, large, 3, 200);
		FeedRenderer.Block wide = layout(TimestampStyle.TIME_24H, true, large, 3, 300);
		assertTrue(narrow.isCountOnTimestampRow());
		assertEquals(Arrays.asList("", "Idle"), narrow.getLines());
		assertEquals(100, wide.getCountX() - narrow.getCountX());
		// A wider count starts further left, so that it ends at the same place
		assertTrue(layout(TimestampStyle.TIME_24H, true, large, 333, 300).getCountX() < wide.getCountX());
	}

	@Test
	public void countFollowsMessageWithoutTimestampRow()
	{
		for (FeedRenderer.Block block : Arrays.asList(
			layout(TimestampStyle.TIME_24H, false, FontType.REGULAR, 3, 200),
			layout(TimestampStyle.NONE, true, FontType.REGULAR, 3, 200)))
		{
			assertFalse(block.isCountOnTimestampRow());
			assertEquals(Collections.singletonList("Idle"), block.getLines());
		}
	}

	@Test
	public void largeTimestampFontMakesRoomForItself()
	{
		FontType large = FontType.REGULAR.withSize(32);
		for (boolean separate : new boolean[]{false, true})
		{
			FeedRenderer.Block normal = layout(TimestampStyle.RELATIVE, separate);
			FeedRenderer.Block enlarged = layout(TimestampStyle.RELATIVE, separate, large);
			int last = normal.getBaselines().length - 1;
			int growth = enlarged.getBounds().height - normal.getBounds().height;
			assertTrue(growth > 0);
			assertTrue(enlarged.getBaselines()[0] > normal.getBaselines()[0]);
			// Text on the last line stays inside the box
			assertTrue(enlarged.getBaselines()[last] <= normal.getBaselines()[last] + growth);
		}
		assertTrue(layout(TimestampStyle.RELATIVE, false, large).getPrefixWidth()
			> layout(TimestampStyle.RELATIVE, false).getPrefixWidth());
	}

	@Test
	public void timestampFontDoesNotAffectEntriesWithoutTimestamp()
	{
		assertEquals(layout(TimestampStyle.NONE, false).getBounds(),
			layout(TimestampStyle.NONE, false, FontType.REGULAR.withSize(32)).getBounds());
	}
}
