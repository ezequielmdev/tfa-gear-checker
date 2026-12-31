package com.tfagearchecker.service;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public final class FreezeDetector
{
	private static final String FREEZE_TERMS =
		"(?:freeze|freezer|freezing|freez|frez|freze|frz|frze|frzer|frzing|nfrz|sfrz|mfrz|friz|frize"
			+ "|barrage|barrager|ice\\s+barrage|ancients|ancient\\s+magicks?|congelo|congelar|congelador)";

	// Recruiting, asking others, or explicitly declining freeze.
	private static final Pattern NEGATIVE_FREEZE_PATTERN = Pattern.compile(
		"\\b(?:no|not|cant|cannot|dont|wont|never|need|needs|needing|lf|lfm|lf1|lf2|lf3|lf4"
			+ "|looking\\s+for|want|wanted|missing|anyone|any1|who|whos|someone|some1|u|you|can\\s+u|can\\s+you"
			+ "|nao|sem|preciso|precisamos|falta|faltando|quem|alguem)"
			+ "\\s+(?:a\\s+|an\\s+|the\\s+|to\\s+|1\\s+|2\\s+|de\\s+|o\\s+)?(?:be\\s+)?" + FREEZE_TERMS + "\\b"
	);

	// Volunteering question such as "can i freeze?", "want me to freeze?", "should i freeze?".
	private static final Pattern VOLUNTEER_QUESTION_PATTERN = Pattern.compile(
		"\\b(?:can\\s+i|should\\s+i|want\\s+me\\s+to|need\\s+me\\s+to|do\\s+u\\s+want\\s+me\\s+to|posso\\s+eu|quer\\s+que\\s+eu)"
			+ "\\s+(?:be\\s+|do\\s+|go\\s+|ir\\s+|fazer\\s+)?" + FREEZE_TERMS + "\\b"
	);

	// Explicit self-claims in English and Portuguese.
	private static final Pattern POSITIVE_CLAIM_PATTERN = Pattern.compile(
		"\\b(?:ill|im|id|i\\s+will|i\\s+am|i\\s+can|i\\s+do|i\\s+go|i\\s+got|ive\\s+got|i\\s+have|i\\s+play|i\\s+run|i\\s+take|i\\s+cover|i\\s+handle"
			+ "|can|will|i|me|my|doing|do|on|got|taking|take|going|go|gonna|going\\s+to|im\\s+gonna|im\\s+going\\s+to"
			+ "|playing|play|running|run|covering|cover|handling|handle|bringing|brought|have"
			+ "|down\\s+to|down\\s+for|happy\\s+to|willing\\s+to|able\\s+to|fine\\s+with|good\\s+with"
			+ "|put\\s+me\\s+on|sign\\s+me\\s+up|let\\s+me|lemme|here\\s+to|here\\s+for"
			+ "|applying\\s+for|applying\\s+as|app\\s+for|looking\\s+to|pref|prefer|main"
			+ "|eu|sou|vou|posso|faco|fico|pego|to|estou|trouxe|tenho|jogo|quero|bora)"
			+ "\\s+(?:be\\s+|do\\s+|go\\s+|play\\s+|run\\s+|take\\s+|on\\s+|as\\s+|for\\s+|to\\s+|the\\s+|an\\s+|ir\\s+|fazer\\s+|ficar\\s+|pegar\\s+|de\\s+|com\\s+|o\\s+|a\\s+){0,3}"
			+ FREEZE_TERMS + "\\b"
	);

	// Short role calls in lobby chat (e.g. "freeze", "frz", "freeze tbow", "rdps/freeze", "freeze + maul", "de freeze").
	private static final Pattern SHORT_ROLE_CALL_PATTERN = Pattern.compile(
		"^(?:(?:de|as|on)\\s+)?" + FREEZE_TERMS + "(?:\\s+(?:role|pls|please|here|main|backup|tbow|shadow|scy|scythe|maul|dwh|bgs|spec|zcb|bowfa|void|ancients|barrage|rdps|mdps|dps|melee|range|ranged|mage|magic)){0,3}$"
	);

	// Slash/plus combo calls (e.g. "rdps/freeze", "mdps + frz", "mage/frz", "dps or freeze").
	private static final Pattern COMBO_ROLE_CALL_PATTERN = Pattern.compile(
		"\\b(?:rdps|mdps|dps|mage|magic|range|ranged|melee|spec|flex|any|fill)\\s+(?:or\\s+|and\\s+)?" + FREEZE_TERMS + "\\b"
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

			if (VOLUNTEER_QUESTION_PATTERN.matcher(normalized).find())
			{
				return true;
			}

			if (NEGATIVE_FREEZE_PATTERN.matcher(normalized).find())
			{
				return false;
			}

			if (POSITIVE_CLAIM_PATTERN.matcher(normalized).find()
				|| SHORT_ROLE_CALL_PATTERN.matcher(normalized).matches()
				|| COMBO_ROLE_CALL_PATTERN.matcher(normalized).find())
			{
				return true;
			}
		}

		return false;
	}

	private static String normalizeMessage(String raw)
	{
		String ascii = Normalizer.normalize(raw, Normalizer.Form.NFD)
			.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");

		return ascii.toLowerCase(Locale.ROOT)
			.replace("'", "")
			.replace("’", "")
			.replaceAll("[^a-z0-9\\s]", " ")
			.replaceAll("\\s+", " ")
			.trim();
	}
}
