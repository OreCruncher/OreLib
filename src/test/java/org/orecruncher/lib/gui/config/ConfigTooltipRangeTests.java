// SPDX-License-Identifier: MIT
// Copyright (c) OreCruncher - https://github.com/OreCruncher/OreLib

package org.orecruncher.lib.gui.config;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import net.minecraftforge.fml.client.config.ConfigGuiType;

/**
 * The tooltip's range line: an end left unset isn't shown, a float option's included (as Forge's double, its
 * -Float.MAX_VALUE to Float.MAX_VALUE showed as "Range: -3.4028234663852886E38 to 3.4028234663852886E38")
 */
public class ConfigTooltipRangeTests {

	private static final String FLOAT_MAX = Double.toString(Float.MAX_VALUE);
	private static final String FLOAT_MIN = Double.toString(-Float.MAX_VALUE);

	@Test
	public void aDecimalOptionWithoutARangeShowsNone() {
		assertNull(ConfigTooltip.range(ConfigGuiType.DOUBLE, FLOAT_MIN, FLOAT_MAX));
		assertNull(ConfigTooltip.range(ConfigGuiType.DOUBLE, -Double.MAX_VALUE, Double.MAX_VALUE));
		assertNull(ConfigTooltip.range(ConfigGuiType.INTEGER, Integer.MIN_VALUE, Integer.MAX_VALUE));
	}

	@Test
	public void bothEndsShowAsARange() {
		assertArrayEquals(new String[] { "range", "0", "1.5" }, ConfigTooltip.range(ConfigGuiType.DOUBLE, 0D, 1.5D));
		assertArrayEquals(new String[] { "range", "16", "64" }, ConfigTooltip.range(ConfigGuiType.INTEGER, 16, 64));
	}

	@Test
	public void oneEndShowsAsAMinimumOrMaximum() {
		assertArrayEquals(new String[] { "minimum", "0" }, ConfigTooltip.range(ConfigGuiType.DOUBLE, "0.0", FLOAT_MAX));
		assertArrayEquals(new String[] { "maximum", "5" }, ConfigTooltip.range(ConfigGuiType.DOUBLE, FLOAT_MIN, "5.0"));
		assertArrayEquals(new String[] { "minimum", "1" },
				ConfigTooltip.range(ConfigGuiType.INTEGER, 1, Integer.MAX_VALUE));
		assertArrayEquals(new String[] { "maximum", "30" },
				ConfigTooltip.range(ConfigGuiType.INTEGER, Integer.MIN_VALUE, 30));
	}

	@Test
	public void otherOptionsHaveNoRange() {
		assertNull(ConfigTooltip.range(ConfigGuiType.BOOLEAN, 0, 1));
		assertNull(ConfigTooltip.range(ConfigGuiType.STRING, "a", "b"));
	}
}
