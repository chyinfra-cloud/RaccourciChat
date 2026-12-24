import net.fabricmc.tinyremapper.TinyRemapper;
import net.fabricmc.tinyremapper.TinyUtils;
import java.io.*;
import java.util.zip.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;

// Les clients 1.21.x utilisent les noms intermédiaires de Fabric au lancement.
// Les classes converties servent uniquement à la compilation et restent dans build/.
public final class Remap {
    public static void main(String[] args) throws Exception {
        Path client = Path.of(args[0]), output = Path.of(args[2]);
        try (ZipFile mappings = new ZipFile(args[1]);
             var in = new BufferedReader(new InputStreamReader(
                 mappings.getInputStream(mappings.getEntry("mappings/mappings.tiny")), StandardCharsets.UTF_8))) {
            var tool = TinyRemapper.newRemapper()
                .withMappings(TinyUtils.createTinyMappingProvider(in,"official","intermediary"))
                .threads(4).ignoreConflicts(true).build();
            Path tmp = Files.createTempFile(output.getParent(), "client-", ".tmp");
            try {
                tool.readInputs(client);
                try (var zip = new ZipOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)))) {
                    zip.setLevel(1);
                    tool.apply((name,bytes) -> {
                        synchronized (zip) {
                            try {
                                zip.putNextEntry(new ZipEntry(name + ".class"));
                                zip.write(bytes);
                                zip.closeEntry();
                            } catch (IOException e) { throw new UncheckedIOException(e); }
                        }
                    });
                }
                Files.move(tmp,output,StandardCopyOption.REPLACE_EXISTING);
            } finally {
                tool.finish();
                Files.deleteIfExists(tmp);
            }
        }
    }
}
