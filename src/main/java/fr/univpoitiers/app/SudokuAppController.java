package fr.univpoitiers.app;

import fr.univpoitiers.App;
import fr.univpoitiers.app.view.grid.CellView;
import fr.univpoitiers.app.view.grid.GridView;
import java.net.URL;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;
import javafx.beans.Observable;
import javafx.fxml.FXML;
import javafx.geometry.Bounds;
import javafx.scene.control.*;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Controller of the main view ({@code vue.fxml}): connects the grid, the number pad,
 * the notes mode, the lock and the rule selection to the {@link SudokuCoreModel}.
 */
public class SudokuAppController {

    private static final Logger LOGGER = Logger.getLogger(SudokuAppController.class.getName());

    private int currentWidth = 9;
    private int currentHeight = 9;
    private int maxDigit = 9;

    private static final String CSS_PATH = "css/style.css";
    private static final String LOCKED_ICON_PATH = "images/Cadenas-ferme-rouge.png";
    private static final String UNLOCKED_ICON_PATH = "images/Cadenas-ouvert-vert.png";

    @FXML public Button checkButton;
    @FXML Label errorLabel;
    @FXML private CheckBox checkAllRules;
    @FXML private CheckBox checkLastFreeCell;
    @FXML private CheckBox checkLastRemainingCell;
    @FXML private CheckBox checkLastPossibleNumber;
    @FXML private CheckBox checkNakedSingles;
    @FXML private CheckBox checkNakedPairs;
    @FXML private CheckBox checkNakedTriples;
    @FXML private CheckBox checkNakedTuples;
    @FXML private CheckBox checkHiddenSingles;
    @FXML private CheckBox checkHiddenPairs;
    @FXML private CheckBox checkHiddenTriples;
    @FXML private CheckBox checkHiddenTuples;
    @FXML private CheckBox checkPointingPairs;
    @FXML private CheckBox checkPointingTriples;
    @FXML private CheckBox checkBoxReduction;
    @FXML private CheckBox checkYWing;
    @FXML private CheckBox checkXWing;
    @FXML private CheckBox checkSwordFish;

    @FXML private SplitMenuButton gridSize;
    @FXML private TextField fieldValue;
    @FXML private Button runAutoResolution;
    @FXML private CheckBox notesMode;
    @FXML private CheckBox diagonalMode;
    @FXML private RadioButton autoNoteMode;
    @FXML private VBox padControls;
    @FXML private Button lockGridButton;
    @FXML private ImageView lockIcon;
    @FXML private BorderPane centerPane;

    private SudokuCoreModel coreModel;
    private GridView gridView;

    /** Scrollable area holding the grid: scrolling is only needed for very large grids. */
    private ScrollPane gridScroll;

    /** Free space kept around the grid, in pixels. */
    private static final double GRID_MARGIN_PX = 8.0;
    private Image lockedIcon;
    private Image unlockedIcon;

    private int selectedRow = -1;
    private int selectedColumn = -1;

    private boolean isUpdating = false;

    /**
     * Creates the model and the grid, inserts the grid and the pad into the view, then sets up
     * the notes mode, the lock display and the rule selection. Called by JavaFX after the
     * {@code @FXML} fields have been injected.
     */
    @FXML
    public void initialize() {
        coreModel = new SudokuCoreModel();

        lockedIcon = loadIcon(LOCKED_ICON_PATH);
        unlockedIcon = loadIcon(UNLOCKED_ICON_PATH);

        notesMode.selectedProperty().addListener((observable, oldValue, newValue) -> {
            if (hasSelection()) {
                refreshCell(selectedRow, selectedColumn);
            }
        });

        setupGridArea();
        setupGridSizeMenu();
        changeGridSize(9, 9);

        // En mode automatique, les notes sont calculées : la saisie manuelle des notes est bloquée.
        notesMode.disableProperty().bind(autoNoteMode.selectedProperty());
        autoNoteMode.selectedProperty().addListener((observable, oldValue, newValue) -> {
            if (Boolean.TRUE.equals(newValue)) {
                notesMode.setSelected(false);
                coreModel.updateAllNotes();
                refreshAllCells();
            }
        });

        diagonalMode.selectedProperty().addListener((observable, oldValue, newValue) -> {
            coreModel.setDiagonalMode(Boolean.TRUE.equals(newValue));
            gridView.clearErrors();
            errorLabel.setText("");
            updateNotesIfAuto();
            refreshAllCells();
        });

        setupRuleSelection();
        updateLockDisplay();
    }

