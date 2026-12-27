package com.starkosrs.ironmanroute.ui;

import com.starkosrs.ironmanroute.KeepList;
import com.starkosrs.ironmanroute.RouteProgress;
import com.starkosrs.ironmanroute.Training;
import com.starkosrs.ironmanroute.account.Belongings;
import com.starkosrs.ironmanroute.guide.Destination;
import com.starkosrs.ironmanroute.guide.Guide;
import com.starkosrs.ironmanroute.guide.GuideStep;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.IconTextField;
import net.runelite.client.ui.components.ThinProgressBar;
import net.runelite.client.ui.components.materialtabs.MaterialTab;
import net.runelite.client.ui.components.materialtabs.MaterialTabGroup;

/**
 * The sidebar: overall progress on top, then either the route with the current step open, or the items to keep.
 */
public class RoutePanel extends PluginPanel
{
	/**
	 * Next to a heavyweight component like the game canvas, removing a visible component makes Java re-examine
	 * its siblings. With every row in one container, turning the plugin off froze the client for 2-3 seconds.
	 */
	private static final int ROWS_PER_BLOCK = 15;
	private static final String ROUTE = "Route";
	private static final String KEEP = "Items to keep";

	private final PanelActions actions;
	private final List<StepRow> rows = new ArrayList<>();

	private final JLabel progressLabel = new JLabel();
	private final ThinProgressBar progressBar = new ThinProgressBar();
	private final JLabel messageLabel = new JLabel();
	private final JPanel directionsLine = new JPanel(new BorderLayout(5, 0));
	private final JLabel directionsLabel = new JLabel();
	private final IconTextField search = new IconTextField();
	private final JCheckBox completedBox = new JCheckBox("Show completed");
	private final JButton undoButton = new JButton("Undo");
	private final JPanel list = new JPanel();
	private final JLabel emptyLabel = new JLabel();
	private final MaterialTabGroup tabs = new MaterialTabGroup();
	private final MaterialTab keepTab = new MaterialTab(KEEP, tabs, null);
	private final JPanel cards = new JPanel(new CardLayout());
	private final KeepView keepView;

	@Nullable
	private GuideStep currentStep;
	private RouteProgress progress;
	private boolean showCompleted;

	public RoutePanel(Guide guide, PanelActions actions)
	{
		super(false);
		this.actions = actions;
		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		list.setBackground(ColorScheme.DARK_GRAY_COLOR);
		emptyLabel.setBorder(BorderFactory.createEmptyBorder(10, 8, 10, 8));
		emptyLabel.setAlignmentX(LEFT_ALIGNMENT);
		list.add(emptyLabel);
		JPanel block = null;
		for (GuideStep step : guide.getSteps())
		{
			if (rows.size() % ROWS_PER_BLOCK == 0)
			{
				block = new JPanel();
				block.setLayout(new BoxLayout(block, BoxLayout.Y_AXIS));
				block.setBackground(ColorScheme.DARK_GRAY_COLOR);
				block.setAlignmentX(LEFT_ALIGNMENT);
				list.add(block);
			}
			StepRow row = new StepRow(step, actions);
			rows.add(row);
			block.add(row);
		}

		JPanel route = new JPanel(new BorderLayout());
		route.setBackground(ColorScheme.DARK_GRAY_COLOR);
		route.add(buildFilters(), BorderLayout.NORTH);
		route.add(scroll(list), BorderLayout.CENTER);
		keepView = new KeepView(actions);
		cards.add(route, ROUTE);
		cards.add(scroll(keepView), KEEP);

		JPanel body = new JPanel(new BorderLayout());
		body.setBackground(ColorScheme.DARK_GRAY_COLOR);
		body.add(buildTabs(), BorderLayout.NORTH);
		body.add(cards, BorderLayout.CENTER);

		add(buildHeader(), BorderLayout.NORTH);
		add(body, BorderLayout.CENTER);
		add(buildFooter(guide.getSource()), BorderLayout.SOUTH);
	}

	public void update(RouteProgress progress, boolean showCompleted)
	{
		this.progress = progress;
		this.showCompleted = showCompleted;
		GuideStep previous = currentStep;
		currentStep = progress.getCurrentStep();

		int total = rows.size();
		int complete = (int) progress.countComplete();
		progressLabel.setText(complete + " of " + total + " steps done");
		progressBar.setMaximumValue(total);
		progressBar.setValue(complete);
		completedBox.setSelected(showCompleted);
		undoButton.setEnabled(actions.canUndo());
		showMessage(actions.canTick() ? null : "You're not logged in. Progress is saved for each character, so ticking starts once you log in.");

		Destination directions = actions.getDirections();
		directionsLine.setVisible(directions != null);
		if (directions != null)
		{
			directionsLabel.setText(directions.getName());
			directionsLabel.setToolTipText("Showing the way to " + directions.getName());
		}

		updateKeepView();

		StepRow currentRow = null;
		for (StepRow row : rows)
		{
			boolean current = row.getStep() == currentStep;
			row.update(progress, current);
			if (current)
			{
				currentRow = row;
			}
			else if (row.getStep() == previous)
			{
				row.setExpanded(false);
			}
		}
		filterRows();

		if (currentRow != null && currentStep != previous)
		{
			currentRow.setExpanded(true);
			scrollTo(currentRow);
		}
	}

	public void updateTraining(Training training)
	{
		rows.forEach(row -> row.updateTraining(training));
	}

	public void updateBelongings(Belongings belongings)
	{
		keepView.updateBelongings(belongings);
	}

	private void updateKeepView()
	{
		List<KeepList.Entry> entries = KeepList.of(progress);
		keepTab.setText(entries.isEmpty() ? KEEP : KEEP + " (" + entries.size() + ")");
		if (keepTab.isSelected())
		{
			keepView.update(entries);
		}
	}

