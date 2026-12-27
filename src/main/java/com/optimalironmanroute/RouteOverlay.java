package com.optimalironmanroute;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import javax.annotation.Nullable;
import javax.inject.Inject;
import lombok.Setter;
import net.runelite.api.MenuAction;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.LineComponent;

/**
 * The box on the game screen. It only draws what it was last given, so it costs next to nothing each frame.
 */
class RouteOverlay extends OverlayPanel
{
	private static final int WIDTH = 210;

	/** Null while there is nothing to show. Set on the EDT and drawn on the client thread. */
	@Setter
	@Nullable
	private volatile OverlayContent content;

	@Inject
	RouteOverlay(IronmanRoutePlugin plugin)
	{
		super(plugin);
		setPosition(OverlayPosition.TOP_LEFT);
		addMenuEntry(MenuAction.RUNELITE_OVERLAY_CONFIG, OverlayManager.OPTION_CONFIGURE, "Optimal Ironman Route overlay");
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		OverlayContent current = content;
		if (current == null)
		{
			return null;
		}
		panelComponent.setPreferredSize(new Dimension(WIDTH, 0));
		panelComponent.getChildren().add(LineComponent.builder()
			.left(current.getTitle()).leftColor(ColorScheme.BRAND_ORANGE).build());
		for (OverlayContent.Line line : current.getLines())
		{
			panelComponent.getChildren().add(LineComponent.builder()
				.left(line.getText()).leftColor(line.isIntroduction() ? ColorScheme.LIGHT_GRAY_COLOR : Color.WHITE).build());
		}
		return super.render(graphics);
	}
}
