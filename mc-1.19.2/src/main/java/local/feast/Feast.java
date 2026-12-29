package local.feast;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(Feast.ID)
public final class Feast {
    public static final String ID = "infinitefeast";
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);

    public static final CreativeModeTab MAIN_TAB = new CreativeModeTab(ID) {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(ORIGIN_FEAST.get());
        }
    };

    public static final RegistryObject<Item> WORLD_FRUIT = ITEMS.register("world_fruit", () -> new DishItem(Rules.LIFE));
    public static final RegistryObject<Item> STAR_CAKE = ITEMS.register("star_cake", () -> new DishItem(Rules.SHIELD));
    public static final RegistryObject<Item> HORIZON_COFFEE = ITEMS.register("horizon_coffee", () -> new DishItem(Rules.LIMIT));
    public static final RegistryObject<Item> YESTERDAY_WINE = ITEMS.register("yesterday_wine", () -> new DishItem(Rules.RETURN));
    public static final RegistryObject<Item> CLARITY_TEA = ITEMS.register("clarity_tea", () -> new DishItem(Rules.CLARITY));
    public static final RegistryObject<Item> ORIGIN_FEAST = ITEMS.register("origin_feast", () -> new DishItem(Rules.ALL));
    public static final RegistryObject<Item> INFINITY_SHIELD = ITEMS.register("infinity_shield", InfinityShieldItem::new);
    public static final RegistryObject<Item> INFINITY_SWORD = ITEMS.register("infinity_sword", InfinitySwordItem::new);
    public static final RegistryObject<Item> INFINITY_HELMET = ITEMS.register("infinity_helmet", () -> new InfinityArmorItem(EquipmentSlot.HEAD));
    public static final RegistryObject<Item> INFINITY_CHESTPLATE = ITEMS.register("infinity_chestplate", () -> new InfinityArmorItem(EquipmentSlot.CHEST));
    public static final RegistryObject<Item> INFINITY_LEGGINGS = ITEMS.register("infinity_leggings", () -> new InfinityArmorItem(EquipmentSlot.LEGS));
    public static final RegistryObject<Item> INFINITY_BOOTS = ITEMS.register("infinity_boots", () -> new InfinityArmorItem(EquipmentSlot.FEET));

    @SuppressWarnings("removal")
    public static ResourceLocation rl(String namespace, String path) {
        return new ResourceLocation(namespace, path);
    }

    @SuppressWarnings("removal")
    public Feast() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        BonusChestLoot.REGISTRY.register(bus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, FeastConfig.COMMON_SPEC, ID + "-common.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, FeastConfig.CLIENT_SPEC, ID + "-client.toml");
        FeastNetwork.register();
    }
}
