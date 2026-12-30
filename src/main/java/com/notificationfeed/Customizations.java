package com.notificationfeed;

import com.google.common.base.Splitter;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;

/**
 * Loads, saves and matches the user's customizations. Patterns are compiled once when the config changes
 * so the overlay only has to run the precompiled matchers each frame.
 */
@Slf4j
@Singleton
public class Customizations
{
	private static final Splitter LINE_SPLITTER = Splitter.on('\n').trimResults().omitEmptyStrings();
	private static final int LEGACY_HIGHLIGHTS = 3;
	private static final String LEGACY_IGNORED = "ignoredNotifications";

	private final ConfigManager configManager;
	private final Gson gson;

	private volatile List<Customization> all = Collections.emptyList();
	private volatile List<Rule> rules = Collections.emptyList();

	@Inject
	Customizations(ConfigManager configManager, Gson gson)
	{
		this.configManager = configManager;
		this.gson = gson;
	}

	public void load()
	{
		apply(parse(gson, configManager.getConfiguration(NotificationFeedConfig.GROUP, NotificationFeedConfig.CUSTOMIZATIONS)));
	}

	public void save(List<Customization> customizations)
	{
		configManager.setConfiguration(NotificationFeedConfig.GROUP, NotificationFeedConfig.CUSTOMIZATIONS,
			gson.toJson(customizations));
	}

	/**
	 * @return all customizations in order, including disabled ones
	 */
	public List<Customization> getAll()
	{
		return all;
	}

	void apply(List<Customization> customizations)
	{
		List<Rule> compiled = new ArrayList<>();
		for (Customization customization : customizations)
		{
			Pattern pattern = customization.isEnabled() ? compile(customization.getPattern(), customization.getMatchType()) : null;
			if (pattern != null)
			{
				compiled.add(new Rule(customization, pattern));
			}
			else
			{
				log.debug("Skipping disabled, blank or invalid customization: {}", customization);
			}
		}
		all = Collections.unmodifiableList(customizations);
		rules = compiled;
	}

	public void clear()
	{
		apply(Collections.emptyList());
	}

	/**
	 * @return the first enabled customization matching the message, or null if none match
	 */
	@Nullable
	public Customization find(String message)
	{
		for (Rule rule : rules)
		{
			// Globs match the whole message; regexes match anywhere unless anchored
			boolean matched = rule.customization.getMatchType() == MatchType.REGEX
				? rule.pattern.matcher(message).find()
				: rule.pattern.matcher(message).matches();
			if (matched)
			{
				return rule.customization;
			}
		}
		return null;
	}

	public boolean isIgnored(String message)
	{
		Customization customization = find(message);
		return customization != null && customization.isIgnore();
	}

	/**
	 * Finds customizations that can never apply because an earlier one has the same filter. Disabled
	 * customizations and those with a blank or invalid filter are skipped, since they don't match anything.
	 *
	 * @return the indexes of the later customizations
	 */
	static Set<Integer> findDuplicates(List<Customization> customizations)
	{
		Set<Integer> duplicates = new HashSet<>();
		Set<String> seen = new HashSet<>();
		for (int i = 0; i < customizations.size(); i++)
		{
			Customization customization = customizations.get(i);
			String pattern = customization.getPattern();
			MatchType matchType = customization.getMatchType();
			if (!customization.isEnabled() || compile(pattern, matchType) == null)
			{
				continue;
			}

			// Case is significant in a regex even though matching ignores it, e.g. \d and \D
			String filter = matchType == MatchType.REGEX ? pattern : pattern.trim().toLowerCase(Locale.ROOT);
			if (!seen.add(matchType.name() + ':' + filter))
			{
				duplicates.add(i);
			}
		}
		return duplicates;
	}

