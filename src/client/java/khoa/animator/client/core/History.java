package khoa.animator.client.core;

import java.util.ArrayList;
import java.util.List;

/** Snapshot undo/redo: every committed state is the compact JSON of the project. */
public final class History {
	private static final int LIMIT = 1000;
	private final List<String> states = new ArrayList<>();
	private int index = -1;
	private final Project project;

	public History(Project p) {
		this.project = p;
		commit();
	}

	/** Call after an edit finished; stores a state only if something changed. */
	public void commit() {
		String s = ProjectIO.toJson(project, false);
		if (index >= 0 && states.get(index).equals(s)) return;
		while (states.size() > index + 1) states.remove(states.size() - 1);
		states.add(s);
		if (states.size() > LIMIT) states.remove(0);
		index = states.size() - 1;
	}

	public boolean undo() {
		commit(); // capture unsaved edits first
		if (index <= 0) return false;
		ProjectIO.apply(project, states.get(--index));
		return true;
	}

	public boolean redo() {
		if (index >= states.size() - 1) return false;
		ProjectIO.apply(project, states.get(++index));
		return true;
	}

	public int size() { return states.size(); }

	public void reset() {
		states.clear();
		index = -1;
		commit();
	}
}
