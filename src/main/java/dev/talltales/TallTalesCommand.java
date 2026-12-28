package dev.talltales;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.talltales.npc.InnkeeperNpc;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * /talltales spawn    puts an innkeeper next to you
 * /talltales despawn  sends every nearby innkeeper home
 *
 * Both are player-only: the innkeeper needs someone to stand next to.
 */
@EventBusSubscriber(modid = TallTalesBridge.MODID)
public final class TallTalesCommand {
    private TallTalesCommand() {
    }

    @SubscribeEvent
    static void onRegister(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("talltales")
                .then(Commands.literal("spawn")
                        .executes(ctx -> spawn(ctx.getSource())))
                .then(Commands.literal("despawn")
                        .executes(ctx -> despawn(ctx.getSource()))));
    }

    private static int spawn(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        InnkeeperNpc.spawn(player);
        player.sendSystemMessage(Component.literal("The innkeeper sets up shop beside you. Right-click to chat."));
        return 1;
    }

    private static int despawn(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        int sent = InnkeeperNpc.despawnNear(player);
        player.sendSystemMessage(Component.literal(sent == 1
                ? "The innkeeper takes their leave."
                : "Sent " + sent + " townsfolk home."));
        return sent;
    }
}
