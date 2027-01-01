package com.notificationfeed;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import lombok.Getter;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.components.colorpicker.ColorPickerManager;
import net.runelite.client.ui.components.colorpicker.RuneliteColorPicker;
import net.runelite.client.util.ColorUtil;
import net.runelite.client.util.ImageUtil;

/**
 * Editor for a single customization in the side panel.
 */
class CustomizationCard extends JPanel
{
	private static final int GAP = 4;
	private static final int PADDING = 8;
	private static final int FLASHES = 3;
	private static final int FLASH_MS = 600;
	private static final int FLASH_FRAME_MS = 30;
	/**
	 * How far the background shifts toward the accent color at the peak of a flash, from 0 to 1.
	 */
	private static final double FLASH_STRENGTH = 0.25;
	private static final ImageIcon DELETE = icon("delete_icon.png");
	private static final ImageIcon DELETE_HOVER = icon("delete_icon_hover.png");

	private final NotificationFeedConfig config;
	private final ColorPickerManager colorPickerManager;
	private final Listener listener;
	private final DragHandle dragHandle;

	private final FilterField patternField;
	private final JLabel error = new JLabel();
	private final ColorChip textChip = new ColorChip("Text");
	private final ColorChip backgroundChip = new ColorChip("Background");

	/**
	 * The customization as last edited, excluding filter text that is still being typed.
	 */
	@Getter
	private Customization customization;
	/**
	 * Whether a card above has the same filter, so this one is never used.
	 */
	private boolean duplicate;
	/**
	 * Whether to draw attention to the card until it is clicked.
	 */
	@Getter
	private boolean highlighted;
	/**
	 * Repaints the card while it flashes, which it does a few times when it becomes highlighted.
	 */
	private final Timer flashTimer = new Timer(FLASH_FRAME_MS, e -> flash());
	private long flashStart;
	/**
	 * Ends the highlight when the card or anything in it is clicked.
	 */
	final MouseListener highlightClearer = new MouseAdapter()
	{
		@Override
		public void mousePressed(MouseEvent e)
		{
			setHighlighted(false);
		}
	};

