package dev.talltales;

import com.mojang.logging.LogUtils;
import dev.talltales.network.ChatPayloads;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

/**
 * TallTales Bridge: makes townsfolk talk back, run by a local model.
 * The Minecraft-side half of the TallTales project (Ryan and Sean).
 *
 * Slice 1 (in progress): spawn an NPC into the world, right-click it to open
 * a chat screen, type a message, and get an in-character reply grounded in a
 * fact packet. The character source of truth lives in the TallTales repo
 * (innkeeper/system-prompt.txt); a copy is bundled as a mod resource.
 *
 * See README.md for the plan and the repo relationships.
 */
@Mod(TallTalesBridge.MODID)
public class TallTalesBridge {
    public static final String MODID = "talltales";
    public static final Logger LOGGER = LogUtils.getLogger();

    public TallTalesBridge(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(ChatPayloads::register);
        modContainer.registerConfig(ModConfig.Type.COMMON, BridgeConfig.SPEC);
        LOGGER.info("TallTales bridge loaded (slice 1: NPC chat plumbing - work in progress)");
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
