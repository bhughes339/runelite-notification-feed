package com.notificationfeed;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import javax.annotation.Nullable;
import javax.inject.Inject;
import lombok.Value;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.components.BackgroundComponent;

/**
 * Lays out and draws feed entries using the user's appearance settings. Shared by the overlay and the side
 * panel, which each need their own instance because they draw on different threads.
 */
class FeedRenderer
{
	private static final int PADDING = 4;
	/**
	 * Vertical gap between entries: between boxes in card style, between text blocks in panel style.
	 */
	private static final int ENTRY_GAP = 2;
	private static final long FADE_MS = 1000;
	private static final String EMPTY_TEXT = "No notifications";
	private static final Font COUNT_FONT = FontManager.getRunescapeSmallFont();

	private final NotificationFeedConfig config;
	private final Customizations customizations;
	private final BackgroundComponent background = new BackgroundComponent();
	private CustomTimestampFormat customTimestampFormat = CustomTimestampFormat.compile(null);

	@Inject
	FeedRenderer(NotificationFeedConfig config, Customizations customizations)
	{
		this.config = config;
		this.customizations = customizations;
	}

	/**
	 * Positions the entries for drawing at the given width.
	 *
	 * @param chronological     entries to lay out, oldest first
	 * @param metrics           looks up the metrics of a font on the target surface
	 * @param durationMs        how long entries stay, for fading them out; 0 or less means forever
	 * @param separateTimestamp put timestamps on their own line above the message, with any duplicate
	 *                          count at the right end of that line
	 */
	Layout layout(List<FeedEntry> chronological, Function<Font, FontMetrics> metrics, int width, long now, long durationMs,
		boolean separateTimestamp)
	{
		List<FeedEntry> entries = new ArrayList<>(chronological);
		if (config.newestFirst())
		{
			Collections.reverse(entries);
		}

		FontMetrics fm = metrics.apply(config.font().getFont());
		FontMetrics timestampFm = metrics.apply(config.timestampFont().getFont());
		FontMetrics countFm = metrics.apply(COUNT_FONT);
		int textWidth = width - 2 * PADDING;
		boolean panel = config.style() == FeedStyle.PANEL;
		int y = panel ? PADDING : 0;

		TimestampStyle timestampStyle = config.timestampStyle();
		String customPattern = config.customTimestampFormat();
		if (!Objects.equals(customPattern, customTimestampFormat.getPattern()))
		{
			customTimestampFormat = CustomTimestampFormat.compile(customPattern);
		}
		int spaceWidth = fm.stringWidth(" ");
		List<Block> blocks = new ArrayList<>(entries.size());

		List<String> prefixes = new ArrayList<>(entries.size());
		int alignedPrefixWidth = 0;
		for (FeedEntry entry : entries)
		{
			String timestamp = timestampStyle.format(entry.getTimestamp(), now, customTimestampFormat);
			String prefix = timestamp != null ? timestamp : "";
			prefixes.add(prefix);
			if (!prefix.isEmpty())
			{
				alignedPrefixWidth = Math.max(alignedPrefixWidth, timestampFm.stringWidth(prefix) + spaceWidth);
			}
		}
		boolean align = config.alignMessages();

		for (int i = 0; i < entries.size(); i++)
		{
			FeedEntry entry = entries.get(i);
			String prefix = prefixes.get(i);
			int prefixWidth = separateTimestamp ? 0
				: align ? alignedPrefixWidth
				: prefix.isEmpty() ? 0 : timestampFm.stringWidth(prefix) + spaceWidth;

			String count = entry.getCount() > 1 ? "x" + entry.getCount() : "";
			boolean timestampRow = separateTimestamp && !prefix.isEmpty();
			// Space the count takes up after the message; none when it goes on the timestamp's row
			int countWidth = count.isEmpty() || timestampRow ? 0 : spaceWidth + countFm.stringWidth(count);

			List<String> lines;
			boolean truncated = false;
			if (config.wrapText())
			{
				lines = new ArrayList<>(TextWrapper.wrap(entry.getMessage(), fm, textWidth - prefixWidth, textWidth));
				// Push the count onto its own line if it doesn't fit after the last line of text
				int last = lines.size() - 1;
				int lineStart = last == 0 ? prefixWidth : 0;
				if (countWidth > 0 && lineStart + fm.stringWidth(lines.get(last)) + countWidth > textWidth)
				{
					lines.add("");
				}
			}
			else
			{
				String line = TextWrapper.truncate(entry.getMessage(), fm, textWidth - prefixWidth - countWidth);
				truncated = !line.equals(entry.getMessage());
				lines = Collections.singletonList(line);
			}

			if (timestampRow)
			{
				// The timestamp is drawn on the first line, so leave that one blank
				lines = new ArrayList<>(lines);
				lines.add(0, "");
			}

			int countX;
			if (timestampRow)
			{
				// Right-aligned, unless that would overlap a long timestamp
				countX = Math.max(textWidth - timestampFm.stringWidth(count), timestampFm.stringWidth(prefix) + spaceWidth);
			}
			else
			{
				int last = lines.size() - 1;
				String lastLine = lines.get(last);
				countX = (last == 0 ? prefixWidth : 0)
					+ (lastLine.isEmpty() ? 0 : fm.stringWidth(lastLine) + spaceWidth);
			}

			// The first line may hold the timestamp, the message or both, sharing a baseline
			int ascent = fm.getAscent();
			int belowBaseline = fm.getHeight() - ascent;
			if (!prefix.isEmpty())
			{
				boolean timestampOnly = lines.get(0).isEmpty();
				int timestampAscent = timestampFm.getAscent();
				int belowTimestamp = timestampFm.getHeight() - timestampAscent;
				ascent = timestampOnly ? timestampAscent : Math.max(ascent, timestampAscent);
				belowBaseline = timestampOnly ? belowTimestamp : Math.max(belowBaseline, belowTimestamp);
			}
			int firstLineHeight = ascent + belowBaseline;

			int textTop = panel ? y : y + PADDING;
			int[] baselines = new int[lines.size()];
			baselines[0] = textTop + ascent;
			for (int line = 1; line < baselines.length; line++)
			{
				baselines[line] = textTop + firstLineHeight + (line - 1) * fm.getHeight() + fm.getAscent();
			}

			int textHeight = firstLineHeight + (lines.size() - 1) * fm.getHeight();
			// Panel rows extend halfway into the gaps around them
			Rectangle bounds = panel
				? new Rectangle(0, y - ENTRY_GAP / 2, width, textHeight + ENTRY_GAP)
				: new Rectangle(0, y, width, textHeight + 2 * PADDING);
			y += (panel ? textHeight : bounds.height) + ENTRY_GAP;

			Customization customization = customizations.find(entry.getMessage());
			blocks.add(new Block(entry.getMessage(), truncated, bounds, prefix, prefixWidth, lines, baselines, count,
				timestampRow, countX, alpha(entry, now, durationMs),
				customization != null ? customization.textColorOr(config.textColor()) : config.textColor(),
				customization != null ? customization.backgroundColorOr(null) : null));
		}
		return new Layout(blocks, panel, width, y - ENTRY_GAP + (panel ? PADDING : 0));
	}