	CustomizationCard(Customization customization, NotificationFeedConfig config, ColorPickerManager colorPickerManager,
		Listener listener)
	{
		this.customization = customization;
		this.config = config;
		this.colorPickerManager = colorPickerManager;
		this.listener = listener;

		setLayout(new BorderLayout(0, 6));
		setOpaque(false);
		setBorder(new EmptyBorder(PADDING, PADDING, PADDING, PADDING));

		dragHandle = new DragHandle(this::drag, this::repaint, places -> listener.cardMoved(this, places));

		ToggleSwitch enabled = new ToggleSwitch(customization.isEnabled());
		enabled.setToolTipText("Turn this customization on or off");
		enabled.addActionListener(e -> edit(c -> c.withEnabled(enabled.isSelected())));

		MatchTypeSelector matchType = new MatchTypeSelector(customization.getMatchType(),
			type -> edit(c -> c.withMatchType(type)));

		JButton delete = new JButton(DELETE);
		CardGraphics.initButton(delete);
		delete.setRolloverIcon(DELETE_HOVER);
		delete.setToolTipText("Delete this customization");
		delete.addActionListener(e -> listener.cardDeleted(this));

		JPanel controls = row(new FlowLayout(FlowLayout.LEFT, 0, 0));
		controls.add(matchType);
		JPanel header = row(new BorderLayout(PADDING, 0));
		JPanel start = row(new BorderLayout(PADDING, 0));
		start.add(dragHandle, BorderLayout.WEST);
		start.add(enabled, BorderLayout.CENTER);
		header.add(start, BorderLayout.WEST);
		header.add(new FadingPanel(controls), BorderLayout.CENTER);
		header.add(delete, BorderLayout.EAST);

		patternField = new FilterField(customization.getPattern(), this::commitPattern);
		patternField.setToolTipText("Notification text to match, ignoring case");
		patternField.addFocusListener(new FocusAdapter()
		{
			@Override
			public void focusLost(FocusEvent e)
			{
				commitPattern();
			}
		});
		error.setFont(FontManager.getRunescapeSmallFont());
		error.setForeground(ColorScheme.PROGRESS_ERROR_COLOR);
		JPanel filter = row(new BorderLayout(0, 2));
		filter.add(patternField, BorderLayout.NORTH);
		filter.add(error, BorderLayout.SOUTH);

		JCheckBox ignore = new JCheckBox("Hide", customization.isIgnore());
		ignore.setFont(FontManager.getRunescapeSmallFont());
		ignore.setOpaque(false);
		ignore.setBorder(null);
		ignore.setRequestFocusEnabled(false);
		ignore.setToolTipText("Don't show matching notifications");
		ignore.addActionListener(e -> edit(c -> c.withIgnore(ignore.isSelected())));

		initColorChip(textChip, "Text color", true, rgb -> edit(c -> c.withTextRgb(rgb)));
		initColorChip(backgroundChip, "Background color", false, rgb -> edit(c -> c.withBackgroundRgb(rgb)));
		JPanel colors = row(new FlowLayout(FlowLayout.RIGHT, GAP, 0));
		colors.add(textChip);
		colors.add(backgroundChip);
		// FlowLayout also leaves its gap at the outer edge
		colors.setBorder(new EmptyBorder(0, 0, 0, -GAP));

		JPanel footer = row(new BorderLayout());
		footer.add(ignore, BorderLayout.WEST);
		footer.add(colors, BorderLayout.CENTER);

		JPanel body = row(new BorderLayout(0, 6));
		body.add(filter, BorderLayout.CENTER);
		body.add(footer, BorderLayout.SOUTH);

		add(header, BorderLayout.NORTH);
		add(new FadingPanel(body), BorderLayout.CENTER);
		addToAll(this, highlightClearer);
		update();
	}

	/**
	 * Adds the listener to a component and everything in it, because clicks on a child such as a button
	 * don't reach its parent.
	 */
	private static void addToAll(Component component, MouseListener listener)
	{
		component.addMouseListener(listener);
		if (component instanceof Container)
		{
			for (Component child : ((Container) component).getComponents())
			{
				addToAll(child, listener);
			}
		}
	}

	/**
	 * Applies filter text that is still being typed.
	 */
	void commitPattern()
	{
		if (!patternField.getText().equals(customization.getPattern()))
		{
			change(customization.withPattern(patternField.getText()));
		}
	}

	void focusPattern()
	{
		patternField.requestFocusInWindow();
	}

	/**
	 * Updates the parts of the card that depend on other fields or the feed's settings.
	 */
	void update()
	{
		textChip.setEnabled(!customization.isIgnore());
		textChip.setColor(customization.textColorOr(config.textColor()), customization.getTextRgb() != null);
		backgroundChip.setEnabled(!customization.isIgnore());
		backgroundChip.setColor(customization.backgroundColorOr(config.backgroundColor()),
			customization.getBackgroundRgb() != null);

		boolean invalid = !customization.getPattern().trim().isEmpty()
			&& Customizations.compile(customization.getPattern(), customization.getMatchType()) == null;
		patternField.setInvalid(invalid || duplicate);
		error.setText(invalid ? "Invalid regular expression" : "Duplicate filter, customization ignored");
		error.setToolTipText(duplicate ? "This customization is never used because the one above is checked first" : null);
		error.setVisible(invalid || duplicate);
	}

	void setDuplicate(boolean duplicate)
	{
		if (this.duplicate != duplicate)
		{
			this.duplicate = duplicate;
			update();
			repaint();
		}
	}

	void setHighlighted(boolean highlighted)
	{
		if (this.highlighted != highlighted)
		{
			this.highlighted = highlighted;
			if (highlighted)
			{
				flashStart = System.nanoTime();
				flashTimer.start();
			}
			else
			{
				flashTimer.stop();
			}
			repaint();
		}
	}

