package local.feast;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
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
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final RegistryObject<Item> WORLD_FRUIT = ITEMS.register("world_fruit", () -> new DishItem(Rules.LIFE));
    public static final RegistryObject<Item> STAR_CAKE = ITEMS.register("star_cake", () -> new DishItem(Rules.SHIELD));
    public static final RegistryObject<Item> HORIZON_COFFEE = ITEMS.register("horizon_coffee", () -> new DishItem(Rules.LIMIT));
    public static final RegistryObject<Item> YESTERDAY_WINE = ITEMS.register("yesterday_wine", () -> new DishItem(Rules.RETURN));
    public static final RegistryObject<Item> CLARITY_TEA = ITEMS.register("clarity_tea", () -> new DishItem(Rules.CLARITY));
    public static final RegistryObject<Item> ORIGIN_FEAST = ITEMS.register("origin_feast", () -> new DishItem(Rules.ALL));
    public static final RegistryObject<Item> INFINITY_SHIELD = ITEMS.register("infinity_shield", InfinityShieldItem::new);
    public static final RegistryObject<Item> INFINITY_SWORD = ITEMS.register("infinity_sword", InfinitySwordItem::new);
    public static final RegistryObject<Item> INFINITY_HELMET = ITEMS.register("infinity_helmet", () -> new InfinityArmorItem(ArmorItem.Type.HELMET));
    public static final RegistryObject<Item> INFINITY_CHESTPLATE = ITEMS.register("infinity_chestplate", () -> new InfinityArmorItem(ArmorItem.Type.CHESTPLATE));
    public static final RegistryObject<Item> INFINITY_LEGGINGS = ITEMS.register("infinity_leggings", () -> new InfinityArmorItem(ArmorItem.Type.LEGGINGS));
    public static final RegistryObject<Item> INFINITY_BOOTS = ITEMS.register("infinity_boots", () -> new InfinityArmorItem(ArmorItem.Type.BOOTS));

    public static final RegistryObject<CreativeModeTab> MAIN_TAB = CREATIVE_TABS.register(
        "main",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.infinitefeast"))
            .icon(() -> new ItemStack(ORIGIN_FEAST.get()))
            .displayItems((params, output) -> {
                output.accept(WORLD_FRUIT.get());
                output.accept(STAR_CAKE.get());
                output.accept(HORIZON_COFFEE.get());
                output.accept(YESTERDAY_WINE.get());
                output.accept(CLARITY_TEA.get());
                output.accept(ORIGIN_FEAST.get());
                output.accept(INFINITY_SWORD.get());
                output.accept(INFINITY_SHIELD.get());
                output.accept(INFINITY_HELMET.get());
                output.accept(INFINITY_CHESTPLATE.get());
                output.accept(INFINITY_LEGGINGS.get());
                output.accept(INFINITY_BOOTS.get());
            })
            .build()
    );

    public Feast(FMLJavaModLoadingContext context) {
        IEventBus bus = context.getModEventBus();
        ITEMS.register(bus);
        CREATIVE_TABS.register(bus);
        BonusChestLoot.REGISTRY.register(bus);
        bus.addListener(Feast::addCreativeTabContents);
        context.registerConfig(ModConfig.Type.COMMON, FeastConfig.COMMON_SPEC, ID + "-common.toml");
        context.registerConfig(ModConfig.Type.CLIENT, FeastConfig.CLIENT_SPEC, ID + "-client.toml");
        FeastNetwork.register();
    }

    private static void addCreativeTabContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            ITEMS.getEntries().forEach(entry -> {
                if (entry.get() instanceof DishItem) {
                    event.accept(entry.get());
                }
            });
        } else if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(INFINITY_SWORD.get());
            event.accept(INFINITY_SHIELD.get());
            event.accept(INFINITY_HELMET.get());
            event.accept(INFINITY_CHESTPLATE.get());
            event.accept(INFINITY_LEGGINGS.get());
            event.accept(INFINITY_BOOTS.get());
        }
    }
}
