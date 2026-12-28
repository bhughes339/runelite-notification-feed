package com.notificationfeed;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;

/**
 * Rounded text field that shows a hint while empty and turns red when its text is invalid.
 */
class FilterField extends JTextField
{
	private static final String HINT = "Notification text";
	private static final int HEIGHT = 26;
	private static final int PADDING = 7;

	private boolean invalid;

	FilterField(String text)
	{
		super(text);
		setOpaque(false);
		setBackground(CardGraphics.INSET);
		setBorder(new EmptyBorder(0, PADDING, 0, PADDING));
		setPreferredSize(new Dimension(0, HEIGHT));
		setCaretPosition(0);
		addFocusListener(new FocusAdapter()
		{
			@Override
			public void focusGained(FocusEvent e)
			{
				repaint();
			}

			@Override
			public void focusLost(FocusEvent e)
			{
				repaint();
			}
		});
	}

	void setInvalid(boolean invalid)
	{
		this.invalid = invalid;
		repaint();
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2d = CardGraphics.smooth(g);
		CardGraphics.paintBox(g2d, this, CardGraphics.INSET,
			invalid ? ColorScheme.PROGRESS_ERROR_COLOR : isFocusOwner() ? CardGraphics.ACCENT : CardGraphics.INSET);
		g2d.dispose();

		super.paintComponent(g);
		if (getText().isEmpty())
		{
			CardGraphics.paintText(g, this, HINT, PADDING, Color.GRAY);
		}
	}
}
