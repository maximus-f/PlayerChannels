package me.perotin.playerchannels.storage.files;

import me.perotin.playerchannels.PlayerChannels;
import org.bukkit.configuration.InvalidConfigurationException;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.mockito.MockedStatic;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

public class ChannelFileTest {
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private ChannelFile loadMenus() throws IOException {
        Path file = folder.newFile("menus.yml").toPath();
        Files.write(file, "title: Original\n".getBytes(StandardCharsets.UTF_8));
        PlayerChannels plugin = mock(PlayerChannels.class);
        when(plugin.getDataFolder()).thenReturn(folder.getRoot());
        try (MockedStatic<PlayerChannels> plugins = mockStatic(PlayerChannels.class)) {
            plugins.when(PlayerChannels::getInstance).thenReturn(plugin);
            return new ChannelFile(FileType.MENUS);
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
}
