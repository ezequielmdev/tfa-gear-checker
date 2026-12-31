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
	public void detectsWideRangeOfEnglishAndPortugueseFreezeClaims()
	{
		String[] positives = {
			"ill freeze",
			"I'll freeze",
			"im freeze",
			"I'm freeze",
			"i will be freeze",
			"i can freeze",
			"can frz",
			"can do freeze",
			"ill be the freezer",
			"im gonna freeze",
			"down to freeze",
			"happy to freeze",
			"put me on freeze",
			"let me freeze",
			"lemme frz",
			"got freeze",
			"i got ancients",
			"bringing ice barrage",
			"on barrage",
			"can i freeze?",
			"want me to freeze?",
			"freeze",
			"frz",
			"nfrz",
			"sfrz",
			"freeze tbow",
			"frz shadow",
			"rdps/freeze",
			"mdps + frz",
			"dps or freeze",
			"de freeze",
			"vou freeze",
			"vou de freeze",
			"eu faço freeze",
			"eu fico de freeze",
			"sou o freeze",
			"posso ir freeze",
			"to de freeze",
			"tô de barrage",
			"eu congelo",
			"posso congelar"
		};

		for (String msg : positives)
		{
			assertTrue("Expected freeze match for: " + msg, FreezeDetector.isFreezeRole(Collections.singletonList(msg)));
		}
	}

	@Test
	public void ignoresNonFreezeRecruitingAndNegativeMessages()
	{
		String[] negatives = {
			"rdps",
			"mdps",
			"need freeze",
			"lf freeze",
			"lf1 freeze",
			"looking for freeze",
			"anyone freeze?",
			"who freeze",
			"can you freeze",
			"cant freeze",
			"not freeze",
			"no freeze",
			"preciso de freeze",
			"falta freeze",
			"nao freeze",
			"sem freeze"
		};

		for (String msg : negatives)
		{
			assertFalse("Did not expect freeze match for: " + msg, FreezeDetector.isFreezeRole(Collections.singletonList(msg)));
		}

		assertFalse(FreezeDetector.isFreezeRole(Arrays.asList("ill freeze", "actually cant freeze")));
		assertTrue(FreezeDetector.isFreezeRole(Arrays.asList("rdps", "ok ill freeze")));
	}
}
