package me.perotin.playerchannels.storage.files;

import me.perotin.playerchannels.PlayerChannels;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Level;

/* Created by Perotin on 8/14/19 */
public class ChannelFile {

    private final FileType type;
    private final File file;
    private FileConfiguration configuration;

    public ChannelFile(FileType type) {
        this(type, resolveFile(type));
        configuration = YamlConfiguration.loadConfiguration(file);
    }

    private ChannelFile(FileType type, File file) {
        this.type = type;
        this.file = file;
    }

    private static File resolveFile(FileType type) {
        File folder = PlayerChannels.getInstance().getDataFolder();
        switch (type) {
            case PLAYERS:
                return new File(folder, "players.yml");
            case CHATROOM:
                return new File(folder, "chatrooms.yml");
            case MESSAGES:
                return new File(folder, "messages.yml");
            case MENUS:
                return new File(folder, "menus.yml");
            default:
                throw new IllegalArgumentException("Unknown file type: " + type);
        }
    }

    /** Load strictly so a failed read can never become an empty starting point for a save. */
    public static void update(FileType type, Consumer<ChannelFile> changes) {
        ChannelFile data = new ChannelFile(type, resolveFile(type));
        try {
            data.reloadFile();
            changes.accept(data);
            data.configuration.save(data.file);
        } catch (IOException | InvalidConfigurationException ex) {
            PlayerChannels.getInstance().getLogger().log(Level.SEVERE, "Failed to update " + data.file, ex);
        }
    }

    public void save() {
        try {
            configuration.save(file);
        } catch (IOException ex) {
            ex.printStackTrace();

        }
    }

    public ConfigurationSection getConfigSection(String path){
        return configuration.getConfigurationSection(path);
    }
    // some generic methods to speed up the process
    public boolean getBool(String path){
        return getConfiguration().getBoolean(path);
    }

    public FileConfiguration getConfiguration() {
        return configuration;
    }

    public Object get(String path) {
        return configuration.get(path);
    }

    public List<String> getStringList(String path) {
        return configuration.getStringList(path);
    }
    public void set(String path, Object value) {
        configuration.set(path, value);
    }

    public String getString(String path) {
        if(configuration.getString(path) == null){
            Bukkit.getLogger().severe("Path " + path + " is null!");
            Bukkit.getLogger().severe(file.getAbsolutePath() + " is the file that this occurred!");
            return null;
        }
        return ChatColor.translateAlternateColorCodes('&', configuration.getString(path));
    }

    public void sendConfigMsg(Player player, String message) {
        if (player != null) {
            player.sendMessage(getString(message));
        }
    }

    /**
     * loads all files with defaults
     */
    public void load() {

        File lang = null;
        InputStream defLangStream = null;

        switch (type) {
            case PLAYERS:
                lang = new File(PlayerChannels.getInstance().getDataFolder(), "players.yml");
                defLangStream = PlayerChannels.getInstance().getResource("players.yml");
                break;
            case CHATROOM:
                lang = new File(PlayerChannels.getInstance().getDataFolder(), "chatrooms.yml");
                defLangStream = PlayerChannels.getInstance().getResource("chatrooms.yml");
                break;
            case MESSAGES:
                lang = new File(PlayerChannels.getInstance().getDataFolder(), "messages.yml");
                defLangStream = PlayerChannels.getInstance().getResource("messages.yml");
                break;
            case MENUS:
                lang = new File(PlayerChannels.getInstance().getDataFolder(), "menus.yml");
                defLangStream = PlayerChannels.getInstance().getResource("menus.yml");
                break;

        }
        OutputStream out = null;
        if (!lang.exists()) {
            try {
                PlayerChannels.getInstance().getDataFolder().mkdir();
                lang.createNewFile();
                if (defLangStream != null) {
                    out = new FileOutputStream(lang);
                    int read;
                    byte[] bytes = new byte[1024];

                    while ((read = defLangStream.read(bytes)) != -1) {
                        out.write(bytes, 0, read);
                    }
                    return;
                }
            } catch (IOException e) {
                e.printStackTrace(); // So they notice
                Bukkit.getLogger().severe("[PlayerChannels] Couldn't create " + type.toString().toLowerCase() + " file.");
                Bukkit.getLogger().severe("[PlayerChannels] This is a fatal error. Now disabling");
                PlayerChannels.getInstance().getPluginLoader().disablePlugin(PlayerChannels.getInstance()); // Without
                // it
                // loaded,
                // we
                // can't
                // send
                // them
                // messages
            } finally {
                if (defLangStream != null) {
                    try {
                        defLangStream.close();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
                if (out != null) {
                    try {
                        out.close();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }

                }
            }
        }
    }

    /** Keep existing readers on the last good configuration if parsing fails. */
    public void reloadFile() throws IOException, InvalidConfigurationException {
        YamlConfiguration updated = new YamlConfiguration();
        updated.load(file);
        configuration = updated;
    }

    public File getFile(){
        return this.file;
    }
    public static void loadFiles(){
        if (!new File( PlayerChannels.getInstance().getDataFolder(), "chatrooms.yml").exists()) {
            PlayerChannels.getInstance().saveResource("chatrooms.yml", false);
        }
        if (!new File( PlayerChannels.getInstance().getDataFolder(), "messages.yml").exists()) {
            PlayerChannels.getInstance().saveResource("messages.yml", false);
        }  if (!new File( PlayerChannels.getInstance().getDataFolder(), "players.yml").exists()) {
            PlayerChannels.getInstance().saveResource("players.yml", false);
        } if (!new File( PlayerChannels.getInstance().getDataFolder(), "menus.yml").exists()) {
            PlayerChannels.getInstance().saveResource("menus.yml", false);
        }
    }






}
