package com.notificationfeed;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.FontType;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;
import net.runelite.client.ui.overlay.components.ComponentConstants;

@ConfigGroup(NotificationFeedConfig.GROUP)
public interface NotificationFeedConfig extends Config
{
	String GROUP = "notificationfeed";
	String IGNORED_NOTIFICATIONS = "ignoredNotifications";

	@ConfigSection(
		name = "Feed",
		description = "Which notifications are shown and for how long",
		position = 0
	)
	String feedSection = "feed";

	@ConfigSection(
		name = "Appearance",
		description = "How the feed looks",
		position = 1
	)
	String appearanceSection = "appearance";

	@ConfigSection(
		name = "Highlight 1",
		description = "Change the colors of notifications matching a pattern",
		position = 2,
		closedByDefault = true
	)
	String highlight1Section = "highlight1";

	@ConfigSection(
		name = "Highlight 2",
		description = "Change the colors of notifications matching a pattern",
		position = 3,
		closedByDefault = true
	)
	String highlight2Section = "highlight2";

	@ConfigSection(
		name = "Highlight 3",
		description = "Change the colors of notifications matching a pattern",
		position = 4,
		closedByDefault = true
	)
	String highlight3Section = "highlight3";

	// Feed

	@Range(min = 1, max = 50)
	@ConfigItem(
		keyName = "maxEntries",
		name = "Max notifications",
		description = "Maximum number of notifications shown at once. Older ones are removed first.",
		position = 0,
		section = feedSection
	)
	default int maxEntries()
	{
		return 5;
	}

	@Units(Units.SECONDS)
	@Range(min = 0, max = 3600)
	@ConfigItem(
		keyName = "duration",
		name = "Display duration",
		description = "How long each notification stays in the feed. 0 keeps notifications until they are pushed out or cleared.",
		position = 1,
		section = feedSection
	)
	default int duration()
	{
		return 15;
	}

	@ConfigItem(
		keyName = "fadeOut",
		name = "Fade out",
		description = "Fade notifications out during their last second instead of removing them abruptly",
		position = 2,
		section = feedSection
	)
	default boolean fadeOut()
	{
		return true;
	}

	@ConfigItem(
		keyName = "newestFirst",
		name = "Newest on top",
		description = "Show the newest notification at the top of the feed instead of the bottom",
		position = 3,
		section = feedSection
	)
	default boolean newestFirst()
	{
		return true;
	}

	@ConfigItem(
		keyName = "collapseDuplicates",
		name = "Collapse duplicates",
		description = "Merge a notification with the previous one if the text is identical, showing a count instead",
		position = 4,
		section = feedSection
	)
	default boolean collapseDuplicates()
	{
		return true;
	}

	@Units(Units.MINUTES)
	@Range(min = 0, max = 1440)
	@ConfigItem(
		keyName = "collapseWindow",
		name = "Duplicate time limit",
		description = "When collapsing duplicates, a repeat that arrives at least this many minutes after the"
			+ " previous one starts a new line instead. 0 always collapses.",
		position = 5,
		section = feedSection
	)
	default int collapseWindow()
	{
		return 0;
	}

	@ConfigItem(
		keyName = "showWhenEmpty",
		name = "Show when empty",
		description = "Keep the feed visible with a placeholder when there are no notifications."
			+ " The placeholder is always shown while holding Alt so the feed can be moved.",
		position = 6,
		section = feedSection
	)
	default boolean showWhenEmpty()
	{
		return false;
	}

	@ConfigItem(
		keyName = IGNORED_NOTIFICATIONS,
		name = "Ignored notifications",
		description = "Notifications matching any of these lines are not shown. One per line; supports * wildcards"
			+ " and is case-insensitive. e.g. *is now idle*. To add a recent notification, right-click it in"
			+ " the Notification Feed side panel.",
		position = 7,
		section = feedSection
	)
	default String ignoredNotifications()
	{
		return "";
	}

	// Appearance

	@ConfigItem(
		keyName = "style",
		name = "Style",
		description = "Show each notification in its own box, or all of them in one panel",
		position = 0,
		section = appearanceSection
	)
	default FeedStyle style()
	{
		return FeedStyle.CARDS;
	}

	@ConfigItem(
		keyName = "timestampStyle",
		name = "Timestamp",
		description = "Show when each notification was received",
		position = 1,
		section = appearanceSection
	)
	default TimestampStyle timestampStyle()
	{
		return TimestampStyle.TIME_24H;
	}

	@ConfigItem(
		keyName = "customTimestampFormat",
		name = "Custom timestamp",
		description = "Format used when Timestamp is set to Custom, e.g. HH:mm:ss."
			+ " See \"Custom timestamp format\" in the plugin's README for the full syntax.",
		position = 2,
		section = appearanceSection
	)
	default String customTimestampFormat()
	{
		return "HH:mm:ss";
	}

	@ConfigItem(
		keyName = "separateTimestamp",
		name = "Time on separate line",
		description = "Show the time on its own line above the message. The side panel always does this.",
		position = 3,
		section = appearanceSection
	)
	default boolean separateTimestamp()
	{
		return false;
	}

	@ConfigItem(
		keyName = "alignMessages",
		name = "Align messages",
		description = "Pad timestamps to the width of the longest one so all messages start at the same position."
			+ " Has no effect when the time is on a separate line.",
		position = 4,
		section = appearanceSection
	)
	default boolean alignMessages()
	{
		return false;
	}

