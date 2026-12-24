package fr.raccourcichat;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public final class RaccourciChat implements ClientModInitializer {
    @Override public void onInitializeClient() {
        FabricLoader loader = FabricLoader.getInstance();
        String version = loader.getModContainer("minecraft").orElseThrow().getMetadata()
            .getVersion().getFriendlyString();
        Messages messages = new Messages(loader.getConfigDir().resolve("raccourcichat.txt"));
        switch (version) {
            case "1.21.1", "1.21.2", "1.21.3", "1.21.4", "1.21.5", "1.21.6", "1.21.7", "1.21.8" -> new Classic(messages);
            case "1.21.9", "1.21.10", "1.21.11" -> new Categories(messages);
            case "26.1", "26.1.1", "26.1.2" -> new Spring(messages);
            case "26.2", "26.3", "26.4", "26.4.1" -> new Modern(messages);
            default -> throw new IllegalStateException("RaccourciChat : version inconnue " + version);
        }
    }
}
