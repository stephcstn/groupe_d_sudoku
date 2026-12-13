package fr.univpoitiers.app.view.grid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.univpoitiers.App;
import java.util.Set;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.image.ImageView;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/**
 * UI and FXML integration tests for {@link CellView}, {@link GridView}.
 */
@EnabledIfEnvironmentVariable(named = "DISPLAY", matches = ".+")
class CellViewTest {

    private static final String CSS = App.class
            .getResource("css/style.css").toExternalForm();

    @BeforeAll
    static void startJavaFx() {
        Platform.startup(() -> {
        });
    }

    @AfterAll
    static void stopJavaFx() {
        Platform.exit();
    }

    @Test
    void createsExactlyTheRequestedNumberOfNoteSlots() throws Exception {
        runOnJavaFxThread(() -> {
            for (int noteCount : new int[]{1, 2, 5, 9}) {
                CellView cell = new CellView(noteCount, CSS);
                GridPane notesGrid = (GridPane) cell.getChildren().get(0);
                int expectedColumns = (int) Math.ceil(Math.sqrt(noteCount));
                int expectedRows = (int) Math.ceil((double) noteCount / expectedColumns);

                assertEquals(noteCount, notesGrid.getChildren().size());
                assertEquals(expectedColumns, notesGrid.getColumnConstraints().size());
                assertEquals(expectedRows, notesGrid.getRowConstraints().size());
                for (int index = 0; index < noteCount; index++) {
                    Node note = notesGrid.getChildren().get(index);
                    assertEquals(index % expectedColumns, gridIndex(GridPane.getColumnIndex(note)));
                    assertEquals(index / expectedColumns, gridIndex(GridPane.getRowIndex(note)));
                }
            }
            return null;
        });
    }

    @Test
    void rejectsNonPositiveNoteCount() throws Exception {
        runOnJavaFxThread(() -> {
            assertThrows(IllegalArgumentException.class, () -> new CellView(0, CSS));
            assertThrows(IllegalArgumentException.class, () -> new CellView(-1, CSS));
            return null;
        });
    }

    @Test
    void selectingACellReplacesThePreviousSelection() throws Exception {
        runOnJavaFxThread(() -> {
            GridView grid = new GridView(2, 1, CSS);
            CellView firstCell = grid.getCellAt(0, 0);
            CellView secondCell = grid.getCellAt(0, 1);

            firstCell.fireEvent(mouseClick());
            assertTrue(firstCell.isSelected());
            assertFalse(secondCell.isSelected());

            secondCell.fireEvent(mouseClick());
            assertFalse(firstCell.isSelected());
            assertTrue(secondCell.isSelected());
            return null;
        });
    }

    @Test
    void selectionHighlightsItsRowColumnAndSubgrid() throws Exception {
        runOnJavaFxThread(() -> {
            GridView grid = new GridView(9, 9, CSS);

            grid.getCellAt(0, 0).fireEvent(mouseClick());
            assertTrue(grid.getCellAt(0, 0).isSelected());
            assertFalse(grid.getCellAt(0, 0).isHighlighted());
            assertTrue(grid.getCellAt(0, 8).isHighlighted());
            assertTrue(grid.getCellAt(8, 0).isHighlighted());
            assertTrue(grid.getCellAt(2, 2).isHighlighted());
            assertFalse(grid.getCellAt(3, 3).isHighlighted());

            grid.getCellAt(4, 4).fireEvent(mouseClick());
            assertFalse(grid.getCellAt(0, 0).isSelected());
            assertFalse(grid.getCellAt(0, 0).isHighlighted());
            assertTrue(grid.getCellAt(4, 0).isHighlighted());
            assertTrue(grid.getCellAt(0, 4).isHighlighted());
            assertTrue(grid.getCellAt(3, 3).isHighlighted());
            assertFalse(grid.getCellAt(0, 8).isHighlighted());
            assertTrue(grid.getCellAt(4, 4).isSelected());

            grid.getCellAt(8, 8).fireEvent(mouseClick());
            assertFalse(grid.getCellAt(4, 4).isSelected());
            assertFalse(grid.getCellAt(4, 4).isHighlighted());
            assertTrue(grid.getCellAt(8, 7).isHighlighted());
            assertTrue(grid.getCellAt(7, 8).isHighlighted());
            assertTrue(grid.getCellAt(6, 6).isHighlighted());
            assertFalse(grid.getCellAt(5, 5).isHighlighted());
            return null;
        });
    }

