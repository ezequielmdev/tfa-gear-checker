package com.tfagearchecker;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;

@ConfigGroup(TfaGearCheckerConfig.GROUP)
public interface TfaGearCheckerConfig extends Config
{
	String GROUP = "tfagearchecker";

	@ConfigSection(
		name = "Party Board",
		description = "Settings for The Fractured Archive party board detection",
		position = 0
	)
	String partyBoardSection = "partyBoardSection";

	@ConfigSection(
		name = "Display & Messages",
		description = "Settings for the gear panel, item highlights, and chat history",
		position = 1
	)
	String displaySection = "displaySection";

	@ConfigItem(
		keyName = "checkApplicants",
		name = "Check Applicants",
		description = "Automatically create tabs for players applying on the TFA Party Details board.",
		section = partyBoardSection,
		position = 0
	)
	default boolean checkApplicants()
	{
		return true;
	}

	@ConfigItem(
		keyName = "checkPartyMembers",
		name = "Check Party Members",
		description = "Also create tabs for current party members (excluding yourself) on the TFA board.",
		section = partyBoardSection,
		position = 1
	)
	default boolean checkPartyMembers()
	{
		return false;
	}

	@ConfigItem(
		keyName = "autoOpenPanel",
		name = "Auto-Open Side Panel",
		description = "Automatically open the TFA Gear Checker sidebar panel when a player applies to your party.",
		section = partyBoardSection,
		position = 2
	)
	default boolean autoOpenPanel()
	{
		return true;
	}

	@ConfigItem(
		keyName = "clearOnBoardClose",
		name = "Hide Panel on Board Close",
		description = "Clear applicant tabs and hide the sidebar panel when closing the TFA Party Details board.",
		section = partyBoardSection,
		position = 3
	)
	default boolean clearOnBoardClose()
	{
		return true;
	}

	@ConfigItem(
		keyName = "addCheckGearMenu",
		name = "Right-Click Check Gear",
		description = "Add a 'Check Gear' option when right-clicking players to inspect them in a tab.",
		section = partyBoardSection,
		position = 4
	)
	default boolean addCheckGearMenu()
	{
		return true;
	}

	@ConfigItem(
		keyName = "menuOnlyInLobby",
		name = "Right-Click Only in TFA Lobby",
		description = "Only show the right-click 'Check Gear' option while in The Fractured Archive lobby.",
		section = partyBoardSection,
		position = 5
	)
	default boolean menuOnlyInLobby()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showEmptySlots",
		name = "Show Empty Slots",
		description = "Display empty equipment slots instead of hiding them.",
		section = displaySection,
		position = 0
	)
	default boolean showEmptySlots()
	{
		return false;
	}

	@Range(min = 1, max = 10)
	@ConfigItem(
		keyName = "messageSlotsCount",
		name = "Chat Message Slots",
		description = "Number of recent public chat message lines ([0]..[N-1]) to display per player.",
		section = displaySection,
		position = 1
	)
	default int messageSlotsCount()
	{
		return 5;
	}

	@Range(min = 1, max = 60)
	@ConfigItem(
		keyName = "messageHistoryMinutes",
		name = "Chat Retention (Minutes)",
		description = "How many minutes to keep a player's recent public chat messages.",
		section = displaySection,
		position = 2
	)
	default int messageHistoryMinutes()
	{
		return 15;
	}

	@ConfigItem(
		keyName = "highlightKeyItems",
		name = "Highlight Key TFA Items",
		description = "Highlight important raid weapons and gear in gold in the gear list.",
		section = displaySection,
		position = 3
	)
	default boolean highlightKeyItems()
	{
		return false;
	}

	@ConfigItem(
		keyName = "highlightedItemsList",
		name = "Highlighted Items",
		description = "Comma-separated item name keywords to highlight when Highlight Key TFA Items is enabled.",
		section = displaySection,
		position = 4
	)
	default String highlightedItemsList()
	{
		return "twisted bow, scythe of vitur, tumeken's shadow, obligator, elder maul, zaryte crossbow, dragon warhammer, void";
	}
}
