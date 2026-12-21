package spdcoop.net;

/** Thrown when bytes do not form one valid message, or when a message cannot be encoded. */
public class ProtocolException extends RuntimeException {
	public ProtocolException(String message) {
		super(message);
	}
}