    private void setupGridSizeMenu() {
        // Si les MenuItem sont déjà dans le FXML, on parcourt gridSize.getItems()
        for (MenuItem item : gridSize.getItems()) {
            item.setOnAction(event -> {
                String[] parts = item.getText().toLowerCase().split("x");
                int width = Integer.parseInt(parts[0].trim());
                int height = Integer.parseInt(parts[1].trim());
                changeGridSize(width, height);
            });
        }
    }

    /**
     * Places a scrollable area in the center of the view; the grid is resized
     * every time the visible part of that area changes.
     */
    private void setupGridArea() {
        gridScroll = new ScrollPane();
        gridScroll.setFitToWidth(true);
        gridScroll.setFitToHeight(true);
        gridScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        gridScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        gridScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        gridScroll.viewportBoundsProperty().addListener((observable, oldBounds, newBounds) -> fitGrid());
        centerPane.setCenter(gridScroll);
    }

    /**
     * Resizes the grid to the visible part of the scrollable area.
     */
    private void fitGrid() {
        if (gridView != null) {
            Bounds viewport = gridScroll.getViewportBounds();
            gridView.fitTo(viewport.getWidth() - 2 * GRID_MARGIN_PX,
                    viewport.getHeight() - 2 * GRID_MARGIN_PX);
        }
    }

    private void changeGridSize(int width, int height) {
        this.currentWidth = width;
        this.currentHeight = height;
        this.maxDigit = Math.max(width, height);
        this.selectedRow = -1;
        this.selectedColumn = -1;

        gridSize.setText(width + "x" + height);
        coreModel.createGrid(width, height);
        coreModel.setDiagonalMode(diagonalMode.isSelected());

        URL cssUrl = Objects.requireNonNull(App.class.getResource(CSS_PATH),
                "Feuille de style introuvable : " + CSS_PATH);
        gridView = new GridView(width, height, cssUrl.toExternalForm(), this::selectCell);
        gridScroll.setContent(new StackPane(gridView));
        fitGrid();

        errorLabel.setText("");
        updateLockDisplay();
    }

    public static OptionalInt parseInteger(TextField field) {
        String fieldString = field.getText();
        if (fieldString == null) {
            return OptionalInt.empty();
        }
        fieldString = fieldString.trim();
        if (fieldString.isEmpty()) {
            return OptionalInt.empty();
        }
        try {
            return OptionalInt.of(Integer.parseInt(fieldString));
        } catch (NumberFormatException e) {
            return OptionalInt.empty();
        }
    }

    // ------------------------------------------------------------------------------------------
    // Interactions
    // ------------------------------------------------------------------------------------------

    /**
     * Selects a cell and refreshes the display of the previous and the new cell,
     * because the notes mode only applies to the selected cell.
     *
     * @param row    row of the cell, starting at 0
     * @param column column of the cell, starting at 0
     */
    private void selectCell(int row, int column) {
        int previousRow = selectedRow;
        int previousColumn = selectedColumn;
        selectedRow = row;
        selectedColumn = column;
        if (previousRow >= 0 && previousColumn >= 0) {
            refreshCell(previousRow, previousColumn);
        }
        refreshCell(row, column);
    }

