package com.tfagearchecker.ui;

import com.tfagearchecker.TfaGearCheckerConfig;
import com.tfagearchecker.model.EquippedItem;
import com.tfagearchecker.model.PlayerSource;
import com.tfagearchecker.model.TrackedPlayer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JSeparator;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import net.runelite.api.kit.KitType;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.AsyncBufferedImage;

public class TfaGearCheckerPanel extends PluginPanel
{
	public static final KitType[] DISPLAY_SLOTS = {
		KitType.HEAD,
		KitType.CAPE,
		KitType.AMULET,
		KitType.WEAPON,
		KitType.TORSO,
		KitType.SHIELD,
		KitType.LEGS,
		KitType.HANDS,
		KitType.BOOTS
	};

	private static final Color TAB_TEXT_SELECTED = Color.WHITE;
	private static final Color TAB_TEXT_UNSELECTED = new Color(175, 175, 175);
	private static final Color TAB_TEXT_HOVER = new Color(220, 220, 220);
	private static final Color ITEM_TEXT_COLOR = new Color(210, 210, 210);
	private static final Color MUTED_TEXT_COLOR = new Color(135, 135, 135);
	private static final Color SEPARATOR_COLOR = new Color(65, 65, 65);
	private static final Color HIGHLIGHT_ITEM_COLOR = new Color(255, 200, 80);

	private final ItemManager itemManager;
	private final TfaGearCheckerConfig config;
	private final Consumer<String> onRemoveManualPlayer;
	private final Runnable onClearAll;

	private final JPanel tabBarPanel;
	private final JPanel contentPanel;
	private final JPanel gearListPanel;
	private final JPanel messagesPanel;

	private List<TrackedPlayer> currentPlayers = Collections.emptyList();
	private String selectedNormalizedName;

	public TfaGearCheckerPanel(
		ItemManager itemManager,
		TfaGearCheckerConfig config,
		Consumer<String> onRemoveManualPlayer,
		Runnable onClearAll)
	{
		super(true);
		this.itemManager = itemManager;
		this.config = config;
		this.onRemoveManualPlayer = onRemoveManualPlayer;
		this.onClearAll = onClearAll;

		setBackground(ColorScheme.DARK_GRAY_COLOR);
		setLayout(new BorderLayout(0, 0));
		setBorder(new EmptyBorder(4, 4, 8, 4));

		JPanel topContainer = new JPanel();
		topContainer.setLayout(new BoxLayout(topContainer, BoxLayout.Y_AXIS));
		topContainer.setBackground(ColorScheme.DARK_GRAY_COLOR);

		tabBarPanel = new JPanel(new WrapLayout(FlowLayout.LEFT, 8, 4));
		tabBarPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);
		tabBarPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
		topContainer.add(tabBarPanel);

		JSeparator separator = new JSeparator(SwingConstants.HORIZONTAL);
		separator.setForeground(SEPARATOR_COLOR);
		separator.setBackground(SEPARATOR_COLOR);
		separator.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
		topContainer.add(separator);

		add(topContainer, BorderLayout.NORTH);

