package com.starkosrs.ironmanroute.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Rectangle;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.Scrollable;
import net.runelite.client.ui.ColorScheme;

/**
 * Holds the list inside the scroll pane. It is always as wide as the sidebar, so that long titles are cut
 * short instead of stretching every row, and it keeps rows at the top when only a few are visible.
 */
class ListView extends JPanel implements Scrollable
{
	ListView(JComponent list)
	{
		super(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		add(list, BorderLayout.NORTH);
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
}
