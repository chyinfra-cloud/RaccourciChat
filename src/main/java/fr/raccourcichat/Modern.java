package fr.raccourcichat;

import java.io.IOException;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

final class Modern {
    private final Messages messages;
    private final KeyMapping[] keys = new KeyMapping[Messages.COUNT+1];

    Modern(Messages messages) {
        this.messages = messages;
        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("raccourcichat","messages"));
        for (int i = 0; i < keys.length; i++) {
            boolean edit = i == Messages.COUNT;
            String name = "key.raccourcichat." + (edit ? "edit" : Integer.toString(i+1));
            keys[i] = KeyMappingHelper.registerKeyMapping(new KeyMapping(name, edit ? 85 : 321+i, category));
        }
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft client) {
        int selected = -1;
        for (int i = 0; i < keys.length; i++) {
            boolean clicked = false;
            while (keys[i].consumeClick()) clicked = true;
            if (messages.press(i, clicked, keys[i].isDown())) selected = i;
        }
        if (selected < 0 || client.player == null || !client.isWindowActive()
                || client.gui.screen() != null || client.gui.overlay() != null || client.getConnection() == null) return;
        if (selected == Messages.COUNT) {
            client.gui.setScreen(new Editor());
            return;
        }
        String text = messages.line(selected);
        String feedback;
        if (text.isEmpty() || !Messages.valid(text)) feedback = "empty";
        else if (!(client.computeChatAbilities().canSendMessages())) feedback = "blocked";
        else {
            client.getConnection().sendChat(text);
            return;
        }
        client.gui.hud.setOverlayMessage(Component.translatable("raccourcichat."+feedback), false);
    }

    private final class Editor extends Screen {
        private final String[] draft = messages.copy();
        private StringWidget status;

        Editor() { super(Component.translatable("raccourcichat.title")); }
        @Override public boolean isPauseScreen() { return false; }
        @Override protected void init() {
            int w = Math.min(380, this.width - 24);
            int x = (this.width - w)/2;
            int y = (this.height - 212)/2;
            int label = Math.min(94, w/3);
            addRenderableWidget(new StringWidget(x,y,w,16,Component.translatable("raccourcichat.title"),this.font));
            for (int i=0; i<Messages.COUNT; i++) {
                final int slot = i;
                int top = y+23+25*i;
                Component key = keys[i].getTranslatedKeyMessage();
                addRenderableWidget(new StringWidget(x,top,label-6,20,key,this.font));
                EditBox field = new EditBox(this.font,x+label,top,w-label,20,key);
                field.setMaxLength(Messages.LIMIT);
                field.setHint(Component.translatable("raccourcichat.off"));
                field.setValue(draft[i]);
                field.setResponder(value -> draft[slot] = value);
                addRenderableWidget(field);
            }
            status = new StringWidget(x,y+171,w,15,Component.translatable("raccourcichat.info"),this.font);
            addRenderableWidget(status);
            addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> onClose())
                .bounds(x,y+192,(w-6)/2,20).build());
            addRenderableWidget(Button.builder(Component.translatable("raccourcichat.save"), b -> saveDraft())
                .bounds(x+(w+6)/2,y+192,(w-6)/2,20).build());
        }

        private void saveDraft() {
            for (String line : draft) if (!Messages.valid(line)) {
                status.setMessage(Component.translatable("raccourcichat.invalid"));
                return;
            }
            try {
                messages.save(draft);
                onClose();
            } catch (IOException error) {
                System.err.println("[RaccourciChat] " + error);
                status.setMessage(Component.translatable("raccourcichat.error"));
            }
        }
    }
}

