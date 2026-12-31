package com.tfagearchecker;

import com.google.inject.Provides;
import com.tfagearchecker.model.EquippedItem;
import com.tfagearchecker.model.PlayerSource;
import com.tfagearchecker.model.TrackedPlayer;
import com.tfagearchecker.service.ChatHistoryTracker;
import com.tfagearchecker.service.FreezeDetector;
import com.tfagearchecker.service.TfaBoardParser;
import com.tfagearchecker.ui.TfaGearCheckerPanel;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.ItemComposition;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.Player;
import net.runelite.api.PlayerComposition;
import net.runelite.api.WorldView;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.kit.KitType;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.Text;

@Slf4j
@PluginDescriptor(
	name = "TFA Gear Checker",
	description = "Inspects equipped gear, detected role tags, and recent chat messages of applicants and party members in The Fractured Archive.",
	tags = {"tfa", "fractured archive", "raids 4", "raid", "party", "gear", "checker"}
)
public class TfaGearCheckerPlugin extends Plugin
{
	private static final String CHECK_GEAR_OPTION = "Check Gear";
	private static final int CHAT_PRUNE_INTERVAL_TICKS = 50;
	private static final Pattern APPLY_GAME_MESSAGE_PATTERN = Pattern.compile(
		"^(.+?) has applied to join your party\\.?$",
		Pattern.CASE_INSENSITIVE
	);

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private ItemManager itemManager;

	@Inject
	private TfaGearCheckerConfig config;

	private final ChatHistoryTracker chatHistoryTracker = new ChatHistoryTracker();

	// Preserves the last seen equipment snapshot per normalized player name.
	private final Map<String, List<EquippedItem>> cachedGearByPlayer = new HashMap<>();

	// Players manually added via right-click "Check Gear" (normalizedName -> displayName).
	private final Map<String, String> manualPlayers = new LinkedHashMap<>();

	// Last board-derived names (used when clearOnBoardClose is false).
	private final Map<String, String> lastBoardApplicants = new LinkedHashMap<>();
	private final Map<String, String> lastBoardMembers = new LinkedHashMap<>();

	private TfaGearCheckerPanel panel;
	private NavigationButton navButton;

	private boolean navButtonAdded;
	private boolean wasBoardOpen;
	private int tickCounter;
	private List<TrackedPlayer> lastRenderedSnapshot = Collections.emptyList();
	private final Set<String> knownApplicantNames = new HashSet<>();

