package dev.talltales.conversation;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import dev.talltales.model.FactPacket;
import dev.talltales.model.ModelClient;
import dev.talltales.model.ModelClient.ModelOutcome;
import dev.talltales.model.PromptBuilder;
import dev.talltales.network.ChatPayloads.ChatMessage;
import dev.talltales.network.ChatPayloads.ChatReply;
import dev.talltales.npc.InnkeeperNpc;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * One ask, one answer. The player's message goes to the model server with the
 * bundled persona plus a fact packet; the answer comes back on the server
 * thread and rides a {@link ChatReply} packet to the client.
 *
 * Slice 1 keeps the facts as the quick-test mock so in-game replies can be
 * compared against the TallTales quick test line for line. The bobquest
 * integration slice replaces {@link FactPacket#quickTestMock()} with real game
 * state; nothing else here changes.
 *
 * While one question is in flight the innkeeper is "thinking": further
 * messages from the same player are politely declined instead of queued, so a
 * slow model can't stack up a backlog.
 */
public final class Conversation {
    /** Longest message the bridge forwards (the screen caps input lower). */
    private static final int MAX_MESSAGE_LENGTH = 256;
    private static final double TALK_RANGE = 8.0;

    private static final Set<UUID> THINKING = ConcurrentHashMap.newKeySet();
    private static volatile ModelClient client;

    private Conversation() {
    }

    /** Called on the server thread when a player's message arrives. */
    public static void receive(ServerPlayer player, ChatMessage payload) {
        Entity entity = player.serverLevel().getEntity(payload.npcId());
        if (!(entity instanceof LivingEntity npc) || !InnkeeperNpc.isBridgeNpc(npc)) {
            return;
        }
        String message = payload.message() == null ? "" : payload.message().trim();
        if (message.isEmpty() || message.length() > MAX_MESSAGE_LENGTH) {
            return;
        }
        if (player.distanceTo(npc) > TALK_RANGE) {
            player.sendSystemMessage(Component.literal("You've drifted too far from the innkeeper."));
            return;
        }
        if (!THINKING.add(player.getUUID())) {
            player.sendSystemMessage(Component.literal("The innkeeper is still thinking about your last question."));
            return;
        }
        String prompt = PromptBuilder.build(FactPacket.quickTestMock());
        client().ask(prompt, message).thenAccept(outcome ->
                player.server.execute(() -> deliver(player, payload.npcId(), outcome)));
    }

    /** Runs on the server thread, once the model (or the failure) is in hand. */
    private static void deliver(ServerPlayer player, UUID npcId, ModelOutcome outcome) {
        THINKING.remove(player.getUUID());
        if (player.isRemoved() || player.connection == null) {
            return;
        }
        String text = outcome.success() ? outcome.reply() : outcome.error();
        PacketDistributor.sendToPlayer(player, new ChatReply(npcId, outcome.success(), text));
    }

    private static ModelClient client() {
        ModelClient current = client;
        if (current == null) {
            synchronized (Conversation.class) {
                current = client;
                if (current == null) {
                    client = current = ModelClient.fromConfig();
                }
            }
        }
        return current;
    }
}
