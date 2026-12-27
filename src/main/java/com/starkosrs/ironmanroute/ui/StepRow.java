package com.starkosrs.ironmanroute.ui;

import com.starkosrs.ironmanroute.RouteProgress;
import com.starkosrs.ironmanroute.Training;
import com.starkosrs.ironmanroute.guide.Destination;
import com.starkosrs.ironmanroute.guide.GuideItem;
import com.starkosrs.ironmanroute.guide.GuideStep;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import lombok.Getter;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.ThinProgressBar;

/**
 * A step in the list: always its title, and its tasks and notes while expanded.
 */
class StepRow extends JPanel
{
	private static final int PADDING = 6;
	private static final int INDENT = 10;
	private static final int CHECKBOX_WIDTH = 25;
	private static final int PIN_WIDTH = 18;
	private static final int CONTENT_WIDTH = PluginPanel.PANEL_WIDTH - 2 * PADDING - 2;

	@Getter
	private final GuideStep step;
	private final String searchText;
	private final PanelActions actions;

	private final JLabel titleLabel = new JLabel();
	private final Map<GuideItem, JCheckBox> taskBoxes = new HashMap<>();
	private final Map<GuideItem, GuideText> taskTexts = new HashMap<>();
	private final List<Pin> pins = new ArrayList<>();
	private final JCheckBox objectiveBox = new JCheckBox();
	private final JLabel trainingLabel = new JLabel();
	private final ThinProgressBar trainingBar = new ThinProgressBar();

	/** Built on first use: most of the route's steps are never opened in a session. */
	@Nullable
	private JPanel body;
	private RouteProgress progress;

