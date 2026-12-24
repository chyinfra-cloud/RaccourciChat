package fr.raccourcichat;

import java.io.IOException;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.*;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;

final class Categories {
    private final Messages messages;
    private final class_304[] keys = new class_304[Messages.COUNT+1];

    Categories(Messages messages) {
        this.messages = messages;
        var category = class_304.class_11900.method_74698(class_2960.method_60655("raccourcichat","messages"));
        for (int i = 0; i < keys.length; i++) {
            boolean edit = i == Messages.COUNT;
            String name = "key.raccourcichat." + (edit ? "edit" : Integer.toString(i+1));
            keys[i] = KeyBindingHelper.registerKeyBinding(new class_304(name, edit ? 85 : 321+i, category));
        }
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(class_310 client) {
        int selected = -1;
        for (int i = 0; i < keys.length; i++) {
            boolean clicked = false;
            while (keys[i].method_1436()) clicked = true;
            if (messages.press(i, clicked, keys[i].method_1434())) selected = i;
        }
        if (selected < 0 || client.field_1724 == null || !client.method_1569()
                || client.field_1755 != null || client.method_18506() != null || client.method_1562() == null) return;
        if (selected == Messages.COUNT) {
            client.method_1507(new Editor());
            return;
        }
        String text = messages.line(selected);
        String feedback;
        if (text.isEmpty() || !Messages.valid(text)) feedback = "empty";
        else if (!(client.method_33884().method_33886(client.method_1542()) && client.field_1690.method_42539().method_41753() == class_1659.field_7538)) feedback = "blocked";
        else {
            client.method_1562().method_45729(text);
            return;
        }
        client.field_1705.method_1758(class_2561.method_43471("raccourcichat."+feedback), false);
    }

    private final class Editor extends class_437 {
        private final String[] draft = messages.copy();
        private class_7842 status;

        Editor() { super(class_2561.method_43471("raccourcichat.title")); }
        @Override public boolean method_25421() { return false; }
        @Override protected void method_25426() {
            int w = Math.min(380, this.field_22789 - 24);
            int x = (this.field_22789 - w)/2;
            int y = (this.field_22790 - 212)/2;
            int label = Math.min(94, w/3);
            method_37063(new class_7842(x,y,w,16,class_2561.method_43471("raccourcichat.title"),this.field_22793));
            for (int i=0; i<Messages.COUNT; i++) {
                final int slot = i;
                int top = y+23+25*i;
                class_2561 key = keys[i].method_16007();
                method_37063(new class_7842(x,top,label-6,20,key,this.field_22793));
                class_342 field = new class_342(this.field_22793,x+label,top,w-label,20,key);
                field.method_1880(Messages.LIMIT);
                field.method_47404(class_2561.method_43471("raccourcichat.off"));
                field.method_1852(draft[i]);
                field.method_1863(value -> draft[slot] = value);
                method_37063(field);
            }
            status = new class_7842(x,y+171,w,15,class_2561.method_43471("raccourcichat.info"),this.field_22793);
            method_37063(status);
            method_37063(class_4185.method_46430(class_2561.method_43471("gui.cancel"), b -> method_25419())
                .method_46434(x,y+192,(w-6)/2,20).method_46431());
            method_37063(class_4185.method_46430(class_2561.method_43471("raccourcichat.save"), b -> saveDraft())
                .method_46434(x+(w+6)/2,y+192,(w-6)/2,20).method_46431());
        }

        private void saveDraft() {
            for (String line : draft) if (!Messages.valid(line)) {
                status.method_25355(class_2561.method_43471("raccourcichat.invalid"));
                return;
            }
            try {
                messages.save(draft);
                method_25419();
            } catch (IOException error) {
                System.err.println("[RaccourciChat] " + error);
                status.method_25355(class_2561.method_43471("raccourcichat.error"));
            }
        }
    }
}

