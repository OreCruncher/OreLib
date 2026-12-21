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

import javax.annotation.Nonnull;

import com.google.common.base.Preconditions;
import com.google.common.reflect.TypeToken;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Hands one type of event to {@link #handler} while registered. Forge registers a listener for its method's parameter
 * type, which for {@code T} is {@code Event} once erased: so the listener here takes every event on the bus and passes
 * on only those of the monitor's type. (It was protected, which Forge's bus doesn't look at, so it was never called;
 * made public as it was, every other event would have reached the handler's cast and thrown.)
 */
public abstract class EventMonitor<T extends Event> {

	private final Class<? super T> type;

	/**
	 * A monitor of the event its subclass names ({@code new EventMonitor<RenderTickEvent>() { ... }})
	 */
	@SuppressWarnings("serial")
	public EventMonitor() {
		this.type = new TypeToken<T>(getClass()) {
		}.getRawType();
		Preconditions.checkState(this.type != Event.class,
				"EventMonitor: %s doesn't name its event type; give it to the constructor", getClass().getName());
	}

	/**
	 * A monitor of the given type of event, for a subclass that doesn't name it
	 */
	protected EventMonitor(@Nonnull final Class<T> type) {
		this.type = Preconditions.checkNotNull(type);
	}

	public EventMonitor<T> register() {
		MinecraftForge.EVENT_BUS.register(this);
		return this;
	}

	public EventMonitor<T> unregister() {
		MinecraftForge.EVENT_BUS.unregister(this);
		return this;
	}

	@SubscribeEvent
	@SuppressWarnings("unchecked")
	public final void onEvent(@Nonnull final Event evt) {
		if (this.type.isInstance(evt))
			handler((T) evt);
	}

	public abstract void handler(@Nonnull final T evt);

}
