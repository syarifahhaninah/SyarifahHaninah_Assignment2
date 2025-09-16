package com.smartcollections;

import com.smartcollections.controller.MainController;
import com.smartcollections.service.LibraryService;
import com.smartcollections.service.PersistenceService;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Smart Collections - Media & Notes Manager
 * A comprehensive JavaFX desktop application for managing a personal library
 * of notes, PDFs, audio/video links, and text snippets.
 * 
 * Features:
 * - Rich UI with responsive event handling and animations
 * - Persistent storage via binary/object I/O
 * - Recursive file import functionality
 * - Efficient in-memory data structures (Lists, Stacks, Queues, Sets, Maps)
 * - Media preview capabilities
 * - Tag and keyword indexing
 * - Recently viewed and undo functionality
 * - Priority task queue system
 * 
 * @author Syarifah Haninah
 * @version 1.0.0
 */
public class SmartCollectionsApp extends Application {

    private static final String CSS_FILE = "/styles.css";
    private static final String CSS_DARK_FILE = "/styles-dark.css";
    private static final String WINDOW_TITLE = "Smart Collections - Media & Notes Manager";
    private static final int WINDOW_WIDTH = 1200;
    private static final int WINDOW_HEIGHT = 800;

    private MainController mainController;
    private LibraryService libraryService;
    private PersistenceService persistenceService;
    private boolean isDarkTheme = false;
    private Scene mainScene;

    @Override
    public void start(Stage primaryStage) {
        try {
            initializeServices();
            initializeControllers();
            mainScene = createMainScene();
            setupStage(primaryStage, mainScene);
            
            // Auto-backup on application exit
            primaryStage.setOnCloseRequest(e -> {
                try {
                    persistenceService.autoBackup();
                } catch (Exception ex) {
                    showErrorAlert("Backup Error", "Failed to create backup: " + ex.getMessage());
                }
            });
            
        } catch (Exception e) {
            showErrorAlert("Application Startup Error",
                         "Failed to start Smart Collections: " + e.getMessage());
        }
    }

    private void initializeServices() {
        try {
            persistenceService = new PersistenceService();
            libraryService = new LibraryService();
            
            // Load existing data
            persistenceService.loadLibrary(libraryService);
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize services", e);
        }
    }

    private void initializeControllers() {
        try {
            mainController = new MainController(libraryService, persistenceService);
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize controllers", e);
        }
    }

    private Scene createMainScene() {
        BorderPane root = new BorderPane();
        
        // Create menu bar and theme toggle
        MenuBar menuBar = createMenuBar();
        HBox topSection = new HBox();
        topSection.setAlignment(Pos.CENTER_LEFT);
        topSection.setSpacing(20);
        topSection.setPadding(new Insets(10, 15, 15, 15));
        topSection.setStyle("-fx-background-color: linear-gradient(to bottom, #ffffff, #f8f9fa); -fx-border-color: #dee2e6; -fx-border-width: 0 0 1px 0;");

        ToggleButton themeToggle = new ToggleButton("🌙 Dark Theme");
        themeToggle.setStyle("-fx-background-color: linear-gradient(to bottom, #6c757d, #545b62); -fx-text-fill: white; -fx-background-radius: 20px; -fx-padding: 8px 16px; -fx-font-weight: bold;");
        themeToggle.setOnAction(e -> toggleTheme(themeToggle, root));

        topSection.getChildren().addAll(menuBar, themeToggle);

        root.setTop(topSection);
        root.setCenter(mainController.getMainView());
        root.setPadding(new Insets(0));
        root.setStyle("-fx-background-color: linear-gradient(to bottom, #ffffff, #f8f9fa);");

        Scene scene = new Scene(root, WINDOW_WIDTH, WINDOW_HEIGHT);
        applyCssTheme(scene);

        return scene;
    }

