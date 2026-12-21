/*
 * Licensed under the MIT License (MIT).
 *
 * Copyright (c) OreCruncher
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */

package org.orecruncher.lib;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.orecruncher.lib.ConfigProcessor.Category;
import org.orecruncher.lib.ConfigProcessor.Comment;
import org.orecruncher.lib.ConfigProcessor.DefaultValue;
import org.orecruncher.lib.ConfigProcessor.LangKey;
import org.orecruncher.lib.ConfigProcessor.MovedFrom;
import org.orecruncher.lib.ConfigProcessor.Option;
import org.orecruncher.lib.ConfigProcessor.RangeFloat;
import org.orecruncher.lib.ConfigProcessor.RangeInt;
import org.orecruncher.lib.ConfigProcessor.Slider;

import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

/**
 * Tests for ConfigProcessor: the optional PATH field a config category class may have, enum options, and options
 * moved from where they were (MovedFrom). The configs are Forge's, made without a file.
 */
public class ConfigProcessorTests {

	public enum Style {
		ROUND, DARK_ROUND, SQUARE, PIXELATED
	}

	public static class Enums {
		@Category("fx")
		@Comment("Effects")
		public static class fx {
			@Option("Style")
			@DefaultValue("square")
			@Comment("The style")
			public static Style style = Style.ROUND;

			@Option("Other")
			@Comment("No default value: the field's own")
			public static Style other = Style.DARK_ROUND;
		}
	}

	private static Configuration enums(final Property... saved) {
		Enums.fx.style = Style.ROUND;
		Enums.fx.other = Style.DARK_ROUND;
		final Configuration config = new Configuration();
		for (final Property p : saved)
			config.getCategory("fx").put(p.getName(), p);
		ConfigProcessor.process(config, Enums.class);
		return config;
	}

	@Test
	public void anEnumTakesItsDefaultAsTextWithItsChoices() {
		final Configuration config = enums();
		assertSame(Style.SQUARE, Enums.fx.style);
		assertSame(Style.DARK_ROUND, Enums.fx.other);
		final Property prop = config.getCategory("fx").get("Style");
		assertEquals(Property.Type.STRING, prop.getType());
		assertEquals("square", prop.getString());
		assertArrayEquals(new String[] { "round", "dark_round", "square", "pixelated" }, prop.getValidValues());
	}

	@Test
	public void anEnumReadsANameInAnyCase() {
		enums(new Property("Style", "Pixelated", Property.Type.STRING));
		assertSame(Style.PIXELATED, Enums.fx.style);
	}

	@Test
	public void anOrdinalSavedByAnIntOptionKeepsItsChoice() {
		final Configuration config = enums(new Property("Style", "1", Property.Type.INTEGER));
		assertSame(Style.DARK_ROUND, Enums.fx.style);
		final Property prop = config.getCategory("fx").get("Style");
		assertEquals(Property.Type.STRING, prop.getType());
		assertEquals("dark_round", prop.getString());
	}

	@Test
	public void aValueNamingNoConstantGivesTheDefault() {
		final Configuration config = enums(new Property("Style", "hexagonal", Property.Type.STRING),
				new Property("Other", "9", Property.Type.INTEGER));
		assertSame(Style.SQUARE, Enums.fx.style);
		assertEquals("square", config.getCategory("fx").get("Style").getString());
		assertSame(Style.DARK_ROUND, Enums.fx.other);
	}

	@Test
	public void anEnumWithoutADefaultKeepsTheClasssOwnAfterAChoice() {
		// Read from the field each time, the choice processed the first time became the default the second (a reload)
		final Configuration config = enums(new Property("Other", "pixelated", Property.Type.STRING));
		assertSame(Style.PIXELATED, Enums.fx.other);
		ConfigProcessor.process(config, Enums.class);
		assertSame(Style.PIXELATED, Enums.fx.other);
		assertEquals("dark_round", config.getCategory("fx").get("Other").getDefault());
		ConfigProcessor.process(new Configuration(), Enums.class);
		assertSame(Style.DARK_ROUND, Enums.fx.other);
	}

	public static class Retyped {
		@Category("fx")
		@Comment("Effects")
		public static class fx {
			@Option("Strength")
			@DefaultValue("0.5")
			@Comment("Was an int option, a percent's place: retyped where it was")
			public static float strength = 0.5F;

