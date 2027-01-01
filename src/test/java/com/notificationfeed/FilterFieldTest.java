package com.notificationfeed;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import java.awt.BorderLayout;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import org.junit.Test;

public class FilterFieldTest
{
	private static final String LONG_TEXT = "Your very long notification text does not fit on a single line of the card";

	private FilterField field;
	private JPanel content;
	private JScrollPane scroll;

	@Test
	public void growsAndShrinksWithText() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			field = new FilterField(LONG_TEXT, () ->
			{
			});
			content = new JPanel(new BorderLayout());
			content.add(field, BorderLayout.NORTH);
			scroll = new JScrollPane(content);
			scroll.setSize(200, 300);
		});
		layOut();
		int wrapped = field.getHeight();
		assertTrue(wrapped > 26);

		SwingUtilities.invokeAndWait(() -> field.setText("Idle"));
		layOut();
		assertEquals(26, field.getHeight());

		SwingUtilities.invokeAndWait(() -> field.setText(LONG_TEXT));
		layOut();
		assertEquals(wrapped, field.getHeight());
	}

	/**
	 * Lays out twice, since the height is only known once the width is set.
	 */
	private void layOut() throws Exception
	{
		for (int i = 0; i < 2; i++)
		{
			SwingUtilities.invokeAndWait(() ->
			{
				scroll.doLayout();
				scroll.getViewport().doLayout();
				content.doLayout();
			});
		}
	}

	@Test
	public void enterAndTabDoNotEditText()
	{
		int[] entered = {0};
		FilterField field = new FilterField("Idle", () -> entered[0]++);
		for (String key : new String[]{"ENTER", "TAB", "shift TAB"})
		{
			Object binding = field.getInputMap().get(KeyStroke.getKeyStroke(key));
			field.getActionMap().get(binding).actionPerformed(null);
			assertEquals("Idle", field.getText());
		}
		assertEquals(1, entered[0]);
	}

	@Test
	public void staysOneLineOfText()
	{
		FilterField pasted = new FilterField("", () ->
		{
		});
		pasted.replaceSelection("a\nb");
		assertEquals("a b", pasted.getText());
	}
}
