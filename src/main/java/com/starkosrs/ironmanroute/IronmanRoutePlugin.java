package com.starkosrs.ironmanroute;

import com.google.inject.Provides;
import com.starkosrs.ironmanroute.account.AccountReader;
import com.starkosrs.ironmanroute.account.AccountState;
import com.starkosrs.ironmanroute.account.Belongings;
import com.starkosrs.ironmanroute.account.ItemReader;
import com.starkosrs.ironmanroute.guide.Destination;
import com.starkosrs.ironmanroute.guide.Guide;
import com.starkosrs.ironmanroute.guide.GuideItem;
import com.starkosrs.ironmanroute.guide.GuideLoader;
import com.starkosrs.ironmanroute.guide.GuideStep;
import com.starkosrs.ironmanroute.ui.PanelActions;
import com.starkosrs.ironmanroute.ui.RoutePanel;
import java.io.IOException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.InventoryID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.PluginChanged;
import net.runelite.client.events.PluginMessage;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.LinkBrowser;

@PluginDescriptor(
	name = "Ironman Route",
	description = "Follow the OSRS Wiki's optimal ironman quest guide step by step, side tasks included. Unofficial.",
	tags = {"ironman", "quest", "guide", "route", "optimal", "checklist", "wiki"}
)
public class IronmanRoutePlugin extends Plugin
{
	/** Varbits change constantly; checking every quest once every few ticks is soon enough. */
	private static final int TICKS_BETWEEN_READS = 5;
	/** Within this many tiles of a destination, its path ending means the player got there. */
	private static final int ARRIVED_WITHIN = 20;

	@Inject
	private Client client;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private IronmanRouteConfig config;

	@Inject
	private ConfigManager configManager;

	@Inject
	private GuideLoader guideLoader;

	@Inject
	private AccountReader accountReader;

	@Inject
	private ItemReader itemReader;

	@Inject
	private TickStore tickStore;

	@Inject
	private BankStore bankStore;

	@Inject
	private QuestHelperBridge questHelper;

	@Inject
	private ShortestPathBridge shortestPath;

	@Inject
	private Navigator navigator;

	@Inject
	private ItemManager itemManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private RouteOverlay overlay;

	private Guide guide;
	private Set<String> questNames;
	private Set<Integer> keepIds;
	private NavigationButton navigationButton;

	// Client thread only.
	private AccountState lastRead = AccountState.EMPTY;
	private Map<Skill, Integer> lastExperience = Collections.emptyMap();
	private boolean accountChanged;
	private int ticksSinceRead;
	private boolean itemsChanged;
	private boolean bankChanged;
	private Map<Integer, Integer> lastCarried = Collections.emptyMap();
	@Nullable
	private Map<Integer, Integer> lastBank;

	// EDT only. The panel is null while the plugin is off.
	@Nullable
	private RoutePanel panel;
	private AccountState account = AccountState.EMPTY;
	private Training training = Training.UNKNOWN;
	private Belongings belongings = Belongings.UNKNOWN;
	private RouteProgress progress;
	@Nullable
	private String profile;
	private Set<String> ticks = Collections.emptySet();
	@Nullable
	private Set<String> undoTicks;

