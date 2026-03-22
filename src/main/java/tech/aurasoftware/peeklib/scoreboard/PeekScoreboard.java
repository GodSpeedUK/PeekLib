package tech.aurasoftware.peeklib.scoreboard;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import tech.aurasoftware.peeklib.utils.Utils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PeekScoreboard {

    private static final String[] ENTRIES = new String[16];
    static {
        ChatColor[] colors = ChatColor.values();
        for (int i = 0; i < 16 && i < colors.length; i++) {
            ENTRIES[i] = colors[i].toString();
        }
    }

    private final Player player;
    private final Scoreboard scoreboard;
    private final Objective objective;
    private final Map<Integer, Team> teams = new HashMap<>();
    private int lineCount = 0;

    public PeekScoreboard(Player player, String title) {
        this.player = player;
        this.scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
        this.objective = scoreboard.registerNewObjective("peeklib", "dummy", Utils.colorize(title));
        this.objective.setDisplaySlot(DisplaySlot.SIDEBAR);
    }

    public void setTitle(String title) {
        objective.setDisplayName(Utils.colorize(title));
    }

    public void setLines(List<String> lines) {
        // Remove old teams/entries
        for (int i = 0; i < lineCount; i++) {
            Team team = teams.get(i);
            if (team != null) {
                team.unregister();
            }
            scoreboard.resetScores(ENTRIES[i]);
        }
        teams.clear();

        lineCount = Math.min(lines.size(), 16);
        for (int i = 0; i < lineCount; i++) {
            setLine(i, lines.get(i));
        }
    }

    public void setLine(int index, String text) {
        if (index < 0 || index >= 16) return;

        String entry = ENTRIES[index];
        int score = lineCount - index;

        Team team = teams.get(index);
        if (team == null) {
            team = scoreboard.registerNewTeam("line_" + index);
            team.addEntry(entry);
            teams.put(index, team);
        }

        String colorized = Utils.colorize(text);
        // Split into prefix/suffix for team (prefix max 64 in modern, but we use simple approach)
        if (colorized.length() <= 64) {
            team.setPrefix(colorized);
            team.setSuffix("");
        } else {
            team.setPrefix(colorized.substring(0, 64));
            team.setSuffix(colorized.substring(64, Math.min(colorized.length(), 128)));
        }

        objective.getScore(entry).setScore(score);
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
