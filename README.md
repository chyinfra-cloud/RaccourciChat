# RaccourciChat 1.1.0

Un seul mod client pour Fabric. Le jeu sélectionne automatiquement le code adapté à sa version. Le fichier ne contient ni Minecraft ni Fabric API.

## Utilisation

- U ouvre l’éditeur de messages. Une ligne vide désactive le raccourci correspondant.
- Les touches 1 à 6 du pavé numérique envoient les six messages, sans ouvrir la discussion.
- Dans les contrôles du jeu, chercher « Messages rapides » ou « Quick messages » pour réattribuer les touches.
- Un appui maintenu ne répète pas le message. Le mod ignore les menus, les commandes et les messages vides. Les règles du serveur continuent de s’appliquer.
- Chaque instance conserve ses textes dans le fichier UTF-8 de six lignes `config/raccourcichat.txt`.

## Une seule publication

Voir [MODRINTH.md](MODRINTH.md) pour le fichier, les versions et la dépendance à sélectionner. Le projet utilise Fabric API et Fabric Loader. Chaque profil doit avoir leurs versions adaptées au jeu. Les versions futures, les snapshots, Forge et NeoForge ne sont pas pris en charge.

## Recompiler sous Windows

Ouvrir PowerShell dans ce dossier avec un JDK 25 et curl.exe disponibles. Le script cherche aussi le JDK 25 de Prism Launcher quand JAVA_HOME est vide.

```powershell
.\build.ps1
```

Pour indiquer le JDK manuellement, utiliser `.\build.ps1 -Jdk 'D:\Java\jdk-25'` en adaptant le chemin. La première compilation télécharge les dépendances officielles épinglées dans `dependencies.lock.json`, vérifie leur SHA-256 et écrit son cache dans `build/cache`. Prévoir environ 2 Go d’espace libre. Après la première compilation, `.\build.ps1 -Offline` réutilise le cache.

Le résultat se trouve dans `build/libs/RaccourciChat-1.1.0-fabric.jar`. Le script n’installe rien dans les instances du jeu et n’envoie rien sur Modrinth.

## Code source

- `src/main/java/fr/raccourcichat/RaccourciChat.java` sélectionne la famille de Minecraft via Fabric Loader.
- `Messages.java` gère les textes, les fichiers et les appuis.
- `Classic.java` et `Categories.java` utilisent les noms intermédiaires de Fabric pour les versions 1.21.1 à 1.21.8 et 1.21.9 à 1.21.11.
- `Spring.java` et `Modern.java` gèrent respectivement les écrans de la série 26.1 et ceux des versions 26.2 à 26.4.1.
- `src/main/resources/fabric.mod.json` déclare les versions et les dépendances obligatoires. Les traductions sont sous `assets/raccourcichat/lang`.
- `versions.json` liste pour chaque cible la version de Fabric API utilisée, le minimum de Loader demandé par cette API et le Java du jeu.
- `tools/Remap.java` utilise Tiny Remapper pour compiler contre les clients 1.21.x. Les clients 26.x utilisent directement les noms de Mojang.

## Vérifications

Le script compile chaque adaptateur contre toutes les versions de son groupe et compare le code binaire produit. Il vérifie ensuite le JAR, la lecture des métadonnées par Fabric Loader 0.20.1, les appuis, la validation des messages et leur sauvegarde. Ces contrôles ne lancent pas Minecraft. Pour un essai en jeu, utiliser un profil de test séparé, puis vérifier U, la sauvegarde, un appui simple et un appui maintenu dans un monde privé.

Pour ajouter une version, vérifier ses changements d’API et ses dépendances, mettre à jour le verrou des téléchargements, `versions.json`, le sélecteur Java et `fabric.mod.json`, puis recompiler. Une version qui produit un code binaire différent nécessite un adaptateur distinct.
