package com.tfagearchecker;

import com.tfagearchecker.service.ChatHistoryTracker;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ChatHistoryTrackerTest
{
	@Test
	public void storesMessagesInAscendingOrderAndNormalizesNames()
	{
		ChatHistoryTracker tracker = new ChatHistoryTracker();
		long t0 = 1_000_000L;

		tracker.recordMessage("Mr\u00A0Wiick", "Rdps\\", t0);
		tracker.recordMessage("Mr Wiick", "Rdps tbow", t0 + 1_000L);
		tracker.recordMessage("mr wiick", "<col=0000ff>ready</col>", t0 + 2_000L);

		List<String> msgs = tracker.getRecentMessages("Mr Wiick", 5, 60_000L, t0 + 5_000L);
		assertEquals(Arrays.asList("Rdps\\", "Rdps tbow", "ready"), msgs);
	}

	@Test
	public void respectsMessageLimitAndExpiration()
	{
		ChatHistoryTracker tracker = new ChatHistoryTracker();
		long t0 = 1_000_000L;

		tracker.recordMessage("Vegito Meta", "msg0", t0);
		tracker.recordMessage("Vegito Meta", "msg1", t0 + 1_000L);
		tracker.recordMessage("Vegito Meta", "msg2", t0 + 2_000L);

		List<String> lastTwo = tracker.getRecentMessages("Vegito Meta", 2, 60_000L, t0 + 3_000L);
		assertEquals(Arrays.asList("msg1", "msg2"), lastTwo);

		// Expire all messages older than 10 seconds at t0 + 30s
		List<String> expired = tracker.getRecentMessages("Vegito Meta", 5, 10_000L, t0 + 30_000L);
		assertTrue(expired.isEmpty());
	}
}
