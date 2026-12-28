package dev.talltales.test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import dev.talltales.TallTalesBridge;
import dev.talltales.model.FactPacket;
import dev.talltales.model.ModelClient;
import dev.talltales.model.ModelClient.ModelOutcome;
import dev.talltales.model.PromptBuilder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

// Run with: gradlew runGameTestServer
@GameTestHolder(TallTalesBridge.MODID)
@PrefixGameTestTemplate(false)
public class BridgeTests {

    @GameTest(template = "empty")
    public static void modIsLoaded(GameTestHelper helper) {
        helper.assertTrue(ModList.get().isLoaded(TallTalesBridge.MODID), "talltales is not loaded");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void factPacketRendersQuickTestFacts(GameTestHelper helper) {
        String rendered = FactPacket.quickTestMock().render();
        helper.assertTrue(rendered.contains("The player is Sean"), "missing player fact: " + rendered);
        helper.assertTrue(rendered.contains("travels with Ryan"), "missing companion fact: " + rendered);
        helper.assertTrue(rendered.contains("cleared a bandit camp"), "missing event fact: " + rendered);
        helper.assertTrue(rendered.contains("best skill is Mining"), "missing skill fact: " + rendered);
        helper.assertTrue(rendered.contains("a ruined tower, 400 blocks north"), "missing place fact: " + rendered);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void factPacketSkipsEmptyParts(GameTestHelper helper) {
        String rendered = new FactPacket("Alicia", null, null, null, null).render();
        helper.assertTrue(rendered.contains("The player is Alicia"), "missing player fact: " + rendered);
        helper.assertTrue(!rendered.contains("travels with"), "companion line should be skipped: " + rendered);
        helper.assertTrue(!rendered.contains("best skill"), "skill line should be skipped: " + rendered);
        helper.assertTrue(!rendered.contains("hasn't found"), "place line should be skipped: " + rendered);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void promptKeepsPersonaAndReplacesFacts(GameTestHelper helper) {
        String prompt = PromptBuilder.build(FactPacket.quickTestMock());
        helper.assertTrue(prompt.startsWith("You are the innkeeper"), "persona should lead the prompt");
        helper.assertTrue(countOccurrences(prompt, PromptBuilder.FACTS_MARKER) == 1,
                "facts section should appear exactly once");
        helper.assertTrue(countOccurrences(prompt, "The player is Sean") == 1,
                "mock facts must not duplicate the bundled ones");
        helper.assertTrue(prompt.contains("a ruined tower, 400 blocks north"), "rendered facts missing");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void requestHasSystemAndUserMessages(GameTestHelper helper) {
        JsonObject request = ModelClient.buildRequest("test-model", "SYS", "USR");
        helper.assertTrue("test-model".equals(request.get("model").getAsString()), "model field wrong");
        JsonArray messages = request.getAsJsonArray("messages");
        helper.assertTrue(messages.size() == 2, "expected 2 messages, got " + messages.size());
        JsonObject system = messages.get(0).getAsJsonObject();
        JsonObject user = messages.get(1).getAsJsonObject();
        helper.assertTrue("system".equals(system.get("role").getAsString()) && "SYS".equals(system.get("content").getAsString()),
                "first message should be the system prompt");
        helper.assertTrue("user".equals(user.get("role").getAsString()) && "USR".equals(user.get("content").getAsString()),
                "second message should be the player's");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void parseResponseHappyPath(GameTestHelper helper) {
        String body = "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"Warm words.\"}}]}";
        ModelOutcome outcome = ModelClient.parseResponse(200, body);
        helper.assertTrue(outcome.success() && "Warm words.".equals(outcome.reply()), "happy path failed: " + outcome);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void parseResponseFailuresAreReadable(GameTestHelper helper) {
        ModelOutcome httpError = ModelClient.parseResponse(500, "boom");
        helper.assertTrue(!httpError.success() && httpError.error().contains("HTTP 500"), "http error failed: " + httpError);
        ModelOutcome noChoices = ModelClient.parseResponse(200, "{\"choices\":[]}");
        helper.assertTrue(!noChoices.success() && noChoices.error().contains("no choices"), "no-choices failed: " + noChoices);
        ModelOutcome garbage = ModelClient.parseResponse(200, "not json at all");
        helper.assertTrue(!garbage.success() && garbage.error() != null, "garbage should fail readably: " + garbage);
        helper.succeed();
    }

    private static int countOccurrences(String text, String needle) {
        int count = 0;
        int index = text.indexOf(needle);
        while (index >= 0) {
            count++;
            index = text.indexOf(needle, index + needle.length());
        }
        return count;
    }
}
