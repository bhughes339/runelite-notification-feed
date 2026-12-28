package com.notificationfeed;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import javax.swing.JButton;
import lombok.Getter;
import net.runelite.client.ui.FontManager;

/**
 * Button with a color swatch and a label.
 */
class ColorChip extends JButton
{
	private static final int HEIGHT = 22;
	private static final int SWATCH = 12;
	private static final int PADDING = 5;

	@Getter
	private Color color = Color.BLACK;
	/**
	 * Whether the color was picked by the user, as opposed to being the feed's normal color.
	 */
	private boolean custom;

	ColorChip(String text)
	{
		super(text);
		CardGraphics.initButton(this);
		setFont(FontManager.getRunescapeSmallFont());
		setPreferredSize(new Dimension(3 * PADDING + SWATCH + getFontMetrics(getFont()).stringWidth(text), HEIGHT));
	}

	void setColor(Color color, boolean custom)
	{
		this.color = color;
		this.custom = custom;
		repaint();
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2d = CardGraphics.smooth(g);
		CardGraphics.fade(g2d, !isEnabled());
		boolean hovered = isEnabled() && getModel().isRollover();
		CardGraphics.paintBox(g2d, this, CardGraphics.INSET,
			isFocusOwner() ? CardGraphics.ACCENT : hovered ? Color.GRAY : CardGraphics.INSET);

		Ellipse2D swatch = new Ellipse2D.Float(PADDING, (getHeight() - SWATCH) / 2f, SWATCH, SWATCH);
		g2d.setColor(color);
		g2d.fill(swatch);
		g2d.setColor(custom ? Color.WHITE : Color.GRAY);
		g2d.draw(swatch);

		// Turn smoothing back off for the pixel font
		g2d.setRenderingHints(((Graphics2D) g).getRenderingHints());
		CardGraphics.paintText(g2d, this, getText(), 2 * PADDING + SWATCH, custom || hovered ? Color.WHITE : Color.LIGHT_GRAY);
		g2d.dispose();
	}
}
