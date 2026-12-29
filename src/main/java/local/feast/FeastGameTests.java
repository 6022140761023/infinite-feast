package local.feast;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(Feast.ID)
@PrefixGameTestTemplate(false)
public class FeastGameTests {
    @GameTest(template = "test")
    public static void testNetworkAndCooldown(GameTestHelper h) {
        var packet = new FeastNetwork.SyncDivinityPacket(0, 0, 0, 0, 0, 0,
            ClientDivinityState.EVENT_SILENT, false, true, true, false,
            true, false, true, false,
            true, false, true);
        var buf = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        try {
            FeastNetwork.SyncDivinityPacket.encode(packet, buf);
            var decoded = FeastNetwork.SyncDivinityPacket.decode(buf);
            h.assertTrue(packet.equals(decoded) && buf.readableBytes()==0,"Policy packet roundtrip");
            h.assertTrue(!FeastNetwork.shouldSend(packet, decoded),"Duplicate idle sync");
        } finally {
            buf.release();
        }
        var hit = new FeastNetwork.SyncDivinityPacket(3, 100, 120, 0, 0, 0,
            ClientDivinityState.EVENT_SHIELD_HIT, false, true, true, false,
            true, true, true, false,
            true, true, true);
        h.assertTrue(FeastNetwork.shouldSend(hit,hit),"Repeated feedback suppressed");
        h.assertTrue(FeastNetwork.shouldSend(hit,packet),"Changed state suppressed");
        var player = newTestPlayer(h,"CooldownTest");
        long ready = h.getLevel().getGameTime()+60;
        DivinityData.setSwordAbilityReady(player, ready);
        var saved = DivinityData.state(player).copy();
        DivinityData.evict(player.getUUID());
        var restored = newTestPlayer(h,"RestoredTest");
        DivinityData.state(restored).merge(saved);
        h.assertTrue(DivinityData.swordAbilityReady(restored)==ready,"Lost persisted sword cooldown");
        DivinityData.reset(restored);
        h.assertTrue(DivinityData.swordAbilityReady(restored)==0,"Reset kept cooldown");
        h.succeed();
    }

    public static class ProbeEvent extends net.minecraftforge.eventbus.api.Event {}

    @GameTest(template = "test")
    public static void testRenderGate(GameTestHelper h) throws ReflectiveOperationException {
        var bus = net.minecraftforge.eventbus.api.BusBuilder.builder().build();
        int id = RenderGate.busId((net.minecraftforge.eventbus.EventBus)bus);
        int[] calls = new int[4];
        boolean[] active = {true};
        var list = net.minecraftforge.eventbus.api.EventListenerHelper.getListenerList(ProbeEvent.class);
        var priority = net.minecraftforge.eventbus.api.EventPriority.NORMAL;
        list.register(id, priority, new net.minecraftforge.eventbus.api.IEventListener() {
            public void invoke(net.minecraftforge.eventbus.api.Event e) { calls[0]++; }
            public String toString() { return "fixture.ScaryOverlay"; }
        });
        list.register(id, priority, e -> calls[1]++);
        for (int i = 0; i < 2; i++) {
            RenderGate.install(id, ProbeEvent.class, name -> name.contains("ScaryOverlay") ? "ScaryOverlay" : null,
                key -> active[0], key -> calls[2]++, key -> calls[3]++);
        }
        bus.post(new ProbeEvent());
        h.assertTrue(calls[0]==0 && calls[1]==1 && calls[2]==1 && calls[3]==1,"Gate or repeated install failed");
        active[0]=false;
        bus.post(new ProbeEvent());
        h.assertTrue(calls[0]==1 && calls[1]==2 && calls[3]==1,"Disabled gate did not pass through");
        h.succeed();
    }

