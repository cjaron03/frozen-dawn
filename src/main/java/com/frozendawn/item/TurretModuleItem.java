package com.frozendawn.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** An upgrade for a Sweep Turret, fitted on its screen. A second of the same kind makes tier II. */
public final class TurretModuleItem extends Item {
    /** One slot each, in this order. */
    public enum Kind { BEAM, SENSORS, MOUNT }

    private final Kind kind;

    public TurretModuleItem(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public Kind kind() { return kind; }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        for (String tier : List.of("one", "two")) tooltip.add(Component.translatable(getDescriptionId() + "." + tier).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.frozendawn.turret_module").withStyle(ChatFormatting.DARK_GRAY));
    }
}
