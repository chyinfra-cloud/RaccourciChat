package fr.raccourcichat;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.impl.metadata.*;

public final class Test {
   public static void main(String[] args) throws Exception {
      var temp=Files.createTempDirectory(Path.of("build"),"fixtures");
      var file=temp.resolve("config/raccourcichat.txt");
      var state=new Messages(file);
      assert Files.readAllLines(file).size()==6;
      assert state.line(1).equals("Bien joué !");
      assert state.press(1,true,true);
      assert !state.press(1,true,true);
      assert !state.press(1,false,false);
      assert state.press(1,true,false);
      assert state.press(1,true,true);
      assert !state.press(1,true,true);
      assert state.press(2,true,true);
      assert !state.press(1,false,false);
      assert state.press(1,true,true);
      assert !Messages.valid("  /msg test");
      assert !Messages.valid("A\nB");
      assert !Messages.valid("§2Test");
      assert !Messages.valid("a".repeat(257));
      assert Messages.valid("b".repeat(256));
      String[] lines=state.copy();
      lines[0]="  Ça marche !  ";
      lines[5]="";
      state.save(lines);
      var reopened=new Messages(file);
      assert reopened.line(0).equals("Ça marche !");
      assert reopened.line(5).isEmpty();
      // Faire lire les contraintes du JAR par le vrai analyseur de Fabric Loader.
      try (var in = Test.class.getResourceAsStream("/fabric.mod.json")) {
          var meta = ModMetadataParser.parseMetadata(in,"raccourcichat",List.of(),
              new VersionOverrides(),new DependencyOverrides(temp),false);
          assert meta.getId().equals("raccourcichat");
          var expected = Map.of("minecraft",args[1],"fabric-api",args[2],
                                "fabricloader","0.20.1","java",args[3]);
          var found = new HashSet<String>();
          for (var dep : meta.getDependencies()) {
              String id = dep.getModId();
              if (expected.containsKey(id)) {
                  assert dep.matches(Version.parse(expected.get(id))) : id;
                  found.add(id);
              }
              if (id.equals("minecraft")) {
                  assert !dep.matches(Version.parse("1.20.6"));
                  assert !dep.matches(Version.parse("26.5"));
              }
          }
          assert found.equals(expected.keySet());
      }
      Files.delete(file);
      Files.delete(file.getParent());
      Files.delete(temp);
      for (String name : List.of("RaccourciChat","Messages",args[0],args[0]+"$Editor")) {
         Class<?> c = Class.forName("fr.raccourcichat."+name,false,Test.class.getClassLoader());
         c.getDeclaredMethods();
         c.getDeclaredConstructors();
         System.out.println("OK verification "+c.getName());
      }
   }
}