		contentPanel = new JPanel();
		contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
		contentPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);
		contentPanel.setBorder(new EmptyBorder(6, 2, 4, 2));

		gearListPanel = new JPanel();
		gearListPanel.setLayout(new BoxLayout(gearListPanel, BoxLayout.Y_AXIS));
		gearListPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);
		gearListPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

		messagesPanel = new JPanel();
		messagesPanel.setLayout(new BoxLayout(messagesPanel, BoxLayout.Y_AXIS));
		messagesPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);
		messagesPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
		messagesPanel.setBorder(new EmptyBorder(10, 2, 0, 2));

		contentPanel.add(gearListPanel);
		contentPanel.add(messagesPanel);

		add(contentPanel, BorderLayout.CENTER);

		renderEmptyState();
	}

	public void updatePlayers(List<TrackedPlayer> players, String preferredSelection)
	{
		SwingUtilities.invokeLater(() -> {
			this.currentPlayers = players == null ? Collections.emptyList() : players;

			if (preferredSelection != null && findByNormalized(preferredSelection) != null)
			{
				this.selectedNormalizedName = preferredSelection;
			}
			else if (selectedNormalizedName == null || findByNormalized(selectedNormalizedName) == null)
			{
				this.selectedNormalizedName = currentPlayers.isEmpty()
					? null
					: currentPlayers.get(0).getNormalizedName();
			}

			rebuildUi();
		});
	}

	public void selectPlayer(String normalizedName)
	{
		SwingUtilities.invokeLater(() -> {
			if (normalizedName != null && findByNormalized(normalizedName) != null)
			{
				this.selectedNormalizedName = normalizedName;
				rebuildUi();
			}
		});
	}

	private TrackedPlayer findByNormalized(String normalizedName)
	{
		if (normalizedName == null)
		{
			return null;
		}
		for (TrackedPlayer player : currentPlayers)
		{
			if (normalizedName.equals(player.getNormalizedName()))
			{
				return player;
			}
		}
		return null;
	}

	private void rebuildUi()
	{
		tabBarPanel.removeAll();
		gearListPanel.removeAll();
		messagesPanel.removeAll();

		if (currentPlayers.isEmpty())
		{
			renderEmptyState();
			revalidate();
			repaint();
			return;
		}

		for (TrackedPlayer player : currentPlayers)
		{
			boolean selected = player.getNormalizedName().equals(selectedNormalizedName);
			tabBarPanel.add(createTabLabel(player, selected));
		}

		TrackedPlayer selectedPlayer = findByNormalized(selectedNormalizedName);
		if (selectedPlayer == null)
		{
			selectedPlayer = currentPlayers.get(0);
			selectedNormalizedName = selectedPlayer.getNormalizedName();
		}

		renderGearList(selectedPlayer);
		renderMessages(selectedPlayer);

		revalidate();
		repaint();
	}

	private JLabel createTabLabel(TrackedPlayer player, boolean selected)
	{
		JLabel tab = new JLabel(player.getDisplayName());
		tab.setFont(FontManager.getRunescapeFont());
		tab.setForeground(selected ? TAB_TEXT_SELECTED : TAB_TEXT_UNSELECTED);
		tab.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

		Border underline = selected
			? BorderFactory.createMatteBorder(0, 0, 2, 0, ColorScheme.BRAND_ORANGE)
			: BorderFactory.createEmptyBorder(0, 0, 2, 0);
		tab.setBorder(BorderFactory.createCompoundBorder(underline, new EmptyBorder(2, 2, 4, 2)));

		if (player.getSource() == PlayerSource.PARTY_MEMBER)
		{
			tab.setToolTipText(player.getDisplayName() + " (Party Member)");
		}
		else if (player.getSource() == PlayerSource.MANUAL)
		{
			tab.setToolTipText(player.getDisplayName() + " (Manual - Right-click to remove)");
		}
		else
		{
			tab.setToolTipText(player.getDisplayName() + " (Applicant)");
		}

		tab.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				if (SwingUtilities.isLeftMouseButton(e))
				{
					selectedNormalizedName = player.getNormalizedName();
					rebuildUi();
				}
				else if (SwingUtilities.isMiddleMouseButton(e) && player.getSource() == PlayerSource.MANUAL)
				{
					onRemoveManualPlayer.accept(player.getNormalizedName());
				}
				else if (SwingUtilities.isRightMouseButton(e))
				{
					showTabContextMenu(tab, e.getX(), e.getY(), player);
				}
			}

			@Override
			public void mouseEntered(MouseEvent e)
			{
				if (!selected)
				{
					tab.setForeground(TAB_TEXT_HOVER);
				}
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				if (!selected)
				{
					tab.setForeground(TAB_TEXT_UNSELECTED);
				}
			}
		});

		return tab;
	}

	private void showTabContextMenu(Component invoker, int x, int y, TrackedPlayer player)
	{
		JPopupMenu menu = new JPopupMenu();

		if (player.getSource() == PlayerSource.MANUAL)
		{
			JMenuItem removeItem = new JMenuItem("Remove " + player.getDisplayName());
			removeItem.addActionListener(ev -> onRemoveManualPlayer.accept(player.getNormalizedName()));
			menu.add(removeItem);
		}

		JMenuItem clearAllItem = new JMenuItem("Clear all tabs");
		clearAllItem.addActionListener(ev -> onClearAll.run());
		menu.add(clearAllItem);

		menu.show(invoker, x, y);
	}

	private void renderGearList(TrackedPlayer player)
	{
		if (!player.isSeenInWorld())
		{
			JLabel waiting = new JLabel("<html><i>Player not in render range yet.</i></html>");
			waiting.setFont(FontManager.getRunescapeSmallFont());
			waiting.setForeground(MUTED_TEXT_COLOR);
			waiting.setBorder(new EmptyBorder(8, 4, 8, 4));
			waiting.setAlignmentX(Component.LEFT_ALIGNMENT);
			gearListPanel.add(waiting);
			return;
		}

		Map<KitType, EquippedItem> bySlot = new EnumMap<>(KitType.class);
		for (EquippedItem item : player.getEquippedItems())
		{
			bySlot.put(item.getSlot(), item);
		}

		Set<String> highlightedKeywords = config.highlightKeyItems()
			? parseKeywords(config.highlightedItemsList())
			: Collections.emptySet();

		boolean showEmpty = config.showEmptySlots();
		int renderedCount = 0;

		for (KitType slot : DISPLAY_SLOTS)
		{
			EquippedItem item = bySlot.get(slot);
			if (item == null)
			{
				if (showEmpty)
				{
					gearListPanel.add(createEmptySlotRow(slot));
					renderedCount++;
				}
				continue;
			}

			gearListPanel.add(createGearRow(item, highlightedKeywords));
			renderedCount++;
		}

		if (renderedCount == 0)
		{
			JLabel naked = new JLabel("<html><i>No visible equipment equipped.</i></html>");
			naked.setFont(FontManager.getRunescapeSmallFont());
			naked.setForeground(MUTED_TEXT_COLOR);
			naked.setBorder(new EmptyBorder(8, 4, 8, 4));
			naked.setAlignmentX(Component.LEFT_ALIGNMENT);
			gearListPanel.add(naked);
		}
	}

	private JPanel createGearRow(EquippedItem item, Set<String> highlightedKeywords)
	{
		JPanel row = new JPanel(new BorderLayout(8, 0));
		row.setBackground(ColorScheme.DARK_GRAY_COLOR);
		row.setBorder(new EmptyBorder(2, 2, 2, 2));
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

		JLabel iconLabel = new JLabel();
		iconLabel.setPreferredSize(new Dimension(34, 32));
		iconLabel.setHorizontalAlignment(SwingConstants.CENTER);
		if (itemManager != null && item.getItemId() > 0)
		{
			AsyncBufferedImage image = itemManager.getImage(item.getItemId());
			image.addTo(iconLabel);
		}

		JLabel nameLabel = new JLabel(item.getItemName());
		nameLabel.setFont(FontManager.getRunescapeFont());
		boolean highlighted = matchesHighlight(item.getItemName(), highlightedKeywords);
		nameLabel.setForeground(highlighted ? HIGHLIGHT_ITEM_COLOR : ITEM_TEXT_COLOR);
		nameLabel.setToolTipText(item.getItemName());

		row.add(iconLabel, BorderLayout.WEST);
		row.add(nameLabel, BorderLayout.CENTER);
		return row;
	}

	private JPanel createEmptySlotRow(KitType slot)
	{
		JPanel row = new JPanel(new BorderLayout(8, 0));
		row.setBackground(ColorScheme.DARK_GRAY_COLOR);
		row.setBorder(new EmptyBorder(2, 2, 2, 2));
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));

		JLabel spacer = new JLabel("-");
		spacer.setPreferredSize(new Dimension(34, 20));
		spacer.setHorizontalAlignment(SwingConstants.CENTER);
		spacer.setForeground(MUTED_TEXT_COLOR);

		JLabel nameLabel = new JLabel(formatSlotName(slot) + " (Empty)");
		nameLabel.setFont(FontManager.getRunescapeSmallFont());
		nameLabel.setForeground(MUTED_TEXT_COLOR);

		row.add(spacer, BorderLayout.WEST);
		row.add(nameLabel, BorderLayout.CENTER);
		return row;
	}

	private void renderMessages(TrackedPlayer player)
	{
		int slots = Math.max(1, Math.min(10, config.messageSlotsCount()));

		JLabel header = new JLabel("[Ascending order of messages]");
		header.setFont(FontManager.getRunescapeFont().deriveFont(Font.PLAIN));
		header.setForeground(Color.WHITE);
		header.setAlignmentX(Component.LEFT_ALIGNMENT);
		header.setBorder(new EmptyBorder(2, 0, 4, 0));
		messagesPanel.add(header);

		List<String> messages = player.getRecentMessages();
		for (int i = 0; i < slots; i++)
		{
			String text = i < messages.size() ? messages.get(i) : "";
			String line = text.isEmpty() ? ("[" + i + "]") : ("[" + i + "] " + text);

			JLabel msgLabel = new JLabel("<html>" + escapeHtml(line) + "</html>");
			msgLabel.setFont(FontManager.getRunescapeFont());
			msgLabel.setForeground(text.isEmpty() ? MUTED_TEXT_COLOR : Color.WHITE);
			msgLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
			msgLabel.setBorder(new EmptyBorder(1, 0, 1, 0));
			messagesPanel.add(msgLabel);
		}
	}

	private void renderEmptyState()
	{
		JLabel title = new JLabel("TFA Gear Checker");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Color.WHITE);
		title.setAlignmentX(Component.LEFT_ALIGNMENT);
		title.setBorder(new EmptyBorder(6, 4, 4, 4));
		gearListPanel.add(title);

		JLabel hint = new JLabel(
			"<html>Open the <b>Fractured Archive</b> party board to inspect applicants automatically, "
				+ "or right-click any player in the lobby and choose <b>Check Gear</b>.</html>"
		);
		hint.setFont(FontManager.getRunescapeSmallFont());
		hint.setForeground(MUTED_TEXT_COLOR);
		hint.setAlignmentX(Component.LEFT_ALIGNMENT);
		hint.setBorder(new EmptyBorder(2, 4, 6, 4));
		gearListPanel.add(hint);
		gearListPanel.add(Box.createVerticalGlue());
	}

	private static Set<String> parseKeywords(String csv)
	{
		if (csv == null || csv.trim().isEmpty())
		{
			return Collections.emptySet();
		}
		Set<String> result = new java.util.HashSet<>();
		for (String part : csv.split("[,;\\n]"))
		{
			String cleaned = part.trim().toLowerCase(Locale.ROOT);
			if (!cleaned.isEmpty())
			{
				result.add(cleaned);
			}
		}
		return result;
	}

	private static boolean matchesHighlight(String itemName, Set<String> keywords)
	{
		if (itemName == null || keywords.isEmpty())
		{
			return false;
		}
		String lower = itemName.toLowerCase(Locale.ROOT);
		for (String kw : keywords)
		{
			if (lower.contains(kw))
			{
				return true;
			}
		}
		return false;
	}

	private static String formatSlotName(KitType slot)
	{
		String raw = slot.name().toLowerCase(Locale.ROOT);
		return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
	}

	private static String escapeHtml(String s)
	{
		return s.replace("&", "&amp;")
			.replace("<", "&lt;")
			.replace(">", "&gt;");
	}
}
