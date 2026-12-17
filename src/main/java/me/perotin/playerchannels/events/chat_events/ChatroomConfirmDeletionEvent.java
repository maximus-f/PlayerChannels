package me.perotin.playerchannels.events.chat_events;

import me.perotin.playerchannels.PlayerChannels;
import me.perotin.playerchannels.objects.Chatroom;
import me.perotin.playerchannels.objects.GlobalChatroom;
import me.perotin.playerchannels.objects.inventory.paging_objects.ChatroomPager;
import me.perotin.playerchannels.objects.inventory.paging_objects.MainMenuPaging;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;

public class ChatroomConfirmDeletionEvent {

    private PlayerChannels plugin;
    public static Map<Player, Chatroom> confirmDeletion = new HashMap<>();
    public ChatroomConfirmDeletionEvent(PlayerChannels plugin) {
        this.plugin = plugin;
    }

    public void processInput(Player chatter, String message) {
        if (confirmDeletion.containsKey(chatter)) {
            Chatroom chatroom = confirmDeletion.get(chatter);
            String nameToMatch = ChatColor.stripColor(chatroom.getName());
            confirmDeletion.remove(chatter);
            if (nameToMatch.equalsIgnoreCase(message)) {
                // Delete chatroom
                chatroom.delete();

                new MainMenuPaging(chatter, plugin).show();
            } else {
                new ChatroomPager(chatroom, chatter).show();

            }


        }
    }

}
