package mcjty.theoneprobe.api;

import net.neoforged.neoforge.common.ItemAbility;

/** Item abilities a stack can report to act as a probe in the corresponding slot. */
public final class ProbeItemAbilities {
    public static final ItemAbility PROBE_HAND = ItemAbility.get("theoneprobe:probe_hand");
    public static final ItemAbility PROBE_HEAD = ItemAbility.get("theoneprobe:probe_head");

    private ProbeItemAbilities() {
    }
}