    @Test
    void highlightingHandlesIncompleteBlocksOnRectangularGrids() throws Exception {
        runOnJavaFxThread(() -> {
            GridView grid = new GridView(5, 4, CSS);

            grid.getCellAt(3, 4).fireEvent(mouseClick());

            assertTrue(grid.getCellAt(3, 3).isHighlighted());
            assertTrue(grid.getCellAt(3, 0).isHighlighted());
            assertTrue(grid.getCellAt(0, 4).isHighlighted());
            assertFalse(grid.getCellAt(2, 3).isHighlighted());
            assertTrue(grid.getCellAt(3, 4).isSelected());
            return null;
        });
    }

    @Test
    void displaysValuesAndOnlyEnabledCandidateNotes() throws Exception {
        runOnJavaFxThread(() -> {
            CellView cell = new CellView(9, CSS);
            cell.setNotes(Set.of(2, 8));
            assertTrue(cell.hasNote(2));
            assertFalse(cell.hasNote(1));
            assertTrue(cell.hasNote(8));

            cell.setValue(5);
            cell.setNotes(Set.of());
            assertEquals(5, cell.getValue());
            assertFalse(cell.hasNote(2));
            cell.setValue(0);
            assertEquals(0, cell.getValue());
            assertThrows(IllegalArgumentException.class, () -> cell.setValue(10));
            Set<Integer> invalidNotes = Set.of(0);
            assertThrows(IllegalArgumentException.class, () -> cell.setNotes(invalidNotes));
            return null;
        });
    }

//    @Test
//    void fxmlLaysOutDigitPadWithExpectedSpacing() throws Exception {
//        runOnJavaFxThread(() -> {
//            FxmlUi ui = loadFxmlUi();
//
//            assertEquals(8.0, ui.pad().getHgap(), 0.0);
//            assertEquals(8.0, ui.pad().getVgap(), 0.0);
//            assertEquals(14.0, ui.padControls().getSpacing(), 0.0);
//            return null;
//        });
//    }

//    @Test
//    void fxmlIgnoresDigitsAndClearWithoutSelection() throws Exception {
//        runOnJavaFxThread(() -> {
//            FxmlUi ui = loadFxmlUi();
//            Button seven = digitButton(ui.pad(), 7);
//
//            seven.fire();
//            ui.notesMode().setSelected(true);
//            seven.fire();
//            ui.clear().fire();
//
//            assertEquals(0, ui.firstCell().getValue());
//            assertFalse(ui.firstCell().hasNote(7));
//            return null;
//        });
//    }

//    @Test
//    void fxmlStylesSelectedAndRelatedCells() throws Exception {
//        runOnJavaFxThread(() -> {
//            FxmlUi ui = loadFxmlUi();
//            Scene scene = new Scene(ui.root());
//
//            ui.firstCell().fireEvent(mouseClick());
//            scene.getRoot().applyCss();
//
//            assertEquals(Color.web("#e6c6bd"), ui.firstCell().getBackground().getFills().get(0).getFill());
//            assertEquals(Color.web("#efe7dd"), ui.secondCell().getBackground().getFills().get(0).getFill());
//            return null;
//        });
//    }

//    @Test
//    void fxmlNotesModeTogglesCandidatesOfSelectedCellOnly() throws Exception {
//        runOnJavaFxThread(() -> {
//            FxmlUi ui = loadFxmlUi();
//            Button one = digitButton(ui.pad(), 1);
//            Button two = digitButton(ui.pad(), 2);
//            Button seven = digitButton(ui.pad(), 7);
//            ui.notesMode().setSelected(true);
//            ui.firstCell().fireEvent(mouseClick());
//
//            seven.fire();
//            assertTrue(ui.firstCell().hasNote(7));
//            seven.fire();
//            assertFalse(ui.firstCell().hasNote(7));
//
//            seven.fire();
//            two.fire();
//            assertTrue(ui.firstCell().hasNote(7));
//            assertTrue(ui.firstCell().hasNote(2));
//
//            ui.secondCell().fireEvent(mouseClick());
//            one.fire();
//            assertTrue(ui.secondCell().hasNote(1));
//            assertTrue(ui.firstCell().hasNote(7));
//            return null;
//        });
//    }

//    @Test
//    void fxmlValueKeepsNotesAndNotesModeShowsOnlyNotes() throws Exception {
//        runOnJavaFxThread(() -> {
//            FxmlUi ui = loadFxmlUi();
//            Button two = digitButton(ui.pad(), 2);
//            Button seven = digitButton(ui.pad(), 7);
//            ui.firstCell().fireEvent(mouseClick());
//            ui.notesMode().setSelected(true);
//            seven.fire();
//
//            ui.notesMode().setSelected(false);
//            seven.fire();
//            assertEquals(7, ui.firstCell().getValue(), "hors mode notes, la valeur est affichée");
//            assertFalse(ui.firstCell().hasNote(7), "hors mode notes, les notes d'une case remplie sont masquées");
//
//            ui.notesMode().setSelected(true);
//            assertEquals(0, ui.firstCell().getValue(), "en mode notes, la valeur est masquée");
//            assertTrue(ui.firstCell().hasNote(7), "la note saisie avant la valeur est conservée");
//
//            two.fire();
//            assertTrue(ui.firstCell().hasNote(2), "on peut ajouter une note à une case remplie");
//
//            ui.notesMode().setSelected(false);
//            assertEquals(7, ui.firstCell().getValue());
//            assertFalse(ui.firstCell().hasNote(2));
//            return null;
//        });
//    }

//    @Test
//    void fxmlClearEmptiesOnlyTheSelectedCell() throws Exception {
//        runOnJavaFxThread(() -> {
//            FxmlUi ui = loadFxmlUi();
//            Button one = digitButton(ui.pad(), 1);
//            Button two = digitButton(ui.pad(), 2);
//            Button seven = digitButton(ui.pad(), 7);
//            ui.notesMode().setSelected(true);
//            ui.secondCell().fireEvent(mouseClick());
//            one.fire();
//            ui.firstCell().fireEvent(mouseClick());
//            seven.fire();
//            two.fire();
//            ui.notesMode().setSelected(false);
//            seven.fire();
//
//            ui.clear().fire();
//            assertEquals(0, ui.firstCell().getValue(), "hors mode notes, Effacer vide la valeur");
//            assertTrue(ui.firstCell().hasNote(7), "hors mode notes, Effacer conserve les notes");
//            assertTrue(ui.firstCell().hasNote(2));
//            assertTrue(ui.secondCell().hasNote(1));
//
//            seven.fire();
//            ui.notesMode().setSelected(true);
//            ui.clear().fire();
//            assertFalse(ui.firstCell().hasNote(7), "en mode notes, Effacer vide les notes");
//            assertFalse(ui.firstCell().hasNote(2));
//            assertTrue(ui.secondCell().hasNote(1), "seule la case sélectionnée est effacée");
//
//            ui.notesMode().setSelected(false);
//            assertEquals(7, ui.firstCell().getValue(), "en mode notes, Effacer conserve la valeur");
//            return null;
//        });
//    }

//    @Test
//    void fxmlNotesCanBeAddedNextToAFilledCell() throws Exception {
//        runOnJavaFxThread(() -> {
//            FxmlUi ui = loadFxmlUi();
//            ui.firstCell().fireEvent(mouseClick());
////            digitButton(ui.pad(), 7).fire();
//
//            ui.secondCell().fireEvent(mouseClick());
//            ui.notesMode().setSelected(true);
////            digitButton(ui.pad(), 2).fire();
//
//            assertEquals(7, ui.firstCell().getValue(), "le mode notes ne masque pas la valeur des autres cases");
//            assertTrue(ui.secondCell().hasNote(2));
//
//            ui.firstCell().fireEvent(mouseClick());
//            assertEquals(0, ui.firstCell().getValue(), "la case sélectionnée en mode notes masque sa valeur");
//            assertTrue(ui.secondCell().hasNote(2), "la case vide quittée affiche toujours ses notes");
//            return null;
//        });
//    }

//    @Test
//    void fxmlResetClearsGridButKeepsSelectionAndNotesMode() throws Exception {
//        runOnJavaFxThread(() -> {
//            FxmlUi ui = loadFxmlUi();
//            Button seven = digitButton(ui.pad(), 7);
//            ui.firstCell().fireEvent(mouseClick());
//            seven.fire();
//            ui.secondCell().fireEvent(mouseClick());
//            ui.notesMode().setSelected(true);
//            digitButton(ui.pad(), 2).fire();
//            ui.firstCell().fireEvent(mouseClick());
//
//            ui.reset().fire();
//            assertTrue(ui.firstCell().isSelected());
//            assertTrue(ui.notesMode().isSelected());
//            for (int row = 0; row < 9; row++) {
//                for (int column = 0; column < 9; column++) {
//                    CellView cell = ui.grid().getCellAt(row, column);
//                    assertEquals(0, cell.getValue());
//                    for (int digit = 1; digit <= 9; digit++) {
//                        assertFalse(cell.hasNote(digit));
//                    }
//                }
//            }
//
//            seven.fire();
//            assertTrue(ui.firstCell().hasNote(7));
//            return null;
//        });
//    }