    /**
     * Applies a digit from the pad to the selected cell: in notes mode, adds or removes the
     * note; otherwise, enters the value. The notes of the cell are kept. Does nothing if
     * no cell is selected or if the cell is locked.
     *
     * @param digit the chosen digit, starting at 1
     */
    private void handleDigit(int digit) {
        if (!hasSelection() || coreModel.isCellLocked(selectedColumn, selectedRow)) {
            return;
        }

        if (notesMode.isSelected()) {
            coreModel.toggleNote(digit, selectedColumn, selectedRow);
        } else {
            if (!coreModel.input(digit, selectedColumn, selectedRow)) {
                return;
            }
            gridView.clearErrors();
            errorLabel.setText("");
            if (autoNoteMode.isSelected()) {
                coreModel.updateAllNotes();
                refreshAllCells();
                return;
            }
        }
        refreshCell(selectedRow, selectedColumn);
    }

    /**
     * Clears the selected cell according to the mode: its notes in notes mode, its value otherwise.
     */
    @FXML
    private void clearSelectedCell() {
        if (!hasSelection() || coreModel.isCellLocked(selectedColumn, selectedRow)) {
            return;
        }
        if (notesMode.isSelected()) {
            coreModel.clearCellNotes(selectedColumn, selectedRow);
        } else {
            if (!coreModel.input(0, selectedColumn, selectedRow)) {
                return;
            }
            gridView.clearErrors();
            errorLabel.setText("");
            if (autoNoteMode.isSelected()) {
                coreModel.updateAllNotes();
                refreshAllCells();
                return;
            }
        }
        refreshCell(selectedRow, selectedColumn);
    }

    /**
     * Resets the grid and refreshes every cell and the lock display.
     */
    @FXML
    private void resetGrid() {
        coreModel.resetGrid();
        coreModel.setDiagonalMode(diagonalMode.isSelected());
        gridView.clearErrors();
        errorLabel.setText("");
        updateNotesIfAuto();
        refreshAllCells();
        updateLockDisplay();
    }

    /**
     * Locks the filled cells, or unlocks the whole grid if it is already locked.
     */
    @FXML
    private void toggleGridLock() {
        if (coreModel.isGridLocked()) {
            coreModel.unlockGrid();
        } else {
            coreModel.lockFilledCells();
        }
        refreshAllCells();
        updateLockDisplay();
    }

    /**
     *
     */
    @FXML
    private void onConfirmValue() {
        OptionalInt value = parseInteger(fieldValue);
        boolean isValid = value.isPresent();
        errorLabel.setText("");
        if (value.isPresent()) {
            handleDigit(value.getAsInt());
        }
        if (!isValid) errorLabel.setText("Value has to be an integer between 1 and the max size of the grid.");
        fieldValue.setText("");
    }

    // ------------------------------------------------------------------------------------------
    // Affichage
    // ------------------------------------------------------------------------------------------

    /**
     * Updates the text and the icon of the lock button according to the state of the grid.
     */
    private void updateLockDisplay() {
        boolean locked = coreModel.isGridLocked();
        lockGridButton.setText(locked ? "UNLOCK" : "LOCK");
        Image icon = locked ? lockedIcon : unlockedIcon;
        if (icon != null) {
            lockIcon.setImage(icon);
        }
    }

    /**
     * Loads an icon from the application resources.
     *
     * @param path path relative to the {@link App} class
     * @return the loaded image, or {@code null} if the resource cannot be found
     */
    private Image loadIcon(String path) {
        URL url = App.class.getResource(path);
        if (url == null) {
            LOGGER.log(Level.WARNING, "Icône introuvable : {0}", path);
            return null;
        }
        return new Image(url.toExternalForm());
    }

    /**
     * Recomputes the notes of every empty cell when the automatic notes mode is on.
     * The caller is responsible for refreshing the display.
     */
    private void updateNotesIfAuto() {
        if (autoNoteMode.isSelected()) {
            coreModel.updateAllNotes();
        }
    }

    /**
     * Tells whether a cell is selected.
     *
     * @return true if a cell is selected
     */
    private boolean hasSelection() {
        return selectedRow >= 0 && selectedColumn >= 0;
    }

