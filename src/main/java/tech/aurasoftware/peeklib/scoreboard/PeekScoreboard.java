package tech.aurasoftware.peeklib.scoreboard;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import tech.aurasoftware.peeklib.utils.Text;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A per-player sidebar. Text is read with {@link Text#parse}: MiniMessage tags, legacy {@code &}
 * codes and hex colours. An update rewrites only the rows whose text changed, so an unchanged
 * sidebar sends nothing and a changed one does not flicker.
 */
public class PeekScoreboard {

    /** The client draws at most this many sidebar rows. */
    public static final int MAX_LINES = 15;

    /** Name of the objective behind every PeekLib sidebar. */
    public static final String OBJECTIVE_NAME = "peeklib";

    private static final String[] ENTRIES = new String[MAX_LINES];
    static {
        ChatColor[] colors = ChatColor.values();
        for (int i = 0; i < MAX_LINES; i++) {
            ENTRIES[i] = colors[i].toString();
        }
    }

    private final Player player;
    private final Scoreboard scoreboard;
    private final Objective objective;
    private final Map<Integer, Team> teams = new HashMap<>();

    private String title;
    private List<String> lines = List.of();
    private boolean numbersHidden;

    public PeekScoreboard(Player player, String title) {
        this.player = player;
        this.title = title;
        this.scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
        this.objective = scoreboard.registerNewObjective(OBJECTIVE_NAME, Criteria.DUMMY, Text.parse(title));
        this.objective.setDisplaySlot(DisplaySlot.SIDEBAR);
    }

    public void setTitle(String title) {
        if (title.equals(this.title)) {
            return;
        }
        this.title = title;
        objective.displayName(Text.parse(title));
    }

    /**
     * Replaces every row. Rows with the same text as before are left alone; a changed number of
     * rows adds or drops rows at the bottom and rescores the rest. At most {@link #MAX_LINES}
     * rows are used.
     */
    public void setLines(List<String> newLines) {
        List<String> updated = List.copyOf(newLines.size() > MAX_LINES ? newLines.subList(0, MAX_LINES) : newLines);

        for (int i = updated.size(); i < lines.size(); i++) {
            Team team = teams.remove(i);
            if (team != null) {
                team.unregister();
            }
            scoreboard.resetScores(ENTRIES[i]);
        }
        for (int row : LineDiff.changedRows(lines, updated)) {
            writeText(row, updated.get(row));
        }
        if (LineDiff.needsRescore(lines, updated)) {
            for (int i = 0; i < updated.size(); i++) {
                objective.getScore(ENTRIES[i]).setScore(updated.size() - i);
            }
        }
        lines = updated;
    }

    /**
     * Rewrites one existing row. It cannot add or drop rows: a different number of rows is set
     * with {@link #setLines}. An index outside the current rows is ignored.
     */
    public void setLine(int index, String text) {
        if (index < 0 || index >= lines.size() || lines.get(index).equals(text)) {
            return;
        }
        writeText(index, text);
        List<String> copy = new ArrayList<>(lines);
        copy.set(index, text);
        lines = List.copyOf(copy);
    }

    /** Hides the red score numbers at the right of each row. */
    public void setNumbersHidden(boolean hidden) {
        if (hidden == numbersHidden) {
            return;
        }
        numbersHidden = hidden;
        objective.numberFormat(hidden ? NumberFormat.blank() : null);
    }

    public boolean isNumbersHidden() {
        return numbersHidden;
    }

    private void writeText(int index, String text) {
        Team team = teams.get(index);
        if (team == null) {
            team = scoreboard.registerNewTeam("line_" + index);
            team.addEntry(ENTRIES[index]);
            teams.put(index, team);
        }
        team.prefix(Text.parse(text));
    }

    public void show() {
        player.setScoreboard(scoreboard);
    }

    public void hide() {
        player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
    }

    public Player getPlayer() {
        return player;
    }

    public void destroy() {
        hide();
        teams.values().forEach(Team::unregister);
        teams.clear();
        objective.unregister();
    }
}
