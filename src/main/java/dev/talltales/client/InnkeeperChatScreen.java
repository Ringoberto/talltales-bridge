package dev.talltales.client;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.lwjgl.glfw.GLFW;

import dev.talltales.network.ChatPayloads.ChatMessage;
import dev.talltales.network.ChatPayloads.ChatReply;
import dev.talltales.network.ChatPayloads.OpenChat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The innkeeper's chat screen: a short transcript above an input box.
 * Keyboard-only by design — type, press Enter to speak, Esc to leave — and
 * sized to 240 GUI units wide so it fits any window. While the model works,
 * a "thinks" line shows in place of the answer.
 */
public class InnkeeperChatScreen extends Screen {
    private static final int WIDTH = 240;
    private static final int HEIGHT = 150;
    private static final int LINE_HEIGHT = 10;
    private static final int MAX_INPUT = 200;

    private static final int COLOR_TITLE = 0xFFFFFF;
    private static final int COLOR_YOU = 0x55FF55;
    private static final int COLOR_NPC = 0xFFAA00;
    private static final int COLOR_SYSTEM = 0xAAAAAA;
    private static final int COLOR_HINT = 0x808080;

    private record Line(String text, int color) {
    }

    private final UUID npcId;
    private final List<Line> transcript = new ArrayList<>();
    private EditBox input;
    private boolean pending;

    public InnkeeperChatScreen(UUID npcId, String npcName) {
        super(Component.literal(npcName));
        this.npcId = npcId;
    }

    /** Called when the server says the NPC is ready for conversation. */
    public static void open(OpenChat payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof InnkeeperChatScreen screen && screen.npcId.equals(payload.npcId())) {
            return; // already talking to this one; don't wipe the transcript
        }
        minecraft.setScreen(new InnkeeperChatScreen(payload.npcId(), payload.npcName()));
    }

    /** Called when the model's answer (or the bridge's error) arrives. */
    public static void received(ChatReply reply) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof InnkeeperChatScreen screen && screen.npcId.equals(reply.npcId())) {
            screen.append(reply);
        } else if (minecraft.player != null) {
            minecraft.player.displayClientMessage(Component.literal(reply.text()), false);
        }
    }

    private void append(ChatReply reply) {
        pending = false;
        transcript.add(reply.success()
                ? new Line(title + ": " + reply.text(), COLOR_NPC)
                : new Line(reply.text(), COLOR_SYSTEM));
    }

    private void send() {
        if (pending || input == null) {
            return;
        }
        String message = input.getValue().trim();
        if (message.isEmpty()) {
            return;
        }
        transcript.add(new Line("You: " + message, COLOR_YOU));
        PacketDistributor.sendToServer(new ChatMessage(npcId, message));
        input.setValue("");
        pending = true;
    }

    @Override
    protected void init() {
        int left = (width - WIDTH) / 2;
        int top = (height - HEIGHT) / 2;
        input = new EditBox(font, left + 8, top + HEIGHT - 30, WIDTH - 16, 16, Component.literal("speak"));
        input.setMaxLength(MAX_INPUT);
        addRenderableWidget(input);
    }

    @Override
    protected void setInitialFocus() {
        // Keyboard-only by design: the input box always has focus when the
        // screen (re)builds, whatever the last input type was.
        if (input != null) {
            setFocused(input);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if ((keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)
                && input != null && input.isFocused()) {
            send();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /**
     * The panel covers the screen area, so the vanilla world blur and menu
     * dimming are skipped entirely. Leaving them on would run them through
     * {@code super.render()} - i.e. over the top of the transcript - which
     * washes the text out and drags the blurred world into the panel.
     */
    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        int left = (width - WIDTH) / 2;
        int top = (height - HEIGHT) / 2;
        guiGraphics.fillGradient(left, top, left + WIDTH, top + HEIGHT, 0xF0100010, 0xF01A0524);
        border(guiGraphics, left, top);
        guiGraphics.drawCenteredString(font, title, left + WIDTH / 2, top + 8, COLOR_TITLE);

        // Transcript: wrap every stored line, keep only the newest that fit.
        // The "thinks" line joins the same bottom-aligned list, so no text
        // ever lands on the input box; the area stops short of it too.
        List<Line> lines = new ArrayList<>(transcript);
        if (pending) {
            lines.add(new Line("(the innkeeper thinks...)", COLOR_HINT));
        }
        int transcriptTop = top + 22;
        int transcriptBottom = top + HEIGHT - 40;
        int maxLines = Math.max(0, (transcriptBottom - transcriptTop) / LINE_HEIGHT);
        List<Line> visible = new ArrayList<>();
        int count = 0;
        for (Line line : lines) {
            List<String> pieces = wrap(line.text(), WIDTH - 20);
            if (count + pieces.size() > maxLines) {
                continue; // older lines scroll off the top first
            }
            for (String piece : pieces) {
                visible.add(new Line(piece, line.color()));
                count++;
            }
        }
        int y = transcriptBottom - visible.size() * LINE_HEIGHT;
        for (Line line : visible) {
            guiGraphics.drawString(font, Component.literal(line.text()), left + 10, y, line.color());
            y += LINE_HEIGHT;
        }

        guiGraphics.drawString(font, Component.literal("Enter to speak, Esc to leave"),
                left + 8, top + HEIGHT - 10, COLOR_HINT);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void border(GuiGraphics guiGraphics, int left, int top) {
        guiGraphics.renderOutline(left, top, WIDTH, HEIGHT, 0xFF3A2A4A);
    }

    /** Word-wraps text to a pixel width; blank input yields one empty line. */
    private List<String> wrap(String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\n", -1)) {
            StringBuilder current = new StringBuilder();
            for (String word : paragraph.split(" ")) {
                if (current.length() == 0) {
                    current.append(word);
                } else if (font.width(current + " " + word) <= maxWidth) {
                    current.append(' ').append(word);
                } else {
                    lines.add(current.toString());
                    current = new StringBuilder(word);
                }
            }
            lines.add(current.toString());
        }
        return lines;
    }
}
