package com.tfagearchecker.service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.runelite.client.util.Text;

public class ChatHistoryTracker
{
	private static final int MAX_STORED_PER_PLAYER = 20;

	private static final class TimedMessage
	{
		final String text;
		final long timestampMs;

		TimedMessage(String text, long timestampMs)
		{
			this.text = text;
			this.timestampMs = timestampMs;
		}
	}

	private final Map<String, Deque<TimedMessage>> historyByPlayer = new ConcurrentHashMap<>();

	public void recordMessage(String playerName, String rawMessage, long nowMs)
	{
		String normalized = normalizeName(playerName);
		if (normalized.isEmpty() || rawMessage == null)
		{
			return;
		}

		String cleanedMessage = Text.removeTags(rawMessage).trim();
		if (cleanedMessage.isEmpty())
		{
			return;
		}

		Deque<TimedMessage> deque = historyByPlayer.computeIfAbsent(normalized, k -> new ArrayDeque<>());
		synchronized (deque)
		{
			deque.addLast(new TimedMessage(cleanedMessage, nowMs));
			while (deque.size() > MAX_STORED_PER_PLAYER)
			{
				deque.removeFirst();
			}
		}
	}

	public List<String> getRecentMessages(String playerName, int maxCount, long ttlMs, long nowMs)
	{
		String normalized = normalizeName(playerName);
		if (normalized.isEmpty() || maxCount <= 0)
		{
			return Collections.emptyList();
		}

		Deque<TimedMessage> deque = historyByPlayer.get(normalized);
		if (deque == null)
		{
			return Collections.emptyList();
		}

		synchronized (deque)
		{
			pruneDeque(deque, ttlMs, nowMs);
			if (deque.isEmpty())
			{
				return Collections.emptyList();
			}

			int size = deque.size();
			int skip = Math.max(0, size - maxCount);
			List<String> result = new ArrayList<>(Math.min(size, maxCount));
			int index = 0;
			for (TimedMessage msg : deque)
			{
				if (index >= skip)
				{
					result.add(msg.text);
				}
				index++;
			}
			return result;
		}
	}

	public void pruneExpired(long ttlMs, long nowMs)
	{
		if (ttlMs <= 0)
		{
			return;
		}

		Iterator<Map.Entry<String, Deque<TimedMessage>>> it = historyByPlayer.entrySet().iterator();
		while (it.hasNext())
		{
			Map.Entry<String, Deque<TimedMessage>> entry = it.next();
			Deque<TimedMessage> deque = entry.getValue();
			synchronized (deque)
			{
				pruneDeque(deque, ttlMs, nowMs);
				if (deque.isEmpty())
				{
					it.remove();
				}
			}
		}
	}

	public void clear()
	{
		historyByPlayer.clear();
	}

	private static void pruneDeque(Deque<TimedMessage> deque, long ttlMs, long nowMs)
	{
		if (ttlMs <= 0)
		{
			return;
		}
		long cutoff = nowMs - ttlMs;
		while (!deque.isEmpty() && deque.peekFirst().timestampMs < cutoff)
		{
			deque.removeFirst();
		}
	}

	public static String normalizeName(String name)
	{
		if (name == null)
		{
			return "";
		}
		return Text.sanitize(Text.removeTags(name)).trim().toLowerCase(Locale.ROOT);
	}
}
