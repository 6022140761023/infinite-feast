package local.feast;

import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class FeastNetwork {
    private static final String PROTOCOL = "6";
    private static final java.util.Map<java.util.UUID, SyncDivinityPacket> LAST = new java.util.concurrent.ConcurrentHashMap<>();

    static void forget(java.util.UUID id) {
        LAST.remove(id);
    }

    static boolean shouldSend(SyncDivinityPacket previous, SyncDivinityPacket next) {
        return next.eventType() != ClientDivinityState.EVENT_SILENT || !next.equals(previous);
    }

    // Handles the last armor piece being removed and live policy changes for players without powers.
    static void checkIdle(ServerPlayer player) {
        var last = LAST.get(player.getUUID());
        if (last == null || last.gearPieces() != 0 || last.flags() != 0
            || last.master() != FeastConfig.enableAntiScare()
            || last.freeAccess() != FeastConfig.antiScareWorksWithoutDish()
            || last.hasRepelCarrier() != InterdictionField.hasCarrier(player)
            || last.repelMaster() != FeastConfig.enableInterdictionField()
            || last.repelFreeAccess() != FeastConfig.repelWorksWithoutCarrier()
            || last.hasPierceAccess() != CapPierce.hasAccess(player)
            || last.pierceMaster() != FeastConfig.enableCapPierce()) {
            sync(player, ClientDivinityState.EVENT_SILENT);
        }
    }
    private static SimpleChannel CHANNEL;
    private static boolean registered;

    private FeastNetwork() {}

    public static synchronized void register() {
        if (registered) return;
        registered = true;
        CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(Feast.ID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals
        );
        CHANNEL.registerMessage(
            0,
            SyncDivinityPacket.class,
            SyncDivinityPacket::encode,
            SyncDivinityPacket::decode,
            SyncDivinityPacket::handle,
            Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
        CHANNEL.registerMessage(
            1,
            ToggleAntiScarePacket.class,
            ToggleAntiScarePacket::encode,
            ToggleAntiScarePacket::decode,
            ToggleAntiScarePacket::handle,
            Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );
        CHANNEL.registerMessage(
            2,
            ToggleRepelPacket.class,
            ToggleRepelPacket::encode,
            ToggleRepelPacket::decode,
            ToggleRepelPacket::handle,
            Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );
        CHANNEL.registerMessage(
            3,
            TogglePiercePacket.class,
            TogglePiercePacket::encode,
            TogglePiercePacket::decode,
            TogglePiercePacket::handle,
            Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );
    }

    public static void sync(ServerPlayer player, byte eventType) {
        if (CHANNEL == null || player == null || player instanceof FakePlayer) return;
        if (player.connection == null || player.connection.connection == null
            || player.connection.connection.channel() == null || !player.connection.connection.isConnected()) {
            return;
        }
        int f = DivinityData.flags(player);
        long now = player.serverLevel().getGameTime();
        Rules.RuleParams params = FeastConfig.toParams();
        Rules.GearBonus gear = InfinityGear.bonus(player);
        float max = player.getMaxHealth();
        float cap = Rules.capacity(f, max, params, gear);
        float shield = cap > 0f ? Math.min(DivinityData.shield(player), cap) : 0f;
        int reviveCd = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, DivinityData.ready(player) - now));
        int graceLeft = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, DivinityData.grace(player) - now));
        boolean divineRevive = Rules.has(f, Rules.DIVINE);
        boolean antiScareOn = DivinityData.antiScareEnabled(player);
        boolean repelOn = DivinityData.repelEnabled(player);
        boolean hasRepel = InterdictionField.hasCarrier(player);
        boolean pierceOn = DivinityData.pierceEnabled(player);
        boolean hasPierce = CapPierce.hasAccess(player);
        SyncDivinityPacket packet = new SyncDivinityPacket(
            f, shield, cap, reviveCd, graceLeft, gear.armorPieces(), eventType, divineRevive, antiScareOn,
            FeastConfig.enableAntiScare(), FeastConfig.antiScareWorksWithoutDish(),
            repelOn, hasRepel, FeastConfig.enableInterdictionField(), FeastConfig.repelWorksWithoutCarrier(),
            pierceOn, hasPierce, FeastConfig.enableCapPierce()
        );
        if (!shouldSend(LAST.get(player.getUUID()), packet)) return;
        LAST.put(player.getUUID(), packet);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendAntiScareToggle(boolean enabled) {
        if (CHANNEL == null) return;
        CHANNEL.sendToServer(new ToggleAntiScarePacket(enabled));
    }

    public static void sendRepelToggle(boolean enabled) {
        if (CHANNEL == null) return;
        CHANNEL.sendToServer(new ToggleRepelPacket(enabled));
    }

    public static void sendPierceToggle(boolean enabled) {
        if (CHANNEL == null) return;
        CHANNEL.sendToServer(new TogglePiercePacket(enabled));
    }

    public record SyncDivinityPacket(
        int flags,
        float shield,
        float capacity,
        int reviveCdTicks,
        int graceTicks,
        int gearPieces,
        byte eventType,
        boolean divineRevive,
        boolean antiScareEnabled,
        boolean master,
        boolean freeAccess,
        boolean repelEnabled,
        boolean hasRepelCarrier,
        boolean repelMaster,
        boolean repelFreeAccess,
        boolean pierceEnabled,
        boolean hasPierceAccess,
        boolean pierceMaster
    ) {
        public static void encode(SyncDivinityPacket msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.flags);
            buf.writeFloat(msg.shield);
            buf.writeFloat(msg.capacity);
            buf.writeVarInt(msg.reviveCdTicks);
            buf.writeVarInt(msg.graceTicks);
            buf.writeByte(msg.gearPieces);
            buf.writeByte(msg.eventType);
            buf.writeBoolean(msg.divineRevive);
            buf.writeBoolean(msg.antiScareEnabled);
            buf.writeBoolean(msg.master);
            buf.writeBoolean(msg.freeAccess);
            buf.writeBoolean(msg.repelEnabled);
            buf.writeBoolean(msg.hasRepelCarrier);
            buf.writeBoolean(msg.repelMaster);
            buf.writeBoolean(msg.repelFreeAccess);
            buf.writeBoolean(msg.pierceEnabled);
            buf.writeBoolean(msg.hasPierceAccess);
            buf.writeBoolean(msg.pierceMaster);
        }

        public static SyncDivinityPacket decode(FriendlyByteBuf buf) {
            return new SyncDivinityPacket(
                buf.readVarInt(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readByte(),
                buf.readByte(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean()
            );
        }

        public static void handle(SyncDivinityPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
            NetworkEvent.Context ctx = ctxSupplier.get();
            if (!ctx.getDirection().getReceptionSide().isClient()) {
                ctx.setPacketHandled(true);
                return;
            }
            ctx.enqueueWork(() -> {
                ClientDivinityState.update(
                    msg.flags,
                    msg.shield,
                    msg.capacity,
                    msg.reviveCdTicks,
                    msg.graceTicks,
                    msg.gearPieces,
                    msg.eventType,
                    msg.antiScareEnabled,
                    msg.master,
                    msg.freeAccess,
                    msg.repelEnabled,
                    msg.hasRepelCarrier,
                    msg.repelMaster,
                    msg.repelFreeAccess,
                    msg.pierceEnabled,
                    msg.hasPierceAccess,
                    msg.pierceMaster
                );
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FeastClient.onSyncEvent(msg));
            });
            ctx.setPacketHandled(true);
        }
    }

    public record ToggleAntiScarePacket(boolean enabled) {
        public static void encode(ToggleAntiScarePacket msg, FriendlyByteBuf buf) {
            buf.writeBoolean(msg.enabled);
        }

        public static ToggleAntiScarePacket decode(FriendlyByteBuf buf) {
            return new ToggleAntiScarePacket(buf.readBoolean());
        }

        public static void handle(ToggleAntiScarePacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
            NetworkEvent.Context ctx = ctxSupplier.get();
            if (!ctx.getDirection().getReceptionSide().isServer()) {
                ctx.setPacketHandled(true);
                return;
            }
            ctx.enqueueWork(() -> {
                ServerPlayer sender = ctx.getSender();
                if (sender == null || sender instanceof FakePlayer) return;
                if (AntiScareServer.canToggle(sender)) {
                    DivinityData.setAntiScareEnabled(sender, msg.enabled);
                    if (msg.enabled && AntiScareServer.isActive(sender)) {
                        SanityCompat.restoreFullSanity(sender);
                    }
                }
                sync(sender, ClientDivinityState.EVENT_ANTISCARE_TOGGLE);
            });
            ctx.setPacketHandled(true);
        }
    }

    public record ToggleRepelPacket(boolean enabled) {
        public static void encode(ToggleRepelPacket msg, FriendlyByteBuf buf) {
            buf.writeBoolean(msg.enabled);
        }

        public static ToggleRepelPacket decode(FriendlyByteBuf buf) {
            return new ToggleRepelPacket(buf.readBoolean());
        }

        public static void handle(ToggleRepelPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
            NetworkEvent.Context ctx = ctxSupplier.get();
            if (!ctx.getDirection().getReceptionSide().isServer()) {
                ctx.setPacketHandled(true);
                return;
            }
            ctx.enqueueWork(() -> {
                ServerPlayer sender = ctx.getSender();
                if (sender == null || sender instanceof FakePlayer) return;
                if (FeastConfig.enableInterdictionField() && InterdictionField.hasCarrier(sender)) {
                    DivinityData.setRepelEnabled(sender, msg.enabled);
                }
                sync(sender, ClientDivinityState.EVENT_REPEL_TOGGLE);
            });
            ctx.setPacketHandled(true);
        }
    }

    public record TogglePiercePacket(boolean enabled) {
        public static void encode(TogglePiercePacket msg, FriendlyByteBuf buf) {
            buf.writeBoolean(msg.enabled);
        }

        public static TogglePiercePacket decode(FriendlyByteBuf buf) {
            return new TogglePiercePacket(buf.readBoolean());
        }

        public static void handle(TogglePiercePacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
            NetworkEvent.Context ctx = ctxSupplier.get();
            if (!ctx.getDirection().getReceptionSide().isServer()) {
                ctx.setPacketHandled(true);
                return;
            }
            ctx.enqueueWork(() -> {
                ServerPlayer sender = ctx.getSender();
                if (sender == null || sender instanceof FakePlayer) return;
                if (FeastConfig.enableCapPierce() && CapPierce.hasAccess(sender)) {
                    DivinityData.setPierceEnabled(sender, msg.enabled);
                }
                sync(sender, ClientDivinityState.EVENT_PIERCE_TOGGLE);
            });
            ctx.setPacketHandled(true);
        }
    }
}