    /**
     * Refreshes the display of every cell of the grid.
     */
    private void refreshAllCells() {
        for (int row = 0; row < currentHeight; row++) {
            for (int column = 0; column < currentWidth; column++) {
                refreshCell(row, column);
            }
        }
    }

    /**
     * Refreshes the display of a cell: in notes mode, the selected cell only shows its notes;
     * the other cells show their value, and their notes only when they are empty.
     *
     * @param row    row of the cell, starting at 0
     * @param column column of the cell, starting at 0
     */
    private void refreshCell(int row, int column) {
        CellView cellView = gridView.getCellAt(row, column);
        int value = coreModel.getNumber(column, row);
        boolean notesOnly = notesMode.isSelected() && row == selectedRow && column == selectedColumn;
        boolean showNotes = notesOnly || value == 0;
        cellView.setValue(notesOnly ? 0 : value);
        cellView.setLocked(coreModel.isCellLocked(column, row));
        cellView.setNotes(showNotes ? visibleNotes(row, column) : Set.of());
    }

    /**
     * Returns the active notes of a cell.
     *
     * @param row    row of the cell, starting at 0
     * @param column column of the cell, starting at 0
     * @return the noted digits, starting at 1
     */
    private Set<Integer> visibleNotes(int row, int column) {
        Set<Integer> visible = new HashSet<>();
        for (int digit = 1; digit <= maxDigit; digit++) {
            if (coreModel.getNote(digit, column, row)) {
                visible.add(digit);
            }
        }
        return visible;
    }

    // ------------------------------------------------------------------------------------------
    // Règles de résolution
    // ------------------------------------------------------------------------------------------

    /**
     * Returns the check boxes of the individual rules (all of them except "all rules").
     *
     * @return the list of rule check boxes
     */
    private List<CheckBox> individualRules() {
        return List.of(
                checkLastFreeCell, checkLastRemainingCell, checkLastPossibleNumber,
                checkNakedSingles, checkNakedPairs, checkNakedTriples, checkNakedTuples,
                checkHiddenSingles, checkHiddenPairs, checkHiddenTriples, checkHiddenTuples,
                checkPointingPairs, checkPointingTriples, checkBoxReduction,
                checkXWing, checkYWing, checkSwordFish
        );
    }

    /**
     * Sets up the rule selection: checking "all rules" unchecks the individual rules
     * and vice versa, and the solve button stays disabled as long as
     * no rule is checked.
     */
    private void setupRuleSelection() {
        List<CheckBox> rules = individualRules();

        checkAllRules.selectedProperty().addListener((observable, oldValue, newValue) -> {
            if (isUpdating || !Boolean.TRUE.equals(newValue)) {
                return;
            }
            isUpdating = true;
            rules.forEach(rule -> rule.setSelected(false));
            isUpdating = false;
        });

        for (CheckBox rule : rules) {
            rule.selectedProperty().addListener((observable, oldValue, newValue) -> {
                if (isUpdating || !Boolean.TRUE.equals(newValue)) {
                    return;
                }
                isUpdating = true;
                checkAllRules.setSelected(false);
                isUpdating = false;
            });
        }

        List<CheckBox> allCheckBoxes = new ArrayList<>(rules);
        allCheckBoxes.add(checkAllRules);
        Observable[] dependencies = allCheckBoxes.stream()
                .map(CheckBox::selectedProperty)
                .toArray(Observable[]::new);
    }

    /**
     * Checks the current grid for direct rule conflicts and solvability, highlighting
     * erroneous cells and updating the status label accordingly.
     */
    @FXML
    public void onCheckButtonClick() {
        gridView.clearErrors();

        // 1. Vérification des conflits directs (doublon sur ligne, colonne ou bloc)
        int[] directConflicts = coreModel.checkValidValues();
        if (directConflicts.length > 0) {
            errorLabel.setStyle("-fx-text-fill: #c62828;");
            for (int pos : directConflicts) {
                int[] rowColumn = coreModel.getRowAndColumn(pos);
                gridView.highlightError(rowColumn[0], rowColumn[1]);
            }
            errorLabel.setText(directConflicts.length + " conflit(s) direct(s) : chiffre déjà présent sur la ligne, colonne ou région (ou diagonale si le mode est activé).");
            return;
        }

        // 2. Aucun doublon direct : on vérifie si la grille reste solvable
        int[] rules = new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11};
        int[] unsolvablePositions = coreModel.checkValidValues(rules);