	void draw(Graphics2D g, Layout layout)
	{
		if (layout.panel)
		{
			drawBackground(g, 0, layout.width, layout.height, config.backgroundColor());
		}

		for (Block block : layout.blocks)
		{
			Rectangle bounds = block.bounds;
			withAlpha(g, block.alpha, () ->
			{
				if (!layout.panel)
				{
					drawBackground(g, bounds.y, bounds.width, bounds.height,
						block.backgroundColor != null ? block.backgroundColor : config.backgroundColor());
				}
				else if (block.backgroundColor != null)
				{
					// Fill the entry's row inside the panel border
					g.setColor(block.backgroundColor);
					g.fillRect(PADDING / 2, bounds.y, bounds.width - PADDING, bounds.height);
				}
				drawBlock(g, block);
			});
		}
	}

	/**
	 * Draws a placeholder for a feed without entries.
	 */
	Dimension drawEmpty(Graphics2D g, int width)
	{
		g.setFont(config.font().getFont());
		FontMetrics fm = g.getFontMetrics();
		int height = fm.getHeight() + 2 * PADDING;
		drawBackground(g, 0, width, height, config.backgroundColor());
		String text = TextWrapper.truncate(EMPTY_TEXT, fm, width - 2 * PADDING);
		drawText(g, text, PADDING, PADDING + fm.getAscent(), Color.GRAY);
		return new Dimension(width, height);
	}

