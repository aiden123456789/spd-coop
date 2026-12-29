package spdcoop.api;

/** How everyone's moves in a fight show on the screen. */
public enum TurnView {
	/** A list of what was done and who is next. */
	TEXT("Text"),
	NONE("None");

	public final String label;

	TurnView(String label) { this.label = label; }
}