	StepRow(GuideStep step, PanelActions actions)
	{
		this.step = step;
		this.actions = actions;

		StringBuilder text = new StringBuilder(step.getTitle());
		if (step.getLocation() != null)
		{
			text.append('\n').append(step.getLocation());
		}
		step.getItems().forEach(item -> text.append('\n').append(item.getText()));
		searchText = text.toString().toLowerCase(Locale.ENGLISH);

		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARKER_GRAY_COLOR);
		setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, ColorScheme.DARK_GRAY_COLOR));
		setAlignmentX(LEFT_ALIGNMENT);
		add(buildHeader(), BorderLayout.NORTH);
	}

	@Override
	public Dimension getMaximumSize()
	{
		return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
	}

	boolean matches(String query)
	{
		return searchText.contains(query);
	}

	boolean isExpanded()
	{
		return body != null && body.isVisible();
	}

	void setExpanded(boolean expanded)
	{
		if (expanded && body == null)
		{
			body = buildBody();
			add(body, BorderLayout.CENTER);
			refreshBody();
		}
		if (body != null)
		{
			body.setVisible(expanded);
		}
		revalidate();
	}

	void update(RouteProgress progress, boolean current)
	{
		this.progress = progress;
		boolean complete = progress.isComplete(step);
		titleLabel.setIcon(complete ? StatusIcon.DONE : current ? StatusIcon.CURRENT : StatusIcon.TODO);
		titleLabel.setForeground(complete ? ColorScheme.LIGHT_GRAY_COLOR : current ? ColorScheme.BRAND_ORANGE : Color.WHITE);
		if (body != null)
		{
			refreshBody();
		}
	}

	/** Shows how far along a level to train is. */
	void updateTraining(Training training)
	{
		if (step.getKind() != GuideStep.Kind.TRAIN)
		{
			return;
		}
		String description = progress.isObjectiveDone(step) ? null : training.describe(step, progress.getAccount());
		trainingLabel.setText(description);
		trainingLabel.setVisible(description != null);

		Integer experience = training.getExperience(step);
		trainingBar.setVisible(description != null && experience != null);
		if (experience != null)
		{
			trainingBar.setMaximumValue(Training.getTarget(step));
			trainingBar.setValue(Math.min(experience, Training.getTarget(step)));
			trainingBar.repaint();
		}
	}

	private JPanel buildHeader()
	{
		titleLabel.setText(step.getTitle());
		titleLabel.setToolTipText(step.getTitle());
		titleLabel.setFont(FontManager.getRunescapeFont());
		titleLabel.setIconTextGap(6);

		JPanel header = new JPanel(new BorderLayout());
		header.setOpaque(false);
		header.setBorder(BorderFactory.createEmptyBorder(5, PADDING, 5, PADDING));
		header.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		header.add(titleLabel, BorderLayout.CENTER);

		MouseAdapter mouse = new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				if (SwingUtilities.isLeftMouseButton(e))
				{
					setExpanded(!isExpanded());
				}
				else if (SwingUtilities.isRightMouseButton(e))
				{
					buildMenu().show(e.getComponent(), e.getX(), e.getY());
				}
			}

			@Override
			public void mouseEntered(MouseEvent e)
			{
				setBackground(ColorScheme.DARKER_GRAY_HOVER_COLOR);
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				setBackground(ColorScheme.DARKER_GRAY_COLOR);
			}
		};
		header.addMouseListener(mouse);
		// The tooltip makes the label take mouse events away from the header.
		titleLabel.addMouseListener(mouse);
		return header;
	}

	private JPanel buildBody()
	{
		JPanel panel = new JPanel();
		panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
		panel.setOpaque(false);
		panel.setBorder(BorderFactory.createEmptyBorder(0, PADDING, PADDING, PADDING));

		if (step.getLocation() != null || step.getTo() != null)
		{
			JLabel location = new JLabel(step.getLocation() != null ? step.getLocation() : step.getTo().getName());
			location.setFont(FontManager.getRunescapeSmallFont());
			location.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
			JPanel line = new JPanel(new BorderLayout());
			line.setOpaque(false);
			line.add(location, BorderLayout.CENTER);
			if (step.getTo() != null)
			{
				line.add(buildPin(step.getTo(), () -> progress.needsDirections(step)), BorderLayout.EAST);
			}
			panel.add(alignLeft(line));
			panel.add(Box.createVerticalStrut(4));
		}

		if (step.getNeededFor() != null)
		{
			JLabel reason = new JLabel("For " + step.getNeededFor());
			reason.setToolTipText("The next step that needs this level");
			reason.setFont(FontManager.getRunescapeSmallFont());
			reason.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
			panel.add(alignLeft(reason));
			panel.add(Box.createVerticalStrut(4));
		}

		panel.add(alignLeft(buildButtons()));
		panel.add(Box.createVerticalStrut(4));

		objectiveBox.setOpaque(false);
		objectiveBox.setFont(FontManager.getRunescapeSmallFont());
		objectiveBox.setForeground(Color.WHITE);
		objectiveBox.setBorder(null);
		objectiveBox.setIconTextGap(5);
		objectiveBox.addActionListener(e -> actions.setTicked(step.getId(), objectiveBox.isSelected()));
		panel.add(alignLeft(objectiveBox));
		if (step.getKind() == GuideStep.Kind.TRAIN)
		{
			trainingLabel.setFont(FontManager.getRunescapeSmallFont());
			trainingLabel.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
			trainingLabel.setBorder(BorderFactory.createEmptyBorder(4, 0, 3, 0));
			trainingBar.setForeground(ColorScheme.BRAND_ORANGE);
			panel.add(alignLeft(trainingLabel));
			panel.add(alignLeft(trainingBar));
		}

		for (GuideItem item : step.getItems())
		{
			panel.add(Box.createVerticalStrut(5));
			panel.add(alignLeft(buildItem(item)));
		}
		return panel;
	}

	private JPanel buildItem(GuideItem item)
	{
		int indent = item.getDepth() * INDENT;
		int gutter = item.isTask() ? CHECKBOX_WIDTH : item.isBullet() ? INDENT : 0;
		int pinWidth = item.getTo() != null ? PIN_WIDTH : 0;
		GuideText text = new GuideText(item.getSpans(), CONTENT_WIDTH - indent - gutter - pinWidth,
			page -> actions.getHelper(page) != null, actions::openPage);

		JPanel row = new JPanel(new BorderLayout());
		row.setOpaque(false);
		row.setBorder(BorderFactory.createEmptyBorder(0, indent, 0, 0));
		row.add(text, BorderLayout.CENTER);
		if (item.getTo() != null)
		{
			row.add(buildPin(item.getTo(), () -> progress.needsDirections(step, item)), BorderLayout.EAST);
		}
		if (gutter == 0)
		{
			return row;
		}

		JPanel side = new JPanel(new BorderLayout());
		side.setOpaque(false);
		side.setPreferredSize(new Dimension(gutter, 16));
		row.add(side, BorderLayout.WEST);
		if (item.isTask())
		{
			JCheckBox box = new JCheckBox();
			box.setOpaque(false);
			box.setBorder(null);
			box.getAccessibleContext().setAccessibleName(item.getText());
			box.addActionListener(e -> actions.setTicked(item.getId(), box.isSelected()));
			side.add(box, BorderLayout.NORTH);
			taskBoxes.put(item, box);
			taskTexts.put(item, text);
		}
		else
		{
			JLabel dash = new JLabel("-", SwingConstants.LEFT);
			dash.setFont(FontManager.getRunescapeSmallFont());
			side.add(dash, BorderLayout.NORTH);
		}
		return row;
	}

	private JPanel buildPin(Destination destination, BooleanSupplier needed)
	{
		Pin pin = new Pin(destination, needed);
		pins.add(pin);

		// Keeps its width when the pin is hidden, so finishing a task doesn't rewrap its text.
		JPanel side = new JPanel(new BorderLayout());
		side.setOpaque(false);
		side.setPreferredSize(new Dimension(PIN_WIDTH, 16));
		side.add(pin, BorderLayout.NORTH);
		return side;
	}

	private JPanel buildButtons()
	{
		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		buttons.setOpaque(false);
		if (step.getHelper() != null)
		{
			JButton helper = button("Quest Helper");
			helper.setToolTipText("<html>Opens the Quest Helper plugin.<br>Until it can jump to a quest, search for "
				+ step.getHelper() + " there.</html>");
			helper.addActionListener(e -> actions.openHelper(step.getHelper()));
			buttons.add(helper);
			buttons.add(Box.createHorizontalStrut(4));
		}
		JButton wiki = button("Wiki");
		wiki.setToolTipText("Open " + step.getPage() + " on the wiki");
		wiki.addActionListener(e -> actions.openWiki(step.getPage()));
		buttons.add(wiki);
		buttons.add(Box.createHorizontalStrut(4));

		JButton more = button("More");
		more.addActionListener(e -> buildMenu().show(more, 0, more.getHeight()));
		buttons.add(more);
		return buttons;
	}

	private JPopupMenu buildMenu()
	{
		JPopupMenu menu = new JPopupMenu();
		if (progress.isComplete(step))
		{
			menu.add(menuItem("Clear my ticks in this step", () -> actions.setTicks(progress.withStepCleared(step))));
		}
		else
		{
			menu.add(menuItem("Mark this whole step done", () -> actions.setTicks(progress.withStepDone(step))));
		}
		menu.add(menuItem("I'm up to here: tick all tasks before this",
			() -> actions.setTicks(progress.withEverythingBeforeDone(step))));
		for (Component item : menu.getComponents())
		{
			item.setEnabled(actions.canTick());
		}
		return menu;
	}

	private void refreshBody()
	{
		boolean canTick = actions.canTick();

		boolean confirmed = progress.isConfirmed(step);
		objectiveBox.setText(describeObjective());
		objectiveBox.setSelected(progress.isObjectiveDone(step));
		objectiveBox.setEnabled(canTick && !confirmed);
		objectiveBox.setToolTipText(confirmed ? "Confirmed by the game"
			: step.isTracked() ? "Ticks itself when the game says it's done" : null);

		taskBoxes.forEach((item, box) ->
		{
			boolean done = progress.isTaskDone(item);
			box.setSelected(done);
			taskTexts.get(item).setDone(done);
			box.setEnabled(canTick && !progress.isConfirmed(item));
			box.setToolTipText(item.getGoal() != null ? "Ticks itself from your quest log" : null);
		});

		pins.forEach(Pin::refresh);
	}

	private String describeObjective()
	{
		switch (step.getKind())
		{
			case QUEST:
				return "Quest complete";
			case MINIQUEST:
				return "Miniquest complete";
			case DIARY:
				return "Diary complete";
			case PARTIAL:
				return "Done as far as the guide says";
			case TRAIN:
				return "Level " + step.getGoals().get(0).getLevel() + " reached";
			default:
				return "Unlocked";
		}
	}

	private static JButton button(String text)
	{
		JButton button = new JButton(text);
		button.setFont(FontManager.getRunescapeSmallFont());
		button.setFocusable(false);
		button.setMargin(new Insets(1, 6, 1, 6));
		return button;
	}

	private static JMenuItem menuItem(String text, Runnable action)
	{
		JMenuItem item = new JMenuItem(text);
		item.addActionListener(e -> action.run());
		return item;
	}

	private static <T extends JComponent> T alignLeft(T component)
	{
		component.setAlignmentX(LEFT_ALIGNMENT);
		return component;
	}

	/** Shows the way to a destination, or stops when it already is. */
	private class Pin extends JButton
	{
		private final Destination destination;
		private final BooleanSupplier needed;

		Pin(Destination destination, BooleanSupplier needed)
		{
			this.destination = destination;
			this.needed = needed;
			setRolloverIcon(PinIcon.HOVER);
			setBorder(null);
			setMargin(new Insets(0, 0, 0, 0));
			setContentAreaFilled(false);
			setFocusable(false);
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			getAccessibleContext().setAccessibleName("Directions to " + destination.getName());
			addActionListener(e -> actions.setDirections(isActive() ? null : destination));
		}

		void refresh()
		{
			setVisible(needed.getAsBoolean());
			setIcon(isActive() ? PinIcon.ACTIVE : PinIcon.IDLE);
			setToolTipText(isActive() ? "Stop directions to " + destination.getName()
				: "<html>Show the way to " + destination.getName() + "<br>with the Shortest Path plugin</html>");
		}

		private boolean isActive()
		{
			return actions.getDirections() == destination;
		}
	}
}