			@Option("Range")
			@DefaultValue("16")
			@Comment("Was a float, moved and retyped")
			@MovedFrom("Old Range")
			public static int range = 16;

			@Option("Enabled")
			@DefaultValue("false")
			@Comment("Was an int of 0 or 1")
			public static boolean enabled = false;

			@Option("Scale")
			@DefaultValue("2.0")
			@Comment("Text that isn't a number: the default")
			public static float scale = 2F;
		}
	}

	@Test
	public void anOptionThatChangesItsTypeKeepsItsValue() {
		Retyped.fx.strength = 0.5F;
		Retyped.fx.range = 16;
		Retyped.fx.enabled = false;
		Retyped.fx.scale = 2F;
		final Configuration config = new Configuration();
		final ConfigCategory fx = config.getCategory("fx");
		fx.put("Strength", new Property("Strength", "3", Property.Type.INTEGER));
		fx.put("Old Range", new Property("Old Range", "23.6", Property.Type.DOUBLE));
		fx.put("Enabled", new Property("Enabled", "1", Property.Type.INTEGER));
		fx.put("Scale", new Property("Scale", "big", Property.Type.STRING));
		ConfigProcessor.process(config, Retyped.class);
		assertEquals(3F, Retyped.fx.strength);
		assertEquals(Property.Type.DOUBLE, fx.get("Strength").getType());
		assertEquals(24, Retyped.fx.range);
		assertEquals(Property.Type.INTEGER, fx.get("Range").getType());
		assertFalse(config.hasKey("fx", "Old Range"));
		assertTrue(Retyped.fx.enabled);
		assertEquals(2F, Retyped.fx.scale);
	}

	public static class Moved {
		@Category("effects")
		@Comment("Effects")
		public static class effects {
			@Option("Block Effect Range")
			@DefaultValue("40")
			@Comment("Blocks")
			@MovedFrom("Special Effect Range")
			public static int blockRange = 40;

			@Option("Entity Effect Range")
			@DefaultValue("32")
			@Comment("Entities")
			@MovedFrom("Special Effect Range")
			public static int entityRange = 32;

			@Option("Footprint Style")
			@DefaultValue("square")
			@Comment("Footprints")
			@MovedFrom(category = "player", value = "Footprints")
			public static Style footprints = Style.SQUARE;
		}

		@Category("blocks")
		@Comment("Block effects")
		public static class blocks {
			@Option("Block Effect Range")
			@DefaultValue("40")
			@Comment("Moved twice: from effects, which had it from Special Effect Range")
			@MovedFrom(category = "effects", value = "Block Effect Range")
			@MovedFrom(category = "effects", value = "Special Effect Range")
			public static int range = 40;
		}

		@Category("diagnostics")
		@Comment("Diagnostics")
		@MovedFrom("logging")
		public static class diagnostics {
			@Option("Enable Debug Logging")
			@DefaultValue("false")
			@Comment("Debug")
			public static boolean debug = false;

			@Option("Flag Mask")
			@DefaultValue("0")
			@Comment("Flags")
			@MovedFrom(category = "logging", value = "Debug Flag Mask")
			public static int flags = 0;
		}
	}

	private static Configuration moved(final String[]... saved) {
		Moved.effects.blockRange = 40;
		Moved.effects.entityRange = 32;
		Moved.effects.footprints = Style.SQUARE;
		Moved.diagnostics.debug = false;
		Moved.diagnostics.flags = 0;
		Moved.blocks.range = 40;
		final Configuration config = new Configuration();
		for (final String[] p : saved)
			config.getCategory(p[0]).put(p[1], new Property(p[1], p[2], Property.Type.valueOf(p[3])));
		ConfigProcessor.process(config, Moved.class);
		return config;
	}

	@Test
	public void oneOldOptionGivesEachOptionMovedFromItItsValue() {
		final Configuration config = moved(new String[] { "effects", "Special Effect Range", "24", "INTEGER" });
		assertEquals(24, Moved.effects.blockRange);
		assertEquals(24, Moved.effects.entityRange);
		assertFalse(config.hasKey("effects", "Special Effect Range"));
	}

	@Test
	public void anOptionMovedToAnotherCategoryLeavesThatEmptyCategoryGone() {
		final Configuration config = moved(new String[] { "player", "Footprints", "3", "INTEGER" });
		assertSame(Style.PIXELATED, Moved.effects.footprints);
		assertEquals("pixelated", config.getCategory("effects").get("Footprint Style").getString());
		assertFalse(config.hasCategory("player"));
	}

