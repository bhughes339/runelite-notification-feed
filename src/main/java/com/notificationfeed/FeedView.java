package com.notificationfeed;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JComponent;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import net.runelite.client.ui.PluginPanel;

/**
 * Swing component that shows feed entries in the overlay's style, but with timestamps on their own line and a
 * right-click menu on each entry.
 */
class FeedView extends JComponent
{
	private final FeedRenderer renderer;
	private List<FeedEntry> entries = Collections.emptyList();

	FeedView(FeedRenderer renderer, Consumer<String> onCustomize)
	{
		this.renderer = renderer;
		// Any non-null text registers the component for tooltips; see getToolTipText(MouseEvent)
		setToolTipText("");
		addMouseListener(new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				showMenu(e, onCustomize);
			}

			@Override
			public void mouseReleased(MouseEvent e)
			{
				showMenu(e, onCustomize);
			}
		});
	}

	/**
	 * @param entries entries to show, oldest first
	 */
	void setEntries(List<FeedEntry> entries)
	{
		this.entries = entries;
		update();
	}

	/**
	 * Lays out and draws the entries again, for when the time or appearance settings have changed.
	 */
	void update()
	{
		revalidate();
		repaint();
	}

	private void showMenu(MouseEvent e, Consumer<String> onCustomize)
	{
		// The popup trigger is on press or release depending on the platform
		FeedRenderer.Block block = e.isPopupTrigger() ? blockAt(e.getPoint()) : null;
		if (block != null)
		{
			createMenu(block.getMessage(), onCustomize).show(this, e.getX(), e.getY());
		}
	}

	static JPopupMenu createMenu(String message, Consumer<String> onCustomize)
	{
		JMenuItem customize = new JMenuItem("Customize");
		customize.addActionListener(e -> onCustomize.accept(message));
		JPopupMenu menu = new JPopupMenu();
		menu.add(customize);
		return menu;
	}

	FeedRenderer.Block blockAt(Point point)
	{
		return layoutEntries().blockAt(point);
	}

	private FeedRenderer.Layout layoutEntries()
	{
		int width = getWidth() > 0 ? getWidth() : PluginPanel.PANEL_WIDTH;
		return renderer.layout(entries, this::getFontMetrics, width, System.currentTimeMillis(), 0, true);
	}

	@Override
	public String getToolTipText(MouseEvent e)
	{
		FeedRenderer.Block block = blockAt(e.getPoint());
		return block != null && block.isTruncated() ? block.getMessage() : null;
	}

	@Override
	public Dimension getPreferredSize()
	{
		// The scroll pane stretches this to its own width
		return new Dimension(0, entries.isEmpty() ? 0 : layoutEntries().getHeight());
	}

	@Override
	public void setBounds(int x, int y, int width, int height)
	{
		boolean widthChanged = width != getWidth();
		super.setBounds(x, y, width, height);
		if (widthChanged)
		{
			// Text wraps differently, which changes the preferred height
			revalidate();
		}
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2d = (Graphics2D) g.create();
		try
		{
			if (entries.isEmpty())
			{
				renderer.drawEmpty(g2d, getWidth());
			}
			else
			{
				renderer.draw(g2d, layoutEntries());
			}
		}
		finally
		{
			g2d.dispose();
		}
	}
}