    @GameTest(template = "test")
    public static void testSpawnBonusChest(GameTestHelper h) {
        var level = h.getLevel();
        var tables = level.getServer().getLootData();
        var params = new LootParams.Builder(level)
            .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(h.absolutePos(BlockPos.ZERO)))
            .create(LootContextParamSets.CHEST);
        var bonus = tables.getLootTable(BuiltInLootTables.SPAWN_BONUS_CHEST);
        var dungeon = tables.getLootTable(BuiltInLootTables.SIMPLE_DUNGEON);
        for (long seed = 1; seed <= 64; seed++) {
            var chest = new SimpleContainer(27);
            bonus.fill(chest, params, seed);
            for (var entry : Feast.ITEMS.getEntries()) {
                if (entry.get() instanceof DishItem) {
                    h.assertTrue(chest.countItem(entry.get()) == 1, "Expected one " + entry.getId() + " seed " + seed);
                } else {
                    h.assertTrue(chest.countItem(entry.get()) == 0, "Unexpected non-dish item in bonus chest: " + entry.getId());
                }
            }
            h.assertTrue(chest.countItem(Items.WOODEN_AXE) + chest.countItem(Items.STONE_AXE) > 0,
                "Missing vanilla axe");
            var other = dungeon.getRandomItems(params, seed);
            h.assertTrue(!other.isEmpty() && other.stream().noneMatch(stack -> stack.getItem() instanceof DishItem),
                "Unexpected dungeon loot");
        }
        h.succeed();
    }

    private static boolean hasPermanentModifier(net.minecraft.world.entity.ai.attributes.AttributeInstance attr, UUID id) {
        var tag = attr.save();
        if (!tag.contains("Modifiers", net.minecraft.nbt.Tag.TAG_LIST)) return false;
        var list = tag.getList("Modifiers", net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            var entry = list.getCompound(i);
            if (entry.hasUUID("UUID") && id.equals(entry.getUUID("UUID"))) {
                return true;
            }
        }
        return false;
    }

    private static final class TestPlayer extends FakePlayer {
        TestPlayer(net.minecraft.server.level.ServerLevel level, String name) {
            super(level, new GameProfile(UUID.randomUUID(), name));
        }

        @Override
        public boolean isInvulnerableTo(DamageSource source) {
            return false;
        }

        void strike(float amount) {
            actuallyHurt(damageSources().generic(), amount);
        }

        void advanceUsing(int ticks) {
            this.useItemRemaining = Math.max(0, this.useItemRemaining - ticks);
        }
    }

    private static TestPlayer newTestPlayer(GameTestHelper h, String name) {
        var p = new TestPlayer(h.getLevel(), name);
        p.getPersistentData().remove("PlayerPersisted");
        DivinityData.reset(p);
        return p;
    }

    @GameTest(template = "test")
    public static void testDishesAndCombat(GameTestHelper h) {
        var level = h.getLevel();
        var p = newTestPlayer(h, "FeastTest");
        var origin = h.absolutePos(new BlockPos(1, 2, 1));
        p.absMoveTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5, 0f, 0f);
        p.yHeadRot = 0f;

        // 0. Dedicated creative tab registration
        h.assertTrue(Feast.MAIN_TAB.isPresent(), "Creative tab RegistryObject missing");
        h.assertTrue(
            net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.containsKey(
                ResourceLocation.fromNamespaceAndPath(Feast.ID, "main")
            ),
            "Dedicated creative tab not registered in BuiltInRegistries"
        );

        // 1. Recipe registration, unlock, anti-misuse, and sneak reconsume
        for (String id : new String[]{"world_fruit", "star_cake", "horizon_coffee", "yesterday_wine", "clarity_tea", "origin_feast"}) {
            var key = ResourceLocation.fromNamespaceAndPath(Feast.ID, id);
            h.assertTrue(level.getRecipeManager().byKey(key).isPresent(), "Recipe missing: " + id);
            Item item = ForgeRegistries.ITEMS.getValue(key);
            h.assertTrue(item != null && item != Items.AIR, "Item missing: " + id);

            ItemStack stack = new ItemStack(item, 4);
            p.setItemInHand(InteractionHand.MAIN_HAND, stack);
            stack.finishUsingItem(level, p);
            float expectedHp = id.equals("origin_feast") ? 240f : 60f;
            h.assertTrue(Math.abs(p.getMaxHealth() - expectedHp) < 0.01f, "HP mismatch after " + id + ": " + p.getMaxHealth());

            boolean stackable = id.equals("world_fruit") || id.equals("origin_feast");
            if (!stackable) {
                // Normal repeat use() must be blocked for non-stackable dishes
                p.setShiftKeyDown(false);
                var blocked = item.use(level, p, InteractionHand.MAIN_HAND);
                h.assertTrue(blocked.getResult() == InteractionResult.FAIL, "Anti-misuse failed for " + id);

                // Repeat finishUsingItem while NOT sneaking must not consume item
                int beforeCount = stack.getCount();
                stack.finishUsingItem(level, p);
                h.assertTrue(stack.getCount() == beforeCount, "Non-sneak finishUsingItem consumed " + id);
            }
        }

        // Normalize stacked extraHp back to 0 for baseline combat/cap/regen checks
        DivinityData.setExtraHp(p, 0f);
        DivinityData.applyHealth(p, DivinityData.flags(p));
        p.setHealth(200f);
        DivinityData.setShield(p, 1000f);

        // Sneak reconsume refills HP & shield (using non-stackable Star Cake)
        p.setHealth(50f);
        DivinityData.setShield(p, 10f);
        p.setShiftKeyDown(true);
        new ItemStack(Feast.STAR_CAKE.get()).finishUsingItem(level, p);
        p.setShiftKeyDown(false);
        h.assertTrue(Math.abs(p.getHealth() - 200f) < 0.01f && Math.abs(DivinityData.shield(p) - 1000f) < 0.01f, "Sneak reconsume refill failed");

        // 2. Transient HP modifier & relog restoration
        var maxHpAttr = p.getAttribute(Attributes.MAX_HEALTH);
        h.assertTrue(maxHpAttr != null, "Missing MAX_HEALTH attr");
        h.assertTrue(!hasPermanentModifier(maxHpAttr, DivinityData.HP_MODIFIER_ID), "HP modifier must be transient");
        h.assertTrue(maxHpAttr.getModifier(DivinityData.HP_MODIFIER_ID) != null, "Transient HP modifier missing");
        p.setHealth(123f);
        DivinityData.saveHealth(p);
        maxHpAttr.removeModifier(DivinityData.HP_MODIFIER_ID);
        p.setHealth(20f);
        FeastEvents.onPlayerLogin(new PlayerEvent.PlayerLoggedInEvent(p));
        h.assertTrue(Math.abs(p.getMaxHealth() - 200f) < 0.01f && Math.abs(p.getHealth() - 123f) < 0.01f, "Relog HP restore failed: " + p.getHealth());
        p.setHealth(200f);

        // 3. Full shield absorbs hit & preserves armor durability
        ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        p.setItemSlot(EquipmentSlot.CHEST, chest);
        p.strike(1_000_000f);
        h.assertTrue(Math.abs(DivinityData.shield(p) - 995f) < 0.01f && Math.abs(p.getHealth() - 200f) < 0.01f,
            "Full shield block failed: shield=" + DivinityData.shield(p) + " hp=" + p.getHealth());
        h.assertTrue(chest.getDamageValue() == 0, "Armor took durability loss on full shield block: " + chest.getDamageValue());

        // 4. Rolling 20-tick limit
        DivinityData.setShield(p, 0f);
        DivinityData.clearWindow(p);
        for (int i = 0; i < 10; i++) {
            FeastEvents.onDamage(new LivingDamageEvent(p, p.damageSources().generic(), 999f));
        }
        h.assertTrue(Math.abs(DivinityData.spent(p, level.getGameTime()) - 16f) < 0.01f, "Rolling limit failed: " + DivinityData.spent(p, level.getGameTime()));

        // 5. Revive clears fire/fall, slows nearby enemy, respects cooldown & admin kill
        Zombie zombie = EntityType.ZOMBIE.create(level);
        h.assertTrue(zombie != null, "Zombie creation failed");
        zombie.setPos(p.getX() + 2, p.getY(), p.getZ());
        level.addFreshEntity(zombie);

        p.setSecondsOnFire(10);
        p.fallDistance = 50f;
        p.setHealth(0f);
        h.assertTrue(ForgeHooks.onLivingDeath(p, p.damageSources().generic()), "Death not canceled on revive");
        h.assertTrue(Math.abs(p.getHealth() - 200f) < 0.01f && Math.abs(DivinityData.shield(p) - 1000f) < 0.01f, "Revive restore failed");
        h.assertTrue(p.getRemainingFireTicks() <= 0 && p.fallDistance == 0f, "Revive did not clear fire/fall");
        h.assertTrue(zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Revive did not slow nearby enemy");
        h.assertTrue(!ForgeHooks.onLivingDeath(p, p.damageSources().genericKill()), "Admin kill blocked");

        // 6. Grace period blocks LivingAttackEvent & preserves shield/armor
        float preGraceShield = DivinityData.shield(p);
        var attackEvent = new LivingAttackEvent(p, p.damageSources().generic(), 500f);
        FeastEvents.onAttack(attackEvent);
        h.assertTrue(attackEvent.isCanceled(), "Grace period did not cancel LivingAttackEvent");
        p.strike(500f);
        h.assertTrue(Math.abs(DivinityData.shield(p) - preGraceShield) < 0.01f && chest.getDamageValue() == 0, "Grace period leaked damage");

        // Cooldown blocks second death once grace ends
        DivinityData.setGrace(p, 0L);
        h.assertTrue(!ForgeHooks.onLivingDeath(p, p.damageSources().generic()), "Cooldown bypassed");

        // 7. Regen, heal, cleanse & blacklist respect
        DivinityData.setLastHit(p, level.getGameTime() - 200L);
        DivinityData.setShield(p, 0f);
        p.setHealth(50f);
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 300));
        p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 300));

        h.succeedWhen(() -> {
            h.assertTrue(level.getGameTime() % 20L == 0L, "Waiting for 20-tick boundary");
            FeastEvents.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
            h.assertTrue(Math.abs(p.getHealth() - 60f) < 0.01f, "Regen HP mismatch: " + p.getHealth());
            h.assertTrue(Math.abs(DivinityData.shield(p) - 100f) < 0.01f, "Regen shield mismatch: " + DivinityData.shield(p));
            h.assertTrue(!p.hasEffect(MobEffects.POISON), "Poison not cleansed");
            h.assertTrue(p.hasEffect(MobEffects.LEVITATION), "Blacklisted LEVITATION was wrongly cleansed");

            // 8. Reset cleanup
            DivinityData.reset(p);
            h.assertTrue(DivinityData.flags(p) == 0 && Math.abs(p.getMaxHealth() - 20f) < 0.01f, "Reset cleanup failed");
            zombie.discard();
        });
    }

    @GameTest(template = "test")
    public static void testInfinityGearUpgrade(GameTestHelper h) {
        if (!net.minecraftforge.fml.ModList.get().isLoaded("avaritia")) {
            h.succeed();
            return;
        }
        var level = h.getLevel();
        var p = newTestPlayer(h, "InfinityGearTest");
        var origin = h.absolutePos(new BlockPos(2, 2, 2));
        p.absMoveTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5, 0f, 0f);
        p.yHeadRot = 0f;

        Item sword = ForgeRegistries.ITEMS.getValue(InfinityGear.SWORD_ID);
        Item helmet = ForgeRegistries.ITEMS.getValue(InfinityGear.HELMET_ID);
        Item chest = ForgeRegistries.ITEMS.getValue(InfinityGear.CHESTPLATE_ID);
        Item legs = ForgeRegistries.ITEMS.getValue(InfinityGear.LEGGINGS_ID);
        Item boots = ForgeRegistries.ITEMS.getValue(InfinityGear.BOOTS_ID);
        h.assertTrue(sword != null && sword != Items.AIR, "Avaritia infinity_sword missing");
        h.assertTrue(helmet != null && helmet != Items.AIR, "Avaritia infinity_helmet missing");
        h.assertTrue(chest != null && chest != Items.AIR, "Avaritia infinity_chestplate missing");
        h.assertTrue(legs != null && legs != Items.AIR, "Avaritia infinity_leggings missing");
        h.assertTrue(boots != null && boots != Items.AIR, "Avaritia infinity_boots missing");

        // Eat Origin Feast + equip full 4/4 Infinity armor
        new ItemStack(Feast.ORIGIN_FEAST.get()).finishUsingItem(level, p);
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(helmet));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(chest));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(legs));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(boots));
        ItemStack swordStack = new ItemStack(sword);
        p.setItemInHand(InteractionHand.MAIN_HAND, swordStack);

        var gear = InfinityGear.bonus(p);
        h.assertTrue(gear.fullSet() && gear.armorPieces() == 4, "Full set not detected");
        h.assertTrue(Math.abs(Rules.capacity(Rules.ALL, 200f, Rules.RuleParams.DEFAULT, gear) - 2000f) < 0.01f, "Full set shield cap mismatch");
        h.assertTrue(Rules.cooldown(Rules.ALL, Rules.RuleParams.DEFAULT, gear) == 800L, "Full set cooldown mismatch");

        // Tick armor passives & verify transient attributes
        p.fallDistance = 42f;
        InfinityGear.tickArmor(p, gear, 20L);
        h.assertTrue(p.fallDistance == 0f, "Boots did not clear fallDistance");
        h.assertTrue(p.hasEffect(MobEffects.NIGHT_VISION), "Helmet did not apply night vision");
        var kbAttr = p.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        h.assertTrue(kbAttr != null && kbAttr.getValue() >= 1.0, "Boots did not grant 100% knockback resistance");
        var stepAttr = p.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());
        h.assertTrue(stepAttr != null && stepAttr.getValue() >= 0.59, "Boots did not grant step height");
        var speedAttr = p.getAttribute(Attributes.MOVEMENT_SPEED);
        UUID legsSpeedId = UUID.fromString("9b2d6f14-3e8a-4c11-8f52-1c4d7a0e2b11");
        h.assertTrue(speedAttr != null && speedAttr.getModifier(legsSpeedId) != null && !hasPermanentModifier(speedAttr, legsSpeedId), "Armor modifiers must be transient");

        // Full set environmental damage immunity (excludes GENERIC_KILL)
        var fireHit = new LivingAttackEvent(p, p.damageSources().onFire(), 10f);
        FeastEvents.onAttack(fireHit);
        h.assertTrue(fireHit.isCanceled(), "Full set did not block environmental fire damage");
        var adminHit = new LivingAttackEvent(p, p.damageSources().genericKill(), 10f);
        FeastEvents.onAttack(adminHit);
        h.assertTrue(!adminHit.isCanceled(), "Full set blocked GENERIC_KILL");
        var normalHit = new LivingAttackEvent(p, p.damageSources().generic(), 10f);
        FeastEvents.onAttack(normalHit);
        h.assertTrue(!normalHit.isCanceled(), "Full set wrongly blocked non-environmental damage outside grace");

        // 4/4 chestplate astral reflect fires in LivingAttackEvent (HIGHEST) even before Avaritia cancels at NORMAL
        Zombie attacker = EntityType.ZOMBIE.create(level);
        h.assertTrue(attacker != null, "Attacker spawn failed");
        attacker.setPos(p.getX() + 2.0, p.getY(), p.getZ());
        level.addFreshEntity(attacker);
        FeastEvents.onAttack(new LivingAttackEvent(p, p.damageSources().mobAttack(attacker), 20f));
        h.assertTrue(!attacker.isAlive() || attacker.getHealth() < attacker.getMaxHealth(), "4/4 chestplate astral reflect failed in onAttack");
        attacker.discard();

        // Sword sweep + shield leech + friendly entity protection
        Zombie target = EntityType.ZOMBIE.create(level);
        Zombie bystander = EntityType.ZOMBIE.create(level);
        Villager friend = EntityType.VILLAGER.create(level);
        h.assertTrue(target != null && bystander != null && friend != null, "Entity spawn failed");
        target.setPos(p.getX(), p.getY(), p.getZ() + 2.5);
        bystander.setPos(p.getX() + 2.0, p.getY(), p.getZ() + 2.5);
        friend.setPos(p.getX() - 2.0, p.getY(), p.getZ() + 2.5);
        level.addFreshEntity(target);
        level.addFreshEntity(bystander);
        level.addFreshEntity(friend);

        DivinityData.setShield(p, 500f);
        InfinityGear.onSwordAttack(p, target);
        h.assertTrue(bystander.getHealth() < bystander.getMaxHealth() || !bystander.isAlive(), "Sword sweep failed to hit nearby enemy");
        h.assertTrue(Math.abs(friend.getHealth() - friend.getMaxHealth()) < 0.01f, "Sword sweep harmed friendly villager!");
        h.assertTrue(DivinityData.shield(p) > 500f, "Sword shield leech failed: " + DivinityData.shield(p));

        // Sword right-click Judgment beam + hostile projectile clear + cooldown
        Zombie beamEnemy = EntityType.ZOMBIE.create(level);
        Zombie shooter = EntityType.ZOMBIE.create(level);
        Arrow hostileArrow = EntityType.ARROW.create(level);
        h.assertTrue(beamEnemy != null && shooter != null && hostileArrow != null, "Beam entity spawn failed");
        beamEnemy.setPos(p.getX(), p.getY(), p.getZ() + 6.0);
        shooter.setPos(p.getX(), p.getY(), p.getZ() + 7.0);
        hostileArrow.setOwner(shooter);
        hostileArrow.setPos(p.getX(), p.getY() + 1.2, p.getZ() + 4.0);
        hostileArrow.setDeltaMovement(Vec3.ZERO);
        level.addFreshEntity(beamEnemy);
        level.addFreshEntity(shooter);
        level.addFreshEntity(hostileArrow);

        DivinityData.setSwordAbilityReady(p, 0L);
        boolean fired = InfinityGear.onSwordRightClick(p, InteractionHand.MAIN_HAND, swordStack);
        h.assertTrue(fired, "Judgment beam failed to trigger");
        h.assertTrue(!beamEnemy.isAlive() || beamEnemy.getHealth() < beamEnemy.getMaxHealth(), "Judgment beam did not hit enemy");
        h.assertTrue(Math.abs(friend.getHealth() - friend.getMaxHealth()) < 0.01f, "Judgment beam harmed friendly villager!");
        h.assertTrue(hostileArrow.isRemoved(), "Judgment beam did not clear hostile projectile");
        DivinityData.evict(p.getUUID()); // simulate logout clearing runtime caches
        h.assertTrue(!InfinityGear.onSwordRightClick(p, InteractionHand.MAIN_HAND, swordStack), "Judgment beam cooldown bypassed");

        // Unequip clears boots/leggings transient attributes (Origin Feast step height remains until divinity reset)
        p.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        p.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        InfinityGear.applyArmorAttributes(p, InfinityGear.bonus(p));
        UUID bootsStepId = UUID.fromString("9b2d6f14-3e8a-4c11-8f52-1c4d7a0e2b13");
        h.assertTrue(kbAttr.getValue() < 0.01, "Knockback resistance leaked after unequip");
        h.assertTrue(stepAttr.getModifier(bootsStepId) == null, "Boots step height modifier leaked after unequip");

        target.discard();
        bystander.discard();
        beamEnemy.discard();
        shooter.discard();
        friend.discard();
        DivinityData.reset(p);
        h.assertTrue(stepAttr.getValue() < 0.01, "Step height leaked after divinity reset");
        h.succeed();
    }

    @GameTest(template = "test")
    public static void testAntiScareAndClarity(GameTestHelper h) {
        var level = h.getLevel();
        var p = newTestPlayer(h, "ClarityTest");
        var origin = h.absolutePos(new BlockPos(2, 2, 2));
        p.absMoveTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5, 0f, 0f);

        // 1. Clarity Tea recipe & unlock & anti-misuse
        var teaKey = ResourceLocation.fromNamespaceAndPath(Feast.ID, "clarity_tea");
        h.assertTrue(level.getRecipeManager().byKey(teaKey).isPresent(), "Recipe missing: clarity_tea");
        ItemStack teaStack = new ItemStack(Feast.CLARITY_TEA.get(), 2);
        p.setItemInHand(InteractionHand.MAIN_HAND, teaStack);
        teaStack.finishUsingItem(level, p);
        h.assertTrue(Rules.hasClarity(DivinityData.flags(p)), "Clarity not unlocked");
        h.assertTrue(AntiScareServer.isActive(p), "AntiScare should be active after drinking Clarity Tea");
        p.setShiftKeyDown(false);
        h.assertTrue(Feast.CLARITY_TEA.get().use(level, p, InteractionHand.MAIN_HAND).getResult() == InteractionResult.FAIL,
            "Clarity Tea anti-misuse failed");

        // 2. From The Fog ftf.crash scoreboard defusal
        var sb = level.getScoreboard();
        var obj = sb.getObjective("ftf.crash");
        if (obj == null) {
            obj = sb.addObjective(
                "ftf.crash",
                net.minecraft.world.scores.criteria.ObjectiveCriteria.DUMMY,
                net.minecraft.network.chat.Component.literal("ftf.crash"),
                net.minecraft.world.scores.criteria.ObjectiveCriteria.RenderType.INTEGER
            );
        }
        sb.getOrCreatePlayerScore(p.getScoreboardName(), obj).setScore(2);
        AntiScareServer.tickPlayer(p, 10L);
        h.assertTrue(sb.getOrCreatePlayerScore(p.getScoreboardName(), obj).getScore() == 0, "ftf.crash was not defused");

        // 3. Vision debuffs cleared (Blindness / Darkness / Nausea)
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200));
        p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200));
        p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200));
        AntiScareServer.tickPlayer(p, 20L);
        h.assertTrue(!p.hasEffect(MobEffects.BLINDNESS), "Blindness not cleared");
        h.assertTrue(!p.hasEffect(MobEffects.DARKNESS), "Darkness not cleared");
        h.assertTrue(!p.hasEffect(MobEffects.CONFUSION), "Nausea not cleared");

        // 4. Ambush repel respects Repel (R) toggle while Clarity (K) stays active
        Zombie ambush = EntityType.ZOMBIE.create(level);
        Villager friend = EntityType.VILLAGER.create(level);
        h.assertTrue(ambush != null && friend != null, "Ambush/villager spawn failed");
        ambush.setPos(p.getX() + 1.5, p.getY(), p.getZ());
        ambush.tickCount = 1;
        ambush.setDeltaMovement(Vec3.ZERO);
        friend.setPos(p.getX() - 1.5, p.getY(), p.getZ());
        level.addFreshEntity(ambush);
        level.addFreshEntity(friend);
        double friendStartDist = friend.distanceTo(p);

        DivinityData.setRepelEnabled(p, false);
        AntiScareServer.tickPlayer(p, 21L);
        h.assertTrue(ambush.distanceTo(p) < 2.5,
            "Ambush zombie was still repelled with Repel OFF: dist=" + ambush.distanceTo(p));
        DivinityData.setRepelEnabled(p, true);

        AntiScareServer.tickPlayer(p, 22L);
        h.assertTrue(ambush.distanceTo(p) > 4.5 || ambush.getDeltaMovement().lengthSqr() > 0.1,
            "Ambush zombie was not repelled: dist=" + ambush.distanceTo(p));
        h.assertTrue(Math.abs(friend.distanceTo(p) - friendStartDist) < 0.5,
            "Friendly villager was wrongly repelled!");

        // 5. Toggle OFF stops defusal
        DivinityData.setAntiScareEnabled(p, false);
        h.assertTrue(!AntiScareServer.isActive(p), "AntiScare should be inactive when toggled off");
        sb.getOrCreatePlayerScore(p.getScoreboardName(), obj).setScore(2);
        AntiScareServer.tickPlayer(p, 24L);
        h.assertTrue(sb.getOrCreatePlayerScore(p.getScoreboardName(), obj).getScore() == 2,
            "Disabled AntiScare should not modify ftf.crash");

        // 6. Legacy v0.2.0 Origin Feast save (powers=31) upgrades cleanly to include CLARITY
        DivinityData.reset(p);
        DivinityData.setFlags(p, 31);
        DivinityData.upgradeLegacyFlags(p);
        h.assertTrue(Rules.hasClarity(DivinityData.flags(p)), "Legacy Origin Feast did not inherit CLARITY");
        h.assertTrue(Rules.unlockedBaseCount(DivinityData.flags(p)) == 5, "Legacy base count mismatch");

        sb.resetPlayerScore(p.getScoreboardName(), obj);
        ambush.discard();
        friend.discard();
        DivinityData.reset(p);
        h.succeed();
    }

    @GameTest(template = "test")
    public static void testInfinityShieldAndInterdiction(GameTestHelper h) {
        var level = h.getLevel();
        var p = newTestPlayer(h, "ShieldRepelTest");
        var origin = h.absolutePos(new BlockPos(2, 2, 2));
        p.absMoveTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5, 0f, 0f);

        // 1. Recipe exists & shield is unbreakable
        var shieldKey = ResourceLocation.fromNamespaceAndPath(Feast.ID, "infinity_shield");
        h.assertTrue(level.getRecipeManager().byKey(shieldKey).isPresent(), "Recipe missing: infinity_shield");
        ItemStack shieldStack = new ItemStack(Feast.INFINITY_SHIELD.get());
        h.assertTrue(!shieldStack.isDamageableItem(), "Infinity Shield must be unbreakable");
        shieldStack.setDamageValue(99);
        h.assertTrue(shieldStack.getDamageValue() == 0, "Infinity Shield accepted damage value");

        // 2. Offhand Infinity Shield + Origin Feast boosts shield capacity by +25% (1250)
        new ItemStack(Feast.ORIGIN_FEAST.get()).finishUsingItem(level, p);
        p.setItemInHand(InteractionHand.OFF_HAND, shieldStack);
        var gear = InfinityGear.bonus(p);
        h.assertTrue(gear.hasShield(), "GearBonus did not detect Infinity Shield");
        h.assertTrue(Math.abs(Rules.capacity(Rules.ALL, 200f, Rules.RuleParams.DEFAULT, gear) - 1250f) < 0.01f,
            "Origin + Shield capacity mismatch");
        h.assertTrue(InterdictionField.hasCarrier(p) && InterdictionField.isActive(p), "Interdiction field should be active");

        // 3. Interdiction repel pushes hostile mob outward, leaves villager untouched, reflects hostile arrow
        Zombie mob = EntityType.ZOMBIE.create(level);
        Villager friend = EntityType.VILLAGER.create(level);
        Arrow arrow = EntityType.ARROW.create(level);
        h.assertTrue(mob != null && friend != null && arrow != null, "Spawn failed");
        mob.setPos(p.getX() + 4.5, p.getY(), p.getZ());
        mob.tickCount = 50;
        mob.setDeltaMovement(Vec3.ZERO);
        friend.setPos(p.getX() - 2.0, p.getY(), p.getZ());
        friend.setDeltaMovement(Vec3.ZERO);
        arrow.setOwner(mob);
        arrow.setPos(p.getX() + 2.0, p.getY() + 1.0, p.getZ());
        arrow.setDeltaMovement(new Vec3(-0.8, 0.0, 0.0));
        level.addFreshEntity(mob);
        level.addFreshEntity(friend);
        level.addFreshEntity(arrow);

        InterdictionField.tickPlayer(p, 10L);
        h.assertTrue(mob.getDeltaMovement().x > 0.05, "Hostile mob was not pushed outward: " + mob.getDeltaMovement());
        h.assertTrue(friend.getDeltaMovement().lengthSqr() < 1.0E-4, "Friendly villager was wrongly pushed!");
        h.assertTrue(arrow.getOwner() == p && arrow.getDeltaMovement().x > 0.5,
            "Hostile arrow was not reflected toward attacker: owner=" + arrow.getOwner() + " vel=" + arrow.getDeltaMovement());

        // 4. Toggle OFF stops repel
        DivinityData.setRepelEnabled(p, false);
        h.assertTrue(!InterdictionField.isActive(p), "Interdiction field should be inactive when toggled off");
        mob.setDeltaMovement(Vec3.ZERO);
        InterdictionField.tickPlayer(p, 11L);
        h.assertTrue(mob.getDeltaMovement().lengthSqr() < 1.0E-4, "Disabled repel still pushed mob");
        DivinityData.setRepelEnabled(p, true);

        // 5. Shockwave hurts/pushes hostile mob, ignores villager, leeches shield
        DivinityData.setShield(p, 200f);
        DivinityData.setShieldShockwaveReady(p.getUUID(), 0L);
        mob.setPos(p.getX() + 2.5, p.getY(), p.getZ());
        mob.setHealth(mob.getMaxHealth());
        InterdictionField.triggerShieldShockwave(p, p.damageSources().mobAttack(mob), 100L);
        h.assertTrue(!mob.isAlive() || mob.getHealth() < mob.getMaxHealth(), "Shockwave did not damage hostile mob");
        h.assertTrue(Math.abs(friend.getHealth() - friend.getMaxHealth()) < 0.01f, "Shockwave harmed friendly villager!");
        h.assertTrue(DivinityData.shield(p) > 200f, "Shockwave did not leech shield");

        // 6. Blocking with Infinity Shield (after 5-tick windup) cancels 360° LivingAttackEvent & clears cooldown
        p.startUsingItem(InteractionHand.OFF_HAND);
        p.advanceUsing(6);
        h.assertTrue(InterdictionField.isBlockingWithInfinityShield(p), "Infinity Shield did not enter blocking state");
        p.getCooldowns().addCooldown(Feast.INFINITY_SHIELD.get(), 100);
        var attack = new LivingAttackEvent(p, p.damageSources().generic(), 999f);
        FeastEvents.onAttack(attack);
        h.assertTrue(attack.isCanceled(), "Blocking with Infinity Shield did not cancel attack");
        h.assertTrue(!p.getCooldowns().isOnCooldown(Feast.INFINITY_SHIELD.get()), "Shield cooldown not cleared");
        p.stopUsingItem();

        mob.discard();
        friend.discard();
        arrow.discard();
        DivinityData.reset(p);
        h.succeed();
    }

    private static final class LockedBossZombie extends Zombie {
        boolean lockSetHealth;
        boolean dieCalled;
        int dieCount;

        LockedBossZombie(net.minecraft.server.level.ServerLevel level) {
            super(EntityType.ZOMBIE, level);
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            return super.hurt(source, Math.min(amount, 5.0f));
        }

        @Override
        public void setHealth(float hp) {
            if (lockSetHealth) {
                float current = getHealth();
                float clamped = Math.max(hp, current - 5.0f);
                super.setHealth(clamped);
                return;
            }
            super.setHealth(hp);
        }

        @Override
        public void die(DamageSource source) {
            dieCalled = true;
            dieCount++;
            super.die(source);
        }
    }

    @GameTest(template = "test")
    public static void testCapPierceAndSanity(GameTestHelper h) {
        var level = h.getLevel();
        var p = newTestPlayer(h, "CapPierceTest");
        var otherPlayer = newTestPlayer(h, "TeammateTest");
        var origin = h.absolutePos(new BlockPos(2, 2, 2));
        p.absMoveTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5, 0f, 0f);
        otherPlayer.absMoveTo(origin.getX() + 2.5, origin.getY(), origin.getZ() + 0.5, 0f, 0f);

        String prevMode = FeastConfig.capPierceMode();
        LockedBossZombie boss1 = new LockedBossZombie(level);
        LockedBossZombie boss2 = new LockedBossZombie(level);
        LockedBossZombie boss3 = new LockedBossZombie(level);
        LockedBossZombie boss4 = new LockedBossZombie(level);
        Villager friend = EntityType.VILLAGER.create(level);
        h.assertTrue(friend != null, "Villager spawn failed");
        try {
            // Eat Origin Feast -> unlocks CapPierce (default ON) & Clarity Shield
            new ItemStack(Feast.ORIGIN_FEAST.get()).finishUsingItem(level, p);
            h.assertTrue(CapPierce.hasAccess(p) && CapPierce.isActive(p), "Origin Feast should enable CapPierce");

            // 1. CAP_BYPASS pierces hurt() 5f cap and triggers die() when HP hits 0
            FeastConfig.setCapPierceMode("CAP_BYPASS", false);
            boss1.setPos(p.getX() + 2.0, p.getY(), p.getZ());
            level.addFreshEntity(boss1);
            boss1.setHealth(20.0f);
            boss1.lockSetHealth = false;
            CapPierce.applyPiercingDamage(p, boss1, p.damageSources().playerAttack(p), 25.0f);
            h.assertTrue(boss1.getHealth() <= 0.0f, "CAP_BYPASS failed to pierce hurt() cap: hp=" + boss1.getHealth());
            h.assertTrue(boss1.dieCalled && boss1.dieCount == 1, "CAP_BYPASS did not invoke die() exactly once: count=" + boss1.dieCount);

            // 2. Locked setHealth stops CAP_BYPASS, but DEEP_OVERRIDE pierces via DATA_HEALTH_ID and invokes die()
            boss2.setPos(p.getX() + 3.0, p.getY(), p.getZ());
            level.addFreshEntity(boss2);
            boss2.setHealth(20.0f);
            boss2.lockSetHealth = true;
            FeastConfig.setCapPierceMode("CAP_BYPASS", false);
            CapPierce.applyPiercingDamage(p, boss2, p.damageSources().playerAttack(p), 25.0f);
            h.assertTrue(boss2.getHealth() > 0.0f, "CAP_BYPASS unexpectedly bypassed setHealth lock: hp=" + boss2.getHealth());

            boss2.setHealth(20.0f);
            FeastConfig.setCapPierceMode("DEEP_OVERRIDE", false);
            CapPierce.applyPiercingDamage(p, boss2, p.damageSources().playerAttack(p), 25.0f);
            h.assertTrue(boss2.getHealth() <= 0.0f, "DEEP_OVERRIDE failed to bypass setHealth lock: hp=" + boss2.getHealth());
            h.assertTrue(boss2.dieCalled && boss2.dieCount == 1, "DEEP_OVERRIDE did not invoke die() exactly once: count=" + boss2.dieCount);

            // 3. Regular melee attack path: AttackEntityEvent + hurt() cap + flushPending()
            FeastConfig.setCapPierceMode("CAP_BYPASS", false);
            boss3.setPos(p.getX() + 1.5, p.getY(), p.getZ() + 1.5);
            level.addFreshEntity(boss3);
            var atkAttr = p.getAttribute(Attributes.ATTACK_DAMAGE);
            h.assertTrue(atkAttr != null, "Missing ATTACK_DAMAGE attr");
            UUID testAtkId = UUID.fromString("11111111-2222-3333-4444-555555555555");
            atkAttr.removeModifier(testAtkId);
            atkAttr.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                testAtkId, "Test Pierce Boost", 150.0, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION
            ));
            try {
                float startHp = boss3.getHealth();
                CapPierce.onAttackEntity(p, boss3);
                boss3.invulnerableTime = 0;
                boss3.hurt(p.damageSources().playerAttack(p), 5.0f);
                CapPierce.flushPending();
                h.assertTrue(boss3.getHealth() <= 0.0f && boss3.dieCalled,
                    "flushPending melee pierce failed: start=" + startHp + " end=" + boss3.getHealth() + " die=" + boss3.dieCalled);
            } finally {
                atkAttr.removeModifier(testAtkId);
            }

            // 4. Friendly protection: Villager and Player must NEVER be eligible
            friend.setPos(p.getX() - 2.0, p.getY(), p.getZ());
            level.addFreshEntity(friend);
            h.assertTrue(!CapPierce.isEligibleTarget(p, friend), "Villager must not be eligible for CapPierce");
            h.assertTrue(!CapPierce.isEligibleTarget(p, otherPlayer), "Player must not be eligible for CapPierce");
            otherPlayer.setHealth(otherPlayer.getMaxHealth());
            CapPierce.onLivingAttack(new LivingAttackEvent(otherPlayer, p.damageSources().playerAttack(p), 50.0f));
            CapPierce.flushPending();
            h.assertTrue(Math.abs(otherPlayer.getHealth() - otherPlayer.getMaxHealth()) < 0.01f, "CapPierce hurt teammate player!");

            // 5. Toggle OFF stops piercing (only 5f cap applies)
            DivinityData.setPierceEnabled(p, false);
            h.assertTrue(!CapPierce.isActive(p), "CapPierce should be inactive when toggled off");
            boss4.setPos(p.getX() - 1.5, p.getY(), p.getZ() + 1.5);
            level.addFreshEntity(boss4);
            boss4.setHealth(20.0f);
            boss4.lockSetHealth = false;
            float beforeDisabled = boss4.getHealth();
            CapPierce.onLivingAttack(new LivingAttackEvent(boss4, p.damageSources().playerAttack(p), 25.0f));
            boss4.invulnerableTime = 0;
            boss4.hurt(p.damageSources().playerAttack(p), 25.0f);
            CapPierce.flushPending();
            float dealtDisabled = beforeDisabled - boss4.getHealth();
            h.assertTrue(dealtDisabled <= 5.01f && boss4.isAlive(), "Disabled CapPierce still pierced damage: dealt=" + dealtDisabled);

            // 6. SanityCompat executes safely without sanitydim installed
            h.assertTrue(!SanityCompat.restoreFullSanity(p), "SanityCompat should safely return false when sanitydim absent");
            AntiScareServer.tickPlayer(p, 10L);

            // 7. Re-enable pierce: canceled LivingAttackEvent is respected, multi-attacker & mixed melee+projectile accumulate cleanly
            DivinityData.setPierceEnabled(p, true);
            LockedBossZombie boss5 = new LockedBossZombie(level);
            boss5.setPos(p.getX() + 1.5, p.getY(), p.getZ() - 1.5);
            level.addFreshEntity(boss5);
            try {
                boss5.setHealth(20.0f);
                var canceled = new LivingAttackEvent(boss5, p.damageSources().playerAttack(p), 50.0f);
                canceled.setCanceled(true);
                FeastEvents.onLivingAttackForPierce(canceled);
                CapPierce.flushPending();
                h.assertTrue(Math.abs(boss5.getHealth() - 20.0f) < 0.01f, "Canceled LivingAttackEvent must not pierce!");

                // Same-tick mixed hit: projectile 8f + melee (boosted) + projectile 8f + second player 8f
                new ItemStack(Feast.ORIGIN_FEAST.get()).finishUsingItem(level, otherPlayer);
                boss5.setHealth(40.0f);
                boss5.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40.0);
                boss5.setHealth(40.0f);
                var arrow = EntityType.ARROW.create(level);
                h.assertTrue(arrow != null, "Arrow create failed");
                arrow.setOwner(p);
                var projSrc = p.damageSources().arrow(arrow, p);
                var p2Src = otherPlayer.damageSources().playerAttack(otherPlayer);
                CapPierce.onLivingAttack(new LivingAttackEvent(boss5, projSrc, 8.0f));
                CapPierce.onLivingAttack(new LivingAttackEvent(boss5, p.damageSources().playerAttack(p), 10.0f));
                CapPierce.onLivingAttack(new LivingAttackEvent(boss5, projSrc, 8.0f));
                CapPierce.onLivingAttack(new LivingAttackEvent(boss5, p2Src, 15.0f));
                CapPierce.flushPending();
                h.assertTrue(boss5.getHealth() <= 0.0f && boss5.dieCalled,
                    "Mixed multi-attacker/projectile pierce dropped damage: hp=" + boss5.getHealth());
                arrow.discard();
            } finally {
                boss5.discard();
            }

            h.succeed();
        } finally {
            FeastConfig.setCapPierceMode(prevMode, false);
            CapPierce.clearPending();
            boss1.discard();
            boss2.discard();
            boss3.discard();
            boss4.discard();
            friend.discard();
            DivinityData.reset(p);
            DivinityData.reset(otherPlayer);
        }
    }

    @GameTest(template = "test")
    public static void testDivineMobilityStackHpAndAbsorption(GameTestHelper h) {
        var level = h.getLevel();
        var p = newTestPlayer(h, "DivineMobilityTest");
        var origin = h.absolutePos(new BlockPos(2, 2, 2));
        p.absMoveTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5, 0f, 0f);
        try {
            // 1. Eating 3 World Fruits stacks permanent max HP: 20 -> 60 -> 100 -> 140 & grants Absorption IV (16 hearts)
            p.setShiftKeyDown(false);
            ItemStack fruitStack = new ItemStack(Feast.WORLD_FRUIT.get(), 4);
            p.setItemInHand(InteractionHand.MAIN_HAND, fruitStack);
            fruitStack.finishUsingItem(level, p);
            h.assertTrue(Math.abs(p.getMaxHealth() - 60f) < 0.01f, "1st World Fruit HP mismatch: " + p.getMaxHealth());
            fruitStack.finishUsingItem(level, p);
            h.assertTrue(Math.abs(p.getMaxHealth() - 100f) < 0.01f, "2nd World Fruit HP mismatch: " + p.getMaxHealth());
            fruitStack.finishUsingItem(level, p);
            h.assertTrue(Math.abs(p.getMaxHealth() - 140f) < 0.01f, "3rd World Fruit HP mismatch: " + p.getMaxHealth());

            var maxHpAttr = p.getAttribute(Attributes.MAX_HEALTH);
            h.assertTrue(maxHpAttr != null && !hasPermanentModifier(maxHpAttr, DivinityData.HP_MODIFIER_ID), "Stacked HP modifier must stay transient");
            var baseAbs = p.getEffect(MobEffects.ABSORPTION);
            h.assertTrue(baseAbs != null && baseAbs.getAmplifier() == 3 && Math.abs(p.getAbsorptionAmount() - 16.0f) < 0.01f,
                "World Fruit did not grant Enchanted Golden Apple Absorption IV: " + p.getAbsorptionAmount());

            // 2. Eating Origin Feast stacks +180 on top of existing +120 -> 320 max HP, enables flight & buffs & Absorption V (20f)
            ItemStack originStack = new ItemStack(Feast.ORIGIN_FEAST.get(), 2);
            p.setItemInHand(InteractionHand.MAIN_HAND, originStack);
            originStack.finishUsingItem(level, p);
            h.assertTrue(Math.abs(p.getMaxHealth() - 320f) < 0.01f, "Origin Feast lost stacked World Fruit HP: " + p.getMaxHealth());
            h.assertTrue(p.getAbilities().mayfly, "Origin Feast did not enable flight");
            h.assertTrue(p.hasEffect(MobEffects.NIGHT_VISION), "Origin Feast did not grant Night Vision");
            var spd = p.getEffect(MobEffects.MOVEMENT_SPEED);
            h.assertTrue(spd != null && spd.getAmplifier() == 1, "Origin Feast did not grant Speed II");
            var jmp = p.getEffect(MobEffects.JUMP);
            h.assertTrue(jmp != null && jmp.getAmplifier() == 1, "Origin Feast did not grant Jump Boost II");
            var stepAttr = p.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());
            h.assertTrue(stepAttr != null && stepAttr.getValue() >= 0.59, "Origin Feast did not grant step height bonus");
            var divAbs = p.getEffect(MobEffects.ABSORPTION);
            h.assertTrue(divAbs != null && divAbs.getAmplifier() == 4 && Math.abs(p.getAbsorptionAmount() - 20.0f) < 0.01f,
                "Origin Feast did not grant Absorption V (20f): " + p.getAbsorptionAmount());

            // Fall damage is canceled for Origin Feast
            var fallEvent = new LivingAttackEvent(p, p.damageSources().fall(), 50.0f);
            FeastEvents.onAttack(fallEvent);
            h.assertTrue(fallEvent.isCanceled(), "Origin Feast did not cancel fall damage");

            // 3. Flight toggle off disables survival flight, does not revoke creative flight
            DivinityData.setFlightEnabled(p, false);
            DivinityData.syncDivineFlight(p, DivinityData.flags(p));
            h.assertTrue(!p.getAbilities().mayfly, "Flight toggle off did not disable survival mayfly");
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            p.getAbilities().mayfly = true;
            DivinityData.syncDivineFlight(p, DivinityData.flags(p));
            h.assertTrue(p.getAbilities().mayfly, "Flight sync wrongly revoked creative mayfly");
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            DivinityData.setFlightEnabled(p, true);
            DivinityData.syncDivineFlight(p, DivinityData.flags(p));
            h.assertTrue(p.getAbilities().mayfly, "Flight toggle on did not restore mayfly");

            // 4. Out-of-combat absorption auto-refreshes to 20f and never downgrades stronger external absorption
            p.setAbsorptionAmount(2.0f);
            DivinityData.setLastHit(p, level.getGameTime() - 200L);
            FeastEvents.applyVanillaAbsorption(p, true);
            h.assertTrue(Math.abs(p.getAbsorptionAmount() - 20.0f) < 0.01f, "Absorption did not refresh to 20f: " + p.getAbsorptionAmount());

            p.removeEffect(MobEffects.ABSORPTION);
            p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 6));
            FeastEvents.applyVanillaAbsorption(p, true);
            var stronger = p.getEffect(MobEffects.ABSORPTION);
            h.assertTrue(stronger != null && stronger.getAmplifier() == 6, "applyVanillaAbsorption downgraded stronger external absorption");

            // 5. Reset cleans up extraHp, maxHp, flight, and step height modifier
            DivinityData.reset(p);
            h.assertTrue(DivinityData.extraHp(p) == 0f && Math.abs(p.getMaxHealth() - 20f) < 0.01f, "Reset did not clear stacked HP");
            h.assertTrue(!p.getAbilities().mayfly, "Reset did not revoke divine flight");
            h.assertTrue(stepAttr.getValue() < 0.01, "Reset did not clear divine step height");
            h.succeed();
        } finally {
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            DivinityData.reset(p);
        }
    }

    @GameTest(template = "test")
    public static void testBuiltInInfinitySet(GameTestHelper h) {
        var level = h.getLevel();
        var p = newTestPlayer(h, "BuiltInInfinityTest");
        var origin = h.absolutePos(new BlockPos(2, 2, 2));
        p.absMoveTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5, 0f, 0f);
        p.yHeadRot = 0f;

        Zombie target = EntityType.ZOMBIE.create(level);
        Zombie bystander = EntityType.ZOMBIE.create(level);
        Zombie shooter = EntityType.ZOMBIE.create(level);
        Villager friend = EntityType.VILLAGER.create(level);
        Arrow arrow = EntityType.ARROW.create(level);
        h.assertTrue(target != null && bystander != null && shooter != null && friend != null && arrow != null, "Spawn failed");
        try {
            // 1. All 5 built-in items exist, recipes exist, and items are unbreakable
            for (String id : new String[]{"infinity_sword", "infinity_helmet", "infinity_chestplate", "infinity_leggings", "infinity_boots"}) {
                var key = ResourceLocation.fromNamespaceAndPath(Feast.ID, id);
                h.assertTrue(level.getRecipeManager().byKey(key).isPresent(), "Recipe missing: " + id);
                Item item = ForgeRegistries.ITEMS.getValue(key);
                h.assertTrue(item != null && item != Items.AIR, "Built-in item missing: " + id);
                ItemStack stack = new ItemStack(item);
                h.assertTrue(!stack.isDamageableItem(), id + " must be unbreakable");
                stack.setDamageValue(99);
                h.assertTrue(stack.getDamageValue() == 0, id + " accepted damage value");
            }

            // 2. Equip full built-in 4/4 armor WITHOUT Origin Feast -> full resonance, flight, buffs, hazard immunity, repel
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Feast.INFINITY_HELMET.get()));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Feast.INFINITY_CHESTPLATE.get()));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Feast.INFINITY_LEGGINGS.get()));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Feast.INFINITY_BOOTS.get()));
            ItemStack swordStack = new ItemStack(Feast.INFINITY_SWORD.get());
            p.setItemInHand(InteractionHand.MAIN_HAND, swordStack);

            var gear = InfinityGear.bonus(p);
            h.assertTrue(gear.fullSet() && gear.armorPieces() == 4, "Built-in 4/4 armor not detected");
            h.assertTrue(InterdictionField.hasCarrier(p) && InterdictionField.isActive(p), "Chestplate should enable Interdiction field");
            h.assertTrue(CapPierce.hasAccess(p) && CapPierce.isActive(p), "Built-in sword should enable CapPierce");

            p.fallDistance = 30f;
            InfinityGear.tickArmor(p, gear, 20L);
            DivinityData.syncDivineFlight(p, 0);
            h.assertTrue(p.getAbilities().mayfly, "Built-in 4/4 armor did not enable flight without Origin Feast");
            h.assertTrue(p.hasEffect(MobEffects.NIGHT_VISION), "Built-in helmet did not grant Night Vision");
            var jmp = p.getEffect(MobEffects.JUMP);
            h.assertTrue(jmp != null && jmp.getAmplifier() >= 1, "Built-in 4/4 armor did not grant Jump Boost II");
            h.assertTrue(p.fallDistance == 0f, "Built-in boots did not clear fallDistance");
            var kbAttr = p.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
            var stepAttr = p.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());
            h.assertTrue(kbAttr != null && kbAttr.getValue() >= 1.0, "Built-in boots missing KB res");
            h.assertTrue(stepAttr != null && stepAttr.getValue() >= 0.59, "Built-in boots missing step height");

            // Environmental fire & fall damage canceled
            var fireHit = new LivingAttackEvent(p, p.damageSources().onFire(), 10f);
            FeastEvents.onAttack(fireHit);
            h.assertTrue(fireHit.isCanceled(), "Built-in 4/4 did not block fire damage");
            var fallHit = new LivingAttackEvent(p, p.damageSources().fall(), 50f);
            FeastEvents.onAttack(fallHit);
            h.assertTrue(fallHit.isCanceled(), "Built-in boots did not block fall damage");

            // 3. Built-in sword sweep & Judgment beam & friendly villager protection
            target.setPos(p.getX(), p.getY(), p.getZ() + 2.5);
            bystander.setPos(p.getX() + 2.0, p.getY(), p.getZ() + 2.5);
            shooter.setPos(p.getX(), p.getY(), p.getZ() + 7.0);
            friend.setPos(p.getX() - 2.0, p.getY(), p.getZ() + 2.5);
            arrow.setOwner(shooter);
            arrow.setPos(p.getX(), p.getY() + 1.2, p.getZ() + 4.0);
            arrow.setDeltaMovement(Vec3.ZERO);
            level.addFreshEntity(target);
            level.addFreshEntity(bystander);
            level.addFreshEntity(shooter);
            level.addFreshEntity(friend);
            level.addFreshEntity(arrow);

            InfinityGear.onSwordAttack(p, target);
            h.assertTrue(!bystander.isAlive() || bystander.getHealth() < bystander.getMaxHealth(), "Built-in sword sweep failed");
            h.assertTrue(Math.abs(friend.getHealth() - friend.getMaxHealth()) < 0.01f, "Built-in sword sweep harmed villager!");

            Zombie behind = EntityType.ZOMBIE.create(level);
            h.assertTrue(behind != null, "Behind zombie spawn failed");
            behind.setPos(p.getX(), p.getY(), p.getZ() - 12.0);
            level.addFreshEntity(behind);
            try {
                DivinityData.setSwordAbilityReady(p, 0L);
                h.assertTrue(InfinityGear.onSwordRightClick(p, InteractionHand.MAIN_HAND, swordStack), "Built-in sword 360 AoE failed");
                h.assertTrue(!behind.isAlive() || behind.getHealth() <= 0f, "360 AoE did not slay zombie behind player: hp=" + behind.getHealth());
                h.assertTrue(arrow.isRemoved(), "Built-in sword 360 AoE did not clear hostile arrow");
                h.assertTrue(Math.abs(friend.getHealth() - friend.getMaxHealth()) < 0.01f, "Built-in sword 360 AoE harmed villager!");
            } finally {
                behind.discard();
            }

            // 4. Unequipping full built-in armor revokes flight and clears transient modifiers
            p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            p.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
            p.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
            InfinityGear.applyArmorAttributes(p, InfinityGear.bonus(p));
            DivinityData.syncDivineFlight(p, 0);
            h.assertTrue(!p.getAbilities().mayfly, "Unequipping built-in armor did not revoke survival flight");
            h.assertTrue(kbAttr.getValue() < 0.01 && stepAttr.getValue() < 0.01, "Built-in armor modifiers leaked after unequip");
            h.succeed();
        } finally {
            target.discard();
            bystander.discard();
            shooter.discard();
            friend.discard();
            arrow.discard();
            DivinityData.reset(p);
        }
    }
}
