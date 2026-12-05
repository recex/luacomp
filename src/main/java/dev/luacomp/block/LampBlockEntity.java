package dev.luacomp.block;

import dev.luacomp.ModRegistry;
import dev.luacomp.peripheral.IPeripheral;
import dev.luacomp.peripheral.PeripheralMethod;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaValue;

import java.util.LinkedHashMap;
import java.util.Map;

/** Periférico "lamp": setColor(colors.x), getColor(), setOn(bool), isOn(). */
public class LampBlockEntity extends BlockEntity implements IPeripheral {
    private final Map<String, PeripheralMethod> methods = new LinkedHashMap<>();
    private boolean manual;

    public LampBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.LAMP_BE.get(), pos, state);

        methods.put("setColor", (a, ctx) -> {
            int flag = a.checkint(1);
            if (flag <= 0 || flag > 0x8000 || Integer.bitCount(flag) != 1) throw new LuaError("Invalid color (got " + flag + ")");
            level.setBlock(worldPosition, getBlockState().setValue(LampBlock.COLOR, Integer.numberOfTrailingZeros(flag)), 3);
            return LuaValue.NONE;
        });
        methods.put("getColor", (a, ctx) -> LuaValue.valueOf(1 << getBlockState().getValue(LampBlock.COLOR)));
        methods.put("setOn", (a, ctx) -> {
            manual = a.arg(1).toboolean();
            setChanged();
            refresh();
            return LuaValue.NONE;
        });
        methods.put("isOn", (a, ctx) -> LuaValue.valueOf(getBlockState().getValue(LampBlock.LIT)));
    }

    public void toggleManual() {
        manual = !manual;
        setChanged();
        refresh();
    }

    /** Acesa se ligada à mão/pelo computador ou se recebe redstone. */
    public void refresh() {
        if (level == null || level.isClientSide) return;
        boolean lit = manual || level.hasNeighborSignal(worldPosition);
        BlockState s = getBlockState();
        if (s.getValue(LampBlock.LIT) != lit) level.setBlock(worldPosition, s.setValue(LampBlock.LIT, lit), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("Manual", manual);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        manual = tag.getBoolean("Manual");
    }

    @Override
    public String getPeripheralType() { return "lamp"; }

    @Override
    public Map<String, PeripheralMethod> getPeripheralMethods() { return methods; }
}
