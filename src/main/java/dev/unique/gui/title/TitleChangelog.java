package dev.unique.gui.title;
import dev.unique.gui.Palette;

import dev.unique.gui.component.Controls;
import dev.unique.module.impl.misc.InterfaceOptions;
import dev.unique.render.NvgCanvas;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Changes available in the bundled client. */
public final class TitleChangelog extends ClickableWidget {
	private static final int TEXT = 0xFFF4F1F6, DIM = 0x9EF4F1F6;
	private static final List<Release> RELEASES = List.of(
		new Release("0.1.0", List.of("Glass menu with config and checkpoint previews.",
			"Compact inventory, equipment and armor durability warnings.",
			"Surface minimap, compass and waypoint tracking.",
			"Saved configs, category icons and simple button animations.",
			"Right Shift opens the in-game menu.")));

	private final TitleLayout layout;
	private final TextRenderer font;
	private final List<Row> rows;
	private final int bodyY, bodyHeight, paddedWidth, contentHeight;
	private final float rowSize;
	private double scroll;

	public TitleChangelog(TitleLayout layout, TextRenderer font, double oldScroll) {
		super(layout.newsX(), layout.newsTop(), layout.newsWidth(), 1, Text.literal("Changelog"));
		this.layout = layout;
		this.font = font;
		bodyY = layout.px(60);
		rowSize = 13 * layout.scale();
		paddedWidth = Math.max(1, getWidth() - layout.px(24) * 2);
		int versionWidth = Math.min(layout.px(60), paddedWidth / 3);
		int lineWidth = Math.max(1, paddedWidth - versionWidth);
		List<Row> content = new ArrayList<>();
		int y = 0;
		for (int i = 0; i < RELEASES.size(); i++) {
			Release release = RELEASES.get(i);
			if (i != 0) {
				y += layout.px(12);
				content.add(new Row(null, 0, y, 0, false));
				y += layout.px(13);
			}
			int sectionTop = y;
			content.add(new Row(release.version(), 0, y, i == 0 ? Palette.LAVA : TEXT, true));
			for (int j = 0; j < release.changes().size(); j++) {
				if (j != 0) y += layout.px(4);
				for (String line : wrap(release.changes().get(j), lineWidth)) {
					content.add(new Row(line, versionWidth, y, DIM, false));
					y += layout.px(20);
				}
			}
			y = Math.max(y, sectionTop + layout.px(20));
		}
		contentHeight = y;
		rows = List.copyOf(content);
		int space = Math.max(1, Math.min(layout.px(520), layout.newsBottom() - layout.newsTop()));
		int footerPadding = layout.px(20);
		setHeight(Math.min(Math.max(layout.px(200), bodyY + contentHeight + footerPadding), space));
		setY(layout.newsBottom() - getHeight());
		bodyHeight = Math.max(0, getHeight() - bodyY - footerPadding);
		scroll = Math.clamp(oldScroll, 0, scrollLimit());
	}

	public double scroll() {
		return scroll;
	}

	@Override
	protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
		int x = getX(), y = getY(), width = getWidth(), height = getHeight();
		int glId = VideoBackground.blurGlId();
		if (glId > 0 && InterfaceOptions.titleBlurRadius() > 0) {
			NvgCanvas.blurredBackdrop(ctx, x, y, width, height, layout.px(20), glId, VideoBackground.BLUR_W, VideoBackground.BLUR_H, InterfaceOptions.titleGlassTint(false), .55f);
		} else {
			NvgCanvas.panel(ctx, x, y, width, height, layout.px(20), InterfaceOptions.titleGlassTint(false));
		}
		if (isFocused()) {
			int mark = layout.px(3);
			NvgCanvas.panel(ctx, x + layout.px(10), y + layout.px(23), mark, layout.px(18), mark, Palette.LAVA);
		}
		int textX = x + layout.px(24);
		int right = x + width - layout.px(12);
		int top = y + bodyY;
		ctx.enableScissor(x, y, x + width, y + height);
		try {
			TitleText.draw(ctx, font, getMessage().getString(), textX, y + layout.px(20),
				20 * layout.scale(), TEXT, true);
		} finally {
			ctx.disableScissor();
		}
		if (bodyHeight == 0 || right <= textX) return;
		ctx.enableScissor(textX, top, right, top + bodyHeight);
		try {
			int offset = (int) Math.round(scroll);
			for (Row row : rows) {
				int rowY = row.y() - offset;
				if (rowY < -layout.px(20) || rowY >= bodyHeight) continue;
				if (row.text() == null) {
					NvgCanvas.fill(ctx, textX, top + rowY, textX + paddedWidth, top + rowY + 1, 0x14FFFFFF);
				} else {
					TitleText.draw(ctx, font, row.text(), textX + row.x(), top + rowY,
						row.bold() ? 14 * layout.scale() : rowSize, row.color(), row.bold());
				}
			}
		} finally {
			ctx.disableScissor();
		}
		if (scrollLimit() > 0) {
			int bar = Math.max(1, layout.px(3));
			int thumb = Math.min(bodyHeight, Math.max(layout.px(12), Math.round(bodyHeight * bodyHeight / (float) contentHeight)));
			int thumbY = top + (int) Math.round((bodyHeight - thumb) * scroll / scrollLimit());
			NvgCanvas.panel(ctx, right, thumbY, bar, thumb, bar, 0x42FFFFFF);
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (!isMouseOver(mouseX, mouseY) || verticalAmount == 0 || scrollLimit() == 0) return false;
		scrollBy(-verticalAmount * layout.px(40));
		return true;
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		if (!isFocused() || scrollLimit() == 0) return false;
		switch (input.key()) {
			case GLFW.GLFW_KEY_UP -> scrollBy(-layout.px(20));
			case GLFW.GLFW_KEY_DOWN -> scrollBy(layout.px(20));
			case GLFW.GLFW_KEY_PAGE_UP -> scrollBy(-bodyHeight);
			case GLFW.GLFW_KEY_PAGE_DOWN -> scrollBy(bodyHeight);
			case GLFW.GLFW_KEY_HOME -> scroll = 0;
			case GLFW.GLFW_KEY_END -> scroll = scrollLimit();
			default -> { return false; }
		}
		return true;
	}

	@Override
	protected void appendClickableNarrations(NarrationMessageBuilder builder) {
		appendDefaultNarrations(builder);
	}

	private int scrollLimit() {
		return Math.max(0, contentHeight - bodyHeight);
	}

	private void scrollBy(double pixels) {
		scroll = Math.clamp(scroll + pixels, 0, scrollLimit());
	}

	private List<String> wrap(String text, int limit) {
		List<String> lines = new ArrayList<>();
		String line = "";
		for (String word : text.split(" ")) {
			String combined = line.isEmpty() ? word : line + " " + word;
			if (TitleText.width(combined, rowSize, false) <= limit) {
				line = combined;
				continue;
			}
			if (!line.isEmpty()) lines.add(line);
			line = word;
			// A single long token should not disappear past the clip at very narrow widths.
			while (!line.isEmpty() && TitleText.width(line, rowSize, false) > limit) {
				int end = line.offsetByCodePoints(0, 1);
				while (end < line.length()) {
					int next = line.offsetByCodePoints(end, 1);
					if (TitleText.width(line.substring(0, next), rowSize, false) > limit) break;
					end = next;
				}
				lines.add(line.substring(0, end));
				line = line.substring(end);
			}
		}
		if (!line.isEmpty()) lines.add(line);
		return lines;
	}

	private record Release(String version, List<String> changes) {}
	private record Row(String text, int x, int y, int color, boolean bold) {}
}
