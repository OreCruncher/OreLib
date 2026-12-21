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

import java.lang.annotation.ElementType;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import org.apache.commons.lang3.StringUtils;
import org.orecruncher.LibBase;
import org.orecruncher.lib.math.MathStuff;

import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

public final class ConfigProcessor {

	@Retention(RetentionPolicy.RUNTIME)
	@Target({ ElementType.TYPE })
	public static @interface Category {
		String value();
	}

	@Retention(RetentionPolicy.RUNTIME)
	@Target({ ElementType.FIELD })
	public static @interface Option {
		String value();
	}

	@Retention(RetentionPolicy.RUNTIME)
	@Target({ ElementType.TYPE, ElementType.FIELD })
	public static @interface LangKey {
		String value();
	}

	@Retention(RetentionPolicy.RUNTIME)
	@Target({ ElementType.TYPE, ElementType.FIELD })
	public static @interface Comment {
		String value();
	}

	@Retention(RetentionPolicy.RUNTIME)
	@Target({ ElementType.FIELD })
	public static @interface DefaultValue {
		String value();
	}

	@Retention(RetentionPolicy.RUNTIME)
	@Target({ ElementType.FIELD })
	public static @interface RangeInt {
		int min() default Integer.MIN_VALUE;

		int max() default Integer.MAX_VALUE;
	}

	@Retention(RetentionPolicy.RUNTIME)
	@Target({ ElementType.FIELD })
	public static @interface RangeFloat {
		float min() default -Float.MAX_VALUE; // Float.MIN_VALUE is the smallest positive float

		float max() default Float.MAX_VALUE;
	}

	@Retention(RetentionPolicy.RUNTIME)
	@Target({ ElementType.TYPE, ElementType.FIELD })
	public static @interface RestartRequired {
		boolean world() default true;

		boolean server() default false;
	}

	@Retention(RetentionPolicy.RUNTIME)
	@Target({ ElementType.FIELD })
	public static @interface Hidden {

	}

	/**
	 * A number option the config screen shows as a slider over its range ({@link RangeInt} or {@link RangeFloat}),
	 * rather than a text field ({@code gui/config/ConfigSliderEntry}). Only for options with both ends of a range,
	 * narrow enough to drag to a value. The option needs a {@link LangKey}: the screen finds it by that.
	 */
	@Retention(RetentionPolicy.RUNTIME)
	@Target({ ElementType.FIELD })
	public static @interface Slider {

		/**
		 * Decimal places a fractional option's slider shows and saves; 0 for a whole number option
		 */
		int decimals() default 0;
	}

	// Each slider option's language key, with its annotation, as the options were processed
	private static final Map<String, Slider> SLIDERS = new ConcurrentHashMap<>();

	// Each enum option without a DefaultValue: its field's value as first processed, the class's own. Read again on a
	// later process (a reload), the field held the player's choice, which became the default.
	private static final Map<Field, Enum<?>> ENUM_DEFAULTS = new ConcurrentHashMap<>();

	/**
	 * The Slider of the option with this language key, of every options class processed; null if it has none
	 */
	@Nullable
	public static Slider sliderOf(@Nullable final String languageKey) {
		return languageKey == null ? null : SLIDERS.get(languageKey);
	}

	/**
	 * Where an option or a category was before, so a config written then keeps its value. On an option: its old
	 * name ({@code value}) and category path ({@code category}), either left out where it is the same as now. On a
	 * category class: the category's old path, for each of its options found there under the same name (an option's
	 * own {@code MovedFrom} is looked at first). The old value is taken only where the new place has none; the old
	 * option is removed either way, and its category with it once that is left empty (unless it is still one of the
	 * processed categories). Several options may move from one old option, which then gives each its value. An
	 * option may name several old places (repeated), tried in order: the first holding a value gives it.
	 */
	@Retention(RetentionPolicy.RUNTIME)
	@Target({ ElementType.TYPE, ElementType.FIELD })
	@Repeatable(MovedFroms.class)
	public static @interface MovedFrom {
		String value() default "";

