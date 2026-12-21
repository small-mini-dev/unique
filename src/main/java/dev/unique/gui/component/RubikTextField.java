package dev.unique.gui.component;

import dev.unique.gui.Palette;
import dev.unique.render.NvgCanvas;
import java.text.BreakIterator;
import java.util.Locale;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Vanilla editing, clipboard and narration with Rubik-based pointers and viewport. */
public final class RubikTextField extends TextFieldWidget {
	private final TextRenderer font;
	private Text placeholder;
	private int selectionEnd;
	private int scroll;
	private boolean editable = true;

	public RubikTextField(TextRenderer font, int x, int y, int w, int h, Text message) {
		super(font, x, y, w, h, message);
		this.font = font;
	}

	@Override
	public void setPlaceholder(Text placeholder) {
		super.setPlaceholder(placeholder);
		this.placeholder = placeholder;
	}

	@Override
	public void setEditable(boolean editable) {
		super.setEditable(editable);
		this.editable = editable;
	}

	@Override
	public void setSelectionEnd(int selectionEnd) {
		super.setSelectionEnd(selectionEnd);
		this.selectionEnd = Math.clamp(selectionEnd, 0, getText().length());
	}

	@Override
	public void renderWidget(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
		int x = getX(), y = getY(), width = getWidth(), height = getHeight();
		if (width < 2 || height < 2) return;
		UiState state = new UiState(isHovered(), false, isFocused(), !active);
		Controls.field(context, x, y, width, height, state);
		int left = contentLeft(), right = contentRight();
		if (left >= right) return;
		String value = getText();
		int cursor = Math.clamp(getCursor(), 0, value.length());
		updateViewport(value, cursor);
		int top = Controls.middle(y, height);
		context.enableScissor(left, y + 1, right, y + height - 1);
		try {
			if (value.isEmpty() && placeholder != null) {
				NvgCanvas.text(context, font, NvgCanvas.trim(placeholder.getString(), right - left),
					left, top, Palette.DIM, false);
			}
			int textX = left - scroll;
			int caretX = textX + advance(value, cursor);
			if (isFocused() && !getSelectedText().isEmpty()) {
				int other = textX + advance(value, selectionBoundary(value, cursor));
				NvgCanvas.fill(context, Math.min(caretX, other), top,
					Math.max(caretX, other), top + Controls.FONT_HEIGHT, Palette.SELECTION);
			}
			NvgCanvas.text(context, font, value, textX, top, active && editable ? Palette.TEXT : Palette.DISABLED, false);
			// A solid caret stays recognizable with reduced motion and does not flicker on typing.
			if (isFocused() && active && editable) {
				NvgCanvas.fill(context, caretX, top, caretX + 1, top + Controls.FONT_HEIGHT, Palette.TEXT);
			}
		} finally {
			context.disableScissor();
		}
	}

	@Override
	public void onClick(Click click, boolean doubled) {
		int position = cursorAt(click.x());
		if (doubled && position < getText().length()) {
			String value = getText();
			BreakIterator words = BreakIterator.getWordInstance(Locale.ROOT);
			words.setText(value);
			int start = words.isBoundary(position) ? position : words.preceding(position);
			int end = words.following(position);
			setCursor(start, false);
			setSelectionEnd(end == BreakIterator.DONE ? value.length() : end);
		} else {
			setCursor(position, (click.modifiers() & GLFW.GLFW_MOD_SHIFT) != 0);
		}
	}

	@Override
	protected void onDrag(Click click, double offsetX, double offsetY) {
		setCursor(cursorAt(click.x()), true);
	}

	private int cursorAt(double mouseX) {
		String value = getText();
		double offset = mouseX - contentLeft() + scroll;
		int previous = 0;
		for (int index = 0; index < value.length();) {
			int next = value.offsetByCodePoints(index, 1);
			int pixels = advance(value, next);
			if (offset < (previous + pixels) / 2.0) return index;
			index = next;
			previous = pixels;
		}
		return value.length();
	}

	private void updateViewport(String value, int cursor) {
		int available = Math.max(0, contentRight() - contentLeft() - 1);
		int caret = advance(value, cursor);
		scroll = Math.clamp(scroll, 0, Math.max(0, advance(value, value.length()) - available));
		// Respect the cursor while editing; show the beginning when just browsing values.
		if (!isFocused()) scroll = 0;
		else if (caret < scroll) scroll = caret;
		else if (caret - scroll > available) scroll = caret - available;
	}

	private int selectionBoundary(String value, int cursor) {
		String selection = getSelectedText();
		int left = cursor - selection.length(), right = cursor + selection.length();
		if ((selectionEnd == left && left >= 0) || (selectionEnd == right && right <= value.length())) return selectionEnd;
		// Some vanilla operations update the selection internally, without the public setter.
		if (left >= 0 && value.startsWith(selection, left)) return left;
		return Math.min(right, value.length());
	}

	private int contentLeft() { return getX() + padding(); }
	private int contentRight() { return getX() + getWidth() - padding(); }
	private int padding() { return Math.clamp(getHeight() / 4, 1, 8); }
	private static int advance(String text, int index) { return NvgCanvas.width(text.substring(0, index)); }
}
