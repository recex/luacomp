package dev.luacomp.block;

import dev.luacomp.ModRegistry;
import dev.luacomp.peripheral.IPeripheral;
import dev.luacomp.peripheral.PeripheralAccess;
import dev.luacomp.peripheral.PeripheralMethod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.luaj.vm2.LuaValue;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Caixa de chat: say(msg, [nome]), tell(jogador, msg, [nome]) e o evento chat(jogador, mensagem). */
public class ChatBoxBlockEntity extends BlockEntity implements IPeripheral {
    private static final Set<ChatBoxBlockEntity> ALL = ConcurrentHashMap.newKeySet();
    private static final int MAX_LENGTH = 256;

    private final Set<PeripheralAccess> attached = new HashSet<>();
    private final Map<String, PeripheralMethod> methods = new LinkedHashMap<>();
    private long lastSpoke = -100;

    public ChatBoxBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.CHAT_BOX_BE.get(), pos, state);

        methods.put("say", (a, ctx) -> {
            if (!canSpeak()) return LuaValue.FALSE;
            MinecraftServer server = level.getServer();
            if (server == null) return LuaValue.FALSE;
            server.getPlayerList().broadcastSystemMessage(format(a.checkjstring(1), a.optjstring(2, "Chat Box")), false);
            return LuaValue.TRUE;
        });

        methods.put("tell", (a, ctx) -> {
            if (!canSpeak()) return LuaValue.FALSE;
            MinecraftServer server = level.getServer();
            if (server == null) return LuaValue.FALSE;
            ServerPlayer target = server.getPlayerList().getPlayerByName(a.checkjstring(1));
            if (target == null) return LuaValue.FALSE;
            target.sendSystemMessage(format(a.checkjstring(2), a.optjstring(3, "Chat Box")));
            return LuaValue.TRUE;
        });
    }

    private boolean canSpeak() {
        long now = level.getGameTime();
        if (now - lastSpoke < 20) return false; // no máximo 1 mensagem por segundo
        lastSpoke = now;
        return true;
    }

    private static Component format(String message, String sender) {
        String msg = clean(message), name = clean(sender);
        return Component.literal("[" + (name.length() > 24 ? name.substring(0, 24) : name) + "] ")
                .withStyle(ChatFormatting.AQUA)
                .append(Component.literal(msg.length() > MAX_LENGTH ? msg.substring(0, MAX_LENGTH) : msg).withStyle(ChatFormatting.WHITE));
    }

    private static String clean(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) if (c >= 32 && c != 167) sb.append(c); // sem códigos de formatação
        return sb.toString();
    }

    // ---------- chat dos jogadores -> eventos ----------

    public static void broadcastChat(String player, String message) {
        for (ChatBoxBlockEntity box : ALL) {
            if (box.isRemoved()) continue;
            for (PeripheralAccess access : box.attached) access.queueEvent("chat", player, message);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) ALL.add(this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        ALL.remove(this);
    }

    @Override
    public void onAttach(PeripheralAccess access) { attached.add(access); }

    @Override
    public void onDetach(PeripheralAccess access) { attached.remove(access); }

    @Override
    public String getPeripheralType() { return "chat_box"; }

    @Override
    public Map<String, PeripheralMethod> getPeripheralMethods() { return methods; }
}
