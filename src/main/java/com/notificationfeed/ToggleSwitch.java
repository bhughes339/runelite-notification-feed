package com.notificationfeed;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JToggleButton;

/**
 * On/off switch.
 */
class ToggleSwitch extends JToggleButton
{
	private static final int WIDTH = 28;
	private static final int HEIGHT = 16;
	private static final int KNOB_INSET = 3;
	private static final Color OFF = new Color(0x5A5A5A);

	ToggleSwitch(boolean selected)
	{
		CardGraphics.initButton(this);
		setSelected(selected);
		setPreferredSize(new Dimension(WIDTH, HEIGHT));
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2d = CardGraphics.smooth(g);
		int top = (getHeight() - HEIGHT) / 2;
		RoundRectangle2D track = new RoundRectangle2D.Float(0.5f, top + 0.5f, WIDTH - 1, HEIGHT - 1, HEIGHT, HEIGHT);
		g2d.setColor(isSelected() ? CardGraphics.ACCENT : OFF);
		g2d.fill(track);
		if (isFocusOwner() || getModel().isRollover())
		{
			g2d.setColor(Color.LIGHT_GRAY);
			g2d.draw(track);
		}

		int knob = HEIGHT - 2 * KNOB_INSET;
		g2d.setColor(isSelected() ? Color.WHITE : Color.LIGHT_GRAY);
		g2d.fill(new Ellipse2D.Float(isSelected() ? WIDTH - KNOB_INSET - knob : KNOB_INSET, top + KNOB_INSET, knob, knob));
		g2d.dispose();
	}
}
