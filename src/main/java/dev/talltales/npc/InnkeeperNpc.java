package dev.talltales.npc;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The bridge's townsfolk. Slice 1 reuses the vanilla villager look: a named,
 * persistent, NBT-tagged villager that right-clicking turns into a chat
 * partner. Later slices swap in Easy NPC characters once the bobquest
 * integration lands; the tag and the interaction stay the same.
 */
public final class InnkeeperNpc {
    /** Persistent-data flag marking an entity as one of ours. */
    public static final String TAG = "talltales_npc";
    public static final String NAME = "Innkeeper";
    /** How far the innkeeper appears from the player who summoned them. */
    private static final double SPAWN_AHEAD = 2.0;
    /** Radius {@code /talltales despawn} cleans up in. */
    private static final double DESPAWN_RADIUS = 24.0;

    private InnkeeperNpc() {
    }

    public static boolean isBridgeNpc(Entity entity) {
        return entity.getPersistentData().getBoolean(TAG);
    }

    /** Spawns a named innkeeper two blocks in front of the player. */
    public static Villager spawn(ServerPlayer player) {
        Level level = player.level();
        Vec3 ahead = player.position().add(player.getLookAngle().multiply(SPAWN_AHEAD, 0.0, SPAWN_AHEAD));
        Villager npc = new Villager(EntityType.VILLAGER, level);
        npc.moveTo(ahead.x, ahead.y, ahead.z, player.getYRot(), 0.0F);
        npc.setCustomName(Component.literal(NAME));
        npc.setCustomNameVisible(true);
        npc.setPersistenceRequired();
        npc.getPersistentData().putBoolean(TAG, true);
        level.addFreshEntity(npc);
        return npc;
    }

    /**
     * Removes every tagged innkeeper near the player. Returns how many went.
     * Slice 1 keeps it blunt on purpose: one innkeeper per visit.
     */
    public static int despawnNear(ServerPlayer player) {
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        AABB area = new AABB(x - DESPAWN_RADIUS, y - DESPAWN_RADIUS, z - DESPAWN_RADIUS,
                x + DESPAWN_RADIUS, y + DESPAWN_RADIUS, z + DESPAWN_RADIUS);
        List<Villager> npcs = player.serverLevel().getEntitiesOfClass(Villager.class, area, InnkeeperNpc::isBridgeNpc);
        for (Villager npc : npcs) {
            npc.remove(Entity.RemovalReason.DISCARDED);
        }
        return npcs.size();
    }
}