    @Test
    void fxmlLockButtonUsesModelAndUpdatesItsIcon() throws Exception {
        runOnJavaFxThread(() -> {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("views/vue.fxml"));
            Parent root = loader.load();
            ScrollPane gridScroll = (ScrollPane) ((BorderPane) root.lookup("#centerPane")).getCenter();
        GridView grid = (GridView) ((StackPane) gridScroll.getContent()).getChildren().get(0);
            Button lockButton = (Button) root.lookup("#lockGridButton");
            Button clearButton = (Button) root.lookup("#clearButton");
            Button resetButton = (Button) root.lookup("#resetGridButton");
            ImageView lockIcon = (ImageView) root.lookup("#lockIcon");
//            PadView pad = (PadView) ((VBox) ((BorderPane) root.lookup("#rightPane")).getCenter()).getChildren().get(0);
            CellView firstCell = grid.getCellAt(0, 0);
            CellView secondCell = grid.getCellAt(0, 1);

            assertEquals("UNLOCK", lockButton.getText());
            assertTrue(lockIcon.getImage().getUrl().endsWith("Cadenas-ouvert-vert.png"));

            firstCell.fireEvent(mouseClick());
//            digitButton(pad, 4).fire();
            lockButton.fire();
            assertEquals("LOCK", lockButton.getText());
            assertTrue(lockIcon.getImage().getUrl().endsWith("Cadenas-ferme-rouge.png"));

//            digitButton(pad, 7).fire();
            assertEquals(4, firstCell.getValue());
            clearButton.fire();
            assertEquals(4, firstCell.getValue());

            secondCell.fireEvent(mouseClick());
//            digitButton(pad, 2).fire();
            assertEquals(2, secondCell.getValue());

            lockButton.fire();
            assertEquals("UNLOCK", lockButton.getText());
            assertTrue(lockIcon.getImage().getUrl().endsWith("Cadenas-ouvert-vert.png"));
            firstCell.fireEvent(mouseClick());
//            digitButton(pad, 7).fire();
            assertEquals(7, firstCell.getValue());

            resetButton.fire();
            assertEquals("UNLOCK", lockButton.getText());
            assertTrue(lockIcon.getImage().getUrl().endsWith("Cadenas-ouvert-vert.png"));
            assertEquals(0, firstCell.getValue());
            assertEquals(0, secondCell.getValue());
            return null;
        });
    }

    @Test
    void lockedStateTogglesTheLockedStyleClass() throws Exception {
        runOnJavaFxThread(() -> {
            CellView cell = new CellView(9, CSS);

            cell.setLocked(true);
            cell.setLocked(true);
            assertTrue(cell.isLocked());
            assertEquals(1, cell.getStyleClass().stream()
                    .filter(CellView.LOCKED_STYLE_CLASS::equals).count());

            cell.setLocked(false);
            assertFalse(cell.isLocked());
            assertFalse(cell.getStyleClass().contains(CellView.LOCKED_STYLE_CLASS));
            return null;
        });
    }

    @Test
    void gridUsesWidthForColumnsAndHeightForRows() throws Exception {
        runOnJavaFxThread(() -> {
            GridView grid = new GridView(3, 5, CSS);

            assertEquals(15, grid.getChildren().size());
            for (int index = 0; index < grid.getChildren().size(); index++) {
                Node cell = grid.getChildren().get(index);
                assertEquals(index % 3, gridIndex(GridPane.getColumnIndex(cell)));
                assertEquals(index / 3, gridIndex(GridPane.getRowIndex(cell)));
            }
            return null;
        });
    }

    @Test
    void rejectsNonPositiveGridDimensions() throws Exception {
        runOnJavaFxThread(() -> {
            assertThrows(IllegalArgumentException.class, () -> new GridView(0, 3, CSS));
            assertThrows(IllegalArgumentException.class, () -> new GridView(3, 0, CSS));
            return null;
        });
    }

    /** Elements of the interface loaded from {@code vue.fxml}, used by the FXML tests. */
