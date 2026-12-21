// From EnderIO - Public License
// https://github.com/SleepyTrousers/EnderIO/blob/master/enderio-base/src/main/java/crazypants/enderio/base/xp/XpUtil.java
	
package org.orecruncher.lib;

import javax.annotation.Nonnull;


import net.minecraft.entity.player.EntityPlayer;

/**
 * Values taken from OpenMods EnchantmentUtils to ensure consistent behavior
 *
 * @see <a href=
 *      "https://github.com/OpenMods/OpenModsLib/blob/master/src/main/java/openmods/utils/EnchantmentUtils.java">OpenMods</a>
 *
 */
public class XpUtil {

	// Values taken from OpenBlocks to ensure compatibility
	public static final int RATIO = 20;

	/**
	 * The highest level that can be converted into experience points that can be
	 * stored as an {@link Integer} (XpUtilTests checks it)
	 */
	static final int MAX_LEVEL = 21863;
	private static final int[] xpmap = new int[MAX_LEVEL + 1];

	/**
	 * Converts the given fluid amount into experience points.
	 * <p>
	 * Note that this calculation has a remainder!
	 * 
	 * @param liquid
	 *                   fluid amount (in mB)
	 * @return experience
	 */
	public static int liquidToExperience(int liquid) {
		return liquid / RATIO;
	}

	/**
	 * Converts the given experience into fluid.
	 * <p>
	 * This conversion is lossless.
	 * 
	 * @param xp
	 *               experience
	 * @return fluid amount (in mB)
	 */
	public static int experienceToLiquid(int xp) {
		return xp * RATIO;
	}

	/**
	 * 
	 * @param level
	 * @return The amount of XP a player needs to get from level 0 to the given
	 *         level
	 */
	public static int getExperienceForLevel(int level) {
		if (level <= 0) {
			return 0;
		}
		if (level > MAX_LEVEL) {
			return Integer.MAX_VALUE;
		}
		return xpmap[level];
	}

	static {
		long res = 0;
		for (int i = 0; i <= MAX_LEVEL; i++) {
			xpmap[i] = (int) Math.min(res, Integer.MAX_VALUE);
			res += getXpBarCapacity(i);
		}
	}

	/**
	 * See {@link net.minecraft.entity.player.EntityPlayer#xpBarCap()}
	 * 
	 * @param level
	 * @return The amount of XP a player at the given level needs to get to the
	 *         <em>next</em> level
	 */
	public static int getXpBarCapacity(int level) {
		if (level >= 30) {
			return 112 + (level - 30) * 9;
		} else {
			return level >= 15 ? 37 + (level - 15) * 5 : 7 + level * 2;
		}
	}

	/**
	 * 
	 * @param experience
	 * @return The level a player with the given experience has.
	 */
	public static int getLevelForExperience(int experience) {
		// The highest level whose total is no more than the experience: past the table, its last level (it answered
		// one past it, a level whose total read as Integer.MAX_VALUE, so the bar went negative)
		if (experience <= 0)
			return 0;
		// The totals only rise (every level's bar holds at least 7), so a match is that level, a miss falls before the
		// next one up
		final int found = java.util.Arrays.binarySearch(xpmap, experience);
		return found >= 0 ? found : -found - 2;
	}

	/**
	 * 
	 * @param player
	 * @return The total amount of experience (from both their level and their xp
	 *         bar) the given player has
	 */
	public static int getPlayerXP(@Nonnull EntityPlayer player) {
		return total(getExperienceForLevel(player.experienceLevel), player.experience, player.xpBarCap());
	}

	// A level's total and its bar's points, in long and double: as a float sum, the bar's part was lost past some 16
	// million, and the total went past Integer.MAX_VALUE to a negative number. The bar's points rounded: the bar is
	// a fraction of its capacity, and 3 points of 7 read back as 2.9999...
	static int total(final int forLevel, final float bar, final int barCapacity) {
		return (int) Math.min(Integer.MAX_VALUE, forLevel + Math.round((double) bar * barCapacity));
	}

	public static void addPlayerXP(@Nonnull EntityPlayer player, int amount) {
		// In long: a large amount, or a player near the top, wrapped negative and was clamped to 0, taking it all away
		final int experience = (int) Math.max(0, Math.min(Integer.MAX_VALUE, (long) getPlayerXP(player) + amount));
		player.experienceTotal = experience;
		player.experienceLevel = getLevelForExperience(experience);
		final int expForLevel = getExperienceForLevel(player.experienceLevel);
		player.experience = (float) (experience - expForLevel) / (float) getXpBarCapacity(player.experienceLevel);
	}
}
