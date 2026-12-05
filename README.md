# Sudoku

[![Java](https://img.shields.io/badge/Java-21-blue)](https://www.oracle.com/java/)
[![Maven](https://img.shields.io/badge/build-Maven-C71A36)](https://maven.apache.org/)
[![CI](https://github.com/stephcstn/groupe_d_sudoku/actions/workflows/maven.yml/badge.svg)](https://github.com/stephcstn/groupe_d_sudoku/actions/workflows/maven.yml)

Projet universitaire de Sudoku réalisé en équipe dans le cadre de l’UE **Génie Logiciel**. L’application, écrite en Java 21 avec une interface JavaFX, permet de saisir une grille, de prendre des notes, de vérifier ses valeurs, de générer une grille aléatoire et de la résoudre automatiquement à l’aide de règles de déduction.

> **État du projet :** le cœur métier (grille, règles de déduction, solveur, générateur) et l’interface de jeu sont implémentés et testés. Il reste un point à finaliser : relier le bouton **RUN AUTO RESOLUTION** de l’interface au solveur (voir [Fonctionnalités et état d’avancement](#fonctionnalités-et-état-davancement)).

## Contexte et objectifs

Le projet est mené par une équipe de cinq personnes afin de mettre en pratique les principes du génie logiciel : découpage en composants, conception d’un modèle métier, tests, automatisation du build et collaboration avec Git.

Le domaine fonctionnel couvre :

- la représentation d’une grille et de ses cellules (valeur, verrouillage, notes candidates) ;
- la saisie et la vérification des valeurs selon les contraintes du Sudoku ;
- des règles de résolution déductives, de la plus simple à la plus avancée ;
- la résolution automatique et la génération de grilles ;
- une interface graphique permettant d’interagir avec la grille.

## Fonctionnalités et état d’avancement

| Domaine | État |
|---|---|
| Modèle de cellule (`Cell`) | ✅ Valeur, verrouillage, notes candidates, copie profonde, égalité |
| Modèle de grille (`Grid`) | ✅ Dimensions, accès par position 1D / ligne / colonne / bloc, validation des contraintes, notes, copie, remise à zéro, verrouillage des indices |
| Règles de déduction (`RuleApplier`) | ✅ Règles de base et règles avancées (voir [Algorithmes](#algorithmes)) |
| Solveur (`Solver`) | ✅ Application des règles choisies, retour arrière (backtracking), vérification des saisies |
| Générateur de grilles | ✅ Grille complète par backtracking aléatoire, puis retrait de valeurs jusqu’au nombre d’indices voulu |
| Interface graphique | ✅ Grille, pavé numérique, mode notes, CHECK, CLEAR, CLEAR ENTRIES, RESET GRID, GENERATE, LOCK / UNLOCK, sélection des règles |
| Résolution automatique depuis l’interface | ⚠️ Le bouton **RUN AUTO RESOLUTION** n’est pas encore relié : `SudokuCoreModel.solve` lève encore `UnsupportedOperationException` |

### Utilisation de l’interface

- **Cliquer sur une case** pour la sélectionner (sa ligne, sa colonne et son bloc sont mis en surbrillance), puis choisir un chiffre sur le **pavé numérique**.
- **NOTES** : en mode notes, le pavé ajoute ou retire des candidats au lieu de poser une valeur.
- **CLEAR** : efface la case sélectionnée (ses notes en mode notes, sa valeur sinon).
- **CHECK** : vérifie la grille, affiche en rouge les cases en conflit et indique si la grille est complète.
- **GENERATE** : génère une nouvelle grille aléatoire (30 indices) et verrouille les indices.
- **LOCK / UNLOCK** : verrouille les cases remplies (indices de départ) ou déverrouille la grille.
- **CLEAR ENTRIES** : efface uniquement les valeurs saisies par le joueur. **RESET GRID** : vide toute la grille.
- **Panneau de gauche** : choix des règles utilisées pour la résolution (« ALL RULES » ou une sélection de règles).

## Architecture logicielle

Le code est organisé sous `fr.univpoitiers` selon une séparation de type **MVC** :

```
fr.univpoitiers
├── App                       → point d’entrée JavaFX (charge views/vue.fxml)
├── app                       → couche applicative
│   ├── SudokuAppController   → contrôleur de la vue FXML (événements, rafraîchissement)
│   ├── SudokuCoreModel       → modèle applicatif : façade entre l’interface et le cœur
│   └── view
│       ├── grid              → GridView (grille, bordures de blocs, surbrillance, erreurs), CellView (valeur + notes)
│       └── pad               → PadView (pavé numérique 1..n)
├── core                      → logique métier, indépendante de JavaFX
│   ├── grid                  → Grid, Cell
│   ├── rules                 → RuleApplier (règles de déduction)
│   └── solver                → Solver, ExecutionStack, Bet
└── utils                     → Pair
```

Ressources (`src/main/resources/fr/univpoitiers`) : `views/vue.fxml` (mise en page), `css/style.css` (style), `images/` (logo, icônes de cadenas).

### Choix de conception

| Élément | Rôle et justification |
|---|---|
| Séparation `app` / `core` | Le domaine Sudoku ne dépend pas de JavaFX : il peut être testé et modifié indépendamment de l’interface. |
| `SudokuCoreModel` | Façade unique utilisée par le contrôleur : convertit les coordonnées (ligne, colonne) en positions 1D et délègue à `Grid` et `Solver`. |
| Vues découpées (`GridView`, `CellView`, `PadView`) | Composants JavaFX réutilisables, qui transmettent les clics au contrôleur par des callbacks (`BiConsumer`, `IntConsumer`). |
| `RuleApplier` | Interface de méthodes statiques : chaque règle est une fonction `Grid → boolean` (vrai si la règle a modifié la grille). |
| `Grid(Grid)` / `Cell(Cell)` | Constructeurs de copie profonde, utilisés pour sauvegarder les états de la grille pendant la résolution. |
| `ExecutionStack` + `Bet` | Pile des états de la grille et des choix faits, pour pouvoir revenir en arrière. |

## Algorithmes

### Règles de déduction (`RuleApplier`)

Les règles s’appuient sur les **notes candidates** de chaque case, calculées par `annotate` (valeurs encore absentes de la ligne, de la colonne et du bloc).

| Famille | Règles |
|---|---|
| Règles de base | *Last Free Cell* (dernière case libre d’une unité), *Last Remaining Cell* (seule place possible d’une valeur dans une unité), *Last Possible Number* (une seule note dans la case) |
| Sous-ensembles visibles | *Naked Singles / Pairs / Triples / Tuples* (`KObvious`) |
| Sous-ensembles cachés | *Hidden Singles / Pairs / Triples / Tuples* (`KHidden`) |
| Interactions bloc / ligne | *Pointing Pairs / Triples*, *Box/Line Reduction* |
| Motifs avancés | *X-Wing*, *Y-Wing*, *Swordfish* |
| Dernier recours | *FirstNaive* : pari sur une valeur candidate |

### Solveur (`Solver`)

- **`solve(grid, rules)`** : annote la grille, puis applique les règles demandées dans l’ordre. Dès qu’une règle modifie la grille, l’état précédent est empilé dans l’`ExecutionStack` et on recommence à la première règle. La résolution s’arrête quand la grille est pleine ou qu’aucune règle ne s’applique plus.
- **`backtrack_grid(grid, pos)`** : backtracking récursif case par case, avec les candidats testés dans un ordre aléatoire.
- **`checkEntries(grid, rules)`** : renvoie les cases saisies par le joueur qui violent les contraintes ou s’écartent de la solution (calculée par les règles, sinon par backtracking).
- **`generate(grid, n)`** : remplit une grille complète par backtracking aléatoire, retire des valeurs au hasard jusqu’à n’en garder que `n`, puis verrouille les indices restants.

## Stack technique et outils

| Domaine | Technologie | Détail |
|---|---|---|
| Langage | Java 21 | Niveau source et cible configuré dans Maven |
| Interface | JavaFX | Contrôles JavaFX et vue FXML |
| Build et dépendances | Apache Maven | `pom.xml` et Maven Wrapper |
| Tests | JUnit Jupiter 5 | Tests unitaires, tests de vue et tests d’acceptation |
| Documentation | Javadoc | Documentation HTML générée dans `doc/` |
| Couverture | JaCoCo | Rapport HTML de couverture (voir [Livrables](#livrables-et-rapports)) |
| Versionnement | Git et GitHub | Dépôt distant : [stephcstn/groupe_d_sudoku](https://github.com/stephcstn/groupe_d_sudoku) |
| Intégration continue | GitHub Actions et Docker | Build déclenché sur les push et sur les pull requests vers `main` |

## Organisation et travail d’équipe

Le projet est réalisé par **cinq personnes**. Le travail est versionné avec Git et hébergé sur GitHub : chaque tâche est développée sur sa propre branche (par exemple `T5.2_-_Initial_deductive_rule`, `T5.4-_-Automatic_Solver`), intégrée dans la branche `Test` par pull request, puis livrée sur `main`. Le workflow CI automatise un build Docker sur les push et sur les pull requests ciblant `main`, puis publie le JAR comme artefact GitHub Actions.

### Auteurs

| Membre / identité Git | Rôle |
|---|---|
| Stéphane Castan (`stephcstn`) | À confirmer par l’équipe |
| Thomas (`ThoCode` / `Novaito` dans l’historique) | À confirmer par l’équipe |
| `vmine0` | À confirmer par l’équipe |
| Jean | À confirmer par l’équipe |
| Mélodie Fleury | À confirmer par l’équipe |

## Prérequis

- **JDK 21** ;
- une connexion Internet lors de la première utilisation du Maven Wrapper, afin de télécharger Maven et les dépendances ;
- pour lancer l’application graphique, un environnement disposant d’un affichage graphique.

Maven est fourni par le wrapper du dépôt : il n’est pas nécessaire de l’installer séparément.

## Installation et lancement

### En ligne de commande

```bash
git clone https://github.com/stephcstn/groupe_d_sudoku.git
cd groupe_d_sudoku
./mvnw clean package
./mvnw javafx:run
```

La classe principale JavaFX est `fr.univpoitiers.App` : elle ouvre la fenêtre de jeu en plein écran.

Sous Windows, utilisez `mvnw.cmd` à la place de `./mvnw` (dans PowerShell, préfixez la commande de `.\`).

### Dans un IDE

1. Cloner le dépôt ou l’ouvrir depuis l’URL GitHub.
2. Ouvrir le fichier `pom.xml` comme projet Maven dans IntelliJ IDEA ou Eclipse.
3. Configurer un JDK 21 pour le projet et laisser l’IDE importer les dépendances Maven.
4. Exécuter `fr.univpoitiers.App`, ou lancer l’objectif Maven `javafx:run`.

## Tests

```bash
./mvnw clean test
```

| Classe de test | Ce qui est testé | Tests |
|---|---|---|
| `core.grid.CellTest` | Valeur, notes, verrouillage, copie et égalité d’une cellule | 12 |
| `core.grid.GridTest` | Dimensions, positions, contraintes, notes, copie, remise à zéro | 38 |
| `core.rules.BasicRulesTest` | Règles de base (Last Free / Remaining / Possible) | 12 |
| `core.rules.RuleApplierTest` | Règles avancées (Naked, Hidden, Pointing, X-Wing, Y-Wing, Swordfish…) | 56 |
| `core.solver.SolverTest` | Résolution d’une grille | 2 |
| `core.solver.ExecutionStackTest` | Empilement et dépilement des états | 2 |
| `app.SudokuCoreModelTest` | Modèle applicatif | 6 |
| `app.view.grid.CellViewTest` | Affichage d’une cellule et mise en page FXML | 17 |
| `acceptance.ConstraintAcceptanceTest` | Scénarios d’acceptation sur les contraintes du Sudoku | 4 |
| `AppTest` | Test applicatif minimal | 1 |

**Dernière vérification locale (5 décembre 2026) :** `clean test` a réussi avec **150 tests, 0 échec, 0 erreur**. Les 17 tests de `CellViewTest` ont besoin d’un affichage graphique : ils sont ignorés (*skipped*) quand la variable `DISPLAY` n’est pas définie, par exemple en CI ou sous macOS.

## Livrables et rapports

Les rapports générés sont fournis sous forme d’archives ZIP. Une fois décompressés, les rapports HTML s’ouvrent directement dans un navigateur, sans serveur. Gardez la structure des dossiers telle quelle : les pages utilisent les fichiers CSS, JS et images placés à côté d’elles. Les dossiers `__MACOSX/` et les fichiers `.DS_Store` sont des fichiers système macOS que vous pouvez ignorer.

| Archive | Contenu | Fichier à ouvrir |
|---|---|---|
| `src.zip` | Code source de l’application et des tests | dossier `src/` (à placer à côté de `pom.xml`) |
| `doc.zip` | Documentation Javadoc | `doc/index.html` |
| `reports.zip` | Rapport d’exécution des tests (Surefire) | `reports/surefire.html` |
| `jacoco.zip` | Rapport de couverture de code (JaCoCo) | `jacoco/index.html` |

### Javadoc (`doc/index.html`)

- **Packages** : liste des paquets ; cliquer sur un paquet affiche ses classes.
- **Classes** : description de chaque classe, de ses constructeurs, attributs et méthodes.
- **Index** et **Tree** : index alphabétique et hiérarchie des classes ; barre de recherche en haut à droite.

### Rapport de tests (`reports/surefire.html`)

- **Summary** : nombre de tests, d’erreurs, d’échecs et de tests ignorés, taux de réussite et durée.
- **Package List** et **Test Cases** : résultats par paquet puis par méthode, avec le message et la trace d’erreur en cas d’échec.

### Couverture de code (`jacoco/index.html`)

- Couverture globale, puis par paquet, par classe et par méthode.
- **Instructions** et **Branches** : pourcentage d’instructions exécutées et de branches (`if`, `switch`, boucles) parcourues par les tests.
- Code source coloré : 🟩 ligne couverte, 🟨 branche partiellement couverte, 🟥 ligne jamais exécutée.
- `jacoco.csv` / `jacoco.xml` : mêmes données au format brut.

> JaCoCo n’est pas encore déclaré dans le `pom.xml` : le rapport fourni a été généré séparément. Il n’est donc pas reproduit par `./mvnw test` ni par la CI.

## Intégration continue

Le workflow GitHub Actions `.github/workflows/maven.yml` construit l’image Docker, qui exécute `mvn clean package`, puis met le JAR généré à disposition comme artefact de workflow. Le statut des exécutions est consultable depuis le badge CI en haut de ce document.
