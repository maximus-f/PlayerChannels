package me.perotin.playerchannels.storage.files;

import me.perotin.playerchannels.PlayerChannels;
import me.perotin.playerchannels.commands.CancelTutorialCommand;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.entity.Player;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.mockito.MockedStatic;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ChannelFileTest {
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private final PlayerChannels plugin = mock(PlayerChannels.class);

    private ChannelFile loadMenus() throws IOException {
        return load(FileType.MENUS, "menus.yml", "title: Original");
    }

    private ChannelFile load(FileType type, String name, String content) throws IOException {
        Path file = folder.newFile(name).toPath();
        Files.write(file, content.getBytes(StandardCharsets.UTF_8));
        when(plugin.getDataFolder()).thenReturn(folder.getRoot());
        try (MockedStatic<PlayerChannels> plugins = mockStatic(PlayerChannels.class)) {
            plugins.when(PlayerChannels::getInstance).thenReturn(plugin);
            return new ChannelFile(type);
        }
    }

    @Test
    public void editsBecomeVisibleOnlyOnReload() throws Exception {
        ChannelFile menus = loadMenus();
        Files.write(menus.getFile().toPath(), "title: Updated\n".getBytes(StandardCharsets.UTF_8));

        assertEquals("Original", menus.getString("title"));
        menus.reloadFile();
        assertEquals("Updated", menus.getString("title"));
    }

    @Test
    public void failedReloadKeepsTheLastGoodValues() throws Exception {
        ChannelFile menus = loadMenus();
        Path file = menus.getFile().toPath();
        Files.write(file, "title: [broken\n".getBytes(StandardCharsets.UTF_8));

        assertThrows(InvalidConfigurationException.class, menus::reloadFile);
        assertEquals("Original", menus.getString("title"));

        Files.delete(file);
        assertThrows(IOException.class, menus::reloadFile);
        assertEquals("Original", menus.getString("title"));
    }

    @Test
    public void existingCommandSeesReloadedMessages() throws Exception {
        ChannelFile messages = load(FileType.MESSAGES, "messages.yml", "cancel-tutorial-not-in: Before");
        when(plugin.getMessages()).thenReturn(messages);
        CancelTutorialCommand command = new CancelTutorialCommand("cancel", Collections.emptyList(), plugin);
        Player player = mock(Player.class);

        command.execute(player, "cancel", new String[0]);
        verify(player).sendMessage("Before");

        Files.write(messages.getFile().toPath(), "cancel-tutorial-not-in: After".getBytes(StandardCharsets.UTF_8));
        messages.reloadFile();
        command.execute(player, "cancel", new String[0]);
        verify(player).sendMessage("After");
    }
}
