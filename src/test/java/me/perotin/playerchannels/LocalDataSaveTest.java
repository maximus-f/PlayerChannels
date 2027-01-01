package me.perotin.playerchannels;

import me.perotin.playerchannels.objects.Chatroom;
import me.perotin.playerchannels.objects.PlayerChannelUser;
import me.perotin.playerchannels.storage.files.ChannelFile;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.mockito.MockedStatic;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import java.util.logging.Logger;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class LocalDataSaveTest {
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private final PlayerChannels plugin = mock(PlayerChannels.class);

    private void save() {
        when(plugin.getDataFolder()).thenReturn(folder.getRoot());
        when(plugin.getLogger()).thenReturn(mock(Logger.class));
        doCallRealMethod().when(plugin).saveLocalData();
        try (MockedStatic<PlayerChannels> plugins = mockStatic(PlayerChannels.class)) {
            plugins.when(PlayerChannels::getInstance).thenReturn(plugin);
            plugin.saveLocalData();
        }
    }

    private Path seed(String name, String contents) throws IOException {
        return Files.write(folder.newFile(name).toPath(), contents.getBytes(UTF_8));
    }

    @Test
    public void standaloneSaveClearsMembershipsAfterLeavingLastSavedRoom() throws IOException {
        Path players = seed("players.yml", "offline:\n  name: Casey\n");
        when(plugin.getDataFolder()).thenReturn(folder.getRoot());
        Chatroom saved = mock(Chatroom.class);
        when(saved.isSaved()).thenReturn(true);
        when(saved.getName()).thenReturn("Garden");
        UUID id = UUID.randomUUID();
        PlayerChannelUser player = new PlayerChannelUser(id, "Alice");
        player.getChatrooms().add(saved);
        player.getChatrooms().add(mock(Chatroom.class));

        try (MockedStatic<PlayerChannels> plugins = mockStatic(PlayerChannels.class)) {
            plugins.when(PlayerChannels::getInstance).thenReturn(plugin);
            player.savePlayer();
            YamlConfiguration first = YamlConfiguration.loadConfiguration(players.toFile());
            assertEquals(Collections.singletonList("Garden"), first.getList(id + ".chatrooms"));

            player.getChatrooms().remove(saved);
            player.savePlayer();
            YamlConfiguration second = YamlConfiguration.loadConfiguration(players.toFile());
            assertEquals(Collections.emptyList(), second.getList(id + ".chatrooms"));
            assertEquals("Casey", second.getString("offline.name"));
        }
    }

    @Test
    public void skipsEmptyBatchesIncludingGlobalAndTemporaryRooms() {
        Chatroom global = mock(Chatroom.class);
        when(global.isSaved()).thenReturn(true);
        when(global.isGlobal()).thenReturn(true);
        when(plugin.getChatrooms()).thenReturn(Arrays.asList(global, mock(Chatroom.class)));
        when(plugin.getPlayers()).thenReturn(Collections.emptyList());

        save();

        verify(plugin, never()).getDataFolder();
    }

    @Test
    public void malformedRoomsSurviveWhilePlayersAreUpdated() throws IOException {
        String broken = "Garden: [broken\n";
        Path rooms = seed("chatrooms.yml", broken);
        Path players = seed("players.yml", "offline:\n  name: Casey\n");
        Chatroom room = mock(Chatroom.class);
        when(room.isSaved()).thenReturn(true);
        when(plugin.getChatrooms()).thenReturn(Collections.singletonList(room));
        UUID id = UUID.randomUUID();
        when(plugin.getPlayers()).thenReturn(Collections.singletonList(new PlayerChannelUser(id, "Alice")));

        save();

        assertArrayEquals(broken.getBytes(UTF_8), Files.readAllBytes(rooms));
        verify(room, never()).saveToFile(any(ChannelFile.class));
        YamlConfiguration saved = YamlConfiguration.loadConfiguration(players.toFile());
        assertEquals("Casey", saved.getString("offline.name"));
        assertEquals("Alice", saved.getString(id + ".name"));
    }

    @Test
    public void malformedPlayersSurviveWithLoadedPlayers() throws IOException {
        String broken = "offline:\n  name: Casey\nbroken: [\n";
        Path players = seed("players.yml", broken);
        when(plugin.getPlayers()).thenReturn(Collections.singletonList(new PlayerChannelUser(UUID.randomUUID(), "Alice")));

        save();

        assertArrayEquals(broken.getBytes(UTF_8), Files.readAllBytes(players));
    }
}
