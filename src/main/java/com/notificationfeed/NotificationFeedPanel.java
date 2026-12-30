package com.notificationfeed;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.colorpicker.ColorPickerManager;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.SwingUtil;

/**
 * Side panel with a longer-lasting copy of the feed in the top half and an editor for customizations in
 * the bottom half. Must only be used on the Swing thread.
 */
class NotificationFeedPanel extends PluginPanel implements CustomizationCard.Listener
{
	private static final int GAP = 6;
	/**
	 * How close to the edge of the card list a drag has to be to scroll it.
	 */
	private static final int DRAG_SCROLL_MARGIN = 20;
	private static final int UPDATE_INTERVAL_MS = 1000;

	private final NotificationFeedConfig config;
	private final NotificationFeed history;
	private final Customizations customizations;
	private final ColorPickerManager colorPickerManager;

	private final FeedView feedView;
	private final JScrollPane feedScroll;
	private final JPanel cardList = new CardList();
	private final JScrollPane cardScroll = scroll(cardList);
	private final List<CustomizationCard> cards = new ArrayList<>();
	/**
	 * Keeps relative timestamps current while the panel is open.
	 */
	private final Timer updateTimer;
	private boolean active;

	NotificationFeedPanel(NotificationFeedConfig config, NotificationFeed history, FeedRenderer renderer, Customizations customizations, ColorPickerManager colorPickerManager)
	{
		super(false);
		this.config = config;
		this.history = history;
		this.customizations = customizations;
		this.colorPickerManager = colorPickerManager;

		setLayout(new GridLayout(2, 1, 0, 2 * GAP));
		setBorder(new EmptyBorder(BORDER_OFFSET, BORDER_OFFSET, BORDER_OFFSET, BORDER_OFFSET));
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		feedView = new FeedView(renderer, message ->
		{
			if (!highlightExisting(message))
			{
				addCard(message).focusPattern();
			}
		});
		feedScroll = scroll(feedView);
		add(section("Recent Notifications", "Right-click a notification to customize it", null, feedScroll));

		JButton addButton = new JButton(new ImageIcon(ImageUtil.loadImageResource(getClass(), "add_icon.png")));
		addButton.setRolloverIcon(new ImageIcon(ImageUtil.loadImageResource(getClass(), "add_icon_hover.png")));
		addButton.setToolTipText("Add a customization");
		SwingUtil.removeButtonDecorations(addButton);
		addButton.addActionListener(e -> addCard("").focusPattern());
		add(section("Customizations", "If several customizations match a notification, the topmost one is used",
			addButton, cardScroll));
		showCards();

		updateTimer = new Timer(UPDATE_INTERVAL_MS, e -> feedView.update());
	}

	@Override
	public void onActivate()
	{
		active = true;
		updateTimer.start();
		refresh();
	}

	@Override
	public void onDeactivate()
	{
		commitPatterns();
		clearHighlight();
		active = false;
		updateTimer.stop();
	}

	/**
	 * Updates the panel from the notification history and config. Does nothing while the panel is closed.
	 */
	void refresh()
	{
		if (!active)
		{
			return;
		}

		syncCards();
		cards.forEach(CustomizationCard::update);

		List<FeedEntry> entries = history.snapshot(System.currentTimeMillis(), 0, NotificationFeedPlugin.HISTORY_SIZE);
		entries.removeIf(entry -> customizations.isIgnored(entry.getMessage()));

		// Follow new notifications if they are added at the bottom and the user hasn't scrolled up
		JScrollBar scrollBar = feedScroll.getVerticalScrollBar();
		boolean follow = !config.newestFirst()
			&& scrollBar.getValue() + scrollBar.getVisibleAmount() >= scrollBar.getMaximum();
		feedView.setEntries(entries);
		if (follow)
		{
			SwingUtilities.invokeLater(() ->
			{
				feedScroll.validate();
				scrollBar.setValue(scrollBar.getMaximum());
			});
		}
	}

	/**
	 * Shows the saved customizations if they differ from the current cards.
	 */
	private void syncCards()
	{
		// Changes made in this panel are already shown. Leave the cards alone so they keep focus.
		if (!customizations.getAll().equals(cardValues()))
		{
			cards.clear();
			for (Customization customization : customizations.getAll())
			{
				cards.add(createCard(customization));
			}
			showCards();
			markDuplicates();
		}
	}

	/**
	 * Highlights the customization for a message until it is clicked or the panel is closed, adding one if
	 * there is none. Doesn't take keyboard focus, since the user is still in the game.
	 */
	void customize(String message)
	{
		if (!highlightExisting(message))
		{
			addCard(message).setHighlighted(true);
		}
	}

	/**
	 * Highlights and scrolls to the topmost customization whose filter is the message's text, ignoring case
	 * like matching does.
	 *
	 * @return false if there is none
	 */
	private boolean highlightExisting(String message)
	{
		commitPatterns();
		syncCards();
		for (CustomizationCard card : cards)
		{
			if (card.getCustomization().getPattern().trim().equalsIgnoreCase(message))
			{
				clearHighlight();
				card.setHighlighted(true);
				// The panel may have just been opened. Laying it out gives the cards their width, and doing it
				// again afterwards gives them the height that their text needs at that width.
				SwingUtilities.invokeLater(() ->
				{
					cardScroll.validate();
					SwingUtilities.invokeLater(() ->
					{
						cardScroll.validate();
						cardList.scrollRectToVisible(card.getBounds());
					});
				});
				return true;
			}
		}
		return false;
	}

