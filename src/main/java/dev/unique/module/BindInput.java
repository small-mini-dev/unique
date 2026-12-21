package dev.unique.module;

/** A bind may only act on a fresh press after a screen, loss of focus or rebind. */
final class BindInput {
	enum Action { NONE, TOGGLE, HOLD, RELEASE }

	private int key;
	private boolean wasDown;
	private boolean wasHold;
	private boolean blocked;

	Action update(int key, boolean hold, boolean allowed, boolean down) {
		boolean changed = key != this.key || hold != wasHold;
		boolean releaseOld = wasHold && wasDown && changed;
		this.key = key;
		wasHold = hold;
		if (!allowed || key < 0) {
			blocked = true;
			wasDown = false;
			return hold || releaseOld ? Action.RELEASE : Action.NONE;
		}
		if (changed) {
			blocked = down;
			wasDown = false;
		}
		if (blocked) {
			if (!down) blocked = false;
			return hold || releaseOld ? Action.RELEASE : Action.NONE;
		}
		boolean press = down && !wasDown;
		wasDown = down;
		if (hold) return down ? Action.HOLD : Action.RELEASE;
		if (releaseOld) return Action.RELEASE;
		return press ? Action.TOGGLE : Action.NONE;
	}
}
