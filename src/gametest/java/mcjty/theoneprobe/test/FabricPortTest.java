package mcjty.theoneprobe.test;

import io.netty.buffer.Unpooled;
import mcjty.theoneprobe.TheOneProbe;
import mcjty.theoneprobe.api.FluidStack;
import mcjty.theoneprobe.api.ProbeDataComponents;
import mcjty.theoneprobe.api.ProbeMode;
import mcjty.theoneprobe.api.TankReference;
import mcjty.theoneprobe.apiimpl.ProbeInfo;
import mcjty.theoneprobe.gui.GuiConfig;
import mcjty.theoneprobe.gui.GuiNote;
import mcjty.theoneprobe.items.ModItems;
import mcjty.theoneprobe.network.PacketGetEntityInfo;
import mcjty.theoneprobe.network.PacketGetInfo;
import mcjty.theoneprobe.rendering.OverlayRenderer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.tuple.Pair;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;

/** Exercises the port in an actual client and integrated server. Not included in the release jar. */
public class FabricPortTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            context.waitFor(client -> client.player != null && client.level != null);
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                check(player.getAttachedOrCreate(TheOneProbe.PLAYER_GOT_NOTE), "Join should record receipt of the note");
                check(player.getInventory().contains(new ItemStack(ModItems.PROBE_NOTE)), "Join should give a probe note");
                testProbeSlots(player);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PROBE));
                server.overworld().setBlockAndUpdate(new BlockPos(0, -59, 0), net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());
                var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) server.overworld().getBlockEntity(new BlockPos(0, -59, 0));
                chest.setItem(0, new ItemStack(Items.DIAMOND, 7));
            });
            context.waitFor(client -> ModItems.isProbeInHand(client.player.getOffhandItem()));
            context.runOnClient(client -> check(client.player.getOffhandItem().has(ProbeDataComponents.PROBE_HAND),
                    "The server should synchronize a stack's hand probe component"));
            context.runOnClient(client -> testFluidCodec(client.level.registryAccess()));
            context.runOnClient(client -> ClientPlayNetworking.send(new PacketGetInfo(
                    Level.OVERWORLD, new BlockPos(0, -59, 0), ProbeMode.EXTENDED, Direction.UP,
                    new Vec3(0.5, -58, 0.5), new ItemStack(Items.CHEST))));
            context.waitFor(client -> cached("cachedInfo", Pair.of(Level.OVERWORLD, new BlockPos(0, -59, 0))) != null);
            context.runOnClient(client -> {
                ProbeInfo info = cached("cachedInfo", Pair.of(Level.OVERWORLD, new BlockPos(0, -59, 0)));
                check(!info.getElements().isEmpty(), "Block packet should decode a populated overlay");
                check(containsDiamond(info), "Fabric item storage lookup should return chest contents");
            });
            UUID uuid = context.computeOnClient(client -> client.player.getUUID());
            context.runOnClient(client -> ClientPlayNetworking.send(new PacketGetEntityInfo(
                    Level.OVERWORLD, uuid, ProbeMode.EXTENDED, client.player.position())));
            context.waitFor(client -> cached("cachedEntityInfo", uuid) != null);
            world.getServer().runCommand("execute as @p run top config");
            context.waitForScreen(GuiConfig.class);
            context.waitTicks(2);
            context.setScreen(() -> null);
            world.getServer().runCommand("execute as @p run top need");
            context.waitForScreen(GuiNote.class);
            context.waitTicks(2);
            context.setScreen(() -> null);
        }
    }

    private static void testProbeSlots(Player player) {
        ItemStack probeHelmet = new ItemStack(ModItems.IRON_HELMET_PROBE);
        player.setItemInHand(InteractionHand.MAIN_HAND, probeHelmet);
        check(!ModItems.hasAProbeSomewhere(player), "A probe helmet should be inactive in hand");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.HEAD, probeHelmet);
        check(ModItems.hasAProbeSomewhere(player), "A probe helmet should work when worn");

        ItemStack handTaggedHelmet = new ItemStack(Items.LEATHER_HELMET);
        player.setItemSlot(EquipmentSlot.HEAD, handTaggedHelmet);
        check(!ModItems.hasAProbeSomewhere(player), "A helmet tagged for held use should be inactive when worn");
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, handTaggedHelmet);
        check(ModItems.hasAProbeSomewhere(player), "A helmet tagged for held use should work in the offhand");
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        check(ModItems.isProbeInHand(new ItemStack(Items.SHEARS)), "A tool in the existing tag should still work in hand");

        ItemStack marked = new ItemStack(Items.STICK);
        ItemStack unmarked = marked.copy();
        marked.set(ProbeDataComponents.PROBE_HEAD, Unit.INSTANCE);
        player.setItemInHand(InteractionHand.MAIN_HAND, marked);
        check(!ModItems.hasAProbeSomewhere(player), "A head probe component should be inactive in hand");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.HEAD, marked);
        check(ModItems.hasAProbeSomewhere(player), "The head component should enable the probe when worn");
        marked.remove(ProbeDataComponents.PROBE_HEAD);
        marked.set(ProbeDataComponents.PROBE_HAND, Unit.INSTANCE);
        check(!ModItems.hasAProbeSomewhere(player), "A hand probe component should be inactive when worn");
        check(!ModItems.isProbeInHand(unmarked), "An unmarked copy of the same item should remain inactive");
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, marked);
        check(ModItems.hasAProbeSomewhere(player), "The hand component should enable the probe when held");
    }

    private static boolean containsDiamond(mcjty.theoneprobe.apiimpl.elements.AbstractElementPanel panel) {
        for (var element : panel.getElements()) {
            if (element instanceof mcjty.theoneprobe.apiimpl.elements.ElementItemStack item
                    && itemStack(item).is(Items.DIAMOND) && itemStack(item).getCount() == 7) return true;
            if (element instanceof mcjty.theoneprobe.apiimpl.elements.AbstractElementPanel child && containsDiamond(child)) return true;
        }
        return false;
    }

    private static ItemStack itemStack(mcjty.theoneprobe.apiimpl.elements.ElementItemStack item) {
        try {
            Field field = item.getClass().getDeclaredField("itemStack");
            field.setAccessible(true);
            return (ItemStack) field.get(item);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void testFluidCodec(net.minecraft.core.RegistryAccess registries) {
        var variant = FluidVariant.of(Fluids.WATER, DataComponentPatch.builder()
                .set(DataComponents.CUSTOM_NAME, Component.literal("Test water")).build());
        var stack = new FluidStack(variant, 1000);
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
        try {
            FluidStack.STREAM_CODEC.encode(buffer, stack);
            check(stack.equals(FluidStack.STREAM_CODEC.decode(buffer)), "Fluid packets should preserve amount and components");
            SingleVariantStorage<FluidVariant> storage = new SingleVariantStorage<>() {
                protected FluidVariant getBlankVariant() { return FluidVariant.blank(); }
                protected long getCapacity(FluidVariant resource) { return 162000; }
            };
            storage.variant = variant;
            storage.amount = 81000;
            var tank = TankReference.createHandler(storage);
            check(tank.getStored() == 1000 && tank.getCapacity() == 2000, "Fabric droplets should display as millibuckets");
            tank.toBytes(buffer);
            var decoded = new TankReference(buffer);
            check(decoded.getFluids()[0].equals(stack), "Tank packets should preserve fluid components");
            check(TankReference.toMillibuckets(Long.MAX_VALUE) == Integer.MAX_VALUE, "Large tank capacities should not overflow");
        } finally {
            buffer.release();
        }
    }

    @SuppressWarnings("unchecked")
    private static ProbeInfo cached(String fieldName, Object key) {
        try {
            Field field = OverlayRenderer.class.getDeclaredField(fieldName);
            field.setAccessible(true);
            var entry = ((Map<Object, Pair<Long, ProbeInfo>>) field.get(null)).get(key);
            return entry == null ? null : entry.getRight();
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