	@Provides
	IronmanRouteConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(IronmanRouteConfig.class);
	}

	@Override
	protected void startUp() throws IOException
	{
		guide = guideLoader.load();
		questNames = guide.getQuestNames();
		keepIds = guide.getKeepIds();
		forgetAccount();
		ticksSinceRead = 0;

		account = AccountState.EMPTY;
		training = Training.UNKNOWN;
		panel = new RoutePanel(guide, new Actions());
		loadTicks();

		navigationButton = NavigationButton.builder()
			.tooltip("Ironman Route")
			.icon(ImageUtil.loadImageResource(IronmanRoutePlugin.class, "panel_icon.png"))
			.priority(8)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navigationButton);
		overlayManager.add(overlay);
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		overlay.setContent(null);
		clientToolbar.removeNavigation(navigationButton);
		navigationButton = null;
		panel = null;
		navigator.stop();
	}

	private void forgetAccount()
	{
		lastRead = AccountState.EMPTY;
		lastExperience = Collections.emptyMap();
		accountChanged = true;
		lastCarried = Collections.emptyMap();
		lastBank = null;
		itemsChanged = true;
		bankChanged = true;
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		accountChanged = true;
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		accountChanged = true;
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		int container = event.getContainerId();
		if (container == InventoryID.INV || container == InventoryID.WORN)
		{
			itemsChanged = true;
		}
		else if (container == InventoryID.BANK)
		{
			// Right away, in case it closes this tick. When it just opened, the next tick is soon enough.
			bankChanged = true;
			readBank();
		}
	}

	private void readItems()
	{
		if (itemsChanged)
		{
			itemsChanged = false;
			Map<Integer, Integer> carried = itemReader.readCarried(keepIds);
			if (!carried.equals(lastCarried))
			{
				lastCarried = carried;
				SwingUtilities.invokeLater(() -> setBelongings(new Belongings(carried, belongings.getBanked())));
			}
		}
		if (bankChanged)
		{
			readBank();
		}
	}

	private void readBank()
	{
		Map<Integer, Integer> bank = itemReader.readBank(keepIds);
		if (bank == null)
		{
			return;
		}
		bankChanged = false;
		if (!bank.equals(lastBank))
		{
			lastBank = bank;
			String owner = tickStore.getProfile();
			SwingUtilities.invokeLater(() ->
			{
				if (owner != null && owner.equals(profile))
				{
					bankStore.save(owner, bank);
					setBelongings(new Belongings(belongings.getCarried(), bank));
				}
			});
		}
	}

	private void setBelongings(Belongings newBelongings)
	{
		belongings = newBelongings;
		if (panel != null)
		{
			panel.updateBelongings(belongings);
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGING_IN)
		{
			// Quest states arrive over the first few ticks.
			ticksSinceRead = 0;
			accountChanged = true;
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		shortestPath.check();
		readItems();
		if (++ticksSinceRead < TICKS_BETWEEN_READS || !accountChanged)
		{
			return;
		}
		ticksSinceRead = 0;
		accountChanged = false;

		AccountState state = accountReader.read(questNames, lastRead);
		if (!state.equals(lastRead))
		{
			lastRead = state;
			SwingUtilities.invokeLater(() -> onAccountRead(state));
		}

		Map<Skill, Integer> experience = accountReader.readExperience();
		if (!experience.equals(lastExperience))
		{
			lastExperience = experience;
			SwingUtilities.invokeLater(() ->
			{
				training = new Training(experience);
				updateTraining();
			});
		}
	}

	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
	{
		forgetAccount();
		SwingUtilities.invokeLater(() ->
		{
			account = AccountState.EMPTY;
			training = Training.UNKNOWN;
			navigator.stop();
			loadTicks();
		});
	}

	@Subscribe
	public void onPluginChanged(PluginChanged event)
	{
		// A message that another plugin is needed may no longer be true.
		SwingUtilities.invokeLater(this::updatePanel);
	}

	@Subscribe
	public void onPluginMessage(PluginMessage message)
	{
		shortestPath.onMessage(message,
			shown -> SwingUtilities.invokeLater(() ->
			{
				navigator.onShown(shown);
				updatePanel();
			}),
			gone ->
			{
				boolean arrived = isNear(gone);
				SwingUtilities.invokeLater(() ->
				{
					navigator.onGone(gone, arrived);
					updatePanel();
				});
			});
	}

	private boolean isNear(Destination destination)
	{
		Player player = client.getLocalPlayer();
		return player != null && player.getWorldLocation().distanceTo2D(destination.getPoint()) <= ARRIVED_WITHIN;
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (IronmanRouteConfig.GROUP.equals(event.getGroup()) && !TickStore.KEY.equals(event.getKey())
			&& !BankStore.KEY.equals(event.getKey()))
		{
			SwingUtilities.invokeLater(this::updatePanel);
		}
	}

	private void loadTicks()
	{
		profile = tickStore.getProfile();
		ticks = tickStore.load(profile);
		undoTicks = null;
		setBelongings(new Belongings(Collections.emptyMap(), bankStore.load(profile)));
		updatePanel();
	}

	private void saveTicks(Set<String> newTicks, @Nullable Set<String> undo)
	{
		// The profile the ticks were loaded for, in case another account has logged in since.
		tickStore.save(Objects.requireNonNull(profile), newTicks);
		ticks = newTicks;
		undoTicks = undo;
		updatePanel();
	}

	private void onAccountRead(AccountState state)
	{
		if (panel == null)
		{
			return;
		}
		RouteProgress before = progress;
		account = state;
		updatePanel();

		// The first read after logging in is news to us, but not to the player.
		GuideStep step = before.getCurrentStep();
		if (!before.getAccount().equals(AccountState.EMPTY) && step != null
			&& !before.isObjectiveDone(step) && progress.isObjectiveDone(step))
		{
			continueDirections(step, null);
		}
	}

	private void continueDirections(GuideStep step, @Nullable GuideItem task)
	{
		if (config.continueDirections() && client.getGameState() == GameState.LOGGED_IN)
		{
			navigator.advance(progress, step, task);
		}
	}

	private void updatePanel()
	{
		if (panel == null)
		{
			return;
		}
		progress = new RouteProgress(guide, ticks, account);
		navigator.update(progress);
		panel.update(progress, config.showCompleted());
		updateTraining();
	}

	/** Experience changes too often to go through the whole route each time. */
	private void updateTraining()
	{
		if (panel == null)
		{
			return;
		}
		panel.updateTraining(training);
		// Before the account is read, every account looks like a new one.
		overlay.setContent(config.showOverlay() && !account.equals(AccountState.EMPTY)
			? OverlayContent.of(progress, training, config.overlayTasks())
			: null);
	}

	private class Actions implements PanelActions
	{
		@Override
		public boolean canTick()
		{
			return profile != null;
		}

		@Override
		public void setTicked(String id, boolean ticked)
		{
			Set<String> newTicks = new HashSet<>(ticks);
			if (ticked)
			{
				newTicks.add(id);
			}
			else
			{
				newTicks.remove(id);
			}
			setTicks(newTicks);

			if (ticked)
			{
				GuideStep step = guide.getStepWith(id);
				GuideItem task = step.getItems().stream().filter(item -> id.equals(item.getId())).findFirst().orElse(null);
				continueDirections(step, task);
			}
		}

		@Override
		public void setTicks(Set<String> newTicks)
		{
			saveTicks(newTicks, ticks);
		}

		@Override
		public boolean canUndo()
		{
			return undoTicks != null;
		}

		@Override
		public void undo()
		{
			saveTicks(undoTicks, null);
		}

		@Override
		public String getHelper(String page)
		{
			return guide.getHelperForPage(page);
		}

		@Override
		public void openPage(String page)
		{
			String helper = getHelper(page);
			if (helper == null || !questHelper.open(helper))
			{
				openWiki(page);
			}
		}

		@Override
		public void openHelper(String helper)
		{
			// Takes away what an earlier click may have said.
			updatePanel();
			if (!questHelper.open(helper))
			{
				panel.showMessage("Quest Helper isn't running. Install it from the Plugin Hub, or turn it on.");
			}
		}

		@Override
		public void openWiki(String page)
		{
			LinkBrowser.browse(WikiLinks.toUrl(page));
		}

		@Override
		public void openUrl(String url)
		{
			LinkBrowser.browse(url);
		}

		@Nullable
		@Override
		public Destination getDirections()
		{
			return navigator.getDestination();
		}

		@Override
		public void setDirections(@Nullable Destination destination)
		{
			if (destination == null)
			{
				navigator.stop();
			}
			else if (!shortestPath.isAvailable())
			{
				panel.showMessage("Directions need the Shortest Path plugin. Install it from the Plugin Hub, or turn it on.");
				return;
			}
			else if (client.getGameState() != GameState.LOGGED_IN)
			{
				panel.showMessage("Log in to get directions.");
				return;
			}
			else
			{
				navigator.start(destination);
			}
			updatePanel();
		}

		@Override
		public void loadIcon(int item, JLabel label)
		{
			itemManager.getImage(item).addTo(label);
		}

		@Override
		public void setShowCompleted(boolean showCompleted)
		{
			config.setShowCompleted(showCompleted);
		}
	}
}
