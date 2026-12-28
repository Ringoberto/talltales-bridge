package dev.talltales;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Common config for the TallTales bridge: where the model server lives and
 * which model to ask. Defaults point at the local server on Sean's PC.
 */
public final class BridgeConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.ConfigValue<String> SERVER_URL = BUILDER
            .comment("Base URL of the OpenAI-compatible model server (the bridge POSTs to <serverUrl>/v1/chat/completions)")
            .comment("Use 127.0.0.1 rather than localhost: Java does not fall back from an IPv6 ::1 attempt, and local model servers often listen on IPv4 only")
            .define("serverUrl", "http://127.0.0.1:8080");

    public static final ModConfigSpec.ConfigValue<String> MODEL = BUILDER
            .comment("Model id to request completions from")
            .define("model", "qwen4-nvfp4");

    public static final ModConfigSpec.IntValue TIMEOUT_SECONDS = BUILDER
            .comment("Per-request timeout, in seconds")
            .defineInRange("timeoutSeconds", 30, 1, 300);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private BridgeConfig() {
    }
}