		String category() default "";
	}

	/**
	 * The container of a repeated MovedFrom
	 */
	@Retention(RetentionPolicy.RUNTIME)
	@Target({ ElementType.TYPE, ElementType.FIELD })
	public static @interface MovedFroms {
		MovedFrom[] value();
	}

	/**
	 * What one call of process saw: the options and categories it declares, and the old places options were moved
	 * from, removed once every option has had its value.
	 */
	private static final class Moves {
		final Set<String> options = new HashSet<>();
		final Set<String> categories = new HashSet<>();
		final List<String[]> old = new ArrayList<>();

		static String key(@Nonnull final String category, @Nonnull final String name) {
			return category.toLowerCase(Locale.ENGLISH) + '\u0000' + name;
		}
	}

	public static void process(@Nonnull final Configuration config, @Nonnull final Class<?> clazz) {
		process(config, clazz, null);
	}

	public static void process(@Nonnull final Configuration config, @Nonnull final Class<?> clazz,
			@Nullable final Object parameters) {
		final Moves moves = new Moves();
		process(config, null, clazz, parameters, moves);
		removeMoved(config, moves);
	}

	private static void process(@Nonnull final Configuration config, @Nullable final String category,
			@Nonnull final Class<?> clazz, @Nullable final Object parameters, @Nonnull final Moves moves) {
		final List<String> order = new ArrayList<>();
		for (final Field field : clazz.getFields()) {
			final Option annotation = field.getAnnotation(Option.class);
			if (annotation != null) {
				final String property = annotation.value();
				order.add(property);
				if (category != null)
					move(config, category, property, field, clazz, moves);
				final String language = field.getAnnotation(LangKey.class) != null
						? field.getAnnotation(LangKey.class).value()
						: null;
				final Slider slider = field.getAnnotation(Slider.class);
				if (slider != null && language != null)
					SLIDERS.put(language, slider);
				final String comment = field.getAnnotation(Comment.class) != null
						? field.getAnnotation(Comment.class).value()
						: null;
				final String defaultValue = field.getAnnotation(DefaultValue.class) != null
						? field.getAnnotation(DefaultValue.class).value()
						: null;

				try {
					final ConfigCategory cat = config.getCategory(category);
					Property prop = cat.get(property);
					final Object fieldValue = field.get(parameters);

					if (fieldValue instanceof Boolean) {
						final boolean dv = StringUtils.isEmpty(defaultValue) ? false : Boolean.valueOf(defaultValue);
						if (prop == null || (prop != null && prop.getType() != Property.Type.BOOLEAN)) {
							cat.remove(property);
							prop = new Property(property, retyped(prop, Property.Type.BOOLEAN, Boolean.toString(dv)),
									Property.Type.BOOLEAN);
							cat.put(property, prop);
						}
						field.set(parameters, config.getBoolean(property, category, dv, comment));
					} else if (fieldValue instanceof Integer) {
						int minInt = Integer.MIN_VALUE;
						int maxInt = Integer.MAX_VALUE;
						final RangeInt mmi = field.getAnnotation(RangeInt.class);
						if (mmi != null) {
							minInt = mmi.min();
							maxInt = mmi.max();
						}
						final int dv = StringUtils.isEmpty(defaultValue) ? MathStuff.clamp(0, minInt, maxInt)
								: Integer.valueOf(defaultValue);
						if (prop == null || (prop != null && prop.getType() != Property.Type.INTEGER)) {
							cat.remove(property);
							prop = new Property(property, retyped(prop, Property.Type.INTEGER, Integer.toString(dv)),
									Property.Type.INTEGER);
							cat.put(property, prop);
						}
						field.set(parameters, config.getInt(property, category, dv, minInt, maxInt, comment));
						prop.setValue(field.getInt(parameters));
					} else if (fieldValue instanceof Float) {
						float minFloat = -Float.MAX_VALUE;
						float maxFloat = Float.MAX_VALUE;
						final RangeFloat mmf = field.getAnnotation(RangeFloat.class);
						if (mmf != null) {
							minFloat = mmf.min();
							maxFloat = mmf.max();
						}
						final float dv = StringUtils.isEmpty(defaultValue) ? MathStuff.clamp(0F, minFloat, maxFloat)
								: Float.valueOf(defaultValue);
						if (prop == null || (prop != null && prop.getType() != Property.Type.DOUBLE)) {
							cat.remove(property);
							prop = new Property(property, retyped(prop, Property.Type.DOUBLE, Float.toString(dv)),
									Property.Type.DOUBLE);
							cat.put(property, prop);
						}
						field.set(parameters, config.getFloat(property, category, dv, minFloat, maxFloat, comment));
						// As a float's text: Property has no float setValue, and as a double 0.3F was written
						// 0.30000001192092896, which the config screen's sliders took for a change
						prop.setValue(Float.toString(field.getFloat(parameters)));
					} else if (field.getType().isEnum()) {
						processEnum(config, cat, category, property, field, parameters, defaultValue, comment);
					} else if (fieldValue instanceof String) {
						field.set(parameters, config.getString(property, category, defaultValue, comment));
					} else if (fieldValue instanceof String[]) {
						field.set(parameters, config.getStringList(property, category,
								StringUtils.split(defaultValue, ','), comment));
					}

					// getString and getStringList create a missing property without handing it back, so on a
					// fresh config prop was still null here for String and String[] options
					prop = cat.get(property);
					if (prop == null)
						continue; // A field type this processor doesn't handle

					// Configure other settings
					if (!StringUtils.isEmpty(language))
						prop.setLanguageKey(language);
					if (field.getAnnotation(RestartRequired.class) != null) {
						final RestartRequired restart = field.getAnnotation(RestartRequired.class);
						prop.setRequiresMcRestart(restart.server());
						prop.setRequiresWorldRestart(restart.world());
					} else {
						prop.setRequiresMcRestart(false);
						prop.setRequiresWorldRestart(false);
					}

					prop.setShowInGui(field.getAnnotation(Hidden.class) == null);

				} catch (final Throwable t) {
					LibLog.log().error("Unable to parse configuration", t);
				}
			}
		}

		// The options in the order the class declares them, for the config screen and the file (Forge sorts them by
		// name otherwise). The JVM gives a class's fields in declaration order, though the language doesn't promise it.
		// Any property the category has beyond these (one only the file has) follows them.
		// (A copy: Forge adds the file's other properties to the list it is given, and order stays the declared ones.)
		if (category != null && !order.isEmpty())
			config.getCategory(category).setPropertyOrder(new ArrayList<>(order));

		// Look for inner static classes with Category tags and recurse, in the order the class declares them, so the
		// subcategories are made (and listed, on the config screen and in the file) in that order. javac writes a
		// class's nested classes last declared first, and the JVM hands them back as written, so they are taken in
		// reverse: ConfigProcessorTests fails should a compiler write them otherwise.
		final Class<?>[] nested = clazz.getDeclaredClasses();
		final Set<String> declared = new HashSet<>();
		for (int i = nested.length - 1; i >= 0; i--) {
			final Class<?> c = nested[i];
			final Category annotation = c.getAnnotation(Category.class);
			if (annotation != null) {
				final String s = StringUtils.isEmpty(category) ? annotation.value()
						: category + "." + annotation.value();

				final LangKey lk = c.getAnnotation(LangKey.class);
				if (lk != null)
					config.setCategoryLanguageKey(s, lk.value());

				final RestartRequired rr = c.getAnnotation(RestartRequired.class);
				if (rr != null) {
					config.setCategoryRequiresMcRestart(s, rr.server());
					config.setCategoryRequiresWorldRestart(s, rr.world());
				} else {
					config.setCategoryRequiresMcRestart(s, false);
					config.setCategoryRequiresWorldRestart(s, false);
				}

				setCategoryPath(c, s);
				moves.categories.add(s.toLowerCase(Locale.ENGLISH));
				declared.add(s.toLowerCase(Locale.ENGLISH));

				final Comment com = c.getAnnotation(Comment.class);
				if (com != null)
					config.setCategoryComment(s, com.value());

				process(config, s, c, parameters, moves);
			}
		}

		// What only the file has (an option or a subcategory a version since dropped) stays in the file but off the
		// config screen, where it showed as rows of its own
		if (category != null && config.hasCategory(category))
			hideUndeclared(config.getCategory(category), order, declared);
	}