	/**
	 * @return the compiled pattern, or null if it is blank or an invalid regex
	 */
	@Nullable
	static Pattern compile(String pattern, MatchType matchType)
	{
		if (pattern.trim().isEmpty())
		{
			return null;
		}

		try
		{
			return Pattern.compile(matchType == MatchType.REGEX ? pattern : globToRegex(pattern.trim()),
				Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
		}
		catch (PatternSyntaxException e)
		{
			return null;
		}
	}

	/**
	 * Converts a glob to a regex, where * matches anything and ? matches one character. Brackets are
	 * literal because notifications often contain them, e.g. "[Zezima] ...".
	 */
	private static String globToRegex(String glob)
	{
		StringBuilder sb = new StringBuilder();
		for (char c : glob.toCharArray())
		{
			if (c == '*')
			{
				sb.append(".*");
			}
			else if (c == '?')
			{
				sb.append('.');
			}
			else
			{
				sb.append(Pattern.quote(String.valueOf(c)));
			}
		}
		return sb.toString();
	}

	static List<Customization> parse(Gson gson, @Nullable String json)
	{
		List<Customization> parsed = new ArrayList<>();
		Customization[] saved = null;
		try
		{
			saved = json != null ? gson.fromJson(json, Customization[].class) : null;
		}
		catch (JsonSyntaxException e)
		{
			log.warn("Unable to read saved customizations", e);
		}

		if (saved != null)
		{
			for (Customization customization : saved)
			{
				if (customization != null)
				{
					// Fields missing from the JSON are null
					parsed.add(customization
						.withPattern(customization.getPattern() != null ? customization.getPattern() : "")
						.withMatchType(customization.getMatchType() != null ? customization.getMatchType() : MatchType.GLOB));
				}
			}
		}
		return parsed;
	}

	/**
	 * Converts the settings that customizations replaced and removes the old settings.
	 */
	public void migrateLegacySettings()
	{
		migrateHighlights();
		migrateIgnored();
	}

	/**
	 * Converts the "Ignored notifications" setting of version 1.0.2 and earlier.
	 */
	private void migrateIgnored()
	{
		String patterns = configManager.getConfiguration(NotificationFeedConfig.GROUP, LEGACY_IGNORED);
		if (patterns == null)
		{
			return;
		}

		List<Customization> migrated = fromIgnored(patterns);
		if (!migrated.isEmpty())
		{
			// The setting took priority over customizations, so these go first
			migrated.addAll(parse(gson,
				configManager.getConfiguration(NotificationFeedConfig.GROUP, NotificationFeedConfig.CUSTOMIZATIONS)));
			save(migrated);
		}
		configManager.unsetConfiguration(NotificationFeedConfig.GROUP, LEGACY_IGNORED);
	}

	static List<Customization> fromIgnored(String patterns)
	{
		List<Customization> converted = new ArrayList<>();
		for (String pattern : LINE_SPLITTER.split(patterns))
		{
			converted.add(Customization.create(pattern).withIgnore(true));
		}
		return converted;
	}

	/**
	 * Converts the "Highlight 1-3" settings of version 1.0.1.
	 */
	private void migrateHighlights()
	{
		List<Customization> migrated = new ArrayList<>();
		for (int i = 1; i <= LEGACY_HIGHLIGHTS; i++)
		{
			String prefix = "highlight" + i;
			migrated.addAll(fromHighlight(
				configManager.getConfiguration(NotificationFeedConfig.GROUP, prefix + "Pattern"),
				configManager.getConfiguration(NotificationFeedConfig.GROUP, prefix + "MatchType"),
				configManager.getConfiguration(NotificationFeedConfig.GROUP, prefix + "TextColor", Color.class),
				configManager.getConfiguration(NotificationFeedConfig.GROUP, prefix + "BackgroundColor", Color.class)));
		}

		if (!migrated.isEmpty())
		{
			List<Customization> combined = parse(gson,
				configManager.getConfiguration(NotificationFeedConfig.GROUP, NotificationFeedConfig.CUSTOMIZATIONS));
			combined.addAll(migrated);
			save(combined);
		}

		for (int i = 1; i <= LEGACY_HIGHLIGHTS; i++)
		{
			for (String suffix : new String[]{"Pattern", "MatchType", "TextColor", "BackgroundColor"})
			{
				String key = "highlight" + i + suffix;
				if (configManager.getConfiguration(NotificationFeedConfig.GROUP, key) != null)
				{
					configManager.unsetConfiguration(NotificationFeedConfig.GROUP, key);
				}
			}
		}
	}

	/**
	 * Highlights could have several patterns, one per line. Each becomes its own customization.
	 */
	static List<Customization> fromHighlight(@Nullable String patterns, @Nullable String matchType,
		@Nullable Color textColor, @Nullable Color backgroundColor)
	{
		List<Customization> converted = new ArrayList<>();
		for (String pattern : LINE_SPLITTER.split(patterns != null ? patterns : ""))
		{
			converted.add(new Customization(true, pattern, "REGEX".equals(matchType) ? MatchType.REGEX : MatchType.GLOB, false,
				textColor != null ? textColor.getRGB() : null,
				backgroundColor != null ? backgroundColor.getRGB() : null));
		}
		return converted;
	}

	@Value
	private static class Rule
	{
		Customization customization;
		Pattern pattern;
	}
}