	@Provides
	TfaGearCheckerConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(TfaGearCheckerConfig.class);
	}

	@Override
	protected void startUp()
	{
		panel = new TfaGearCheckerPanel(
			itemManager,
			config,
			this::removeManualPlayer,
			this::clearAllTrackedPlayers
		);

		BufferedImage icon = loadPanelIcon();
		navButton = NavigationButton.builder()
			.tooltip("TFA Gear Checker")
			.icon(icon)
			.priority(7)
			.panel(panel)
			.build();

		navButtonAdded = false;
		wasBoardOpen = false;
		tickCounter = 0;
		lastRenderedSnapshot = Collections.emptyList();
	}

	@Override
	protected void shutDown()
	{
		hideNavButton();
		navButton = null;
		panel = null;
		chatHistoryTracker.clear();
		cachedGearByPlayer.clear();
		manualPlayers.clear();
		lastBoardApplicants.clear();
		lastBoardMembers.clear();
		knownApplicantNames.clear();
		lastRenderedSnapshot = Collections.emptyList();
		wasBoardOpen = false;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		GameState state = event.getGameState();
		if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING)
		{
			cachedGearByPlayer.clear();
			lastBoardApplicants.clear();
			lastBoardMembers.clear();
			knownApplicantNames.clear();
			manualPlayers.clear();
			wasBoardOpen = false;
			pushSnapshotIfChanged(Collections.emptyList(), null, true);
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!TfaGearCheckerConfig.GROUP.equals(event.getGroup()))
		{
			return;
		}
		clientThread.invokeLater(() -> refreshTrackedPlayers(null, true));
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		ChatMessageType type = event.getType();
		String message = event.getMessage();
		if (message == null)
		{
			return;
		}

		if (type == ChatMessageType.GAMEMESSAGE || type == ChatMessageType.SPAM)
		{
			handleApplyGameMessage(message);
			return;
		}

		if (type != ChatMessageType.PUBLICCHAT
			&& type != ChatMessageType.MODCHAT
			&& type != ChatMessageType.AUTOTYPER)
		{
			return;
		}

		String sender = event.getName();
		if (sender == null)
		{
			return;
		}

		chatHistoryTracker.recordMessage(sender, message, System.currentTimeMillis());
	}

	private void handleApplyGameMessage(String rawMessage)
	{
		if (!config.checkApplicants())
		{
			return;
		}
		if (!TfaBoardParser.isLobbyHudOpen(client) && !TfaBoardParser.isPartyDetailsOpen(client))
		{
			return;
		}

		String cleaned = Text.sanitize(Text.removeTags(rawMessage)).trim();
		Matcher matcher = APPLY_GAME_MESSAGE_PATTERN.matcher(cleaned);
		if (!matcher.matches())
		{
			return;
		}

		String applicantName = TfaBoardParser.sanitizePlayerCandidate(matcher.group(1));
		if (applicantName == null)
		{
			return;
		}

		String norm = ChatHistoryTracker.normalizeName(applicantName);
		if (norm.isEmpty() || norm.equals(getLocalPlayerNormalizedName()))
		{
			return;
		}

		lastBoardApplicants.putIfAbsent(norm, applicantName);
		refreshTrackedPlayers(norm, true);
	}

	@Subscribe
	public void onMenuEntryAdded(MenuEntryAdded event)
	{
		if (!config.addCheckGearMenu())
		{
			return;
		}

		// Attach once per player menu (next to Follow).
		if (!"Follow".equals(event.getOption()))
		{
			return;
		}

		Player targetPlayer = event.getMenuEntry() != null
			? event.getMenuEntry().getPlayer()
			: findPlayerById(event.getIdentifier());
		if (targetPlayer == null || targetPlayer.getName() == null)
		{
			return;
		}

		if (config.menuOnlyInLobby()
			&& !TfaBoardParser.isLobbyHudOpen(client)
			&& !TfaBoardParser.isPartyDetailsOpen(client))
		{
			return;
		}

		final String targetName = Text.sanitize(Text.removeTags(targetPlayer.getName())).trim();
		if (targetName.isEmpty())
		{
			return;
		}

		MenuEntry entry = client.getMenu().createMenuEntry(-1);
		entry.setOption(CHECK_GEAR_OPTION);
		entry.setTarget(event.getTarget());
		entry.setType(MenuAction.RUNELITE);
		entry.setIdentifier(event.getIdentifier());
		entry.onClick(e -> inspectPlayerManually(targetName));
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		tickCounter++;
		long nowMs = System.currentTimeMillis();
		if (tickCounter % CHAT_PRUNE_INTERVAL_TICKS == 0)
		{
			long ttlMs = TimeUnit.MINUTES.toMillis(config.messageHistoryMinutes());
			chatHistoryTracker.pruneExpired(ttlMs, nowMs);
		}

		boolean boardOpen = TfaBoardParser.isPartyDetailsOpen(client);

		if (!boardOpen && wasBoardOpen && config.clearOnBoardClose())
		{
			lastBoardApplicants.clear();
			lastBoardMembers.clear();
		}

		wasBoardOpen = boardOpen;

		if (boardOpen)
		{
			syncBoardLists();
		}

		refreshTrackedPlayers(null, false);
	}

	private void syncBoardLists()
	{
		String localNameNorm = getLocalPlayerNormalizedName();

		lastBoardApplicants.clear();
		if (config.checkApplicants())
		{
			for (String name : TfaBoardParser.readApplicantNames(client))
			{
				String norm = ChatHistoryTracker.normalizeName(name);
				if (!norm.isEmpty() && !norm.equals(localNameNorm))
				{
					lastBoardApplicants.putIfAbsent(norm, name);
				}
			}
		}

		lastBoardMembers.clear();
		if (config.checkPartyMembers())
		{
			for (String name : TfaBoardParser.readMemberNames(client))
			{
				String norm = ChatHistoryTracker.normalizeName(name);
				if (!norm.isEmpty() && !norm.equals(localNameNorm))
				{
					lastBoardMembers.putIfAbsent(norm, name);
				}
			}
		}
	}

	private void inspectPlayerManually(String displayName)
	{
		String norm = ChatHistoryTracker.normalizeName(displayName);
		if (norm.isEmpty())
		{
			return;
		}
		manualPlayers.put(norm, displayName);
		refreshTrackedPlayers(norm, true);
		showNavButton(true);
	}

	private void removeManualPlayer(String normalizedName)
	{
		clientThread.invokeLater(() -> {
			manualPlayers.remove(normalizedName);
			refreshTrackedPlayers(null, true);
		});
	}

	private void clearAllTrackedPlayers()
	{
		clientThread.invokeLater(() -> {
			manualPlayers.clear();
			lastBoardApplicants.clear();
			lastBoardMembers.clear();
			knownApplicantNames.clear();
			refreshTrackedPlayers(null, true);
		});
	}

	private void refreshTrackedPlayers(String preferredSelection, boolean forceUiUpdate)
	{
		Map<String, Player> nearbyByNorm = indexNearbyPlayers();
		long nowMs = System.currentTimeMillis();
		long ttlMs = TimeUnit.MINUTES.toMillis(config.messageHistoryMinutes());
		int msgLimit = config.messageSlotsCount();

		// Order: Applicants -> Party Members -> Manual Inspections (deduplicated).
		Map<String, TrackedPlayer> ordered = new LinkedHashMap<>();

		if (config.checkApplicants())
		{
			for (Map.Entry<String, String> entry : lastBoardApplicants.entrySet())
			{
				ordered.putIfAbsent(
					entry.getKey(),
					buildTrackedPlayer(entry.getValue(), entry.getKey(), PlayerSource.APPLICANT, nearbyByNorm, msgLimit, ttlMs, nowMs)
				);
			}
		}

		if (config.checkPartyMembers())
		{
			for (Map.Entry<String, String> entry : lastBoardMembers.entrySet())
			{
				ordered.putIfAbsent(
					entry.getKey(),
					buildTrackedPlayer(entry.getValue(), entry.getKey(), PlayerSource.PARTY_MEMBER, nearbyByNorm, msgLimit, ttlMs, nowMs)
				);
			}
		}

		for (Map.Entry<String, String> entry : manualPlayers.entrySet())
		{
			ordered.putIfAbsent(
				entry.getKey(),
				buildTrackedPlayer(entry.getValue(), entry.getKey(), PlayerSource.MANUAL, nearbyByNorm, msgLimit, ttlMs, nowMs)
			);
		}

		List<TrackedPlayer> snapshot = new ArrayList<>(ordered.values());
		pushSnapshotIfChanged(snapshot, preferredSelection, forceUiUpdate);
	}

	private TrackedPlayer buildTrackedPlayer(
		String displayName,
		String normalizedName,
		PlayerSource source,
		Map<String, Player> nearbyByNorm,
		int msgLimit,
		long ttlMs,
		long nowMs)
	{
		Player nearbyPlayer = nearbyByNorm.get(normalizedName);
		boolean currentlyNearby = nearbyPlayer != null;

		List<EquippedItem> gear;
		boolean seenInWorld;
		if (nearbyPlayer != null)
		{
			gear = readEquippedItems(nearbyPlayer);
			cachedGearByPlayer.put(normalizedName, gear);
			seenInWorld = true;
		}
		else if (cachedGearByPlayer.containsKey(normalizedName))
		{
			gear = cachedGearByPlayer.get(normalizedName);
			seenInWorld = true;
		}
		else
		{
			gear = Collections.emptyList();
			seenInWorld = false;
		}

		List<String> recentMessages = chatHistoryTracker.getRecentMessages(displayName, msgLimit, ttlMs, nowMs);
		boolean freezeRole = FreezeDetector.isFreezeRole(recentMessages);

		return TrackedPlayer.builder()
			.displayName(displayName)
			.normalizedName(normalizedName)
			.source(source)
			.freezeRole(freezeRole)
			.equippedItems(gear)
			.seenInWorld(seenInWorld)
			.currentlyNearby(currentlyNearby)
			.recentMessages(recentMessages)
			.build();
	}

	private List<EquippedItem> readEquippedItems(Player player)
	{
		PlayerComposition composition = player.getPlayerComposition();
		if (composition == null)
		{
			return Collections.emptyList();
		}

		List<EquippedItem> items = new ArrayList<>(TfaGearCheckerPanel.DISPLAY_SLOTS.length);
		for (KitType slot : TfaGearCheckerPanel.DISPLAY_SLOTS)
		{
			int itemId = composition.getEquipmentId(slot);
			if (itemId <= 0)
			{
				continue;
			}
			ItemComposition itemComp = itemManager.getItemComposition(itemId);
			String itemName = itemComp != null && itemComp.getName() != null
				? itemComp.getName()
				: ("Item #" + itemId);
			items.add(new EquippedItem(slot, itemId, itemName));
		}
		return items;
	}

	private Map<String, Player> indexNearbyPlayers()
	{
		WorldView worldView = client.getTopLevelWorldView();
		if (worldView == null)
		{
			return Collections.emptyMap();
		}

		Map<String, Player> map = new HashMap<>();
		for (Player player : worldView.players())
		{
			if (player == null || player.getName() == null)
			{
				continue;
			}
			String norm = ChatHistoryTracker.normalizeName(player.getName());
			if (!norm.isEmpty())
			{
				map.put(norm, player);
			}
		}
		return map;
	}

	private Player findPlayerById(int playerId)
	{
		WorldView worldView = client.getTopLevelWorldView();
		if (worldView == null)
		{
			return null;
		}
		return worldView.players().byIndex(playerId);
	}

	private String getLocalPlayerNormalizedName()
	{
		Player local = client.getLocalPlayer();
		if (local == null || local.getName() == null)
		{
			return "";
		}
		return ChatHistoryTracker.normalizeName(local.getName());
	}

	private void pushSnapshotIfChanged(List<TrackedPlayer> snapshot, String preferredSelection, boolean force)
	{
		if (panel == null)
		{
			return;
		}

		boolean wasEmpty = lastRenderedSnapshot.isEmpty();
		boolean isEmpty = snapshot.isEmpty();

		Set<String> currentApplicantNames = new HashSet<>();
		boolean hasNewApplicant = false;
		for (TrackedPlayer player : snapshot)
		{
			if (player.getSource() == PlayerSource.APPLICANT)
			{
				currentApplicantNames.add(player.getNormalizedName());
				if (!knownApplicantNames.contains(player.getNormalizedName()))
				{
					hasNewApplicant = true;
				}
			}
		}
		knownApplicantNames.clear();
		knownApplicantNames.addAll(currentApplicantNames);

		if (isEmpty)
		{
			hideNavButton();
		}
		else
		{
			boolean shouldAutoOpen = config.autoOpenPanel() && (wasEmpty || hasNewApplicant);
			showNavButton(shouldAutoOpen);
		}

		if (!force && preferredSelection == null && snapshot.equals(lastRenderedSnapshot))
		{
			return;
		}
		lastRenderedSnapshot = snapshot;
		panel.updatePlayers(snapshot, preferredSelection);
	}

	private void showNavButton(boolean openPanel)
	{
		if (navButton == null)
		{
			return;
		}
		NavigationButton button = navButton;
		if (!navButtonAdded)
		{
			navButtonAdded = true;
			// ClientToolbar.addNavigation internally schedules SwingUtilities.invokeLater on the EDT.
			clientToolbar.addNavigation(button);
		}
		if (openPanel)
		{
			// Queue openPanel after addNavigation's EDT task so Sidebar already contains the button.
			SwingUtilities.invokeLater(() -> {
				if (navButton == button && navButtonAdded)
				{
					clientToolbar.openPanel(button);
				}
			});
		}
	}

	private void hideNavButton()
	{
		if (!navButtonAdded || navButton == null)
		{
			return;
		}
		navButtonAdded = false;
		clientToolbar.removeNavigation(navButton);
	}

	private static BufferedImage loadPanelIcon()
	{
		try
		{
			BufferedImage loaded = ImageUtil.loadImageResource(TfaGearCheckerPlugin.class, "panel_icon.png");
			if (loaded != null)
			{
				return loaded;
			}
		}
		catch (Exception ignored)
		{
			// Fallback to generated icon below.
		}

		BufferedImage fallback = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = fallback.createGraphics();
		g.setColor(new Color(235, 175, 45));
		g.drawRect(1, 1, 13, 13);
		g.fillRect(4, 4, 3, 3);
		g.fillRect(9, 4, 3, 3);
		g.fillRect(4, 9, 8, 3);
		g.dispose();
		return fallback;
	}
}
