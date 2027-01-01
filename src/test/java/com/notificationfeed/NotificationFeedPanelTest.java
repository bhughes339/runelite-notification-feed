package com.notificationfeed;

import static org.junit.Assert.assertEquals;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.SwingUtilities;
import org.junit.Test;

public class NotificationFeedPanelTest
{
	@Test
	public void customizeReusesCardWithSameText() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			NotificationFeedConfig config = new NotificationFeedConfig()
			{
			};
			Customizations customizations = new Customizations(null, null)
			{
				@Override
				public void save(List<Customization> changed)
				{
					apply(changed);
				}
			};
			customizations.apply(Arrays.asList(Customization.create("*idle*"), Customization.create("You are idle")));
			NotificationFeedPanel panel = new NotificationFeedPanel(config, new NotificationFeed(),
				new FeedRenderer(config, customizations), customizations, null);

			panel.customize("you are idle");
			assertEquals(Arrays.asList("*idle*", "You are idle"), patterns(customizations));
			assertEquals(Arrays.asList(false, true), highlights(panel));

			// Matched by *idle*, but has no card of its own
			panel.customize("Bob is idle");
			assertEquals(Arrays.asList("Bob is idle", "*idle*", "You are idle"), patterns(customizations));
			assertEquals(Arrays.asList(true, false, false), highlights(panel));
			panel.onDeactivate();
			assertEquals(Arrays.asList(false, false, false), highlights(panel));
		});
	}

	private static List<String> patterns(Customizations customizations)
	{
		return customizations.getAll().stream().map(Customization::getPattern).collect(Collectors.toList());
	}

	private static List<Boolean> highlights(Container container)
	{
		List<Boolean> highlights = new ArrayList<>();
		for (Component child : container.getComponents())
		{
			if (child instanceof CustomizationCard)
			{
				highlights.add(((CustomizationCard) child).isHighlighted());
			}
			else if (child instanceof Container)
			{
				highlights.addAll(highlights((Container) child));
			}
		}
		return highlights;
	}
}
