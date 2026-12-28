package com.notificationfeed;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.AbstractButton;
import net.runelite.client.ui.ColorScheme;

/**
 * Painting shared by the controls on customization cards.
 */
class CardGraphics
{
	static final Color CARD = ColorScheme.DARKER_GRAY_HOVER_COLOR;
	static final Color INSET = ColorScheme.DARKER_GRAY_COLOR;
	static final Color OUTLINE = ColorScheme.MEDIUM_GRAY_COLOR;
	static final Color ACCENT = ColorScheme.BRAND_ORANGE;
	static final int ARC = 8;

	private static final float DISABLED_ALPHA = 0.4f;

	private CardGraphics()
	{
	}

	/**
	 * @return a copy of the graphics with smooth shapes, which the caller must dispose
	 */
	static Graphics2D smooth(Graphics g)
	{
		Graphics2D g2d = (Graphics2D) g.create();
		g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2d.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		return g2d;
	}

	static void fade(Graphics2D g, boolean faded)
	{
		if (faded)
		{
			g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, DISABLED_ALPHA));
		}
	}

	/**
	 * Fills the component's area with a rounded box.
	 */
	static void paintBox(Graphics2D g, Component c, Color fill, Color outline)
	{
		RoundRectangle2D box = new RoundRectangle2D.Float(0.5f, 0.5f, c.getWidth() - 1, c.getHeight() - 1, ARC, ARC);
		g.setColor(fill);
		g.fill(box);
		g.setColor(outline);
		g.draw(box);
	}

	/**
	 * Draws text vertically centered in the component.
	 */
	static void paintText(Graphics g, Component c, String text, int x, Color color)
	{
		g.setFont(c.getFont());
		g.setColor(color);
		g.drawString(text, x, (c.getHeight() - g.getFontMetrics().getHeight()) / 2 + g.getFontMetrics().getAscent());
	}

	/**
	 * Prepares a button that paints itself. It can be reached with the keyboard, but clicking it doesn't
	 * take focus.
	 */
	static void initButton(AbstractButton button)
	{
		button.setBorder(null);
		button.setBorderPainted(false);
		button.setContentAreaFilled(false);
		button.setFocusPainted(false);
		button.setOpaque(false);
		button.setRolloverEnabled(true);
		button.setRequestFocusEnabled(false);
		button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
	}
}
