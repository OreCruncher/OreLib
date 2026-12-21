// SPDX-License-Identifier: MIT
// Copyright (c) OreCruncher - https://github.com/OreCruncher/OreLib

package org.orecruncher.lib;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nonnull;

import org.junit.jupiter.api.Test;

import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * EventMonitor's listener is one Forge's bus finds (a public method: it was protected, never called) and hands on only
 * the monitor's own type of event (registered, it hears every event, as its parameter erases to Event)
 */
public class EventMonitorTests {

	public static class Ping extends Event {
	}

	public static class Pong extends Event {
	}

	private static final class PingMonitor extends EventMonitor<Ping> {
		final List<Ping> heard = new ArrayList<>();

		@Override
		public void handler(@Nonnull final Ping evt) {
			this.heard.add(evt);
		}
	}

	@Test
	public void theListenerIsOneForgesBusFinds() throws NoSuchMethodException {
		// Forge's EventBus.register looks through getMethods(): public ones only
		final Method listener = PingMonitor.class.getMethod("onEvent", Event.class);
		assertTrue(Modifier.isPublic(listener.getModifiers()));
		assertTrue(listener.isAnnotationPresent(SubscribeEvent.class));
	}

	@Test
	public void onlyItsOwnTypeReachesTheHandler() {
		final PingMonitor monitor = new PingMonitor();
		final Ping ping = new Ping();
		monitor.onEvent(new Pong());
		monitor.onEvent(new Event());
		monitor.onEvent(ping);
		assertEquals(1, monitor.heard.size());
		assertEquals(ping, monitor.heard.get(0));
	}

	@Test
	public void aTypeGivenToTheConstructorWorksToo() {
		final List<Event> heard = new ArrayList<>();
		final EventMonitor<Pong> monitor = new EventMonitor<Pong>(Pong.class) {
			@Override
			public void handler(@Nonnull final Pong evt) {
				heard.add(evt);
			}
		};
		monitor.onEvent(new Ping());
		monitor.onEvent(new Pong());
		assertEquals(1, heard.size());
	}

	private static class Unnamed<E extends Event> extends EventMonitor<E> {
		@Override
		public void handler(@Nonnull final E evt) {
		}
	}

	@Test
	public void aMonitorThatDoesntNameItsTypeIsRefused() {
		assertThrows(IllegalStateException.class, Unnamed::new);
	}
}