	@Test
	public void aMovedCategoryBringsItsOptions() {
		final Configuration config = moved(new String[] { "logging", "Enable Debug Logging", "true", "BOOLEAN" },
				new String[] { "logging", "Debug Flag Mask", "5", "INTEGER" });
		assertTrue(Moved.diagnostics.debug);
		assertEquals(5, Moved.diagnostics.flags);
		assertFalse(config.hasCategory("logging"));
	}

	@Test
	public void theNewPlaceKeepsItsValueAndTheOldIsRemoved() {
		final Configuration config = moved(new String[] { "effects", "Special Effect Range", "24", "INTEGER" },
				new String[] { "effects", "Block Effect Range", "50", "INTEGER" });
		assertEquals(50, Moved.effects.blockRange);
		assertEquals(24, Moved.effects.entityRange);
		assertFalse(config.hasKey("effects", "Special Effect Range"));
	}

	@Test
	public void anOldCategoryWithOtherOptionsStays() {
		final Configuration config = moved(new String[] { "player", "Footprints", "1", "INTEGER" },
				new String[] { "player", "Something Else", "x", "STRING" });
		assertSame(Style.DARK_ROUND, Moved.effects.footprints);
		assertFalse(config.hasKey("player", "Footprints"));
		assertTrue(config.hasKey("player", "Something Else"));
	}

	@Test
	public void severalOldPlacesAreTriedInOrder() {
		moved(new String[] { "effects", "Special Effect Range", "24", "INTEGER" });
		assertEquals(24, Moved.blocks.range);
		moved(new String[] { "effects", "Special Effect Range", "24", "INTEGER" },
				new String[] { "effects", "Block Effect Range", "50", "INTEGER" });
		assertEquals(50, Moved.blocks.range);
	}

	@Test
	public void nothingMovedLeavesTheDefaults() {
		final Configuration config = moved();
		assertEquals(40, Moved.effects.blockRange);
		assertEquals(32, Moved.effects.entityRange);
		assertSame(Style.SQUARE, Moved.effects.footprints);
		assertFalse(config.hasCategory("logging"));
		assertFalse(config.hasCategory("player"));
	}

	static class WithPath {
		static String PATH;
	}

	static class WithoutPath {
		static String OTHER;
	}

	static class WithFinalPath {
		static final String PATH = "fixed";
	}

	static class WithInstancePath {
		String PATH;
	}

	@Test
	public void aCategoryWithAPathGetsItsCategory() {
		ConfigProcessor.setCategoryPath(WithPath.class, "sound.footsteps");
		assertEquals("sound.footsteps", WithPath.PATH);
	}

	@Test
	public void aCategoryWithoutOneIsPassedOver() {
		ConfigProcessor.setCategoryPath(WithoutPath.class, "fog");
		assertNull(WithoutPath.OTHER);
	}

	@Test
	public void aPathThatCannotTakeItIsLeftAlone() {
		ConfigProcessor.setCategoryPath(WithFinalPath.class, "rain");
		assertEquals("fixed", WithFinalPath.PATH);
		final WithInstancePath instance = new WithInstancePath();
		ConfigProcessor.setCategoryPath(WithInstancePath.class, "rain");
		assertNull(instance.PATH);
	}

	public static class Ordered {
		@Category("order")
		public static class order {
			@Option("Zebra")
			public static boolean zebra = false;

			@Option("Apple")
			public static int apple = 0;

			@Option("Mango")
			public static float mango = 0F;
		}
	}

	@Test
	public void optionsKeepTheOrderTheClassDeclares() {
		final Configuration config = new Configuration();
		config.getCategory("order").put("Kiwi", new Property("Kiwi", "x", Property.Type.STRING));
		ConfigProcessor.process(config, Ordered.class);
		final List<String> names = new ArrayList<>();
		for (final Property p : config.getCategory("order").getOrderedValues())
			names.add(p.getName());
		// One only the file has comes after the declared options
		assertEquals(Arrays.asList("Zebra", "Apple", "Mango", "Kiwi"), names);
	}

