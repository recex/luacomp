package dev.luacomp.peripheral;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Qualquer bloco com inventário (baú, barril, funil, máquinas de outros mods...) vira o periférico
 * "inventory": size, list, getItemDetail, getItemLimit, pushItems, pullItems.
 */
public final class InventoryPeripheral implements IPeripheral {
    private static final Map<GlobalPos, InventoryPeripheral> CACHE = new ConcurrentHashMap<>();

    private final Level level;
    private final BlockPos pos;
    private final Map<String, PeripheralMethod> methods = new LinkedHashMap<>();

    @Nullable
    public static InventoryPeripheral of(Level level, BlockPos pos, @Nullable BlockEntity be) {
        GlobalPos key = GlobalPos.of(level.dimension(), pos.immutable());
        if (be == null || be.isRemoved() || !be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).isPresent()) {
            CACHE.remove(key);
            return null;
        }
        return CACHE.computeIfAbsent(key, k -> new InventoryPeripheral(level, pos.immutable()));
    }

    private InventoryPeripheral(Level level, BlockPos pos) {
        this.level = level;
        this.pos = pos;

        methods.put("size", (a, ctx) -> LuaValue.valueOf(handler().getSlots()));

        methods.put("list", (a, ctx) -> {
            IItemHandler h = handler();
            LuaTable t = new LuaTable();
            for (int slot = 0; slot < h.getSlots(); slot++) {
                ItemStack s = h.getStackInSlot(slot);
                if (!s.isEmpty()) t.set(slot + 1, simple(s));
            }
            return t;
        });

        methods.put("getItemDetail", (a, ctx) -> {
            IItemHandler h = handler();
            ItemStack s = h.getStackInSlot(slot(h, a.checkint(1)));
            if (s.isEmpty()) return LuaValue.NIL;
            LuaTable t = simple(s);
            t.set("displayName", LuaValue.valueOf(s.getHoverName().getString()));
            t.set("maxCount", LuaValue.valueOf(s.getMaxStackSize()));
            t.set("damage", LuaValue.valueOf(s.getDamageValue()));
            t.set("maxDamage", LuaValue.valueOf(s.getMaxDamage()));
            t.set("hasNbt", LuaValue.valueOf(s.hasTag()));
            return t;
        });

        methods.put("getItemLimit", (a, ctx) -> {
            IItemHandler h = handler();
            return LuaValue.valueOf(h.getSlotLimit(slot(h, a.checkint(1))));
        });

        methods.put("pushItems", (a, ctx) -> {
            IItemHandler to = other(ctx, a.checkjstring(1));
            return LuaValue.valueOf(transfer(handler(), to, a.checkint(2), a.optint(3, 0), a.optint(4, 0)));
        });

        methods.put("pullItems", (a, ctx) -> {
            IItemHandler from = other(ctx, a.checkjstring(1));
            return LuaValue.valueOf(transfer(from, handler(), a.checkint(2), a.optint(3, 0), a.optint(4, 0)));
        });
    }

    private IItemHandler handler() {
        BlockEntity be = level.getBlockEntity(pos);
        IItemHandler h = be == null ? null : be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).orElse(null);
        if (h == null) throw new LuaError("Inventory is no longer available");
        return h;
    }

    private static IItemHandler other(PeripheralAccess ctx, String name) {
        IPeripheral p = ctx.computer().scanPeripherals().get(name);
        if (p instanceof InventoryPeripheral inv) return inv.handler();
        throw new LuaError("Target '" + name + "' does not exist or is not an inventory");
    }

    private static int slot(IItemHandler h, int oneBased) {
        if (oneBased < 1 || oneBased > h.getSlots()) throw new LuaError("Slot out of range (1-" + h.getSlots() + ")");
        return oneBased - 1;
    }

    private static LuaTable simple(ItemStack s) {
        LuaTable t = new LuaTable();
        var key = ForgeRegistries.ITEMS.getKey(s.getItem());
        t.set("name", LuaValue.valueOf(key == null ? "unknown" : key.toString()));
        t.set("count", LuaValue.valueOf(s.getCount()));
        return t;
    }

    /** Move até {@code limit} itens do slot de origem; toSlot 0 = qualquer slot de destino. */
    private static int transfer(IItemHandler from, IItemHandler to, int fromSlot, int limit, int toSlot) {
        int slot = slot(from, fromSlot);
        int want = limit <= 0 ? 64 : limit;
        ItemStack probe = from.extractItem(slot, want, true);
        if (probe.isEmpty()) return 0;

        ItemStack rest = toSlot > 0
                ? to.insertItem(slot(to, toSlot), probe, false)
                : ItemHandlerHelper.insertItem(to, probe, false);
        int moved = probe.getCount() - rest.getCount();
        if (moved > 0) from.extractItem(slot, moved, false);
        return moved;
    }

    @Override
    public String getPeripheralType() { return "inventory"; }

    @Override
    public Map<String, PeripheralMethod> getPeripheralMethods() { return methods; }
}
