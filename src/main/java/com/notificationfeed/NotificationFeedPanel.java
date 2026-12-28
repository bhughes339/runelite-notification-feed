package com.notificationfeed;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

/**
 * Side panel with a longer-lasting copy of the feed and an editor for the ignore list. Must only be
 * used on the Swing thread.
 */
class NotificationFeedPanel extends PluginPanel
{
	private static final int GAP = 6;
	private static final int IGNORED_HEIGHT = 180;
	private static final int UPDATE_INTERVAL_MS = 1000;

	private final NotificationFeedPlugin plugin;
	private final NotificationFeedConfig config;
	private final NotificationFeed history;

	private final FeedView feedView;
	private final JScrollPane feedScroll;
	private final JTextArea ignoredText = new JTextArea();
	/**
	 * Keeps relative timestamps current while the panel is open.
	 */
	private final Timer updateTimer;
	/**
	 * The ignore list as last loaded or saved, used to tell whether the text box has unsaved edits.
	 */
	private String savedIgnored = "";
	private boolean active;

	NotificationFeedPanel(NotificationFeedPlugin plugin, NotificationFeedConfig config, NotificationFeed history,
		FeedRenderer renderer)
	{
		super(false);
		this.plugin = plugin;
		this.config = config;
		this.history = history;

		setLayout(new BorderLayout(0, 2 * GAP));
		setBorder(new EmptyBorder(BORDER_OFFSET, BORDER_OFFSET, BORDER_OFFSET, BORDER_OFFSET));
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		feedView = new FeedView(renderer, this::ignore);
		feedScroll = scroll(feedView);
		add(section("Recent notifications", "Right-click a notification to ignore it", feedScroll), BorderLayout.CENTER);

		ignoredText.setLineWrap(true);
		ignoredText.setWrapStyleWord(true);
		ignoredText.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		ignoredText.setBorder(new EmptyBorder(5, 5, 5, 5));
		ignoredText.addFocusListener(new FocusAdapter()
		{
			@Override
			public void focusLost(FocusEvent e)
			{
				saveIgnored();
			}
		});
		JPanel ignored = section("Ignored notifications", "One per line; supports * wildcards and is case-insensitive",
			scroll(ignoredText));
		ignored.setPreferredSize(new Dimension(0, IGNORED_HEIGHT));
		add(ignored, BorderLayout.SOUTH);

		updateTimer = new Timer(UPDATE_INTERVAL_MS, e -> feedView.update());
	}

	@Override
	public void onActivate()
	{
		active = true;
		updateTimer.start();
		refresh();
	}

	@Override
	public void onDeactivate()
	{
		saveIgnored();
		active = false;
		updateTimer.stop();
	}

	/**
	 * Updates the panel from the notification history and config. Does nothing while the panel is closed.
	 */
	void refresh()
	{
		if (!active)
		{
			return;
		}

		String ignored = config.ignoredNotifications();
		if (!ignored.equals(savedIgnored))
		{
			savedIgnored = ignored;
			ignoredText.setText(ignored);
		}

		List<FeedEntry> entries = history.snapshot(System.currentTimeMillis(), 0, NotificationFeedPlugin.HISTORY_SIZE);
		entries.removeIf(entry -> plugin.isIgnored(entry.getMessage()));

		// Follow new notifications if they are added at the bottom and the user hasn't scrolled up
		JScrollBar scrollBar = feedScroll.getVerticalScrollBar();
		boolean follow = !config.newestFirst()
			&& scrollBar.getValue() + scrollBar.getVisibleAmount() >= scrollBar.getMaximum();
		feedView.setEntries(entries);
		if (follow)
		{
			SwingUtilities.invokeLater(() ->
			{
				feedScroll.validate();
				scrollBar.setValue(scrollBar.getMaximum());
			});
		}
	}

	private void saveIgnored()
	{
		String text = ignoredText.getText();
		if (!text.equals(savedIgnored))
		{
			savedIgnored = text;
			plugin.setIgnoredNotifications(text);
		}
	}

	private void ignore(String message)
	{
		// Keep any edits still being typed in the text box
		saveIgnored();
		plugin.ignore(message);
	}

	private static JPanel section(String title, String tooltip, JScrollPane content)
	{
		JLabel label = new JLabel(title);
		label.setFont(FontManager.getRunescapeBoldFont());
		label.setForeground(ColorScheme.BRAND_ORANGE);
		label.setToolTipText(tooltip);

		JPanel section = new JPanel(new BorderLayout(0, GAP));
		section.setBackground(ColorScheme.DARK_GRAY_COLOR);
		section.add(label, BorderLayout.NORTH);
		section.add(content, BorderLayout.CENTER);
		return section;
	}

	private static JScrollPane scroll(JComponent content)
	{
		JScrollPane scrollPane = new JScrollPane(content);
		scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		scrollPane.getVerticalScrollBar().setUnitIncrement(16);
		scrollPane.setBorder(null);
		return scrollPane;
	}
}
