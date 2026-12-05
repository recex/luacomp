package dev.luacomp.block;

import dev.luacomp.ModRegistry;
import dev.luacomp.network.CameraViewPacket;
import dev.luacomp.network.ModNetwork;
import dev.luacomp.peripheral.IPeripheral;
import dev.luacomp.peripheral.PeripheralMethod;
import dev.luacomp.terminal.Terminal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Câmera. Dois usos:
 *  - jogador: clique direito e o cliente passa a renderizar o mundo a partir da câmera (visão real);
 *  - Lua: capture(w, h) devolve uma matriz de cores com o que a câmera "enxerga".
 * A rotação (yaw/pitch) pode ser mudada pelo Lua com setRotation/rotate.
 */
public class CameraBlockEntity extends BlockEntity implements IPeripheral {
    private static final int MAX_W = 32, MAX_H = 24;
    private static final double RANGE = 48.0, STEP = 0.5;
    private static final int COOLDOWN_TICKS = 10;
    private static final double TAN_HALF_FOV = Math.tan(Math.toRadians(35));

    private final Map<String, PeripheralMethod> methods = new LinkedHashMap<>();
    private long lastCapture = -1000;
    private float yaw = Float.NaN;
    private float pitch = 0f;

    public CameraBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.CAMERA_BE.get(), pos, state);

        methods.put("getMaxSize", (a, ctx) -> LuaValue.varargsOf(LuaValue.valueOf(MAX_W), LuaValue.valueOf(MAX_H)));
        methods.put("capture", (a, ctx) -> {
            int w = Math.max(1, Math.min(MAX_W, a.optint(1, 16)));
            int h = Math.max(1, Math.min(MAX_H, a.optint(2, 12)));
            long now = level.getGameTime();
            if (now - lastCapture < COOLDOWN_TICKS) throw new LuaError("Camera is recharging");
            lastCapture = now;
            return capture(w, h);
        });
        methods.put("getRotation", (a, ctx) -> LuaValue.varargsOf(LuaValue.valueOf(yaw()), LuaValue.valueOf(pitch)));
        methods.put("setRotation", (a, ctx) -> {
            setRotation((float) a.checkdouble(1), (float) a.checkdouble(2));
            return LuaValue.NONE;
        });
        methods.put("rotate", (a, ctx) -> {
            setRotation(yaw() + (float) a.optdouble(1, 0), pitch + (float) a.optdouble(2, 0));
            return LuaValue.NONE;
        });
    }

    // ---------- rotação ----------

    public float yaw() {
        return Float.isNaN(yaw) ? getBlockState().getValue(CameraBlock.FACING).toYRot() : yaw;
    }

    public float pitch() { return pitch; }

    private void setRotation(float newYaw, float newPitch) {
        float y = newYaw % 360f;
        if (y < 0) y += 360f;
        yaw = y;
        pitch = Math.max(-90f, Math.min(90f, newPitch));
        setChanged();
    }

    // ---------- visão do jogador ----------

    /** Posição da lente (no centro da frente do corpo). */
    private Vec3 lensPosition() {
        Direction f = getBlockState().getValue(CameraBlock.FACING);
        return new Vec3(worldPosition.getX() + 0.5 + f.getStepX() * 0.42,
                worldPosition.getY() + 0.6,
                worldPosition.getZ() + 0.5 + f.getStepZ() * 0.42);
    }

    public void openView(ServerPlayer player) {
        Vec3 p = lensPosition();
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new CameraViewPacket(p.x, p.y, p.z, yaw(), pitch, "CAM " + worldPosition.toShortString()));
    }

    // ---------- captura para o Lua ----------

    private LuaTable capture(int w, int h) {
        double a = Math.toRadians(yaw()), b = Math.toRadians(pitch);
        Vec3 fwd = new Vec3(-Math.sin(a) * Math.cos(b), -Math.sin(b), Math.cos(a) * Math.cos(b));
        Vec3 right = new Vec3(-Math.cos(a), 0, -Math.sin(a));
        Vec3 up = right.cross(fwd);
        Vec3 origin = lensPosition();
        double aspect = (double) h / w;

        LuaTable rows = new LuaTable();
        for (int py = 0; py < h; py++) {
            LuaTable row = new LuaTable();
            for (int px = 0; px < w; px++) {
                double nx = ((px + 0.5) / w - 0.5) * 2.0 * TAN_HALF_FOV;
                double ny = (0.5 - (py + 0.5) / h) * 2.0 * TAN_HALF_FOV * aspect;
                Vec3 dir = fwd.add(right.scale(nx)).add(up.scale(ny)).normalize();
                row.set(px + 1, LuaValue.valueOf(1 << march(origin, dir)));
            }
            rows.set(py + 1, row);
        }
        return rows;
    }

    /** Índice (0-15) da cor do primeiro bloco atingido; céu = azul-claro. */
    private int march(Vec3 origin, Vec3 dir) {
        for (double t = 0.6; t < RANGE; t += STEP) {
            Vec3 p = origin.add(dir.scale(t));
            BlockPos bp = BlockPos.containing(p);
            if (!level.isLoaded(bp)) return 15;
            BlockState st = level.getBlockState(bp);
            if (!st.isAir()) return nearestColour(st.getMapColor(level, bp).col);
        }
        return 3; // lightBlue
    }

    private static int nearestColour(int rgb) {
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        int best = 15;
        long bestDist = Long.MAX_VALUE;
        for (int i = 0; i < 16; i++) {
            int c = Terminal.PALETTE[i];
            long dr = r - ((c >> 16) & 0xFF), dg = g - ((c >> 8) & 0xFF), db = b - (c & 0xFF);
            long d = dr * dr + dg * dg + db * db;
            if (d < bestDist) {
                bestDist = d;
                best = i;
            }
        }
        return best;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!Float.isNaN(yaw)) tag.putFloat("Yaw", yaw);
        tag.putFloat("Pitch", pitch);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        yaw = tag.contains("Yaw") ? tag.getFloat("Yaw") : Float.NaN;
        pitch = tag.getFloat("Pitch");
    }

    @Override
    public String getPeripheralType() { return "camera"; }

    @Override
    public Map<String, PeripheralMethod> getPeripheralMethods() { return methods; }
}
