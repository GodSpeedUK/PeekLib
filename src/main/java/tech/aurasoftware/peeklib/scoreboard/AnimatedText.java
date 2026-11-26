package tech.aurasoftware.peeklib.scoreboard;

import de.exlll.configlib.Comment;
import de.exlll.configlib.Configuration;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A text that is either fixed or cycles through frames, for a title or line that moves.
 * It is a config class, so it can sit in any {@code @Configuration}.
 *
 * <p>The frame is chosen from a tick counter the caller owns, so every player sees the same frame
 * at the same moment and the class needs no task of its own.
 */
@Configuration
public class AnimatedText {

    @Comment("The text when there are no frames.")
    public String text = "";

    @Comment("Frames shown in turn. When empty, text is shown.")
    public List<String> frames = new ArrayList<>();

    @Comment("Ticks (20 = one second) each frame is shown for.")
    public int interval = 5;

    public AnimatedText() {
    }

    public static AnimatedText fixed(String text) {
        AnimatedText animated = new AnimatedText();
        animated.text = text;
        return animated;
    }

    public static AnimatedText of(int interval, String... frames) {
        AnimatedText animated = new AnimatedText();
        animated.interval = interval;
        animated.frames = new ArrayList<>(Arrays.asList(frames));
        return animated;
    }

    /** Whether the text changes over time. */
    public boolean isAnimated() {
        return frames != null && frames.size() > 1;
    }

    /** The text to show at a tick of the caller's counter. */
    public String at(long tick) {
        if (frames == null || frames.isEmpty()) {
            return text == null ? "" : text;
        }
        long step = Math.max(1, interval);
        int index = (int) ((Math.max(0, tick) / step) % frames.size());
        return frames.get(index);
    }
}
