// SPDX-License-Identifier: MIT
// Copyright (c) OreCruncher - https://github.com/OreCruncher/OreLib

package org.orecruncher.lib;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * XpUtil's level table: its last level is the highest whose total fits an int, a total past it is that level (it
 * answered one past the table), and a player's total doesn't wrap negative
 */
public class XpUtilTests {

	@Test
	public void theTableEndsAtTheLastLevelAnIntHolds() {
		final long last = XpUtil.getExperienceForLevel(XpUtil.MAX_LEVEL);
		assertTrue(last > 0);
		assertTrue(last + XpUtil.getXpBarCapacity(XpUtil.MAX_LEVEL) > Integer.MAX_VALUE);
	}

	@Test
	public void levelsMatchVanillasTotals() {
		// The game's own: 7 to reach level 1, 315 for 15, 1395 for 30
		assertEquals(7, XpUtil.getExperienceForLevel(1));
		assertEquals(315, XpUtil.getExperienceForLevel(15));
		assertEquals(1395, XpUtil.getExperienceForLevel(30));
		assertEquals(0, XpUtil.getLevelForExperience(0));
		assertEquals(0, XpUtil.getLevelForExperience(6));
		assertEquals(1, XpUtil.getLevelForExperience(7));
		assertEquals(29, XpUtil.getLevelForExperience(1394));
		assertEquals(30, XpUtil.getLevelForExperience(1395));
		for (int level = 0; level < 5000; level += 37) {
			final int total = XpUtil.getExperienceForLevel(level);
			assertEquals(level, XpUtil.getLevelForExperience(total));
			if (total > 0)
				assertEquals(level - 1, XpUtil.getLevelForExperience(total - 1));
		}
	}

	@Test
	public void pastTheTableIsItsLastLevel() {
		assertEquals(XpUtil.MAX_LEVEL, XpUtil.getLevelForExperience(Integer.MAX_VALUE));
		assertEquals(XpUtil.MAX_LEVEL, XpUtil.getLevelForExperience(XpUtil.getExperienceForLevel(XpUtil.MAX_LEVEL)));
		assertEquals(0, XpUtil.getLevelForExperience(-5));
	}

	@Test
	public void aTotalNearTheTopDoesntWrap() {
		final int level = XpUtil.MAX_LEVEL;
		assertEquals(Integer.MAX_VALUE,
				XpUtil.total(XpUtil.getExperienceForLevel(level), 0.99F, XpUtil.getXpBarCapacity(level)));
		// The bar's part kept past a float's 24 bits
		assertEquals(XpUtil.getExperienceForLevel(5000) + 3,
				XpUtil.total(XpUtil.getExperienceForLevel(5000), 3F / XpUtil.getXpBarCapacity(5000),
						XpUtil.getXpBarCapacity(5000)));
	}
}
