package local.feast;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class BonusChestLoot extends LootModifier {
    static final DeferredRegister<Codec<? extends IGlobalLootModifier>> REGISTRY =
        DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, Feast.ID);
    private static final RegistryObject<Codec<BonusChestLoot>> CODEC = REGISTRY.register("starter_dishes",
        () -> RecordCodecBuilder.create(instance -> codecStart(instance)
            .and(ForgeRegistries.ITEMS.getCodec().listOf().fieldOf("items").forGetter(m -> m.items))
            .apply(instance, BonusChestLoot::new)));

    private final List<Item> items;

    private BonusChestLoot(LootItemCondition[] conditions, List<Item> items) {
        super(conditions);
        this.items = items.stream().distinct().toList();
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (BuiltInLootTables.SPAWN_BONUS_CHEST.equals(context.getQueriedLootTableId())) {
            for (Item item : items) {
                if (loot.stream().noneMatch(stack -> stack.is(item))) loot.add(new ItemStack(item));
            }
        }
        return loot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
