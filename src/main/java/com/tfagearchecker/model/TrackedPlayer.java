package com.tfagearchecker.model;

import java.util.Collections;
import java.util.List;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Value;

@Value
@Builder(toBuilder = true)
@EqualsAndHashCode
public class TrackedPlayer
{
	String displayName;
	String normalizedName;
	PlayerSource source;
	boolean freezeRole;
	@Builder.Default
	List<EquippedItem> equippedItems = Collections.emptyList();
	boolean seenInWorld;
	boolean currentlyNearby;
	@Builder.Default
	List<String> recentMessages = Collections.emptyList();

	public String getTabLabel()
	{
		return freezeRole ? (displayName + " [Freeze]") : displayName;
	}
}
