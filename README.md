# Sudoku — documentation de reprise

Application de Sudoku réalisée en Java avec une interface JavaFX. Ce document décrit l’état du dépôt au **6 décembre 2026** et vise à permettre à une nouvelle équipe de reprendre le développement sans devoir commencer par reconstituer le fonctionnement du code.

## Sommaire

- [Présentation et état actuel](#présentation-et-état-actuel)
- [Architecture](#architecture)
- [Prérequis et commandes](#prérequis-et-commandes)
- [Conventions importantes](#conventions-importantes)
- [Tests](#tests)
- [Intégration continue](#intégration-continue)

## Présentation et état actuel

L’application fournit une grille 9 × 9 et permet de saisir des chiffres, de prendre des notes candidates, de contrôler les conflits, de verrouiller des indices, de générer une grille et de lancer le solveur.

| Fonctionnalité                                              | État observé dans le dépôt                                                                                                                                    |
| ----------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Grille, cases, contraintes de ligne/colonne/bloc et notes   | Implémentées dans `Grid` et `Cell`                                                                                                                            |
| Interface de jeu, pavé numérique, sélection et surbrillance | Implémentés                                                                                                                                                   |
| Mode notes, effacement, verrouillage et remise à zéro       | Implémentés                                                                                                                                                   |
| Contrôle des conflits directs et de la solvabilité          | Relié au modèle                                                                                                                                               |
| Règles de déduction et solveur avec pile d’exécution        | Implémentés ; voir les réserves sur le retour arrière ci-dessous                                                                                              |
| Génération aléatoire                                        | Génère une grille complète par backtracking, retire des cases jusqu’au nombre demandé et verrouille les indices ; l’unicité de la solution n’est pas garantie |
| Bouton **RUN AUTO RESOLUTION**                              | Relié à `SudokuCoreModel.solve`                                                                                                                               |

L’application est une grille classique 9 × 9. Certaines classes sont paramétrables, mais cela ne signifie pas que toutes les règles métier supportent correctement des grilles rectangulaires ou d’autres dimensions.

## Architecture

Les sources Java se trouvent sous `src/main/java/fr/univpoitiers`; les ressources JavaFX (FXML, CSS et images) sous `src/main/resources/fr/univpoitiers`.

```text
fr.univpoitiers
├── App.java                         Démarrage JavaFX, chargement de la vue FXML
├── app/
│   ├── SudokuAppController.java     Contrôleur : événements et rafraîchissement
│   ├── SudokuCoreModel.java         Façade applicative entre interface et cœur
│   └── view/
│       ├── grid/                    GridView et CellView
│       └── pad/                     PadView
├── core/
│   ├── grid/                        Grid et Cell
│   ├── rules/                       RuleApplier
│   └── solver/                      Solver, ExecutionStack et Bet
└── utils/                            Pair
```

### Flux interface → modèle → moteur

1. `App` charge `views/vue.fxml`. JavaFX crée `SudokuAppController` et appelle `initialize()`.
2. Le contrôleur crée le `SudokuCoreModel`, initialise la grille 9 × 9, construit `GridView` et `PadView`, puis leur transmet des callbacks pour les interactions.
3. Un clic sur une case ou un chiffre est traité par le contrôleur. Celui-ci transmet les coordonnées et la valeur au modèle, puis rafraîchit la vue.
4. `SudokuCoreModel` traduit les coordonnées `(colonne, ligne)` en index 1D et délègue à `Grid` les opérations de grille, ou à `Solver` le contrôle avancé, la résolution et la génération.
5. `Solver` applique les règles statiques de `RuleApplier`. Il conserve des états de grille et des choix dans `ExecutionStack` / `Bet` pour tenter un retour arrière.
6. La vue ne porte pas les règles métier : `GridView`, `CellView` et `PadView` affichent les données et remontent les interactions.

`core.grid`, `core.rules` et `core.solver` forment le cœur métier, sans dépendance directe à JavaFX. `app` coordonne les cas d’utilisation, `app.view` contient les composants graphiques et `utils` fournit la paire générique utilisée notamment par la pile du solveur.

### Rôle des classes principales

- **`Grid` / `Cell`** : valeurs, verrouillage, notes, coordonnées, contraintes Sudoku et copie de grille.
- **`RuleApplier`** : annotation des candidats et règles de déduction (règles de base, sous-ensembles, interactions bloc/ligne, X-Wing, Y-Wing, Swordfish, choix naïf).
- **`Solver`** : application ordonnée des règles, contrôle des saisies, résolution par backtracking et génération.
- **`ExecutionStack` / `Bet`** : états enregistrés et choix associés pendant le solveur.
- **`SudokuCoreModel`** : API utilisée par le contrôleur; le modèle courant est créé par `createGrid`.
- **`SudokuAppController`** : branche les actions de `vue.fxml` à l’API du modèle et synchronise la vue.

## Prérequis et commandes

### Versions déclarées

| Composant           | Version/configuration du dépôt                                    |
| ------------------- | ----------------------------------------------------------------- |
| Java                | JDK 21 (source et cible Maven : 21)                               |
| Maven Wrapper       | Maven 3.9.16, défini dans `.mvn/wrapper/maven-wrapper.properties` |
| JavaFX              | JavaFX Controls et FXML 16                                        |
| Plugin JavaFX Maven | `javafx-maven-plugin` 0.0.8                                       |
| JUnit Jupiter       | 5.13.4                                                            |
| Mockito             | 5.11.0                                                            |
| Maven Surefire      | 3.6.0                                                             |

Un affichage graphique est nécessaire pour lancer l’application. Le Wrapper télécharge Maven et les dépendances lors de leur première utilisation. Le dépôt fournit `mvnw` et `mvnw.cmd`; l’installation d’un Maven séparé n’est donc pas nécessaire.

### Lancer l’application

Depuis la racine du dépôt :

```bash
mvn javafx:run
```

Cette commande suppose que Maven est installé. Avec le Wrapper :

```bash
# macOS / Linux
./mvnw javafx:run

# Windows PowerShell
.\mvnw.cmd javafx:run
```

La classe configurée comme point d’entrée est `fr.univpoitiers.App`. Pour compiler et tester avant de démarrer l’interface, exécuter `mvn test` (ou `.\mvnw.cmd test` sous PowerShell), puis lancer `javafx:run`.

### Exécuter les tests

```bash
mvn test
```

Avec le Wrapper sous Windows : `.\mvnw.cmd test`. Pour nettoyer les résultats précédents avant les tests : `mvn clean test` ou `.\mvnw.cmd clean test`.

`mvn package` exécute également la phase de tests Maven avant la création du JAR. Le JAR de la CI est un artefact de build; le `pom.xml` ne configure pas le plugin JAR pour produire un exécutable autonome avec toutes les dépendances.

## Conventions importantes

### Coordonnées et notes

- Les coordonnées 2D de l’interface et de `SudokuCoreModel` sont **zéro-based** : `x` est la colonne, `y` la ligne; `(0, 0)` désigne la case en haut à gauche.
- Le modèle convertit ces coordonnées en index 1D : `index = ligne × largeur + colonne`, également zéro-based.
- Les valeurs de case et les notes candidates sont des chiffres **1 à 9**; `0` signifie qu’une case est vide. Dans les composants de vue, une note est numérotée à partir de 1, même si sa position dans la liste interne commence à l’index 0.
- Les identifiants de règles donnés à `Solver.solve(grid, rules)` sont des **IDs zéro-based**. Ils ne sont pas les numéros affichés dans l’interface.

### IDs actuellement interprétés par `Solver`

|  ID | Règle réellement appelée                               |
| --: | ------------------------------------------------------ |
|   0 | `lastFreeCell`                                         |
|   1 | `lastRemainingCell`                                    |
|   2 | `lastPossibleCell`                                     |
|   3 | `BasicRules` (les trois règles précédentes regroupées) |
|   4 | `KObvious` (paires et triples visibles)                |
|   5 | `KHidden` (paires et triples cachées)                  |
|   6 | `PointingPair`                                         |
|   7 | `PointingTriple`                                       |
|   8 | `Swordfish`                                            |
|   9 | `XWing`                                                |
|  10 | `YWing`                                                |
|  11 | `FirstNaive` (choix d’une valeur candidate)            |

L’ordre des IDs est codé dans le `switch` de `Solver.solve` et dans `SudokuAppController.getSelectedRules`; toute modification doit mettre à jour ces deux endroits et leurs tests ensemble. Les tuples de taille supérieure à trois et la réduction Box/Line existent dans `RuleApplier`, mais ne sont pas appelés par les IDs actuels du solveur.

### Agent Mockito et Java 21

Des tests de `SolverTest` utilisent `Mockito.mockStatic(RuleApplier.class)`. Le `pom.xml` exécute Maven Dependency Plugin (`properties`) pour exposer le chemin de `byte-buddy-agent` et passe ce JAR à Surefire par `-javaagent:${net.bytebuddy:byte-buddy-agent:jar}`. Cette configuration permet le mock statique avec l’instrumentation JVM sous Java 21. Si les tests échouent à initialiser Mockito, vérifier en premier le JDK actif, la résolution de la dépendance transitivement fournie par Mockito et l’`argLine` Surefire; ne pas supprimer l’agent sans vérifier les tests concernés.

## Tests

Les tests sont répartis dans `src/test/java` :

- `core.grid` : cellules, grille, valeurs, contraintes, coordonnées, notes et verrouillage;
- `core.rules` : règles de base et règles de déduction;
- `core.solver` : comportement du solveur, pile et retour arrière;
- `app` : modèle applicatif;
- `app.view.grid.CellViewTest` : composants JavaFX et chargement/interactions FXML;
- `acceptance.ConstraintAcceptanceTest` : scénarios d’acceptation des contraintes;
- `AppTest` : test applicatif minimal.

### Dernière vérification locale

Le **6 décembre 2026**, `.\mvnw.cmd clean test` a terminé avec succès sous JDK 21.0.8 et Maven Wrapper 3.9.16 :

```text
Tests run: 167, Failures: 0, Errors: 0, Skipped: 17
BUILD SUCCESS
```

Les 17 tests de `CellViewTest` portent sur JavaFX/FXML et sont annotés `@EnabledIfEnvironmentVariable(named = "DISPLAY", matches = ".+")`. Sans variable `DISPLAY`, ils sont **ignorés**, et non exécutés. Ce résultat signifie donc 150 tests exécutés sans échec, et non 167 tests entièrement exécutés. Une session graphique X11 ou un environnement virtuel compatible est nécessaire pour les activer; sous Windows, ne pas supposer que la configuration locale les exécute.

## Intégration continue

Le dépôt utilise **GitHub Actions** via `.github/workflows/maven.yml`; aucun fichier `.gitlab-ci.yml` n’est présent.

Le workflow `CI Sudoku (Docker Test Runner)` :

1. se déclenche sur les push de toutes les branches et les pull requests ciblant `main`;
2. s’exécute sur `ubuntu-latest`, récupère le dépôt, puis construit l’image via `docker build -t sudoku-ci .`;
3. utilise le `Dockerfile` basé sur `maven:3.9-eclipse-temurin-21`, télécharge les dépendances avec `mvn dependency:go-offline -B`, puis lance `mvn clean package` (donc compilation et tests);
4. crée un conteneur temporaire, copie son dossier `target` et publie `target/*.jar` comme artefact Actions nommé `sudoku-application-jar`.

Le workflow ne configure pas d’écran virtuel. En conséquence, `CellViewTest` est normalement ignoré dans ce contexte lorsque `DISPLAY` n’est pas défini; il faut consulter le résumé Surefire pour distinguer les tests passés des tests ignorés. Les tests utilisant `mockStatic` dépendent également de l’agent Byte Buddy déclaré dans le `pom.xml`.

**Reproductibilité à améliorer :** le Wrapper local fixe Maven à 3.9.16, alors que le tag Docker `maven:3.9-eclipse-temurin-21` ne fixe pas le correctif Maven. Le workflow ne configure pas de cache Maven malgré le commentaire initial du fichier YAML. L’artefact publié est le JAR Maven produit; il n’est pas configuré comme application autonome.

## Ressources utiles

- Vue principale : `src/main/resources/fr/univpoitiers/views/vue.fxml`
- Styles : `src/main/resources/fr/univpoitiers/css/style.css`
- Icônes et logo : `src/main/resources/fr/univpoitiers/images`
- Configuration et versions : `pom.xml` et `.mvn/wrapper/maven-wrapper.properties`
- CI : `.github/workflows/maven.yml` et `Dockerfile`
- Tests : `src/test/java`
