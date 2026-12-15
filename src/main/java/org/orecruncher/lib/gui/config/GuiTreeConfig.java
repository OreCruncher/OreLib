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

package org.orecruncher.lib.gui.config;

import java.util.List;

import javax.annotation.Nonnull;

import org.orecruncher.lib.gui.GuiConfigBase;

import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.fml.client.config.IConfigElement;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * A config screen whose categories fold open in place ({@link TreeConfigEntries}), with tooltips in Dynamic
 * Surroundings' colors ({@link ConfigTooltip}) and sliders for the options marked so. A mod's screen adds its
 * categories with {@link #addCategory}, in the order they are to be listed, and may add rows of its own between them;
 * {@link #decorator} adds its own to the options' labels and tooltips.
 */
@SideOnly(Side.CLIENT)
public class GuiTreeConfig extends GuiConfigBase {

	public GuiTreeConfig(@Nonnull final GuiScreen parentScreen, @Nonnull final List<IConfigElement> configElements,
			@Nonnull final String modID, final boolean allRequireWorldRestart, final boolean allRequireMcRestart,
			@Nonnull final String title) {
		super(parentScreen, configElements, modID, allRequireWorldRestart, allRequireMcRestart, title);
	}

	/**
	 * Adds a category: a section header, its options in their order, then its subcategories the same way
	 */
	protected void addCategory(@Nonnull final ConfigCategory category) {
		TreeConfigEntries.addCategory(this.configElements, category);
	}

	/**
	 * The mod's additions to its options' labels and tooltips; none by default
	 */
	@Nonnull
	public ConfigTooltip.Decorator decorator() {
		return ConfigTooltip.Decorator.NONE;
	}

	@Override
	public void initGui() {
		// The categories fold open in place (GuiConfig makes a plain list of its own until here)
		if (!(this.entryList instanceof TreeConfigEntries) || this.needsRefresh) {
			this.entryList = new TreeConfigEntries(this, this.mc);
			this.needsRefresh = false;
		}
		super.initGui();
	}
}