    private MenuBar createMenuBar() {
        MenuBar menuBar = new MenuBar();
        
        // File Menu
        Menu fileMenu = new Menu("File");
        MenuItem importItem = new MenuItem("Import Folder...");
        importItem.setOnAction(e -> mainController.showImportDialog());
        
        MenuItem saveItem = new MenuItem("Save Library");
        saveItem.setOnAction(e -> {
            try {
                persistenceService.saveLibrary(libraryService);
                showInfoAlert("Save Successful", "Library saved successfully!");
            } catch (Exception ex) {
                showErrorAlert("Save Error", "Failed to save library: " + ex.getMessage());
            }
        });
        
        MenuItem exitItem = new MenuItem("Exit");
        exitItem.setOnAction(e -> {
            try {
                persistenceService.autoBackup();
                System.exit(0);
            } catch (Exception ex) {
                showErrorAlert("Exit Error", "Failed to backup before exit: " + ex.getMessage());
                System.exit(1);
            }
        });
        
        fileMenu.getItems().addAll(importItem, saveItem, exitItem);
        
        // View Menu
        Menu viewMenu = new Menu("View");
        MenuItem refreshItem = new MenuItem("Refresh");
        refreshItem.setOnAction(e -> mainController.refreshView());
        
        MenuItem clearSearchItem = new MenuItem("Clear Search");
        clearSearchItem.setOnAction(e -> mainController.clearSearch());
        
        viewMenu.getItems().addAll(refreshItem, clearSearchItem);
        
        // Help Menu
        Menu helpMenu = new Menu("Help");
        MenuItem aboutItem = new MenuItem("About");
        aboutItem.setOnAction(e -> showAboutDialog());
        
        helpMenu.getItems().add(aboutItem);
        
        menuBar.getMenus().addAll(fileMenu, viewMenu, helpMenu);
        return menuBar;
    }

    private void toggleTheme(ToggleButton themeToggle, BorderPane root) {
        isDarkTheme = !isDarkTheme;
        
        if (isDarkTheme) {
            themeToggle.setText("☀️ Light Theme");
            root.getStyleClass().add("dark-theme");
        } else {
            themeToggle.setText("🌙 Dark Theme");
            root.getStyleClass().remove("dark-theme");
        }
        
        applyCssTheme(mainScene);
    }

    private void applyCssTheme(Scene scene) {
        try {
            scene.getStylesheets().clear();
            String cssFile = isDarkTheme ? CSS_DARK_FILE : CSS_FILE;
            String cssPath = getClass().getResource(cssFile).toExternalForm();
            scene.getStylesheets().add(cssPath);
        } catch (Exception e) {
            System.err.println("Warning: Could not load CSS file: " + e.getMessage());
        }
    }

    private void setupStage(Stage primaryStage, Scene scene) {
        primaryStage.setTitle(WINDOW_TITLE);
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(WINDOW_WIDTH * 0.75);
        primaryStage.setMinHeight(WINDOW_HEIGHT * 0.75);
        primaryStage.show();
    }

    private void showAboutDialog() {
        Stage aboutStage = new Stage();
        aboutStage.setTitle("About Smart Collections");

        VBox aboutContent = new VBox(15);
        aboutContent.setPadding(new Insets(20));
        aboutContent.setAlignment(Pos.CENTER);

        Label headerLabel = new Label("Smart Collections - Media & Notes Manager");
        headerLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        Label versionLabel = new Label("Version 1.0.0 - Assessment 2 Project");
        versionLabel.setStyle("-fx-font-size: 14px;");

        Label featuresLabel = new Label("Application Features:");
        featuresLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

        Label featuresText = new Label("""
            ✓ Rich JavaFX UI with responsive layouts
            ✓ Binary/Object I/O persistence
            ✓ Recursive file import functionality
            ✓ Advanced data structures (Lists, Stacks, Queues, Sets, Maps)
            ✓ Media preview with MediaView
            ✓ Tag and keyword indexing system
            ✓ Recently viewed and undo functionality
            ✓ Priority task queue management
            ✓ Smooth animations and transitions
            ✓ Dark/Light theme support
            """);
        featuresText.setWrapText(true);

        Button closeButton = new Button("Close");
        closeButton.setOnAction(e -> aboutStage.close());

        aboutContent.getChildren().addAll(headerLabel, versionLabel, featuresLabel, featuresText, closeButton);

        Scene aboutScene = new Scene(aboutContent, 450, 400);
        applyCssTheme(aboutScene);

        aboutStage.setScene(aboutScene);
        aboutStage.show();
    }

    private void showErrorAlert(String title, String message) {
        Alert alert = new Alert(AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfoAlert(String title, String message) {
        Alert alert = new Alert(AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}