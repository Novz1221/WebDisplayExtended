package com.webscreens.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.platform.InputConstants;

/** Shows the page full screen and forwards mouse, scroll and keyboard to it. Esc closes. */
final class ControlScreen extends Screen {
	private final BridgeBrowser browser;
	private int x0, y0, dw, dh;

	ControlScreen(BridgeBrowser browser) {
		super(Component.literal("Web screen"));
		this.browser = browser;
	}

	@Override
	protected void init() {
		browser.setPinned(true);
		browser.setFocus(true);
		// Works even when a site's own fullscreen button does not: the video fills the whole browser area.
		addRenderableWidget(Button.builder(Component.literal("Video full"), b -> browser.toggleVideoFullscreen())
				.bounds(width - 64, 4, 60, 16).build());
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		// no dimming or blur: the page is drawn full screen in extractRenderState()
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		browser.setPinned(false);
		browser.setFocus(false);
		super.onClose();
	}

	private void layout() {
		double aspect = browser.reqW / (double) browser.reqH;
		dw = width;
		dh = (int) Math.round(dw / aspect);
		if (dh > height) {
			dh = height;
			dw = (int) Math.round(dh * aspect);
		}
		x0 = (width - dw) / 2;
		y0 = (height - dh) / 2;
	}

	private int bx(double mx) {
		return (int) Math.max(0, Math.min(browser.reqW - 1, (mx - x0) / dw * browser.reqW));
	}

	private int by(double my) {
		return (int) Math.max(0, Math.min(browser.reqH - 1, (my - y0) / dh * browser.reqH));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		layout();
		g.fill(0, 0, width, height, 0xFF000000);
		Identifier tex = browser.texture();
		if (tex != null) {
			g.blit(RenderPipelines.GUI_TEXTURED, tex, x0, y0, 0f, 0f, dw, dh, browser.reqW, browser.reqH, browser.reqW, browser.reqH);
		} else {
			g.centeredText(font, Component.literal("Waiting for the Android WebView bridge..."), width / 2, height / 2, 0xFFFFFFFF);
		}
		super.extractRenderState(g, mouseX, mouseY, delta); // draws the button on top
	}

	/** GLFW buttons are 0 left, 1 right, 2 middle; the bridge wants 0 left, 1 middle, 2 right. */
	private static int bridgeButton(int glfw) {
		return glfw == 0 ? 0 : (glfw == 1 ? 2 : 1);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) return true; // the Video full button
		browser.mouse(1, bx(event.x()), by(event.y()), bridgeButton(event.buttonInfo().button()));
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		browser.mouse(2, bx(event.x()), by(event.y()), bridgeButton(event.buttonInfo().button()));
		return true;
	}

	@Override
	public void mouseMoved(double mx, double my) {
		browser.mouse(0, bx(mx), by(my), 0);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		browser.mouse(0, bx(event.x()), by(event.y()), 0);
		return true;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
		browser.wheel(bx(mx), by(my), scrollY);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == InputConstants.KEY_ESCAPE) {
			onClose();
			return true;
		}
		browser.key(0, event.key(), (char) 0, event.modifiers());
		return true;
	}

	@Override
	public boolean keyReleased(KeyEvent event) {
		browser.key(1, event.key(), (char) 0, event.modifiers());
		return true;
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		browser.key(2, 0, (char) event.codepoint(), 0);
		return true;
	}
}
