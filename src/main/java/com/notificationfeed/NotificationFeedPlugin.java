package com.notificationfeed;

import com.google.common.base.Splitter;
import com.google.inject.Provides;
import java.util.Collections;
import java.util.List;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.NotificationFired;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.components.colorpicker.ColorPickerManager;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.Text;
import net.runelite.client.util.WildcardMatcher;

@Slf4j
@PluginDescriptor(
	name = "Notification Feed",
	description = "Shows a live, movable feed of RuneLite notifications inside the game window",
	tags = {"notification", "notifications", "feed", "log", "history", "overlay", "toast", "alert"}
)
public class NotificationFeedPlugin extends Plugin
{
	/**
	 * Number of entries kept for the side panel.
	 */
	static final int HISTORY_SIZE = 50;

	private static final Splitter LINE_SPLITTER = Splitter.on('\n').trimResults().omitEmptyStrings();

	@Inject
	private NotificationFeedConfig config;

	@Inject
	private ConfigManager configManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private NotificationFeedOverlay overlay;

	@Inject
	private NotificationFeed feed;

	@Inject
	private Customizations customizations;

	@Inject
	private FeedRenderer panelRenderer;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private ColorPickerManager colorPickerManager;

	/**
	 * Copy of the feed for the side panel, where entries stay after they expire from the overlay.
	 */
	private final NotificationFeed history = new NotificationFeed();

	private NotificationFeedPanel panel;
	private NavigationButton navigationButton;

	private volatile List<String> ignoredPatterns = Collections.emptyList();

	@Provides
	NotificationFeedConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(NotificationFeedConfig.class);
	}

	@Override
	protected void startUp()
	{
		loadIgnoredPatterns();
		customizations.migrateHighlights();
		customizations.load();
		overlayManager.add(overlay);

		panel = new NotificationFeedPanel(this, config, history, panelRenderer, customizations, colorPickerManager);
		navigationButton = NavigationButton.builder()
			.tooltip("Notification Feed")
			.icon(ImageUtil.loadImageResource(NotificationFeedPlugin.class, "panel_icon.png"))
			.priority(10)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navigationButton);
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		clientToolbar.removeNavigation(navigationButton);
		navigationButton = null;
		panel.onDeactivate();
		panel = null;
		feed.clear();
		history.clear();
		customizations.clear();
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!NotificationFeedConfig.GROUP.equals(event.getGroup()))
		{
			return;
		}

		if (NotificationFeedConfig.IGNORED_NOTIFICATIONS.equals(event.getKey()))
		{
			loadIgnoredPatterns();
			feed.removeIf(this::isIgnored);
		}
		else if (NotificationFeedConfig.CUSTOMIZATIONS.equals(event.getKey()))
		{
			customizations.load();
			feed.removeIf(this::isIgnored);
		}
		refreshPanel();
	}

	@Subscribe
	public void onProfileChanged(ProfileChanged event)
	{
		// The new profile may not have been used since highlights were replaced
		customizations.migrateHighlights();
	}

	// Fired by RuneLite's Notifier for every enabled notification, whether or not the client is
	// focused, and by plugins such as Watchdog that post the event directly. May be on any thread.
	@Subscribe
	public void onNotificationFired(NotificationFired event)
	{
		String message = clean(event.getMessage());
		if (message.isEmpty() || isIgnored(message))
		{
			return;
		}

		log.debug("Notification: {}", message);
		long now = System.currentTimeMillis();
		boolean collapse = config.collapseDuplicates();
		long collapseWindowMs = config.collapseWindow() * 60_000L;
		feed.add(message, now, collapse, collapseWindowMs, config.maxEntries());
		history.add(message, now, collapse, collapseWindowMs, HISTORY_SIZE);
		refreshPanel();
	}

	/**
	 * Adds the message to the ignore list, which also removes it from the feed.
	 */
	void ignore(String message)
	{
		if (!isIgnored(message))
		{
			configManager.setConfiguration(NotificationFeedConfig.GROUP, NotificationFeedConfig.IGNORED_NOTIFICATIONS,
				appendLine(config.ignoredNotifications(), message));
		}
	}

	private void refreshPanel()
	{
		SwingUtilities.invokeLater(() ->
		{
			if (panel != null)
			{
				panel.refresh();
			}
		});
	}

	static String appendLine(String text, String line)
	{
		return text.isEmpty() || text.endsWith("\n") ? text + line : text + "\n" + line;
	}

	static String clean(String message)
	{
		if (message == null)
		{
			return "";
		}
		return Text.removeTags(message).replaceAll("\\s+", " ").trim();
	}

	boolean isIgnored(String message)
	{
		for (String pattern : ignoredPatterns)
		{
			if (WildcardMatcher.matches(pattern, message))
			{
				return true;
			}
		}
		return customizations.isIgnored(message);
	}

	private void loadIgnoredPatterns()
	{
		ignoredPatterns = LINE_SPLITTER.splitToList(config.ignoredNotifications());
	}
}
