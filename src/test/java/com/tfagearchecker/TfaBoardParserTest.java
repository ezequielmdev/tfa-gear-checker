package com.tfagearchecker;

import com.tfagearchecker.service.TfaBoardParser;
import java.util.Arrays;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import org.junit.Test;
import org.mockito.Mockito;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TfaBoardParserTest
{
	@Test
	public void extractsApplicantNamesFromTfaPartyDetailsWidget()
	{
		Client client = Mockito.mock(Client.class);
		Widget root = Mockito.mock(Widget.class);
		Widget applicantsList = Mockito.mock(Widget.class);

		Mockito.when(root.isHidden()).thenReturn(false);
		Mockito.when(client.getWidget(InterfaceID.TfaPartydetails.UNIVERSE)).thenReturn(root);
		Mockito.when(client.getWidget(InterfaceID.TfaPartydetails.APPLICANTS_LIST)).thenReturn(applicantsList);

		Widget[] children = new Widget[] {
			mockChild("EricWer"),
			mockChild("125"),
			mockChild("99"),
			mockChild("570"),
			mockChild("Mr\u00A0Wiick"),
			mockChild("124"),
			mockChild("51"),
			mockChild("<col=ffffff>Vegito Meta</col>"),
			mockChild("126"),
			mockChild("8,068"),
			mockChild("-")
		};
		Mockito.when(applicantsList.getDynamicChildren()).thenReturn(children);

		assertTrue(TfaBoardParser.isPartyDetailsOpen(client));
		List<String> names = TfaBoardParser.readApplicantNames(client);
		assertEquals(Arrays.asList("EricWer", "Mr Wiick", "Vegito Meta"), names);
	}

	@Test
	public void ignoresHeadersNumbersAndEmptyPlaceholders()
	{
		List<String> filtered = TfaBoardParser.filterPlayerNames(Arrays.asList(
			"Name",
			"Combat",
			"Completions",
			"126",
			"8,068",
			"-",
			"",
			"CK8",
			"ck8"
		));
		assertEquals(Arrays.asList("CK8"), filtered);
		assertFalse(TfaBoardParser.isPartyDetailsOpen(null));
	}

	private static Widget mockChild(String text)
	{
		Widget w = Mockito.mock(Widget.class);
		Mockito.when(w.isSelfHidden()).thenReturn(false);
		Mockito.when(w.getText()).thenReturn(text);
		return w;
	}
}
