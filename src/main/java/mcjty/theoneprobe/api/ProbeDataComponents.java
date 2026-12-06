package mcjty.theoneprobe.api;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Unit;

/** Per-stack markers for enabling probe behavior in the corresponding slot. */
public final class ProbeDataComponents {
    public static final DataComponentType<Unit> PROBE_HAND = marker();
    public static final DataComponentType<Unit> PROBE_HEAD = marker();

    private ProbeDataComponents() {
    }

    /** Registers the component types during The One Probe's initialization. */
    public static void register() {
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
                ResourceLocation.fromNamespaceAndPath("theoneprobe", "probe_hand"), PROBE_HAND);
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
                ResourceLocation.fromNamespaceAndPath("theoneprobe", "probe_head"), PROBE_HEAD);
    }

    private static DataComponentType<Unit> marker() {
        return DataComponentType.<Unit>builder()
                .persistent(Unit.CODEC)
                .networkSynchronized(StreamCodec.unit(Unit.INSTANCE))
                .build();
    }
}
