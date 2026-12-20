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

import javax.annotation.Nonnull;

import org.orecruncher.lib.ConfigProcessor;
import org.orecruncher.lib.ConfigProcessor.Slider;

import net.minecraftforge.common.config.Property;
import net.minecraftforge.fml.client.config.ConfigGuiType;
import net.minecraftforge.fml.client.config.GuiConfig;
import net.minecraftforge.fml.client.config.GuiConfigEntries;
import net.minecraftforge.fml.client.config.GuiSlider;
import net.minecraftforge.fml.client.config.IConfigElement;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * A config screen row with a slider over an option's range, for the options marked {@link Slider} (the 26.x line's
 * config screen has sliders where Forge's has text fields). Forge's own slider row, showing and saving a fractional
 * option to its {@link Slider#decimals()}: Forge's shows one decimal and saves the slider's unrounded value.
 * <p>
 * An option is matched to its field by language key, which every option has and the rows carry:
 * {@link ConfigProcessor} notes each slider option's as it reads them.
 */
@SideOnly(Side.CLIENT)
public class ConfigSliderEntry extends GuiConfigEntries.NumberSliderEntry implements GuiSlider.ISlider {

	private final int decimals;

	public ConfigSliderEntry(@Nonnull final GuiConfig owningScreen, @Nonnull final GuiConfigEntries owningEntryList,
			@Nonnull final IConfigElement configElement) {
		super(owningScreen, owningEntryList, configElement);
		final Slider slider = ConfigProcessor.sliderOf(configElement.getLanguageKey());
		this.decimals = slider == null ? 0 : slider.decimals();
		if (!this.isInteger()) {
			// Told of each move (drag, click, reset, undo), so the text is the value as it will be saved
			slider().parent = this;
			slider().updateSlider();
		}
	}

	@Override
	public void onChangeSliderValue(@Nonnull final GuiSlider slider) {
		if (slider.drawString)
			slider.displayString = slider.dispString + SliderValues.text(slider.getValue(), this.decimals)
					+ slider.suffix;
	}

	/**
	 * Shows the property as a slider in the config screen, if its option is marked {@link Slider}
	 */
	public static void apply(@Nonnull final Property property) {
		if (ConfigProcessor.sliderOf(property.getLanguageKey()) != null)
			property.setConfigEntryClass(ConfigSliderEntry.class);
	}

	private boolean isInteger() {
		return this.configElement.getType() == ConfigGuiType.INTEGER;
	}

	private GuiSlider slider() {
		return (GuiSlider) this.btnValue;
	}

	/**
	 * The slider's value as shown, to its decimal places
	 */
	private double rounded() {
		return SliderValues.round(slider().getValue(), this.decimals);
	}

	@Override
	public boolean isDefault() {
		if (this.isInteger())
			return super.isDefault();
		return SliderValues.same(slider().getValue(), Double.parseDouble(String.valueOf(this.configElement.getDefault())),
				this.decimals);
	}

	@Override
	public boolean isChanged() {
		if (this.isInteger())
			return super.isChanged();
		return !SliderValues.same(slider().getValue(), this.beforeValue, this.decimals);
	}

	@Override
	public boolean saveConfigElement() {
		if (this.isInteger())
			return super.saveConfigElement();
		if (this.enabled() && this.isChanged()) {
			this.configElement.set(this.rounded());
			return this.configElement.requiresMcRestart();
		}
		return false;
	}
}