	/**
	 * Shows a line under the header until the next update, or hides it when null.
	 */
	public void showMessage(@Nullable String message)
	{
		messageLabel.setText(message == null ? "" : "<html>" + message + "</html>");
		messageLabel.setVisible(message != null);
	}

	private void filterRows()
	{
		String query = search.getText().trim().toLowerCase(Locale.ENGLISH);
		boolean anyVisible = false;
		for (StepRow row : rows)
		{
			// A search covers the whole route: "where did I need silk?" is often about a past step.
			boolean visible = query.isEmpty()
				? showCompleted || !progress.isComplete(row.getStep())
				: row.matches(query);
			row.setVisible(visible);
			anyVisible |= visible;
		}
		emptyLabel.setText(query.isEmpty() ? "You've finished the whole route!" : "No steps mention that.");
		emptyLabel.setVisible(!anyVisible);
		list.revalidate();
		list.repaint();
	}

	private void scrollTo(JComponent row)
	{
		SwingUtilities.invokeLater(() ->
		{
			// Rows that were just shown or opened have no position until they are laid out.
			validate();
			row.scrollRectToVisible(new Rectangle(0, 0, 1, list.getVisibleRect().height));
		});
	}

	private static JScrollPane scroll(JComponent content)
	{
		JScrollPane scroll = new JScrollPane(new ListView(content),
			ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		scroll.setBorder(null);
		return scroll;
	}

	private MaterialTabGroup buildTabs()
	{
		MaterialTab routeTab = new MaterialTab(ROUTE, tabs, null);
		routeTab.setOnSelectEvent(() -> show(ROUTE));
		keepTab.setOnSelectEvent(() -> show(KEEP));
		tabs.addTab(routeTab);
		tabs.addTab(keepTab);
		tabs.select(routeTab);
		// Its items may have changed while it was hidden.
		keepTab.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				updateKeepView();
			}
		});
		return tabs;
	}

	private boolean show(String card)
	{
		((CardLayout) cards.getLayout()).show(cards, card);
		return true;
	}

	private JPanel buildHeader()
	{
		JLabel title = new JLabel("Ironman Route");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Color.WHITE);

		progressLabel.setFont(FontManager.getRunescapeSmallFont());
		progressBar.setForeground(ColorScheme.PROGRESS_COMPLETE_COLOR);
		messageLabel.setFont(FontManager.getRunescapeSmallFont());
		messageLabel.setForeground(ColorScheme.BRAND_ORANGE);

		directionsLabel.setFont(FontManager.getRunescapeSmallFont());
		directionsLabel.setForeground(Color.WHITE);
		directionsLabel.setIcon(PinIcon.ACTIVE);
		JButton stopButton = new JButton("Stop");
		stopButton.setFont(FontManager.getRunescapeSmallFont());
		stopButton.setFocusable(false);
		stopButton.setToolTipText("Stop showing directions");
		stopButton.addActionListener(e -> actions.setDirections(null));
		directionsLine.setOpaque(false);
		directionsLine.add(directionsLabel, BorderLayout.CENTER);
		directionsLine.add(stopButton, BorderLayout.EAST);

		return stack(title, progressLabel, progressBar, messageLabel, directionsLine);
	}

	private JPanel buildFilters()
	{
		search.setIcon(IconTextField.Icon.SEARCH);
		search.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		search.setHoverBackgroundColor(ColorScheme.DARKER_GRAY_HOVER_COLOR);
		search.setPreferredSize(new Dimension(PANEL_WIDTH, 28));
		search.getDocument().addDocumentListener(new DocumentListener()
		{
			@Override
			public void insertUpdate(DocumentEvent e)
			{
				filterRows();
			}

			@Override
			public void removeUpdate(DocumentEvent e)
			{
				filterRows();
			}

			@Override
			public void changedUpdate(DocumentEvent e)
			{
				filterRows();
			}
		});

		completedBox.setOpaque(false);
		completedBox.setBorder(null);
		completedBox.setFont(FontManager.getRunescapeSmallFont());
		completedBox.addActionListener(e -> actions.setShowCompleted(completedBox.isSelected()));
		undoButton.setFont(FontManager.getRunescapeSmallFont());
		undoButton.setFocusable(false);
		undoButton.setToolTipText("Undo your last tick");
		undoButton.addActionListener(e -> actions.undo());

		JPanel options = new JPanel(new BorderLayout());
		options.setOpaque(false);
		options.add(completedBox, BorderLayout.WEST);
		options.add(undoButton, BorderLayout.EAST);

		return stack(search, options);
	}

	private static JPanel stack(JComponent... components)
	{
		JPanel stack = new JPanel();
		stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
		stack.setBackground(ColorScheme.DARK_GRAY_COLOR);
		stack.setBorder(BorderFactory.createEmptyBorder(8, 8, 3, 8));
		for (JComponent component : components)
		{
			component.setAlignmentX(LEFT_ALIGNMENT);
			stack.add(component);
			stack.add(Box.createVerticalStrut(5));
		}
		return stack;
	}

	private JLabel buildFooter(Guide.Source source)
	{
		JLabel footer = new JLabel("<html>Unofficial. Guide text from the <font color='#8AB4E8'>OSRS Wiki</font>, "
			+ source.getDate() + ", " + source.getLicense() + "</html>");
		footer.setFont(FontManager.getRunescapeSmallFont());
		footer.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		footer.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
		footer.setToolTipText("Open the guide on the wiki");
		footer.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		footer.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				actions.openUrl(source.getUrl());
			}
		});
		return footer;
	}
}
