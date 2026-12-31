package com.tfagearchecker.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.util.Text;

public final class TfaBoardParser
{
	private static final Pattern NUMERIC_OR_PLACEHOLDER = Pattern.compile("^[0-9,./%+\\-:\\s]+$");
	private static final Pattern VALID_RSN_CHARS = Pattern.compile("^[A-Za-z0-9 _\\-]{1,12}$");

	private static final Set<String> IGNORED_LABELS = new HashSet<>(Arrays.asList(
		"name",
		"player",
		"member",
		"members",
		"applicant",
		"applicants",
		"combat",
		"level",
		"attack",
		"strength",
		"ranged",
		"magic",
		"defence",
		"hitpoints",
		"prayer",
		"completions",
		"practice",
		"kc",
		"none",
		"empty",
		"refresh",
		"unblock",
		"disband",
		"leave",
		"apply",
		"accept",
		"reject",
		"kick",
		"normal",
		"entry",
		"hard",
		"party"
	));

	private TfaBoardParser()
	{
	}

	public static boolean isPartyDetailsOpen(Client client)
	{
		if (client == null)
		{
			return false;
		}
		Widget root = client.getWidget(InterfaceID.TfaPartydetails.UNIVERSE);
		return root != null && !root.isHidden();
	}

	public static boolean isLobbyHudOpen(Client client)
	{
		if (client == null)
		{
			return false;
		}
		Widget lobby = client.getWidget(InterfaceID.TfaLobby.UNIVERSE);
		return lobby != null && !lobby.isHidden();
	}

	public static List<String> readApplicantNames(Client client)
	{
		if (client == null)
		{
			return Collections.emptyList();
		}
		Widget applicantsList = client.getWidget(InterfaceID.TfaPartydetails.APPLICANTS_LIST);
		return extractNamesFromWidget(applicantsList);
	}

	public static List<String> readMemberNames(Client client)
	{
		if (client == null)
		{
			return Collections.emptyList();
		}
		Widget membersList = client.getWidget(InterfaceID.TfaPartydetails.MEMBERS_LIST);
		return extractNamesFromWidget(membersList);
	}

	public static List<String> readLobbyPartyNames(Client client)
	{
		if (client == null)
		{
			return Collections.emptyList();
		}
		Widget namesWidget = client.getWidget(InterfaceID.TfaLobby.NAMES);
		if (namesWidget == null || namesWidget.isHidden())
		{
			return Collections.emptyList();
		}

		List<String> rawTexts = new ArrayList<>();
		String directText = namesWidget.getText();
		if (directText != null && !directText.isEmpty())
		{
			for (String line : directText.split("<br>"))
			{
				rawTexts.add(line);
			}
		}
		collectWidgetTexts(namesWidget.getDynamicChildren(), rawTexts);
		collectWidgetTexts(namesWidget.getStaticChildren(), rawTexts);
		return filterPlayerNames(rawTexts);
	}

	public static List<String> extractNamesFromWidget(Widget listWidget)
	{
		if (listWidget == null)
		{
			return Collections.emptyList();
		}

		List<String> rawTexts = new ArrayList<>();
		collectWidgetTexts(listWidget.getDynamicChildren(), rawTexts);
		collectWidgetTexts(listWidget.getStaticChildren(), rawTexts);
		collectWidgetTexts(listWidget.getNestedChildren(), rawTexts);
		return filterPlayerNames(rawTexts);
	}

	private static void collectWidgetTexts(Widget[] children, List<String> out)
	{
		if (children == null)
		{
			return;
		}

		for (Widget child : children)
		{
			if (child == null || child.isSelfHidden())
			{
				continue;
			}
			String text = child.getText();
			if (text != null && !text.isEmpty())
			{
				out.add(text);
			}
			else
			{
				String name = child.getName();
				if (name != null && !name.isEmpty())
				{
					out.add(name);
				}
			}
		}
	}

	public static List<String> filterPlayerNames(List<String> rawTexts)
	{
		if (rawTexts == null || rawTexts.isEmpty())
		{
			return Collections.emptyList();
		}

		Map<String, String> uniqueNames = new LinkedHashMap<>();
		for (String raw : rawTexts)
		{
			String candidate = sanitizePlayerCandidate(raw);
			if (candidate == null)
			{
				continue;
			}
			String key = candidate.toLowerCase(Locale.ROOT);
			uniqueNames.putIfAbsent(key, candidate);
		}
		return new ArrayList<>(uniqueNames.values());
	}

	public static String sanitizePlayerCandidate(String raw)
	{
		if (raw == null || raw.isEmpty())
		{
			return null;
		}

		String cleaned = Text.sanitize(Text.removeTags(raw)).trim();
		if (cleaned.isEmpty())
		{
			return null;
		}

		if (NUMERIC_OR_PLACEHOLDER.matcher(cleaned).matches())
		{
			return null;
		}

		if (!VALID_RSN_CHARS.matcher(cleaned).matches())
		{
			return null;
		}

		if (IGNORED_LABELS.contains(cleaned.toLowerCase(Locale.ROOT)))
		{
			return null;
		}

		return cleaned;
	}
}
