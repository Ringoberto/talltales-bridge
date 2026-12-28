package dev.talltales.npc;

import dev.talltales.TallTalesBridge;
import dev.talltales.network.ChatPayloads;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Right-clicking a tagged townsfolk cancels the vanilla interaction (no trade
 * GUI) and opens the chat screen instead. The event fires on both sides; only
 * the server acts, because only the server decides what the player sees and
 * only the server talks to the model.
 */
@EventBusSubscriber(modid = TallTalesBridge.MODID)
public final class NpcInteraction {
    /** Chat only works while the player stands close enough to converse. */
    private static final double TALK_RANGE = 8.0;

    private NpcInteraction() {
    }

    @SubscribeEvent
    static void onInteractEntity(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || !InnkeeperNpc.isBridgeNpc(event.getTarget())) {
            return;
        }
        if (player.distanceTo(event.getTarget()) > TALK_RANGE) {
            return;
        }
        // Skip the vanilla interaction entirely, and tell the client chain
        // "handled" so it doesn't fall through to item-use.
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        PacketDistributor.sendToPlayer(player,
                new ChatPayloads.OpenChat(event.getTarget().getUUID(), InnkeeperNpc.NAME));
    }
}
