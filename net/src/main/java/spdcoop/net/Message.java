package spdcoop.net;

/**
 * One wire message, in either direction. Every record in {@link Messages} names its own type
 * byte in {@code TYPE}; {@code Codec} turns messages to and from the compact binary format
 * described in {@code docs/04-protocol.md}. The high bit of the type byte says the direction:
 * clear for client-to-server, set for server-to-client.
 */
public interface Message {
}