        if (unsolvablePositions.length == 0) {
            errorLabel.setStyle("-fx-text-fill: #2e7d32;");
            if (coreModel.isGridComplete()) {
                errorLabel.setText("Félicitations ! La grille est complète et valide.");
            } else {
                errorLabel.setText("Aucune erreur : la grille est solvable, continue !");
            }
        } else {
            errorLabel.setStyle("-fx-text-fill: #c62828;");
            for (int pos : unsolvablePositions) {
                if (pos >= 0) {
                    int[] rowColumn = coreModel.getRowAndColumn(pos);
                    gridView.highlightError(rowColumn[0], rowColumn[1]);
                }
            }
            errorLabel.setText("Grille insolvable (0 solution) : certaines valeurs posées mènent à une impasse.");
        }
    }

    /**
     * Generates a new grid with 30 clues and refreshes the view.
     */
    @FXML
    private void onGenerateClick() {
        coreModel.generateGrid(30);
        gridView.clearErrors();
        errorLabel.setText("");
        updateNotesIfAuto();
        refreshAllCells();
        updateLockDisplay();
    }

    /**
     * Clears all unlocked player entries from the grid and refreshes the display.
     */
    @FXML
    private void clearGrid() {
        coreModel.clearGrid();
        gridView.clearErrors();
        errorLabel.setText("");
        updateNotesIfAuto();
        refreshAllCells();
        updateLockDisplay();
    }

    /**
     * Collects the identifiers of the deduction rules currently selected in the UI.
     *
     * @return an array of rule identifiers to pass to the solver
     */
    private int[] getSelectedRules() {
        if (checkAllRules.isSelected()) {
            return new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11};
        }

        List<Integer> selected = new ArrayList<>();
        if (checkLastFreeCell.isSelected()) selected.add(0);
        if (checkLastRemainingCell.isSelected()) selected.add(1);
        if (checkLastPossibleNumber.isSelected()) selected.add(2);
        if (checkNakedSingles.isSelected() || checkHiddenSingles.isSelected()) selected.add(3);
        if (checkNakedPairs.isSelected() || checkNakedTriples.isSelected() || checkNakedTuples.isSelected()) selected.add(4);
        if (checkHiddenPairs.isSelected() || checkHiddenTriples.isSelected() || checkHiddenTuples.isSelected()) selected.add(5);
        if (checkPointingPairs.isSelected()) selected.add(6);
        if (checkPointingTriples.isSelected()) selected.add(7);
        if (checkSwordFish.isSelected()) selected.add(8);
        if (checkXWing.isSelected()) selected.add(9);
        if (checkYWing.isSelected()) selected.add(10);
        selected.add(11);

        return selected.stream().mapToInt(Integer::intValue).toArray();
    }

    /**
     * Runs the automatic solver with the selected deduction rules and updates the UI
     * with the resulting grid and status message.
     */
    @FXML
    private void onAutoResolutionClick() {
        gridView.clearErrors();
        int[] rules = getSelectedRules();
        boolean solved = coreModel.solve(rules);

        updateNotesIfAuto();
        refreshAllCells();
        updateLockDisplay();

        if (solved) {
            errorLabel.setStyle("-fx-text-fill: #2e7d32;");
            errorLabel.setText("Grille résolue automatiquement !");
        } else {
            errorLabel.setStyle("-fx-text-fill: #c62828;");
            errorLabel.setText("Impossible de terminer la grille avec les règles sélectionnées.");
        }
    }
}