	private float alpha(FeedEntry entry, long now, long durationMs)
	{
		if (!config.fadeOut() || durationMs <= 0)
		{
			return 1f;
		}
		long remaining = durationMs - (now - entry.getTimestamp());
		return Math.max(0f, Math.min(1f, remaining / (float) Math.min(FADE_MS, durationMs)));
	}

	private void drawBlock(Graphics2D g, Block block)
	{
		int x = PADDING;
		if (!block.prefix.isEmpty())
		{
			g.setFont(config.timestampFont().getFont());
			drawText(g, block.prefix, x, block.baselines[0], config.timestampColor());
		}

		g.setFont(config.font().getFont());
		for (int i = 0; i < block.lines.size(); i++)
		{
			int lineX = i == 0 ? x + block.prefixWidth : x;
			drawText(g, block.lines.get(i), lineX, block.baselines[i], block.textColor);
		}

		if (!block.count.isEmpty())
		{
			g.setFont(block.countOnTimestampRow ? config.timestampFont().getFont() : COUNT_FONT);
			int countBaseline = block.baselines[block.countOnTimestampRow ? 0 : block.baselines.length - 1];
			drawText(g, block.count, x + block.countX, countBaseline, config.timestampColor());
		}
	}

	private void drawBackground(Graphics2D g, int y, int width, int height, Color color)
	{
		background.setBackgroundColor(color);
		background.setRectangle(new Rectangle(0, y, width, height));
		background.render(g);
	}

	private static void drawText(Graphics2D g, String text, int x, int y, Color color)
	{
		g.setColor(Color.BLACK);
		g.drawString(text, x + 1, y + 1);
		g.setColor(color);
		g.drawString(text, x, y);
	}

	private static void withAlpha(Graphics2D g, float alpha, Runnable draw)
	{
		if (alpha >= 1f)
		{
			draw.run();
			return;
		}

		Composite original = g.getComposite();
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
		try
		{
			draw.run();
		}
		finally
		{
			g.setComposite(original);
		}
	}

	@Value
	static class Layout
	{
		List<Block> blocks;
		/**
		 * Whether all entries share one background instead of each having its own box.
		 */
		boolean panel;
		int width;
		int height;

		@Nullable
		Block blockAt(Point point)
		{
			for (Block block : blocks)
			{
				if (block.bounds.contains(point))
				{
					return block;
				}
			}
			return null;
		}
	}

	@Value
	static class Block
	{
		/**
		 * The full notification text, shown in a tooltip when truncated.
		 */
		String message;
		boolean truncated;
		/**
		 * Area the entry occupies, for drawing its background and finding the hovered entry.
		 */
		Rectangle bounds;
		String prefix;
		int prefixWidth;
		List<String> lines;
		/**
		 * Y position of the baseline of each line.
		 */
		int[] baselines;
		/**
		 * Duplicate count such as "x3"; empty if none.
		 */
		String count;
		/**
		 * Whether the count is drawn in the timestamp font on the timestamp's own row, instead of in a smaller
		 * font after the last line.
		 */
		boolean countOnTimestampRow;
		/**
		 * X offset of the count from the start of its row.
		 */
		int countX;
		float alpha;
		Color textColor;
		/**
		 * Customized background color, or null to use the normal background.
		 */
		Color backgroundColor;
	}
}