	static void hideUndeclared(@Nonnull final ConfigCategory category, @Nonnull final Collection<String> options,
			@Nonnull final Set<String> subcategories) {
		for (final Property prop : category.values())
			if (!options.contains(prop.getName()))
				prop.setShowInGui(false);
		for (final ConfigCategory child : category.getChildren())
			if (!subcategories.contains(child.getQualifiedName().toLowerCase(Locale.ENGLISH)))
				hideUndeclared(child, Collections.emptySet(), Collections.emptySet());
	}

	/**
	 * An enum option, kept as text: the constant's name in lower case, matched ignoring case, with the names as the
	 * property's valid values (the config screen cycles through them). Its default is DefaultValue's name or ordinal,
	 * else the field's value the first time it is processed (the class's own, not a choice read into it since). A value saved as a number (the option was an int of ordinals) is taken as the
	 * ordinal, so a config written then keeps its choice; one that names no constant gives the default.
	 */
	@SuppressWarnings("unchecked")
	static void processEnum(@Nonnull final Configuration config, @Nonnull final ConfigCategory cat,
			@Nonnull final String category, @Nonnull final String property, @Nonnull final Field field,
			@Nullable final Object parameters, @Nullable final String defaultValue, @Nullable final String comment)
			throws IllegalAccessException {
		final Enum<?>[] constants = ((Class<? extends Enum<?>>) field.getType()).getEnumConstants();
		final String[] names = new String[constants.length];
		for (int i = 0; i < constants.length; i++)
			names[i] = enumName(constants[i]);

		Enum<?> dv = parseEnum(constants, defaultValue);
		if (dv == null) {
			dv = ENUM_DEFAULTS.get(field);
			if (dv == null) {
				final Enum<?> own = (Enum<?>) field.get(parameters);
				dv = own != null ? own : constants[0];
				ENUM_DEFAULTS.put(field, dv);
			}
		}

		final Property existing = cat.get(property);
		if (existing != null && (existing.getType() != Property.Type.STRING || existing.isList())) {
			final Enum<?> was = existing.isList() ? null : parseEnum(constants, existing.getString());
			cat.remove(property);
			cat.put(property, new Property(property, enumName(was != null ? was : dv), Property.Type.STRING));
		}

		Enum<?> value = parseEnum(constants, config.getString(property, category, enumName(dv), comment, names));
		if (value == null)
			value = dv;
		field.set(parameters, value);
		cat.get(property).set(enumName(value));
	}

