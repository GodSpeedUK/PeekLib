package tech.aurasoftware.peeklib;

import org.bukkit.plugin.java.JavaPlugin;
import tech.aurasoftware.peeklib.command.CommandManager;
import tech.aurasoftware.peeklib.config.ConfigManager;
import tech.aurasoftware.peeklib.gui.GuiManager;
import tech.aurasoftware.peeklib.scoreboard.ScoreboardManager;

public class PeekLib extends JavaPlugin {

    private static PeekLib instance;
    private CommandManager commandManager;
    private ConfigManager configManager;
    private GuiManager guiManager;
    private ScoreboardManager scoreboardManager;

    @Override
    public void onEnable() {
        instance = this;

        commandManager = new CommandManager(this);
        configManager = new ConfigManager(this);
        guiManager = new GuiManager(this);
        scoreboardManager = new ScoreboardManager(this);

        getLogger().info("PeekLib has been enabled!");
    }

    @Override
    public void onDisable() {
        if (scoreboardManager != null) {
            scoreboardManager.removeAll();
        }

        getLogger().info("PeekLib has been disabled!");
        instance = null;
    }

    public static PeekLib getInstance() {
        return instance;
    }

    public CommandManager getCommandManager() {
        return commandManager;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public GuiManager getGuiManager() {
        return guiManager;
    }

    public ScoreboardManager getScoreboardManager() {
        return scoreboardManager;
    }
}