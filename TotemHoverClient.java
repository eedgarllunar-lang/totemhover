package com.totemhover;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;

/**
 * Opens the inventory -> cursor lands on a Totem of Undying. Hover only:
 * nothing is clicked, picked up or swapped.
 */
public final class TotemHoverClient implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("totemhover");

	// InventoryMenu layout: 9-35 main inventory, 36-44 hotbar. (45 = offhand, skipped on purpose.)
	private static final int MAIN_START = 9;
	private static final int HOTBAR_START = 36;
	private static final int HOTBAR_END = 44;

	private Screen handled;

	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		LOGGER.info("TotemHover loaded.");
	}

	private void tick(Minecraft client) {
		Screen screen = client.screen;
		if (!(screen instanceof InventoryScreen)) {
			handled = null;
			return;
		}
		if (screen == handled || client.player == null) {
			return;
		}
		handled = screen; // once per time the inventory is opened

		try {
			hoverTotem(client, screen);
		} catch (Throwable t) {
			LOGGER.warn("TotemHover could not move the cursor", t);
		}
	}

	private void hoverTotem(Minecraft client, Screen screen) throws ReflectiveOperationException {
		var slots = client.player.inventoryMenu.slots;
		Slot target = findTotem(slots, HOTBAR_START, HOTBAR_END);
		if (target == null) {
			target = findTotem(slots, MAIN_START, HOTBAR_START - 1);
		}
		if (target == null) {
			return; // no totem to hover (one in your offhand is already "equipped")
		}

		int leftPos = readInt(AbstractContainerScreen.class, screen, "leftPos", (screen.width - 176) / 2);
		int topPos = readInt(AbstractContainerScreen.class, screen, "topPos", (screen.height - 166) / 2);

		// center of the 16x16 slot, in GUI-scaled coordinates
		double guiX = leftPos + target.x + 8;
		double guiY = topPos + target.y + 8;

		long window = GLFW.glfwGetCurrentContext();
		if (window == 0L) {
			return;
		}
		int[] w = new int[1];
		int[] h = new int[1];
		GLFW.glfwGetWindowSize(window, w, h);
		double x = guiX * w[0] / screen.width;
		double y = guiY * h[0] / screen.height;

		GLFW.glfwSetCursorPos(window, x, y);
		syncMouseHandler(client, window, x, y);
	}

	private static Slot findTotem(Iterable<Slot> slots, int from, int to) {
		int i = 0;
		for (Slot slot : slots) {
			if (i >= from && i <= to && slot.getItem().is(Items.TOTEM_OF_UNDYING)) {
				return slot;
			}
			i++;
		}
		return null;
	}

	/**
	 * GLFW does not fire its cursor callback for glfwSetCursorPos, so the game would keep drawing
	 * its hover highlight at the old spot until you nudge the mouse. Tell the game's mouse
	 * handler about the new position the same way the real callback would.
	 */
	private static void syncMouseHandler(Minecraft client, long window, double x, double y) {
		try {
			Object mouse = client.mouseHandler;
			for (Method m : mouse.getClass().getDeclaredMethods()) {
				Class<?>[] p = m.getParameterTypes();
				if (m.getName().equals("onMove") && p.length == 3 && p[0] == long.class
						&& p[1] == double.class && p[2] == double.class) {
					m.setAccessible(true);
					m.invoke(mouse, window, x, y);
					return;
				}
			}
		} catch (Throwable ignored) {
			// worst case: highlight shows after the first real mouse movement
		}
	}

	private static int readInt(Class<?> owner, Object instance, String name, int fallback) {
		try {
			Field f = owner.getDeclaredField(name);
			f.setAccessible(true);
			return f.getInt(instance);
		} catch (Throwable t) {
			return fallback;
		}
	}
}