	/**
	 * A saved value for an option whose type has changed (in place, or with a MovedFrom: int to float, say), as the
	 * option's new type writes it; the fallback (the default) where it isn't one. The property was replaced by the
	 * default, so the player's value was lost.
	 */
	@Nonnull
	static String retyped(@Nullable final Property was, @Nonnull final Property.Type type,
			@Nonnull final String fallback) {
		if (was == null || was.isList() || StringUtils.isBlank(was.getString()))
			return fallback;
		final String text = was.getString().trim();
		final double number;
		if ("true".equalsIgnoreCase(text))
			number = 1D;
		else if ("false".equalsIgnoreCase(text))
			number = 0D;
		else {
			try {
				number = Double.parseDouble(text);
			} catch (final NumberFormatException e) {
				return fallback;
			}
			if (Double.isNaN(number) || Double.isInfinite(number))
				return fallback;
		}
		switch (type) {
		case BOOLEAN:
			return Boolean.toString(number != 0D);
		case INTEGER:
			return Long.toString(Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, Math.round(number))));
		case DOUBLE:
			return Float.toString((float) number);
		default:
			return fallback;
		}
	}

	@Nonnull
	static String enumName(@Nonnull final Enum<?> constant) {
		return constant.name().toLowerCase(Locale.ROOT);
	}

	/**
	 * The constant a config value names, ignoring case, or whose ordinal it is; null for anything else.
	 */
	@Nullable
	static Enum<?> parseEnum(@Nonnull final Enum<?>[] constants, @Nullable final String text) {
		if (StringUtils.isBlank(text))
			return null;
		final String value = text.trim();
		for (final Enum<?> constant : constants)
			if (constant.name().equalsIgnoreCase(value))
				return constant;
		if (StringUtils.isNumeric(value)) {
			try {
				final int ordinal = Integer.parseInt(value);
				if (ordinal < constants.length)
					return constants[ordinal];
			} catch (final NumberFormatException e) {
				// Too long for an int: no constant's
			}
		}
		return null;
	}

	/**
	 * Gives an option the value it had where it was before (MovedFrom), if it has none where it is now, and notes the
	 * old places to remove once every option is processed.
	 */
	private static void move(@Nonnull final Configuration config, @Nonnull final String category,
			@Nonnull final String property, @Nonnull final Field field, @Nonnull final Class<?> clazz,
			@Nonnull final Moves moves) {
		moves.options.add(Moves.key(category, property));

		final List<String[]> from = new ArrayList<>(2);
		for (final MovedFrom option : field.getAnnotationsByType(MovedFrom.class))
			from.add(new String[] { StringUtils.isEmpty(option.category()) ? category : option.category(),
					StringUtils.isEmpty(option.value()) ? property : option.value() });
		for (final MovedFrom group : clazz.getAnnotationsByType(MovedFrom.class))
			if (!StringUtils.isEmpty(group.value()))
				from.add(new String[] { group.value(), property });
		if (from.isEmpty())
			return;

		moves.old.addAll(from);
		if (config.hasKey(category, property))
			return;
		for (final String[] old : from) {
			if (!config.hasKey(old[0], old[1]))
				continue;
			final Property was = config.getCategory(old[0]).get(old[1]);
			final Property now = was.isList() ? new Property(property, was.getStringList(), was.getType())
					: new Property(property, was.getString(), was.getType());
			config.getCategory(category).put(property, now);
			return;
		}
	}

	/**
	 * Removes the options moved elsewhere (unless one is still an option where it is), and their categories once left
	 * empty, unless processed.
	 */
	private static void removeMoved(@Nonnull final Configuration config, @Nonnull final Moves moves) {
		for (final String[] old : moves.old) {
			if (moves.options.contains(Moves.key(old[0], old[1])) || !config.hasCategory(old[0]))
				continue;
			ConfigCategory cat = config.getCategory(old[0]);
			cat.remove(old[1]);
			while (cat != null && cat.isEmpty() && cat.getChildren().isEmpty()
					&& !moves.categories.contains(cat.getQualifiedName().toLowerCase(Locale.ENGLISH))) {
				final ConfigCategory parent = cat.parent;
				config.removeCategory(cat);
				cat = parent;
			}
		}
	}

	/**
	 * Gives a category class's static String PATH field, if it has one, the category's path. It is optional, so a
	 * class without one is passed over quietly: ReflectedField warned about each (a line in the log for every category
	 * of every mod using this).
	 */
	static void setCategoryPath(@Nonnull final Class<?> clazz, @Nonnull final String path) {
		final Field field;
		try {
			field = clazz.getDeclaredField("PATH");
		} catch (final NoSuchFieldException e) {
			return;
		}
		if (field.getType() != String.class || !Modifier.isStatic(field.getModifiers())
				|| Modifier.isFinal(field.getModifiers()))
			return;
		try {
			field.setAccessible(true);
			field.set(null, path);
		} catch (final Exception e) {
			LibBase.log().warn("Unable to set [%s::PATH]: %s", clazz.getName(), e.getMessage());
		}
	}
}
