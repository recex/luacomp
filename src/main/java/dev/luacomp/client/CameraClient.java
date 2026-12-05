package dev.luacomp.client;

import dev.luacomp.LuaComp;
import dev.luacomp.network.CameraViewPacket;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Visão pela câmera: troca a entidade de câmera do cliente por um suporte invisível na posição da
 * câmera. O mundo é renderizado de verdade (sombras, entidades, tudo). Shift sai.
 * Só funciona dentro da distância de renderização, porque o cliente só tem os chunks perto do jogador.
 */
@Mod.EventBusSubscriber(modid = LuaComp.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class CameraClient {
    private CameraClient() {}

    private static boolean active;
    private static Entity saved;
    private static String label = "";

    public static void start(CameraViewPacket p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        if (active) stop();

        double maxDist = mc.options.getEffectiveRenderDistance() * 16.0;
        if (mc.player.position().distanceTo(new Vec3(p.x(), p.y(), p.z())) > maxDist) {
            mc.player.displayClientMessage(Component.translatable("message.luacomp.camera_out_of_range"), true);
            return;
        }

        ArmorStand view = new ArmorStand(mc.level, p.x(), p.y(), p.z());
        view.setPos(p.x(), p.y() - view.getEyeHeight(), p.z());
        view.setYRot(p.yaw());
        view.setXRot(p.pitch());
        view.yHeadRot = p.yaw();
        view.yHeadRotO = p.yaw();
        view.yBodyRot = p.yaw();
        view.setOldPosAndRot();

        saved = mc.getCameraEntity();
        mc.setCameraEntity(view);
        active = true;
        label = p.name();
    }

    public static void stop() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.setCameraEntity(mc.player);
        active = false;
        saved = null;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !active) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            active = false;
            return;
        }
        if (mc.options.keyShift.isDown() || mc.player.isDeadOrDying()) stop();
    }

    @SubscribeEvent
    public static void onMove(MovementInputUpdateEvent e) {
        if (!active) return;
        Input in = e.getInput();
        in.forwardImpulse = 0;
        in.leftImpulse = 0;
        in.up = false;
        in.down = false;
        in.left = false;
        in.right = false;
        in.jumping = false;
        in.shiftKeyDown = false;
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent e) {
        if (active) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Post e) {
        if (!active) return;
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics g = e.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();

        for (int y = 0; y < h; y += 3) g.fill(0, y, w, y + 1, 0x22000000);          // linhas de varredura
        g.fill(0, 0, w, 2, 0x88000000);
        g.fill(0, h - 2, w, h, 0x88000000);

        boolean blink = (Util.getMillis() / 500) % 2 == 0;
        if (blink) g.fill(10, 10, 16, 16, 0xFFFF2020);
        g.drawString(mc.font, "REC  " + label, 22, 9, 0xFFFF6060, false);
        g.drawString(mc.font, "Shift para sair", 10, 24, 0xFFDDDDDD, false);
    }
}