//    private record FxmlUi(Parent root, GridView grid, VBox padControls, PadView pad,
//                          CheckBox notesMode, Button clear, Button reset) {
//
//        CellView firstCell() {
//            return grid.getCellAt(0, 0);
//        }
//
//        CellView secondCell() {
//            return grid.getCellAt(0, 1);
//        }
//    }

    @Test
    void gridFitsTheAvailableSpaceWithinBounds() throws Exception {
        runOnJavaFxThread(() -> {
            GridView small = new GridView(9, 9, CSS);
            small.fitTo(900, 450);
            assertEquals(50.0, small.getCellSize());
            assertEquals(50.0, small.getCellAt(4, 4).getPrefWidth());

            small.fitTo(5000, 5000);
            assertEquals(GridView.MAX_CELL_SIZE_PX, small.getCellSize());

            GridView large = new GridView(64, 64, CSS);
            large.fitTo(600, 600);
            assertEquals(GridView.MIN_CELL_SIZE_PX, large.getCellSize());
            return null;
        });
    }

    @Test
    void cellScalesItsFontsAndHidesUnreadableNotes() throws Exception {
        runOnJavaFxThread(() -> {
            CellView cell = new CellView(9, CSS);
            cell.setCellSize(60);
            assertTrue(cell.areNotesVisible());
            assertEquals(60.0, cell.getPrefWidth());

            CellView crowded = new CellView(16, CSS);
            crowded.setCellSize(22);
            assertFalse(crowded.areNotesVisible());
            crowded.setCellSize(60);
            assertTrue(crowded.areNotesVisible());
            return null;
        });
    }

