package com.starkosrs.ironmanroute.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import javax.swing.Icon;
import lombok.RequiredArgsConstructor;
import net.runelite.client.ui.ColorScheme;

/**
 * A map pin, for the button that shows the way to a task.
 */
@RequiredArgsConstructor
enum PinIcon implements Icon
{
	IDLE(ColorScheme.LIGHT_GRAY_COLOR),
	HOVER(Color.WHITE),
	ACTIVE(ColorScheme.BRAND_ORANGE);

	private static final int WIDTH = 10;
	private static final int HEIGHT = 13;
	private static final Area SHAPE = shape();

	private final Color color;

	private static Area shape()
	{
		Path2D point = new Path2D.Double();
		point.moveTo(1, 6.5);
		point.lineTo(5, 13);
		point.lineTo(9, 6.5);
		point.closePath();
		Area shape = new Area(new Ellipse2D.Double(0.5, 0, 9, 9));
		shape.add(new Area(point));
		shape.subtract(new Area(new Ellipse2D.Double(3.25, 2.75, 3.5, 3.5)));
		return shape;
	}

	@Override
	public void paintIcon(Component c, Graphics graphics, int x, int y)
	{
		Graphics2D g = (Graphics2D) graphics.create();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		g.translate(x, y);
		g.setColor(color);
		g.fill(SHAPE);
		g.dispose();
	}

	@Override
	public int getIconWidth()
	{
		return WIDTH;
	}

	@Override
	public int getIconHeight()
	{
		return HEIGHT;
	}
}
