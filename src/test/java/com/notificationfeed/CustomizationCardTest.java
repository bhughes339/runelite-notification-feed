package com.notificationfeed;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import org.junit.Test;

public class CustomizationCardTest
{
	@Test
	public void highlightLastsUntilCardOrItsContentIsClicked() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			CustomizationCard card = new CustomizationCard(Customization.create("Idle"), new NotificationFeedConfig()
			{
			}, null, null);
			card.setSize(new Dimension(200, 100));
			int normal = borderColor(card);

			for (Component clicked : new Component[]{card, find(card)})
			{
				card.setHighlighted(true);
				assertNotEquals(normal, borderColor(card));
				assertTrue(Arrays.asList(clicked.getMouseListeners()).contains(card.highlightClearer));
				card.highlightClearer.mousePressed(null);
				assertEquals(normal, borderColor(card));
			}
		});
	}

	private static Component find(Container container)
	{
		for (Component child : container.getComponents())
		{
			Component found = child instanceof JTextComponent ? child : find((Container) child);
			if (found != null)
			{
				return found;
			}
		}
		return null;
	}

	private static int borderColor(CustomizationCard card)
	{
		BufferedImage image = new BufferedImage(card.getWidth(), card.getHeight(), BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		card.paintComponent(g);
		g.dispose();
		return image.getRGB(card.getWidth() / 2, 0);
	}
}
