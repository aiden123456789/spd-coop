package spdcoop.api;

/** A creature that does something as soon as every hero on its floor is dead. Time stands still then, so it gets no turn of its own any more. */
public interface WhenAllFall {
	/** Called again and again for as long as that is so. */
	void allFell();
}
