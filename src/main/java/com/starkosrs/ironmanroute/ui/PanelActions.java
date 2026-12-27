package com.starkosrs.ironmanroute.ui;

import com.starkosrs.ironmanroute.guide.Destination;
import java.util.Set;
import javax.annotation.Nullable;
import javax.swing.JLabel;

/**
 * What the panel asks of the plugin. Always called on the EDT.
 */
public interface PanelActions
{
	/** Whether there is an account to save ticks for. */
	boolean canTick();

	void setTicked(String id, boolean ticked);

	void setTicks(Set<String> ticks);

	boolean canUndo();

	void undo();

	/** Quest Helper's name for the quest on a wiki page, or null when it isn't a quest it knows. */
	@Nullable
	String getHelper(String page);

	/** Opens a page mentioned in the guide: a quest in Quest Helper, anything else on the wiki. */
	void openPage(String page);

	void openHelper(String helper);

	void openWiki(String page);

	void openUrl(String url);

	/** Where directions are being shown to, if anywhere. */
	@Nullable
	Destination getDirections();

	/** Shows the way somewhere, or nowhere when null. */
	void setDirections(@Nullable Destination destination);

	/** Puts an item's picture on a label, once it has loaded. */
	void loadIcon(int item, JLabel label);

	void setShowCompleted(boolean showCompleted);
}
