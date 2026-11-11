package io.github.jes5199.luckyblockfight;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The two score slots, saved with the world, and a count of resets so players who were offline
 * during one can be cleared when they come back.
 */
public class FightData extends SavedData {
    public record Slot(UUID id, String name, int score) {
        static final Codec<Slot> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("id").forGetter(Slot::id),
                Codec.STRING.fieldOf("name").forGetter(Slot::name),
                Codec.INT.fieldOf("score").forGetter(Slot::score)
        ).apply(i, Slot::new));
    }

    private static final Codec<FightData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Slot.CODEC.listOf().fieldOf("slots").forGetter(data -> data.slots),
            Codec.INT.fieldOf("resets").forGetter(data -> data.resets)
    ).apply(i, FightData::new));

    private static final SavedDataType<FightData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(LuckyBlockFight.MODID, "fight"), FightData::new, CODEC);

    /** Kept under the persisted tag so it survives the player dying. */
    private static final String RESETS_SEEN = LuckyBlockFight.MODID + ":resets_seen";
    private static final int SLOT_COUNT = 2;

    private final List<Slot> slots;
    private int resets;

    public FightData() {
        this(List.of(), 0);
    }

    private FightData(List<Slot> slots, int resets) {
        this.slots = new ArrayList<>(slots);
        this.resets = resets;
    }

    public static FightData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public void onLogin(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        CompoundTag persisted = persisted(player);
        if (persisted.contains(RESETS_SEEN) && persisted.getIntOr(RESETS_SEEN, 0) < this.resets) {
            // The world was reset while this player was away.
            Arena.clearPlayer(player);
            Arena.teleportToSpawn(player);
        }
        markUpToDate(player);

        UUID id = player.getUUID();
        String name = player.getName().getString();
        int index = indexOf(id);
        if (index >= 0) {
            // Picks up a changed username.
            this.slots.set(index, new Slot(id, name, this.slots.get(index).score()));
        } else if (this.slots.size() < SLOT_COUNT) {
            this.slots.add(new Slot(id, name, 0));
        }
        setDirty();
        updateSigns(server);
    }

    /** Gives the other player a point, whatever the cause of death. */
    public void onDeath(MinecraftServer server, UUID victim) {
        int index = indexOf(victim);
        if (index < 0 || this.slots.size() < SLOT_COUNT) {
            return;
        }
        int other = 1 - index;
        Slot winner = this.slots.get(other);
        this.slots.set(other, new Slot(winner.id(), winner.name(), winner.score() + 1));
        setDirty();
        updateSigns(server);
    }

    /** Sets both scores to 0 and frees the sign of anyone who is offline. */
    public void reset(MinecraftServer server) {
        this.slots.removeIf(slot -> server.getPlayerList().getPlayer(slot.id()) == null);
        this.slots.replaceAll(slot -> new Slot(slot.id(), slot.name(), 0));
        this.resets++;
        setDirty();
    }

    public void markUpToDate(ServerPlayer player) {
        persisted(player).putInt(RESETS_SEEN, this.resets);
    }

    /** Updates the score signs, and tells every player whose face now goes on each ball. */
    public void updateSigns(MinecraftServer server) {
        ServerLevel level = server.overworld();
        updateSign(level, 0);
        updateSign(level, 1);
        // Through the server's own player list: this also runs while a new world is being made.
        FacesPayload faces = new FacesPayload(slotPlayer(0), slotPlayer(1));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PacketDistributor.sendToPlayer(player, faces);
        }
    }

    private Optional<UUID> slotPlayer(int index) {
        return index < this.slots.size() ? Optional.of(this.slots.get(index).id()) : Optional.empty();
    }

    private void updateSign(ServerLevel level, int index) {
        var pos = index == 0 ? Arena.SIGN_1 : Arena.SIGN_2;
        if (index < this.slots.size()) {
            Slot slot = this.slots.get(index);
            Arena.setSign(level, pos, Component.literal(slot.name()), Component.literal(String.valueOf(slot.score())));
        } else {
            Arena.setSign(level, pos, Component.literal("Waiting for"), Component.literal("a player"));
        }
    }

    private int indexOf(UUID id) {
        for (int i = 0; i < this.slots.size(); i++) {
            if (this.slots.get(i).id().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    private static CompoundTag persisted(Player player) {
        CompoundTag data = player.getPersistentData();
        CompoundTag persisted = data.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        // getCompoundOrEmpty hands back a detached tag when there is none yet.
        data.put(Player.PERSISTED_NBT_TAG, persisted);
        return persisted;
    }
}