	private void flash()
	{
		if (flashElapsedMs() >= FLASHES * FLASH_MS)
		{
			flashTimer.stop();
		}
		repaint();
	}

	private long flashElapsedMs()
	{
		return (System.nanoTime() - flashStart) / 1_000_000;
	}

	private Color fillColor()
	{
		if (!flashTimer.isRunning())
		{
			return CardGraphics.CARD;
		}
		// Fades in and out once per flash
		double wave = Math.sin(Math.PI * flashElapsedMs() / FLASH_MS);
		return ColorUtil.colorLerp(CardGraphics.CARD, CardGraphics.ACCENT, FLASH_STRENGTH * wave * wave);
	}

	private void drag(int handleY)
	{
		repaint();
		listener.cardDragged(this, SwingUtilities.convertPoint(dragHandle, 0, handleY, this).y);
	}

	private void edit(UnaryOperator<Customization> edit)
	{
		commitPattern();
		change(edit.apply(customization));
	}

	private void change(Customization changed)
	{
		customization = changed;
		update();
		repaint();
		listener.cardChanged(this);
	}

	private void initColorChip(ColorChip chip, String title, boolean alphaHidden, Consumer<Integer> onPick)
	{
		chip.setToolTipText(title + ". Right-click to use the feed's normal color.");
		chip.addActionListener(e ->
		{
			Color previous = chip.getColor();
			RuneliteColorPicker picker = colorPickerManager.create(this, previous, title, alphaHidden);
			picker.setLocationRelativeTo(chip);
			picker.setOnColorChange(color -> chip.setColor(color, true));
			picker.setOnClose(color ->
			{
				// Closing without picking keeps following the feed's normal color
				if (color.equals(previous))
				{
					update();
				}
				else
				{
					onPick.accept(color.getRGB());
				}
			});
			picker.setVisible(true);
		});

		JMenuItem reset = new JMenuItem("Use normal color");
		reset.addActionListener(e -> onPick.accept(null));
		JPopupMenu menu = new JPopupMenu()
		{
			@Override
			public void show(Component invoker, int x, int y)
			{
				if (invoker.isEnabled())
				{
					super.show(invoker, x, y);
				}
			}
		};
		menu.add(reset);
		chip.setComponentPopupMenu(menu);
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2d = CardGraphics.smooth(g);
		CardGraphics.paintBox(g2d, this, fillColor(),
			dragHandle.isDragging() || highlighted ? CardGraphics.ACCENT
				: duplicate ? ColorScheme.PROGRESS_ERROR_COLOR : CardGraphics.CARD);
		g2d.dispose();
	}

	private static JPanel row(LayoutManager layout)
	{
		JPanel row = new JPanel(layout);
		row.setOpaque(false);
		return row;
	}

	private static ImageIcon icon(String name)
	{
		return new ImageIcon(ImageUtil.loadImageResource(CustomizationCard.class, name));
	}

	interface Listener
	{
		void cardChanged(CustomizationCard card);

		void cardDeleted(CustomizationCard card);

		/**
		 * @param y mouse position relative to the card
		 */
		void cardDragged(CustomizationCard card, int y);

		/**
		 * @param places number of places to move down, or up if negative
		 */
		void cardMoved(CustomizationCard card, int places);
	}

	/**
	 * Fades its content while the customization is turned off. The content stays editable.
	 */
	private class FadingPanel extends JPanel
	{
		FadingPanel(Component content)
		{
			super(new BorderLayout());
			setOpaque(false);
			add(content, BorderLayout.CENTER);
		}

		@Override
		public void paint(Graphics g)
		{
			Graphics2D g2d = (Graphics2D) g.create();
			CardGraphics.fade(g2d, !customization.isEnabled());
			super.paint(g2d);
			g2d.dispose();
		}
	}
}
