package mcjty.theoneprobe.items;

import static mcjty.theoneprobe.TheOneProbe.HASPROBE_HAND_TAG;
import static mcjty.theoneprobe.TheOneProbe.HASPROBE_TAG;

import mcjty.theoneprobe.TheOneProbe;
import mcjty.theoneprobe.api.ProbeDataComponents;
import mcjty.theoneprobe.compat.BaubleTools;
import net.minecraft.core.Holder;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class ModItems {
    public static CreativeProbe CREATIVE_PROBE;
    public static Probe PROBE;
    public static Item DIAMOND_HELMET_PROBE;
    public static Item GOLD_HELMET_PROBE;
    public static Item IRON_HELMET_PROBE;
    public static Item PROBE_GOGGLES;
    public static ProbeNote PROBE_NOTE;

    public static void init() {
        PROBE = new Probe();
        CREATIVE_PROBE = new CreativeProbe();

        DIAMOND_HELMET_PROBE = makeHelmet(ArmorMaterials.DIAMOND);
        GOLD_HELMET_PROBE = makeHelmet(ArmorMaterials.GOLD);
        IRON_HELMET_PROBE = makeHelmet(ArmorMaterials.IRON);

        PROBE_NOTE = new ProbeNote();

        if (TheOneProbe.baubles) {
            PROBE_GOGGLES = BaubleTools.initProbeGoggle();
        }
    }

    private static Item makeHelmet(Holder<ArmorMaterial> material) {
        Item item = new ArmorItem(material, ArmorItem.Type.HELMET, new Item.Properties()) {

//            @Override
//            public boolean getHasSubtypes() {
//                return true;
//            }
//
//            @Override
//            public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> subItems) {
//                if (this.isInCreativeTab(tab)) {
//                    ItemStack stack = new ItemStack(this);
//                    CompoundNBT tag = new CompoundNBT();
//                    tag.setInteger(PROBETAG, 1);
//                    stack.setTagCompound(tag);
//                    subItems.add(stack);
//                }
//            }
        };
        return item;
    }

    public static boolean isProbeInHand(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() == PROBE || stack.getItem() == CREATIVE_PROBE) {
            return true;
        }
        return stack.is(HASPROBE_HAND_TAG) || stack.has(ProbeDataComponents.PROBE_HAND)
                || (stack.is(HASPROBE_TAG) && !isHeadEquipment(stack));
    }

    private static boolean isProbeHelmet(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(HASPROBE_TAG) || stack.has(ProbeDataComponents.PROBE_HEAD));
    }

    private static boolean isHeadEquipment(ItemStack stack) {
        Equipable equipment = Equipable.get(stack);
        return equipment != null && equipment.getEquipmentSlot() == EquipmentSlot.HEAD;
    }

    public static boolean hasAProbeSomewhere(Player player) {
        return hasProbeInHand(player, InteractionHand.MAIN_HAND) || hasProbeInHand(player, InteractionHand.OFF_HAND) || hasProbeInHelmet(player)
                || hasProbeInBauble(player);
    }

    private static boolean hasProbeInHand(Player player, InteractionHand hand) {
        ItemStack item = player.getItemInHand(hand);
        return isProbeInHand(item);
    }

    private static boolean hasProbeInHelmet(Player player) {
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        return isProbeHelmet(helmet);
    }

    private static boolean hasProbeInBauble(Player player) {
        if (TheOneProbe.baubles) {
            return BaubleTools.hasProbeGoggle(player);
        } else {
            return false;
        }
    }
}
