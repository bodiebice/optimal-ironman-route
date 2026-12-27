package com.starkosrs.ironmanroute.ui;

import com.google.common.html.HtmlEscapers;
import com.starkosrs.ironmanroute.guide.Span;
import java.awt.Color;
import java.awt.Dimension;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javax.swing.JEditorPane;
import javax.swing.event.HyperlinkEvent;
import javax.swing.text.DefaultCaret;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.util.ColorUtil;

/**
 * Wrapped guide text with clickable links. Quests are orange, wiki pages are blue.
 */
class GuideText extends JEditorPane
{
	private static final Color WIKI_LINK = new Color(0x8AB4E8);

	private final List<Span> spans;
	private final Predicate<String> opensQuestHelper;
	private final int width;
	private boolean done;

	GuideText(List<Span> spans, int width, Predicate<String> opensQuestHelper, Consumer<String> onLink)
	{
		this.spans = spans;
		this.width = width;
		this.opensQuestHelper = opensQuestHelper;

		setContentType("text/html");
		putClientProperty(HONOR_DISPLAY_PROPERTIES, true);
		setFont(FontManager.getRunescapeSmallFont());
		setEditable(false);
		setFocusable(false);
		setOpaque(false);
		setBorder(null);
		// Otherwise setting text moves the caret, and the list scrolls to wherever that is.
		((DefaultCaret) getCaret()).setUpdatePolicy(DefaultCaret.NEVER_UPDATE);
		addHyperlinkListener(event ->
		{
			// Links hold the index of their span, so odd page names never need escaping.
			String page = spans.get(Integer.parseInt(event.getDescription())).getPage();
			if (event.getEventType() == HyperlinkEvent.EventType.ACTIVATED)
			{
				onLink.accept(page);
			}
			else
			{
				boolean entered = event.getEventType() == HyperlinkEvent.EventType.ENTERED;
				setToolTipText(!entered ? null
					: opensQuestHelper.test(page) ? "Open " + page + " in Quest Helper" : "Open " + page + " on the wiki");
			}
		});
		render();
	}

	/** Greys the text out once its task is done. */
	void setDone(boolean done)
	{
		if (this.done != done)
		{
			this.done = done;
			render();
		}
	}

	private void render()
	{
		Color color = done ? ColorScheme.LIGHT_GRAY_COLOR : ColorScheme.TEXT_COLOR;
		StringBuilder html = new StringBuilder("<html><body style='margin:0;color:")
			.append(ColorUtil.colorToHexCode(color)).append("'>");
		for (int i = 0; i < spans.size(); i++)
		{
			Span span = spans.get(i);
			String text = HtmlEscapers.htmlEscaper().escape(span.getText());
			if (span.getPage() == null)
			{
				html.append(text);
				continue;
			}
			Color link = done ? color : opensQuestHelper.test(span.getPage()) ? ColorScheme.BRAND_ORANGE : WIKI_LINK;
			html.append("<a href='").append(i).append("' style='text-decoration:none;color:")
				.append(ColorUtil.colorToHexCode(link)).append("'>").append(text).append("</a>");
		}
		setText(html.append("</body></html>").toString());

		// HTML only knows its height once it has been given a width to wrap to.
		setPreferredSize(null);
		setSize(width, Short.MAX_VALUE);
		setPreferredSize(new Dimension(width, getPreferredSize().height));
	}
}
