package com.notificationfeed;

import com.google.inject.Provides;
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

	/**
	 * Key of the setting that "Expire time" replaced, which was in seconds.
	 */
	private static final String LEGACY_DURATION = "duration";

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

	@Provides
	NotificationFeedConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(NotificationFeedConfig.class);
	}

	@Override
	protected void startUp()
	{
		migrateDuration();
		customizations.migrateLegacySettings();
		customizations.load();
		overlayManager.add(overlay);

		panel = new NotificationFeedPanel(config, history, panelRenderer, customizations, colorPickerManager);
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

		if (NotificationFeedConfig.CUSTOMIZATIONS.equals(event.getKey()))
		{
			customizations.load();
			feed.removeIf(customizations::isIgnored);
		}
		refreshPanel();
	}

	@Subscribe
	public void onProfileChanged(ProfileChanged event)
	{
		// The new profile may still have settings from an older version
		migrateDuration();
		customizations.migrateLegacySettings();
	}

	// Fired by RuneLite's Notifier for every enabled notification, whether or not the client is
	// focused, and by plugins such as Watchdog that post the event directly. May be on any thread.
	@Subscribe
	public void onNotificationFired(NotificationFired event)
	{
		String message = clean(event.getMessage());
		if (message.isEmpty() || customizations.isIgnored(message))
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
	 * Opens the side panel with a customization for the message.
	 */
	void customize(String message)
	{
		SwingUtilities.invokeLater(() ->
		{
			if (panel != null)
			{
				clientToolbar.openPanel(navigationButton);
				panel.customize(message);
			}
		});
	}

	private void migrateDuration()
	{
		if (configManager.getConfiguration(NotificationFeedConfig.GROUP, LEGACY_DURATION) == null)
		{
			return;
		}

		Integer seconds = configManager.getConfiguration(NotificationFeedConfig.GROUP, LEGACY_DURATION, Integer.class);
		if (seconds != null)
		{
			configManager.setConfiguration(NotificationFeedConfig.GROUP, NotificationFeedConfig.EXPIRE_TIME, toMinutes(seconds));
		}
		configManager.unsetConfiguration(NotificationFeedConfig.GROUP, LEGACY_DURATION);
	}

	/**
	 * Rounds up, so that only 0 becomes 0, which means notifications never expire.
	 */
	static int toMinutes(int seconds)
	{
		return (seconds + 59) / 60;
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

	static String clean(String message)
	{
		if (message == null)
		{
			return "";
		}
		return Text.removeTags(message).replaceAll("\\s+", " ").trim();
	}
}
