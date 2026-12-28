package com.notificationfeed;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.util.function.IntConsumer;
import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import lombok.Getter;

/**
 * Grip for dragging a card up or down. The arrow keys also work while it has keyboard focus.
 */
class DragHandle extends JButton
{
	private static final int GRIP_WIDTH = 8;
	private static final int GRIP_HEIGHT = 16;
	private static final int DOT = 2;
	private static final int DOT_SPACING = 4;
	private static final int ROWS = 3;
	private static final int COLUMNS = 2;

	@Getter
	private boolean dragging;

	/**
	 * @param onDrag called with the mouse's y position relative to this handle while dragging
	 * @param onDrop called when a drag ends
	 * @param onMove called with -1 or 1 to move one place up or down
	 */
	DragHandle(IntConsumer onDrag, Runnable onDrop, IntConsumer onMove)
	{
		CardGraphics.initButton(this);
		setPreferredSize(new Dimension(GRIP_WIDTH, GRIP_HEIGHT));
		setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
		setToolTipText("Drag to reorder. The topmost matching customization is used.");
		// Keeps sending drag events while the mouse is held still, so the list keeps scrolling
		setAutoscrolls(true);

		MouseAdapter mouse = new MouseAdapter()
		{
			@Override
			public void mouseDragged(MouseEvent e)
			{
				if (SwingUtilities.isLeftMouseButton(e))
				{
					dragging = true;
					onDrag.accept(e.getY());
				}
			}

			@Override
			public void mouseReleased(MouseEvent e)
			{
				if (dragging && SwingUtilities.isLeftMouseButton(e))
				{
					dragging = false;
					onDrop.run();
				}
			}
		};
		addMouseListener(mouse);
		addMouseMotionListener(mouse);

		bindKey(KeyEvent.VK_UP, () -> onMove.accept(-1));
		bindKey(KeyEvent.VK_DOWN, () -> onMove.accept(1));
	}

	private void bindKey(int keyCode, Runnable action)
	{
		getInputMap().put(KeyStroke.getKeyStroke(keyCode, 0), keyCode);
		getActionMap().put(keyCode, new AbstractAction()
		{
			@Override
			public void actionPerformed(ActionEvent e)
			{
				action.run();
			}
		});
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2d = CardGraphics.smooth(g);
		g2d.setColor(isFocusOwner() ? CardGraphics.ACCENT
			: dragging || getModel().isRollover() ? Color.WHITE : Color.GRAY);
		int left = (getWidth() - (COLUMNS - 1) * DOT_SPACING - DOT) / 2;
		int top = (getHeight() - (ROWS - 1) * DOT_SPACING - DOT) / 2;
		for (int row = 0; row < ROWS; row++)
		{
			for (int column = 0; column < COLUMNS; column++)
			{
				g2d.fill(new Ellipse2D.Float(left + column * DOT_SPACING, top + row * DOT_SPACING, DOT, DOT));
			}
		}
		g2d.dispose();
	}
}
