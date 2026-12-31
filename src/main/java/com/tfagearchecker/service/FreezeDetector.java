package com.tfagearchecker.service;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public final class FreezeDetector
{
	// Negations or looking-for calls where the speaker is NOT claiming freeze.
	private static final Pattern NEGATIVE_FREEZE_PATTERN = Pattern.compile(
		"\\b(?:no|not|cant|cannot|dont|need|lf|looking\\s+for|want|lf1|lf2|nao|sem)\\s+(?:a\\s+)?(?:freeze|freezer|frz|nfrz|sfrz)\\b"
	);

	// Explicit self-claims (e.g. "ill freeze", "im freeze", "i can freeze", "vou freeze", etc.)
	private static final Pattern POSITIVE_CLAIM_PATTERN = Pattern.compile(
		"\\b(?:ill|im|i\\s+will|i\\s+am|i\\s+can|can|will|i|me|doing|on|got|i\\s+got|eu|sou|vou|posso)\\s+(?:be\\s+)?(?:the\\s+)?(?:freeze|freezer|frz|nfrz|sfrz)\\b"
	);

	// Short standalone role call (e.g. "freeze", "frz", "freezer", "nfrz", "sfrz")
	private static final Pattern STANDALONE_FREEZE_PATTERN = Pattern.compile(
		"^(?:freeze|freezer|frz|nfrz|sfrz)(?:\\s+(?:role|pls|please|here))?$"
	);

	private FreezeDetector()
	{
	}

	public static boolean isFreezeRole(List<String> ascendingMessages)
	{
		if (ascendingMessages == null || ascendingMessages.isEmpty())
		{
			return false;
		}

		// Scan newest to oldest so a player's latest statement takes precedence.
		for (int i = ascendingMessages.size() - 1; i >= 0; i--)
		{
			String message = ascendingMessages.get(i);
			if (message == null || message.trim().isEmpty())
			{
				continue;
			}

			String normalized = normalizeMessage(message);
			if (normalized.isEmpty())
			{
				continue;
			}

			if (NEGATIVE_FREEZE_PATTERN.matcher(normalized).find())
			{
				return false;
			}

			if (POSITIVE_CLAIM_PATTERN.matcher(normalized).find()
				|| STANDALONE_FREEZE_PATTERN.matcher(normalized).matches())
			{
				return true;
			}
		}

		return false;
	}

	private static String normalizeMessage(String raw)
	{
		String lower = raw.toLowerCase(Locale.ROOT)
			.replace("'", "")
			.replace("’", "")
			.replaceAll("[^a-z0-9\\s]", " ")
			.replaceAll("\\s+", " ")
			.trim();
		return lower;
	}
}
