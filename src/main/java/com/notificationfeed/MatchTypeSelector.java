package com.notificationfeed;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;
import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import net.runelite.client.ui.FontManager;

/**
 * Side-by-side buttons for choosing one match type.
 */
class MatchTypeSelector extends JPanel
{
	private static final int SEGMENT_WIDTH = 42;
	private static final int SEGMENT_HEIGHT = 20;

	MatchTypeSelector(MatchType selected, Consumer<MatchType> onSelect)
	{
		super(new GridLayout(1, 0));
		setOpaque(false);

		ButtonGroup group = new ButtonGroup();
		for (MatchType type : MatchType.values())
		{
			Segment segment = new Segment(type.toString());
			segment.setSelected(type == selected);
			segment.setToolTipText(type.getTooltip());
			segment.addActionListener(e -> onSelect.accept(type));
			group.add(segment);
			add(segment);
		}
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2d = CardGraphics.smooth(g);
		CardGraphics.paintBox(g2d, this, CardGraphics.INSET, CardGraphics.INSET);
		g2d.dispose();
	}

	private static class Segment extends JToggleButton
	{
		Segment(String text)
		{
			super(text);
			CardGraphics.initButton(this);
			setFont(FontManager.getRunescapeSmallFont());
			setPreferredSize(new Dimension(SEGMENT_WIDTH, SEGMENT_HEIGHT));
		}

		@Override
		protected void paintComponent(Graphics g)
		{
			Graphics2D g2d = CardGraphics.smooth(g);
			RoundRectangle2D box = new RoundRectangle2D.Float(2.5f, 2.5f, getWidth() - 5, getHeight() - 5,
				CardGraphics.ARC - 2, CardGraphics.ARC - 2);
			if (isSelected())
			{
				g2d.setColor(CardGraphics.OUTLINE);
				g2d.fill(box);
			}
			if (isFocusOwner())
			{
				g2d.setColor(CardGraphics.ACCENT);
				g2d.draw(box);
			}
			g2d.dispose();

			int x = (getWidth() - getFontMetrics(getFont()).stringWidth(getText())) / 2;
			CardGraphics.paintText(g, this, getText(), x,
				isSelected() || getModel().isRollover() ? Color.WHITE : Color.GRAY);
		}
	}
}