	@ConfigItem(
		keyName = "wrapText",
		name = "Wrap long text",
		description = "Wrap long notifications onto multiple lines instead of cutting them off."
			+ " Resize the feed by Alt-dragging its edge.",
		position = 5,
		section = appearanceSection
	)
	default boolean wrapText()
	{
		return true;
	}

	@ConfigItem(
		keyName = "font",
		name = "Font",
		description = "Font used for notification text",
		position = 6,
		section = appearanceSection
	)
	default FontType font()
	{
		return FontType.REGULAR;
	}

	@ConfigItem(
		keyName = "textColor",
		name = "Text color",
		description = "Color of notification text",
		position = 7,
		section = appearanceSection
	)
	default Color textColor()
	{
		return Color.WHITE;
	}

	@ConfigItem(
		keyName = "timestampColor",
		name = "Timestamp color",
		description = "Color of timestamps and duplicate counts",
		position = 8,
		section = appearanceSection
	)
	default Color timestampColor()
	{
		return new Color(0xFF, 0x98, 0x1F);
	}

	@Alpha
	@ConfigItem(
		keyName = "backgroundColor",
		name = "Background color",
		description = "Background color of the feed",
		position = 9,
		section = appearanceSection
	)
	default Color backgroundColor()
	{
		return ComponentConstants.STANDARD_BACKGROUND_COLOR;
	}

	// Highlight 1

	@ConfigItem(
		keyName = "highlight1Pattern",
		name = "Pattern",
		description = "Notifications matching any of these lines use the colors below. One per line;"
			+ " case-insensitive. If several highlights match, the lowest-numbered one is used.",
		position = 0,
		section = highlight1Section
	)
	default String highlight1Pattern()
	{
		return "";
	}

	@ConfigItem(
		keyName = "highlight1MatchType",
		name = "Match type",
		description = "Wildcard: * matches anything and the pattern must match the whole notification, e.g. *is now idle*."
			+ " Regex: a Java regular expression that can match anywhere in the notification.",
		position = 1,
		section = highlight1Section
	)
	default HighlightMatchType highlight1MatchType()
	{
		return HighlightMatchType.WILDCARD;
	}

	@ConfigItem(
		keyName = "highlight1TextColor",
		name = "Text color",
		description = "Color of the text of matching notifications",
		position = 2,
		section = highlight1Section
	)
	default Color highlight1TextColor()
	{
		return Color.WHITE;
	}

	@Alpha
	@ConfigItem(
		keyName = "highlight1BackgroundColor",
		name = "Background color",
		description = "Background color of matching notifications",
		position = 3,
		section = highlight1Section
	)
	default Color highlight1BackgroundColor()
	{
		return new Color(0x80, 0x1E, 0x1E, 0x9C);
	}

	// Highlight 2

	@ConfigItem(
		keyName = "highlight2Pattern",
		name = "Pattern",
		description = "Notifications matching any of these lines use the colors below. One per line;"
			+ " case-insensitive. If several highlights match, the lowest-numbered one is used.",
		position = 0,
		section = highlight2Section
	)
	default String highlight2Pattern()
	{
		return "";
	}

	@ConfigItem(
		keyName = "highlight2MatchType",
		name = "Match type",
		description = "Wildcard: * matches anything and the pattern must match the whole notification, e.g. *is now idle*."
			+ " Regex: a Java regular expression that can match anywhere in the notification.",
		position = 1,
		section = highlight2Section
	)
	default HighlightMatchType highlight2MatchType()
	{
		return HighlightMatchType.WILDCARD;
	}

	@ConfigItem(
		keyName = "highlight2TextColor",
		name = "Text color",
		description = "Color of the text of matching notifications",
		position = 2,
		section = highlight2Section
	)
	default Color highlight2TextColor()
	{
		return Color.WHITE;
	}

	@Alpha
	@ConfigItem(
		keyName = "highlight2BackgroundColor",
		name = "Background color",
		description = "Background color of matching notifications",
		position = 3,
		section = highlight2Section
	)
	default Color highlight2BackgroundColor()
	{
		return new Color(0x1E, 0x64, 0x1E, 0x9C);
	}

	// Highlight 3

	@ConfigItem(
		keyName = "highlight3Pattern",
		name = "Pattern",
		description = "Notifications matching any of these lines use the colors below. One per line;"
			+ " case-insensitive. If several highlights match, the lowest-numbered one is used.",
		position = 0,
		section = highlight3Section
	)
	default String highlight3Pattern()
	{
		return "";
	}

	@ConfigItem(
		keyName = "highlight3MatchType",
		name = "Match type",
		description = "Wildcard: * matches anything and the pattern must match the whole notification, e.g. *is now idle*."
			+ " Regex: a Java regular expression that can match anywhere in the notification.",
		position = 1,
		section = highlight3Section
	)
	default HighlightMatchType highlight3MatchType()
	{
		return HighlightMatchType.WILDCARD;
	}

	@ConfigItem(
		keyName = "highlight3TextColor",
		name = "Text color",
		description = "Color of the text of matching notifications",
		position = 2,
		section = highlight3Section
	)
	default Color highlight3TextColor()
	{
		return Color.WHITE;
	}

	@Alpha
	@ConfigItem(
		keyName = "highlight3BackgroundColor",
		name = "Background color",
		description = "Background color of matching notifications",
		position = 3,
		section = highlight3Section
	)
	default Color highlight3BackgroundColor()
	{
		return new Color(0x1E, 0x3C, 0x80, 0x9C);
	}
}
