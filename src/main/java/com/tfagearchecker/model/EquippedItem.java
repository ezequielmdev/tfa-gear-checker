package com.tfagearchecker.model;

import lombok.EqualsAndHashCode;
import lombok.Value;
import net.runelite.api.kit.KitType;

@Value
@EqualsAndHashCode
public class EquippedItem
{
	KitType slot;
	int itemId;
	String itemName;
}
