package com.notificationfeed;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum HighlightMatchType
{
	WILDCARD("Wildcard"),
	REGEX("Regex");

	private final String name;

	@Override
	public String toString()
	{
		return name;
	}
}
