package com.barwright.vitals;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.Skill;

/** A client whose levels and variables are plain maps. */
class GameMock
{
	final Client client = mock(Client.class);
	final Map<Integer, Integer> varbits = new HashMap<>();
	/** What the server last confirmed, where it differs from what is on screen. */
	final Map<Integer, Integer> serverVarbits = new HashMap<>();
	final Map<Integer, Integer> varps = new HashMap<>();
	final Map<Skill, Integer> boosted = new EnumMap<>(Skill.class);
	final Map<Skill, Integer> real = new EnumMap<>(Skill.class);

	GameMock()
	{
		when(client.getVarbitValue(anyInt())).thenAnswer(i -> varbits.getOrDefault(i.<Integer>getArgument(0), 0));
		when(client.getServerVarbitValue(anyInt())).thenAnswer(i -> serverVarbits.getOrDefault(
			i.<Integer>getArgument(0), varbits.getOrDefault(i.<Integer>getArgument(0), 0)));
		when(client.getVarpValue(anyInt())).thenAnswer(i -> varps.getOrDefault(i.<Integer>getArgument(0), 0));
		when(client.getBoostedSkillLevel(any())).thenAnswer(i -> boosted.getOrDefault(i.<Skill>getArgument(0), 1));
		when(client.getRealSkillLevel(any())).thenAnswer(i -> real.getOrDefault(i.<Skill>getArgument(0), 1));
	}

	void level(Skill skill, int current, int max)
	{
		boosted.put(skill, current);
		real.put(skill, max);
	}
}