	/**
	 * Adds a customization above the others, so that it takes priority over them.
	 */
	private CustomizationCard addCard(String pattern)
	{
		commitPatterns();
		clearHighlight();
		// Saving replaces all customizations, so don't start from outdated cards
		syncCards();
		CustomizationCard card = createCard(Customization.create(pattern));
		cards.add(0, card);
		showCards();
		save();
		cardScroll.getVerticalScrollBar().setValue(0);
		return card;
	}

	@Override
	public void cardDeleted(CustomizationCard card)
	{
		if (cards.remove(card))
		{
			showCards();
			save();
		}
	}

	private CustomizationCard createCard(Customization customization)
	{
		return new CustomizationCard(customization, config, colorPickerManager, this);
	}

	@Override
	public void cardChanged(CustomizationCard card)
	{
		// A removed card can still report changes, e.g. when it loses focus or its color picker closes
		if (cards.contains(card))
		{
			save();
		}
	}

	@Override
	public void cardDragged(CustomizationCard card, int y)
	{
		int listY = card.getY() + y;
		int index = cards.indexOf(card);
		if (index < 0)
		{
			return;
		}

		// Trade places with each neighbor whose middle the mouse has passed
		int target = index;
		while (target > 0 && listY < middle(cards.get(target - 1)))
		{
			target--;
		}
		while (target < cards.size() - 1 && listY > middle(cards.get(target + 1)))
		{
			target++;
		}
		cardMoved(card, target - index);
		cardList.scrollRectToVisible(new Rectangle(0, listY - DRAG_SCROLL_MARGIN, 1, 2 * DRAG_SCROLL_MARGIN));
	}

	@Override
	public void cardMoved(CustomizationCard card, int places)
	{
		int index = cards.indexOf(card);
		int target = index + places;
		if (index < 0 || places == 0 || target < 0 || target >= cards.size())
		{
			return;
		}

		cards.remove(index);
		cards.add(target, card);
		// Unlike removing and adding the card, this doesn't interrupt the drag or lose keyboard focus
		cardList.setComponentZOrder(card, target);
		save();
		// Update positions now because the next drag event relies on them
		cardList.doLayout();
		cardList.revalidate();
		cardList.repaint();
	}

	private static int middle(CustomizationCard card)
	{
		return card.getY() + card.getHeight() / 2;
	}

	private void clearHighlight()
	{
		cards.forEach(card -> card.setHighlighted(false));
	}

	private void commitPatterns()
	{
		cards.forEach(CustomizationCard::commitPattern);
	}

	private void save()
	{
		markDuplicates();
		customizations.save(cardValues());
	}

	private void markDuplicates()
	{
		Set<Integer> duplicates = Customizations.findDuplicates(cardValues());
		for (int i = 0; i < cards.size(); i++)
		{
			cards.get(i).setDuplicate(duplicates.contains(i));
		}
	}

	private List<Customization> cardValues()
	{
		return cards.stream().map(CustomizationCard::getCustomization).collect(Collectors.toList());
	}

	private void showCards()
	{
		cardList.removeAll();
		cards.forEach(cardList::add);
		if (cards.isEmpty())
		{
			JLabel empty = new JLabel("<html>Click + to add a customization, or<br>right-click a notification above.</html>");
			empty.setFont(FontManager.getRunescapeSmallFont());
			empty.setForeground(Color.GRAY);
			cardList.add(empty);
		}
		cardList.revalidate();
		cardList.repaint();
	}

	private static JPanel section(String title, String tooltip, @Nullable JButton button, JScrollPane content)
	{
		JLabel label = new JLabel(title);
		label.setFont(FontManager.getRunescapeBoldFont());
		label.setForeground(ColorScheme.BRAND_ORANGE);
		label.setToolTipText(tooltip);

		JPanel header = new JPanel(new BorderLayout());
		header.setBackground(ColorScheme.DARK_GRAY_COLOR);
		header.add(label, BorderLayout.CENTER);
		if (button != null)
		{
			header.add(button, BorderLayout.EAST);
		}

		JPanel section = new JPanel(new BorderLayout(0, GAP));
		section.setBackground(ColorScheme.DARK_GRAY_COLOR);
		section.add(header, BorderLayout.NORTH);
		section.add(content, BorderLayout.CENTER);
		return section;
	}

	private static JScrollPane scroll(JComponent content)
	{
		JScrollPane scrollPane = new JScrollPane(content);
		scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		scrollPane.getVerticalScrollBar().setUnitIncrement(16);
		scrollPane.setBorder(null);
		return scrollPane;
	}

	/**
	 * Column of cards that is always as wide as the scroll pane showing it.
	 */
	private static class CardList extends JPanel implements Scrollable
	{
		CardList()
		{
			super(new DynamicGridLayout(0, 1, 0, GAP));
			setBackground(ColorScheme.DARK_GRAY_COLOR);
		}

		@Override
		public Dimension getPreferredScrollableViewportSize()
		{
			return getPreferredSize();
		}

		@Override
		public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction)
		{
			return 16;
		}

		@Override
		public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction)
		{
			return visible.height;
		}

		@Override
		public boolean getScrollableTracksViewportWidth()
		{
			return true;
		}

		@Override
		public boolean getScrollableTracksViewportHeight()
		{
			return false;
		}
	}
}
