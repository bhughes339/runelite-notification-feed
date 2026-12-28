package com.notificationfeed;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum MatchType
{
	GLOB("Glob", "<html>* matches anything, ? matches one character.<br>The filter must match the whole notification.</html>"),
	REGEX("Regex", "Java regular expression that can match anywhere in the notification");

	private final String name;
	@Getter
	private final String tooltip;

	@Override
	public String toString()
	{
		return name;
	}
}
