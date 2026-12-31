package com.tfagearchecker;

import com.tfagearchecker.service.FreezeDetector;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class FreezeDetectorTest
{
	@Test
	public void detectsPositiveFreezeClaims()
	{
		assertTrue(FreezeDetector.isFreezeRole(Collections.singletonList("ill freeze")));
		assertTrue(FreezeDetector.isFreezeRole(Collections.singletonList("I'll freeze")));
		assertTrue(FreezeDetector.isFreezeRole(Collections.singletonList("im freeze")));
		assertTrue(FreezeDetector.isFreezeRole(Collections.singletonList("I'm freeze")));
		assertTrue(FreezeDetector.isFreezeRole(Collections.singletonList("i can freeze")));
		assertTrue(FreezeDetector.isFreezeRole(Collections.singletonList("can frz")));
		assertTrue(FreezeDetector.isFreezeRole(Collections.singletonList("freeze")));
		assertTrue(FreezeDetector.isFreezeRole(Collections.singletonList("frz")));
		assertTrue(FreezeDetector.isFreezeRole(Collections.singletonList("vou freeze")));
	}

	@Test
	public void ignoresNonFreezeAndNegativeMessages()
	{
		assertFalse(FreezeDetector.isFreezeRole(Collections.singletonList("rdps")));
		assertFalse(FreezeDetector.isFreezeRole(Collections.singletonList("mdps")));
		assertFalse(FreezeDetector.isFreezeRole(Collections.singletonList("need freeze")));
		assertFalse(FreezeDetector.isFreezeRole(Collections.singletonList("lf freeze")));
		assertFalse(FreezeDetector.isFreezeRole(Collections.singletonList("cant freeze")));
		assertFalse(FreezeDetector.isFreezeRole(Collections.singletonList("not freeze")));
		assertFalse(FreezeDetector.isFreezeRole(Arrays.asList("ill freeze", "actually cant freeze")));
	}
}
