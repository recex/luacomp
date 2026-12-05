package dev.luacomp;

import dev.luacomp.block.ChatBoxBlockEntity;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Repassa o chat dos jogadores para as caixas de chat (evento "chat" nos computadores ligados a elas). */
@Mod.EventBusSubscriber(modid = LuaComp.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ChatEvents {
    private ChatEvents() {}

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ChatBoxBlockEntity.broadcastChat(event.getPlayer().getName().getString(), event.getMessage().getString());
    }
}