	@Test
	public void whatOnlyTheFileHasIsKeptButOffTheScreen() {
		// An option and a subcategory a version since dropped showed as rows of their own
		final Configuration config = new Configuration();
		config.getCategory("order").put("Kiwi", new Property("Kiwi", "x", Property.Type.STRING));
		config.getCategory("order.dropped").put("Old", new Property("Old", "1", Property.Type.INTEGER));
		config.getCategory("order.dropped.deeper").put("Older", new Property("Older", "2", Property.Type.INTEGER));
		ConfigProcessor.process(config, Ordered.class);
		final ConfigCategory order = config.getCategory("order");
		assertTrue(order.get("Zebra").showInGui());
		assertTrue(order.get("Apple").showInGui());
		assertFalse(order.get("Kiwi").showInGui());
		assertEquals("x", order.get("Kiwi").getString());
		assertFalse(config.getCategory("order.dropped").get("Old").showInGui());
		assertFalse(config.getCategory("order.dropped.deeper").get("Older").showInGui());
	}

	@Test
	public void declaredSubcategoriesStayOnTheScreen() {
		final Configuration config = new Configuration();
		ConfigProcessor.process(config, Nested.class);
		ConfigProcessor.process(config, Nested.class);
		assertTrue(config.getCategory("outer.zebra").get("A").showInGui());
		assertTrue(config.getCategory("outer.mango").get("C").showInGui());
	}

	public static class Nested {
		@Category("outer")
		public static class outer {
			@Category("zebra")
			public static class zebra {
				@Option("A")
				public static boolean a = false;
			}

			@Category("apple")
			public static class apple {
				@Option("B")
				public static boolean b = false;
			}

			@Category("mango")
			public static class mango {
				@Option("C")
				public static boolean c = false;
			}
		}
	}

	@Test
	public void subcategoriesKeepTheOrderTheClassDeclares() {
		final Configuration config = new Configuration();
		ConfigProcessor.process(config, Nested.class);
		final List<String> names = new ArrayList<>();
		for (final ConfigCategory c : config.getCategory("outer").getChildren())
			names.add(c.getName());
		assertEquals(Arrays.asList("zebra", "apple", "mango"), names);
	}

	public static class Sliders {
		@Category("hud")
		public static class hud {
			@Option("Scale")
			@LangKey("test.sliders.scale")
			@RangeFloat(min = 0.5F, max = 4F)
			@Slider(decimals = 1)
			public static float scale = 1F;

			@Option("Range")
			@LangKey("test.sliders.range")
			@RangeInt(min = 8, max = 32)
			@Slider
			public static int range = 16;

			@Option("Offset")
			@LangKey("test.sliders.offset")
			@RangeInt(min = 0)
			public static int offset = 5;
		}
	}

	/**
	 * The config screen shows an option marked Slider as one, finding it by its language key
	 * (gui/config/ConfigSliderEntry): processing the options notes each
	 */
	@Test
	public void aSliderOptionIsFoundByItsLanguageKey() {
		ConfigProcessor.process(new Configuration(), Sliders.class);
		assertEquals(1, ConfigProcessor.sliderOf("test.sliders.scale").decimals());
		assertEquals(0, ConfigProcessor.sliderOf("test.sliders.range").decimals());
		assertNull(ConfigProcessor.sliderOf("test.sliders.offset"), "not a slider");
		assertNull(ConfigProcessor.sliderOf(null));
	}

	public static class Floats {
		@Category("fx")
		@Comment("Effects")
		public static class fx {
			@Option("Strength")
			@DefaultValue("0.3")
			@RangeFloat(min = 0, max = 1)
			@Comment("A fraction")
			public static float strength = 0.3F;
		}
	}

	private static Configuration floats(final Property... saved) {
		final Configuration config = new Configuration();
		for (final Property p : saved)
			config.getCategory("fx").put(p.getName(), p);
		ConfigProcessor.process(config, Floats.class);
		return config;
	}

	@Test
	public void aFloatIsSavedAsAFloatsText() {
		final Property prop = floats().getCategory("fx").get("Strength");
		assertEquals("0.3", prop.getString(), "as a double, 0.3F was 0.30000001192092896");
		assertEquals("0.3", prop.getDefault());
		assertEquals(0.3F, Floats.fx.strength);
	}

	@Test
	public void aFloatWrittenAtDoublePrecisionIsSavedShort() {
		final Property prop = floats(new Property("Strength", "0.6000000238418579", Property.Type.DOUBLE))
				.getCategory("fx").get("Strength");
		assertEquals(0.6F, Floats.fx.strength);
		assertEquals("0.6", prop.getString());
	}
}
