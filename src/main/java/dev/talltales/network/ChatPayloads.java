package dev.talltales.network;

import java.util.UUID;

import dev.talltales.TallTalesBridge;
import dev.talltales.conversation.Conversation;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * The three packets the chat flows over:
 * <ul>
 *   <li>{@link OpenChat} server to client: open the innkeeper's screen.</li>
 *   <li>{@link ChatMessage} client to server: something the player said.</li>
 *   <li>{@link ChatReply} server to client: the model's answer (or the error).</li>
 * </ul>
 * Shape follows bobquest's payload convention: one record per packet, a
 * {@link StreamCodec}, and a {@code register} wired from the mod class.
 */
public final class ChatPayloads {
    private ChatPayloads() {
    }

    /** Server to client: right-click opened the conversation with this NPC. */
    public record OpenChat(UUID npcId, String npcName) implements CustomPacketPayload {
        public static final Type<OpenChat> TYPE = new Type<>(TallTalesBridge.id("open_chat"));

        public static final StreamCodec<FriendlyByteBuf, OpenChat> STREAM_CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeUUID(p.npcId);
                    buf.writeUtf(p.npcName);
                },
                buf -> new OpenChat(buf.readUUID(), buf.readUtf()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void handle(OpenChat payload, IPayloadContext context) {
            if (FMLEnvironment.dist.isClient()) {
                dev.talltales.client.InnkeeperChatScreen.open(payload);
            }
        }
    }

    /** Client to server: the player said something to the NPC. */
    public record ChatMessage(UUID npcId, String message) implements CustomPacketPayload {
        public static final Type<ChatMessage> TYPE = new Type<>(TallTalesBridge.id("chat_message"));

        public static final StreamCodec<FriendlyByteBuf, ChatMessage> STREAM_CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeUUID(p.npcId);
                    buf.writeUtf(p.message);
                },
                buf -> new ChatMessage(buf.readUUID(), buf.readUtf()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void handle(ChatMessage payload, IPayloadContext context) {
            if (context.player() instanceof ServerPlayer player) {
                Conversation.receive(player, payload);
            }
        }
    }

    /** Server to client: the model answered (or the bridge explains why it couldn't). */
    public record ChatReply(UUID npcId, boolean success, String text) implements CustomPacketPayload {
        public static final Type<ChatReply> TYPE = new Type<>(TallTalesBridge.id("chat_reply"));

        public static final StreamCodec<FriendlyByteBuf, ChatReply> STREAM_CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeUUID(p.npcId);
                    buf.writeBoolean(p.success);
                    buf.writeUtf(p.text);
                },
                buf -> new ChatReply(buf.readUUID(), buf.readBoolean(), buf.readUtf()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void handle(ChatReply payload, IPayloadContext context) {
            if (FMLEnvironment.dist.isClient()) {
                dev.talltales.client.InnkeeperChatScreen.received(payload);
            }
        }
    }

    /** Registers the chat payloads. Wired from the mod class. */
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(ChatMessage.TYPE, ChatMessage.STREAM_CODEC, ChatMessage::handle);
        registrar.playToClient(OpenChat.TYPE, OpenChat.STREAM_CODEC, OpenChat::handle);
        registrar.playToClient(ChatReply.TYPE, ChatReply.STREAM_CODEC, ChatReply::handle);
    }
}
