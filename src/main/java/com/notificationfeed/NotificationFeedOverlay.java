package com.notificationfeed;

import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.List;
import java.util.Objects;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.KeyCode;
import net.runelite.api.MenuAction;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.tooltip.Tooltip;
import net.runelite.client.ui.overlay.tooltip.TooltipManager;

class NotificationFeedOverlay extends Overlay
{
	private static final int DEFAULT_WIDTH = 225;
	private static final int MIN_WIDTH = 80;
	private static final String TARGET = "Notification feed";
	/**
	 * Width the tooltip text is wrapped to, measured in the feed font.
	 */
	private static final int TOOLTIP_WIDTH = 300;

	private final NotificationFeedPlugin plugin;
	private final Client client;
	private final NotificationFeed feed;
	private final NotificationFeedConfig config;
	private final FeedRenderer renderer;
	private final TooltipManager tooltipManager;
	/**
	 * Message of the notification the right-click menu applies to, or null if none is hovered.
	 */
	private String menuMessage;

	@Inject
	NotificationFeedOverlay(NotificationFeedPlugin plugin, Client client, NotificationFeed feed, NotificationFeedConfig config,
		FeedRenderer renderer, TooltipManager tooltipManager)
	{
		super(plugin);
		this.plugin = plugin;
		this.client = client;
		this.feed = feed;
		this.config = config;
		this.renderer = renderer;
		this.tooltipManager = tooltipManager;

		setPosition(OverlayPosition.TOP_LEFT);
		setResizable(true);
		setMinimumSize(MIN_WIDTH);
		rebuildMenu();
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		long now = System.currentTimeMillis();
		long durationMs = config.expireTime() * 60_000L;
		List<FeedEntry> entries = feed.snapshot(now, durationMs, config.maxEntries());

		int width = getPreferredSize() != null ? Math.max(getPreferredSize().width, MIN_WIDTH) : DEFAULT_WIDTH;

		if (entries.isEmpty())
		{
			updateMenu(null);
			// Holding Alt puts overlays in move mode; an overlay that renders nothing can't be grabbed
			if (!config.showWhenEmpty() && !client.isKeyPressed(KeyCode.KC_ALT))
			{
				return null;
			}
			return renderer.drawEmpty(g, width);
		}

		FeedRenderer.Layout layout = renderer.layout(entries, g::getFontMetrics, width, now, durationMs,
			config.separateTimestamp());
		renderer.draw(g, layout);

		Point mouse = mouseInOverlay();
		FeedRenderer.Block hovered = mouse != null ? layout.blockAt(mouse) : null;
		updateMenu(hovered);
		showTooltip(g.getFontMetrics(config.font().getFont()), hovered);
		return new Dimension(width, layout.getHeight());
	}

	/**
	 * @return the mouse position relative to the overlay, or null if hovering should have no effect
	 */
	private Point mouseInOverlay()
	{
		// Skip while a menu is open or the overlay is being moved with Alt
		if (client.isMenuOpen() || client.isKeyPressed(KeyCode.KC_ALT))
		{
			return null;
		}

		net.runelite.api.Point mouse = client.getMouseCanvasPosition();
		Rectangle bounds = getBounds();
		if (mouse == null || bounds == null)
		{
			return null;
		}
		return new Point(mouse.getX() - bounds.x, mouse.getY() - bounds.y);
	}

	private void updateMenu(FeedRenderer.Block hovered)
	{
		String message = hovered != null ? hovered.getMessage() : null;
		if (!Objects.equals(message, menuMessage))
		{
			menuMessage = message;
			rebuildMenu();
		}
	}

	private void rebuildMenu()
	{
		getMenuEntries().clear();
		if (menuMessage != null)
		{
			// Capture the message so the entry still applies to the clicked notification if the feed
			// changes while the menu is open
			String message = menuMessage;
			addMenuEntry(MenuAction.RUNELITE_OVERLAY, "Customize", TARGET, e -> plugin.customize(message));
		}
		addMenuEntry(MenuAction.RUNELITE_OVERLAY, "Clear", TARGET, e -> feed.clear());
		addMenuEntry(MenuAction.RUNELITE_OVERLAY_CONFIG, OverlayManager.OPTION_CONFIGURE, TARGET);
	}

	private void showTooltip(FontMetrics fm, FeedRenderer.Block hovered)
	{
		if (hovered == null || !hovered.isTruncated())
		{
			return;
		}

		List<String> lines = TextWrapper.wrap(hovered.getMessage(), fm, TOOLTIP_WIDTH, TOOLTIP_WIDTH);
		tooltipManager.add(new Tooltip(String.join("</br>", lines)));
	}
}
