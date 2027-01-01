package com.notificationfeed;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.KeyboardFocusManager;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import javax.swing.AbstractAction;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;

/**
 * Rounded field for a single line of text, which wraps and makes the field taller if it is too long. Shows a
 * hint while empty and turns red when its text is invalid.
 */
class FilterField extends JTextArea
{
	private static final String HINT = "Notification text";
	private static final int MIN_HEIGHT = 26;
	private static final int PADDING = 7;

	private boolean invalid;

	/**
	 * @param onEnter called when Enter is pressed
	 */
	FilterField(String text, Runnable onEnter)
	{
		// Pasted line breaks become spaces
		getDocument().putProperty("filterNewlines", Boolean.TRUE);
		setText(text);
		setFont(new JTextField().getFont());
		setLineWrap(true);
		setWrapStyleWord(true);
		setOpaque(false);
		setBackground(CardGraphics.INSET);
		int lineHeight = getFontMetrics(getFont()).getHeight();
		int top = Math.max(0, (MIN_HEIGHT - lineHeight) / 2);
		int bottom = Math.max(0, MIN_HEIGHT - lineHeight - top);
		setBorder(new EmptyBorder(top, PADDING, bottom, PADDING));
		setCaretPosition(0);

		// Text areas insert a line break or tab by default
		getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "enter");
		getActionMap().put("enter", new AbstractAction()
		{
			@Override
			public void actionPerformed(ActionEvent e)
			{
				onEnter.run();
			}
		});
		KeyboardFocusManager focusManager = KeyboardFocusManager.getCurrentKeyboardFocusManager();
		for (int id : new int[]{KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS, KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS})
		{
			setFocusTraversalKeys(id, focusManager.getDefaultFocusTraversalKeys(id));
		}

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
	public Dimension getPreferredSize()
	{
		// The height depends on the current width, which the card decides
		return new Dimension(0, Math.max(MIN_HEIGHT, super.getPreferredSize().height));
	}

	@Override
	public void setBounds(int x, int y, int width, int height)
	{
		boolean widthChanged = width != getWidth();
		super.setBounds(x, y, width, height);
		if (widthChanged)
		{
			// Text wraps differently, which changes the preferred height. Wait for the current layout to
			// finish, because it would mark the card as up to date again.
			SwingUtilities.invokeLater(this::revalidate);
		}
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
