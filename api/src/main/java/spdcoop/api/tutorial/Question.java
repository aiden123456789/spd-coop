package spdcoop.api.tutorial;

import java.util.List;
import java.util.function.IntConsumer;

/** A choice that the rest of the tutorial goes by. {@code pick} gets the number of the answer. */
public record Question(String title, String text, List<String> answers, IntConsumer pick) {}
