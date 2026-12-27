package com.starkosrs.ironmanroute.ui;

import com.google.common.html.HtmlEscapers;
import com.starkosrs.ironmanroute.KeepList;
import com.starkosrs.ironmanroute.account.Belongings;
import com.starkosrs.ironmanroute.guide.Span;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.QuantityFormatter;

/**
 * The items to hold on to, under the step that needs them next.
 */
class KeepView extends JPanel
{
	private static final int PADDING = 6;
	private static final int ICON_WIDTH = 40;
	private static final int ICON_HEIGHT = 32;
	private static final int TEXT_WIDTH = PluginPanel.PANEL_WIDTH - 2 * PADDING - 2 - ICON_WIDTH;

	private final PanelActions actions;
	@Nullable
	private List<KeepList.Entry> entries;
	private final Map<KeepList.Entry, JLabel> found = new HashMap<>();
	private Belongings belongings = Belongings.UNKNOWN;

	KeepView(PanelActions actions)
	{
		this.actions = actions;
		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);
	}

	void update(List<KeepList.Entry> newEntries)
	{
		if (newEntries.equals(entries))
		{
			return;
		}
		entries = newEntries;
		found.clear();

		// Swapping everything at once: removing visible rows one by one is slow, see RoutePanel.
		JPanel list = new JPanel();
		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		list.setBackground(ColorScheme.DARK_GRAY_COLOR);
		if (entries.isEmpty())
		{
			JLabel empty = new JLabel("<html>Nothing to keep yet. Tick off a task that collects something for later, "
				+ "and it shows up here until you've used it.</html>");
			empty.setBorder(BorderFactory.createEmptyBorder(10, 8, 10, 8));
			empty.setAlignmentX(LEFT_ALIGNMENT);
			list.add(empty);
		}
		String title = null;
		for (int i = 0; i < entries.size(); i++)
		{
			KeepList.Entry entry = entries.get(i);
			if (!entry.getNext().getTitle().equals(title))
			{
				title = entry.getNext().getTitle();
				list.add(buildHeading(title));
			}
			list.add(buildRow(entry));
		}
		removeAll();
		add(list, BorderLayout.CENTER);
		revalidate();
		repaint();
	}

	/** Only changes the lines that say where items are, since those change much more often than the list. */
	void updateBelongings(Belongings newBelongings)
	{
		belongings = newBelongings;
		found.forEach(this::describeFound);
	}

	private void describeFound(KeepList.Entry entry, JLabel label)
	{
		List<Integer> ids = entry.getItem().getIds();
		int carried = belongings.countCarried(ids);
		int banked = belongings.countBanked(ids);
		boolean enough = carried + banked >= entry.getNext().getEnough();

		String text;
		if (carried > 0 && banked > 0)
		{
			text = QuantityFormatter.formatNumber(carried) + " on you, " + QuantityFormatter.formatNumber(banked) + " in your bank";
		}
		else if (carried > 0)
		{
			text = carried == 1 ? "On you" : QuantityFormatter.formatNumber(carried) + " on you";
		}
		else if (banked > 0)
		{
			text = banked == 1 ? "In your bank" : QuantityFormatter.formatNumber(banked) + " in your bank";
		}
		else
		{
			text = "Not found";
		}
		if (!enough && belongings.getBanked() == null)
		{
			label.setText(carried > 0 ? text + ", bank not seen yet" : "Open your bank to check");
			label.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
			return;
		}
		label.setText(text);
		label.setForeground(enough ? ColorScheme.PROGRESS_COMPLETE_COLOR
			: carried + banked > 0 ? ColorScheme.PROGRESS_INPROGRESS_COLOR : ColorScheme.PROGRESS_ERROR_COLOR);
	}

	private static JLabel buildHeading(String title)
	{
		JLabel heading = new JLabel(title);
		heading.setToolTipText(title);
		heading.setFont(FontManager.getRunescapeFont());
		heading.setForeground(ColorScheme.BRAND_ORANGE);
		heading.setBorder(BorderFactory.createEmptyBorder(8, PADDING, 4, PADDING));
		heading.setAlignmentX(LEFT_ALIGNMENT);
		return heading;
	}

	private JPanel buildRow(KeepList.Entry entry)
	{
		JLabel icon = new JLabel();
		icon.setHorizontalAlignment(SwingConstants.LEFT);
		icon.setPreferredSize(new Dimension(ICON_WIDTH, ICON_HEIGHT));
		actions.loadIcon(entry.getItem().getIds().get(0), icon);

		List<Span> name = new ArrayList<>();
		if (entry.getNext().getAmount() != null)
		{
			name.add(new Span(entry.getNext().getAmount() + " x ", null));
		}
		name.add(new Span(entry.getItem().getName(), entry.getItem().getPage()));

		JPanel text = new JPanel();
		text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
		text.setOpaque(false);
		text.add(buildText(name));

		JLabel where = new JLabel();
		where.setFont(FontManager.getRunescapeSmallFont());
		where.setAlignmentX(LEFT_ALIGNMENT);
		describeFound(entry, where);
		// Room for a longer text later on.
		where.setMaximumSize(new Dimension(TEXT_WIDTH, where.getPreferredSize().height));
		found.put(entry, where);
		text.add(where);
		if (!entry.getOthers().isEmpty())
		{
			String others = describeOthers(entry.getOthers());
			icon.setToolTipText(others);
			where.setToolTipText(others);
		}

		JPanel row = new JPanel(new BorderLayout())
		{
			@Override
			public Dimension getMaximumSize()
			{
				return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
			}
		};
		row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		row.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(0, 0, 2, 0, ColorScheme.DARK_GRAY_COLOR),
			BorderFactory.createEmptyBorder(3, PADDING, 3, PADDING)));
		row.setAlignmentX(LEFT_ALIGNMENT);
		row.add(icon, BorderLayout.WEST);
		// Keeps the lines together when the picture is taller.
		JPanel top = new JPanel(new BorderLayout());
		top.setOpaque(false);
		top.add(text, BorderLayout.NORTH);
		row.add(top, BorderLayout.CENTER);
		return row;
	}

	private GuideText buildText(List<Span> spans)
	{
		GuideText text = new GuideText(spans, TEXT_WIDTH, page -> actions.getHelper(page) != null, actions::openPage);
		text.setAlignmentX(LEFT_ALIGNMENT);
		return text;
	}

	/** What to know before using up or dropping the rest. */
	private static String describeOthers(List<KeepList.Need> others)
	{
		return others.stream()
			.map(need -> (need.getAmount() == null ? "" : need.getAmount() + " for ") + HtmlEscapers.htmlEscaper().escape(need.getTitle()))
			.collect(Collectors.joining("<br>", "<html>After this:<br>", "</html>"));
	}
}