//    private static FxmlUi loadFxmlUi() throws java.io.IOException {
//        Parent root = new FXMLLoader(App.class.getResource("views/vue.fxml")).load();
//        ScrollPane gridScroll = (ScrollPane) ((BorderPane) root.lookup("#centerPane")).getCenter();
//        GridView grid = (GridView) ((StackPane) gridScroll.getContent()).getChildren().get(0);
//        VBox padControls = (VBox) ((BorderPane) root.lookup("#rightPane")).getCenter();
//        PadView pad = (PadView) padControls.getChildren().get(0);
//        return new FxmlUi(root, grid, padControls, pad,
//                (CheckBox) root.lookup("#notesMode"),
//                (Button) root.lookup("#clearButton"),
//                (Button) root.lookup("#resetGridButton"));
//    }

    private static MouseEvent mouseClick() {
        return new MouseEvent(MouseEvent.MOUSE_CLICKED, 1, 1, 1, 1, MouseButton.PRIMARY, 1,
                false, false, false, false, false, false, false, false, false, true, null);
    }

    private static int gridIndex(Integer index) {
        return index == null ? 0 : index;
    }

//    private static Button digitButton(PadView pad, int digit) {
//        return pad.getChildren().stream()
//                .filter(Button.class::isInstance)
//                .map(Button.class::cast)
//                .filter(button -> button.getText().equals(Integer.toString(digit)))
//                .findFirst()
//                .orElseThrow();
//    }

    private static <T> T runOnJavaFxThread(java.util.concurrent.Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        return task.get(30, TimeUnit.SECONDS);
    }
}