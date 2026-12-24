package fr.raccourcichat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

final class Messages {
    static final int COUNT = 6;
    static final int LIMIT = 256;
    private final Path file;
    private String[] lines = {"GG !", "Bien joué !", "Merci !", "J’arrive !", "Besoin d’aide !", "On se regroupe ?"};
    private final boolean[] held = new boolean[COUNT+1];

    Messages(Path file) {
        this.file = file;
        try {
            if (Files.notExists(file)) save(lines);
            else {
                List<String> data = Files.readAllLines(file, StandardCharsets.UTF_8);
                if (data.size() > COUNT) throw new IOException("Trop de lignes");
                Arrays.fill(lines, "");
                for (int i=0; i<data.size(); i++) lines[i] = data.get(i);
            }
        } catch (IOException e) {
            System.err.println("[RaccourciChat] " + e);
            if (!Files.notExists(file)) Arrays.fill(lines, "");
        }
    }

    static boolean valid(String line) {
        return line.length() <= LIMIT && !line.stripLeading().startsWith("/")
            && line.codePoints().noneMatch(c -> c == 167 || Character.isISOControl(c)
                || c == 0x2028 || c == 0x2029 || c >= 0xD800 && c <= 0xDFFF);
    }

    String[] copy() { return lines.clone(); }
    String line(int slot) { return lines[slot].strip(); }

    void save(String[] data) throws IOException {
        if (data.length != COUNT || !Arrays.stream(data).allMatch(Messages::valid))
            throw new IllegalArgumentException("Message invalide");
        String[] clean = Arrays.stream(data).map(String::strip).toArray(String[]::new);
        Files.createDirectories(file.getParent());
        Path tmp = Files.createTempFile(file.getParent(),"raccourcichat-", ".tmp");
        try {
            Files.write(tmp, Arrays.asList(clean), StandardCharsets.UTF_8);
            try {
                Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            lines = clean;
        } finally { Files.deleteIfExists(tmp); }
    }

    boolean press(int slot, boolean click, boolean down) {
        boolean edge = click && !held[slot];
        held[slot] = down;
        return edge;
    }
}
