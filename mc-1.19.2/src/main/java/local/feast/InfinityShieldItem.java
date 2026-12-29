package local.feast;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class InfinityShieldItem extends ShieldItem {
    public InfinityShieldItem() {
        super(new Item.Properties().tab(Feast.MAIN_TAB).stacksTo(1).rarity(Rarity.EPIC).durability(0));
    }

    @Override
    public boolean isDamageable(ItemStack stack) {
        return false;
    }

    @Override
    public void setDamage(ItemStack stack, int damage) {
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return false;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".tip0").withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable(getDescriptionId() + ".tip1").withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable(getDescriptionId() + ".tip2").withStyle(ChatFormatting.LIGHT_PURPLE));
        lines.add(Component.translatable(getDescriptionId() + ".tip3").withStyle(ChatFormatting.GOLD));
        if (level != null && level.isClientSide) {
            boolean active = ClientDivinityState.isRepelActive();
            lines.add(
                Component.translatable(active ? "feast.shield.repel.on" : "feast.shield.repel.off")
                    .withStyle(active ? ChatFormatting.AQUA : ChatFormatting.GRAY)
            );
            if (ClientDivinityState.hasPierceAccess()) {
                boolean pierceActive = ClientDivinityState.isPierceActive();
                lines.add(
                    Component.translatable(pierceActive ? "feast.shield.pierce.on" : "feast.shield.pierce.off")
                        .withStyle(pierceActive ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY)
                );
            }
        }
    }
}
