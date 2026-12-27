package com.starkosrs.ironmanroute.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.Icon;
import lombok.RequiredArgsConstructor;
import net.runelite.client.ui.ColorScheme;

/**
 * Marks a step as done, current or still to do. The shapes differ as well as the colours.
 */
@RequiredArgsConstructor
enum StatusIcon implements Icon
{
	DONE(ColorScheme.PROGRESS_COMPLETE_COLOR),
	CURRENT(ColorScheme.BRAND_ORANGE),
	TODO(ColorScheme.LIGHT_GRAY_COLOR);

	private static final int SIZE = 10;

	private final Color color;

	@Override
	public void paintIcon(Component c, Graphics graphics, int x, int y)
	{
		Graphics2D g = (Graphics2D) graphics.create();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		g.translate(x, y);
		g.setColor(color);
		switch (this)
		{
			case DONE:
				g.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.drawPolyline(new int[]{1, 4, 9}, new int[]{5, 8, 2}, 3);
				break;
			case CURRENT:
				g.fillPolygon(new int[]{2, 9, 2}, new int[]{0, 5, 10}, 3);
				break;
			default:
				g.drawOval(1, 1, 7, 7);
		}
		g.dispose();
	}

	@Override
	public int getIconWidth()
	{
		return SIZE;
	}

	@Override
	public int getIconHeight()
	{
		return SIZE;
	}
}
