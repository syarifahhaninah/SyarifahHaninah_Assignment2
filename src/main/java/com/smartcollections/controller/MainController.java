package com.smartcollections.controller;

import com.smartcollections.model.Category;
import com.smartcollections.model.Item;
import com.smartcollections.service.FileImportService;
import com.smartcollections.service.LibraryService;
import com.smartcollections.service.PersistenceService;
import com.smartcollections.util.AnimationUtils;
import com.smartcollections.view.ItemDetailView;
import com.smartcollections.view.MediaPreviewView;

import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * Main controller for the Smart Collections application.
 * 
 * Implements the primary UI following MVC pattern with:
 * - BorderPane layout for professional application structure
 * - TableView for main item display with sorting/filtering
 * - Detail pane with editable fields for CRUD operations
 * - Search and filter functionality with real-time updates
 * - Task management with priority queue
 * - Recently viewed navigation
 * - Undo/redo functionality
 * 
 * Follows the design patterns from Lab 1:
 * - Clear separation of concerns
 * - Event-driven programming with lambdas
 * - Property binding for reactive UI
 * - Comprehensive error handling
 * 
 * @author Syarifah Haninah
 */
@SuppressWarnings("unchecked")
public class MainController {
    
    private final LibraryService libraryService;
    private final PersistenceService persistenceService;
    private final FileImportService fileImportService;
    
    // Main UI components
    private BorderPane mainView;
    private TableView<Item> itemsTable;
    private ObservableList<Item> itemsData;
    private TextField searchField;
    private ComboBox<Category> categoryFilter;
    private ComboBox<String> tagFilter;
    
    // Detail pane components
    private ItemDetailView itemDetailView;
    private MediaPreviewView mediaPreviewView;
    
    // Task management components
    private ListView<com.smartcollections.model.Task> tasksList;
    private ObservableList<com.smartcollections.model.Task> tasksData;
    
    // Recently viewed components
    private ListView<Item> recentlyViewedList;
    private ObservableList<Item> recentlyViewedData;
    
    // Status and control components
    private Label statusLabel;
    private Button undoButton;
    private Button importButton;
    private ProgressBar importProgressBar;
    
    // Current selection
    private Item selectedItem;
    
    /**
     * Creates a new MainController.
     * 
     * @param libraryService The library service
     * @param persistenceService The persistence service
     */
    public MainController(LibraryService libraryService, PersistenceService persistenceService) {
        this.libraryService = libraryService;
        this.persistenceService = persistenceService;
        this.fileImportService = new FileImportService(libraryService);
        
        initializeData();
        createMainUI();
        setupEventHandlers();
        refreshViews();
    }
    
    /**
     * Gets the main view for embedding in the application.
     * 
     * @return The main BorderPane view
     */
    public BorderPane getMainView() {
        return mainView;
    }
    
    /**
     * Shows the import directory dialog.
     */
    public void showImportDialog() {
        DirectoryChooser directoryChooser = new DirectoryChooser();
        directoryChooser.setTitle("Select Directory to Import");
        
        // Try to set initial directory to user's home
        try {
            File homeDir = new File(System.getProperty("user.home"));
            if (homeDir.exists()) {
                directoryChooser.setInitialDirectory(homeDir);
            }
        } catch (Exception e) {
            // Ignore, will use default
        }
        
        Stage stage = (Stage) mainView.getScene().getWindow();
        File selectedDirectory = directoryChooser.showDialog(stage);
        
        if (selectedDirectory != null) {
            startImport(selectedDirectory.toPath());
        }
    }
    
    /**
     * Refreshes all views with current data.
     */
    public void refreshView() {
        refreshViews();
    }
    
    /**
     * Clears the search field and filters.
     */
    public void clearSearch() {
        searchField.clear();
        categoryFilter.setValue(null);
        tagFilter.setValue(null);
        refreshItemsTable();
    }
    
    // Private initialization methods
    
    private void initializeData() {
        itemsData = FXCollections.observableArrayList();
        tasksData = FXCollections.observableArrayList();
        recentlyViewedData = FXCollections.observableArrayList();
    }
    
    private void createMainUI() {
        mainView = new BorderPane();
        mainView.setPadding(new Insets(10));
        mainView.setStyle("-fx-background-color: #f8f9fa;");
        
        // Create main components
        createTopToolbar();
        createCenterContent();
        createRightSidebar();
        createBottomStatusBar();
    }
    
    private void createTopToolbar() {
        HBox toolbar = new HBox(15);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setPadding(new Insets(10, 15, 15, 15));
        toolbar.getStyleClass().add("toolbar-top");

        // Application title
        Label appTitle = new Label("📚 Smart Collections");
        appTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 18px; -fx-text-fill: #2c3e50;");

        // Search field
        searchField = new TextField();
        searchField.setPromptText("Search items by keyword...");
        searchField.setPrefWidth(300);
        searchField.getStyleClass().add("search-field");

        // Category filter
        Label categoryLabel = new Label("Category:");
        categoryFilter = new ComboBox<>();
        categoryFilter.getItems().add(null); // "All" option
        categoryFilter.getItems().addAll(Category.values());
        categoryFilter.setValue(null);
        categoryFilter.setPromptText("All Categories");

        // Tag filter
        Label tagLabel = new Label("Tag:");
        tagFilter = new ComboBox<>();
        tagFilter.setPromptText("All Tags");
        tagFilter.setEditable(true);

        // Action buttons
        Button addButton = new Button("➕ Add Item");
        addButton.getStyleClass().add("button-primary");
        
        importButton = new Button("📁 Import Folder");
        importButton.getStyleClass().add("button-secondary");
        
        undoButton = new Button("↶ Undo");
        undoButton.getStyleClass().add("button-info");
        undoButton.setDisable(true);

        // Import progress bar (initially hidden)
        importProgressBar = new ProgressBar();
        importProgressBar.setPrefWidth(200);
        importProgressBar.setVisible(false);

        toolbar.getChildren().addAll(appTitle, new Separator(Orientation.VERTICAL),
                searchField, categoryLabel, categoryFilter, tagLabel, tagFilter,
                new Separator(Orientation.VERTICAL), addButton, importButton, undoButton,
                importProgressBar);

        mainView.setTop(toolbar);
    }
    
    private void createCenterContent() {
        // Create split pane for main content
        SplitPane centerSplit = new SplitPane();
        centerSplit.setOrientation(Orientation.HORIZONTAL);
        
        // Left side: Items table
        VBox itemsSection = createItemsTableSection();
        
        // Right side: Item detail view
        VBox detailSection = createDetailSection();
        
        centerSplit.getItems().addAll(itemsSection, detailSection);
        centerSplit.setDividerPositions(0.6); // 60% for table, 40% for detail
        
        mainView.setCenter(centerSplit);
    }
    
    private VBox createItemsTableSection() {
        VBox itemsSection = new VBox(10);
        itemsSection.setPadding(new Insets(10));
        
        // Section header
        Label itemsHeader = new Label("📋 Library Items");
        itemsHeader.setStyle("-fx-font-weight: bold; -fx-font-size: 16px;");
        
        // Items counter
        Label itemsCount = new Label();
        itemsCount.textProperty().bind(
                Bindings.format("Total: %d items", Bindings.size(itemsData))
        );
        itemsCount.setStyle("-fx-text-fill: #6c757d; -fx-font-style: italic;");
        
        HBox headerBox = new HBox(20);
        headerBox.setAlignment(Pos.CENTER_LEFT);
        headerBox.getChildren().addAll(itemsHeader, itemsCount);
        
        // Create items table
        createItemsTable();
        
        itemsSection.getChildren().addAll(headerBox, itemsTable);
        VBox.setVgrow(itemsTable, Priority.ALWAYS);
        
        return itemsSection;
    }
    
    private void createItemsTable() {
        itemsTable = new TableView<>();
        itemsTable.setItems(itemsData);
        itemsTable.getStyleClass().add("items-table");
        
        // Create columns
        TableColumn<Item, String> titleColumn = new TableColumn<>("Title");
        titleColumn.setCellValueFactory(new PropertyValueFactory<>("title"));
        titleColumn.setPrefWidth(200);
        
        TableColumn<Item, Category> categoryColumn = new TableColumn<>("Category");
        categoryColumn.setCellValueFactory(new PropertyValueFactory<>("category"));
        categoryColumn.setPrefWidth(120);
        
        TableColumn<Item, Integer> ratingColumn = new TableColumn<>("Rating");
        ratingColumn.setCellValueFactory(new PropertyValueFactory<>("rating"));
        ratingColumn.setPrefWidth(80);
        // Custom cell factory for rating display
        ratingColumn.setCellFactory(column -> new TableCell<Item, Integer>() {
            @Override
            protected void updateItem(Integer rating, boolean empty) {
                super.updateItem(rating, empty);
                if (empty || rating == null) {
                    setText(null);
                } else {
                    setText("★".repeat(rating) + "☆".repeat(5 - rating));
                }
            }
        });
        
        TableColumn<Item, String> tagsColumn = new TableColumn<>("Tags");
        tagsColumn.setCellValueFactory(cellData -> {
            List<String> tags = cellData.getValue().getTags();
            String tagsString = tags.stream().limit(3).collect(Collectors.joining(", "));
            if (tags.size() > 3) {
                tagsString += "...";
            }
            return new javafx.beans.property.SimpleStringProperty(tagsString);
        });
        tagsColumn.setPrefWidth(150);
        
        TableColumn<Item, String> fileInfoColumn = new TableColumn<>("File Info");
        fileInfoColumn.setCellValueFactory(cellData -> {
            Item item = cellData.getValue();
            String info = "";
            if (item.isImportedFile()) {
                info = item.getFileExtension() + " (" + item.getFormattedFileSize() + ")";
            } else if (item.isMediaItem()) {
                info = "Media";
            }
            return new javafx.beans.property.SimpleStringProperty(info);
        });
        fileInfoColumn.setPrefWidth(100);
        
        itemsTable.getColumns().addAll(titleColumn, categoryColumn, ratingColumn, tagsColumn, fileInfoColumn);
        
        // Enable sorting
        itemsTable.setSortPolicy(table -> {
            // Custom sort policy if needed
            return true;
        });
        
        // Set row factory for context menu
        itemsTable.setRowFactory(tv -> {
            TableRow<Item> row = new TableRow<>();
            
            ContextMenu contextMenu = new ContextMenu();
            MenuItem editItem = new MenuItem("Edit");
            MenuItem deleteItem = new MenuItem("Delete");
            MenuItem createTaskItem = new MenuItem("Create Task");
            
            editItem.setOnAction(e -> editSelectedItem());
            deleteItem.setOnAction(e -> deleteSelectedItem());
            createTaskItem.setOnAction(e -> createTaskForItem(row.getItem()));
            
            contextMenu.getItems().addAll(editItem, deleteItem, new SeparatorMenuItem(), createTaskItem);
            
            row.contextMenuProperty().bind(
                    Bindings.when(row.emptyProperty())
                            .then((ContextMenu) null)
                            .otherwise(contextMenu)
            );
            
            return row;
        });
    }
    
    private VBox createDetailSection() {
        VBox detailSection = new VBox(10);
        detailSection.setPadding(new Insets(10));
        detailSection.setPrefWidth(400);
        
        // Section header
        Label detailHeader = new Label("📝 Item Details");
        detailHeader.setStyle("-fx-font-weight: bold; -fx-font-size: 16px;");
        
        // Create detail view and media preview
        itemDetailView = new ItemDetailView();
        mediaPreviewView = new MediaPreviewView();
        
        // Add event handlers for detail view
        itemDetailView.setOnSaveAction(this::saveItemDetails);
        itemDetailView.setOnCancelAction(this::cancelItemEdit);
        
        ScrollPane detailScrollPane = new ScrollPane(itemDetailView);
        detailScrollPane.setFitToWidth(true);
        detailScrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        detailScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        
        detailSection.getChildren().addAll(detailHeader, detailScrollPane, mediaPreviewView);
        VBox.setVgrow(detailScrollPane, Priority.ALWAYS);
        
        return detailSection;
    }
    
    private void createRightSidebar() {
        VBox sidebar = new VBox(20);
        sidebar.setPadding(new Insets(15));
        sidebar.setPrefWidth(250);
        sidebar.setMaxWidth(250);
        sidebar.getStyleClass().add("sidebar");
        
        // Recently viewed section
        createRecentlyViewedSection(sidebar);
        
        // Tasks section
        createTasksSection(sidebar);
        
        mainView.setRight(sidebar);
    }
    
    private void createRecentlyViewedSection(VBox sidebar) {
        VBox recentSection = new VBox(10);
        
        Label recentHeader = new Label("🕒 Recently Viewed");
        recentHeader.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        
        recentlyViewedList = new ListView<>();
        recentlyViewedList.setItems(recentlyViewedData);
        recentlyViewedList.setPrefHeight(150);
        recentlyViewedList.getStyleClass().add("recent-list");
        
        // Custom cell factory for recently viewed items
        recentlyViewedList.setCellFactory(listView -> new ListCell<Item>() {
            @Override
            protected void updateItem(Item item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    setText(item.getTitle());
                    setStyle("-fx-text-fill: #495057; -fx-font-size: 12px;");
                }
            }
        });
        
        recentSection.getChildren().addAll(recentHeader, recentlyViewedList);
        sidebar.getChildren().add(recentSection);
    }
    
    private void createTasksSection(VBox sidebar) {
        VBox tasksSection = new VBox(10);
        
        HBox tasksHeader = new HBox(10);
        tasksHeader.setAlignment(Pos.CENTER_LEFT);
        Label tasksLabel = new Label("📋 Priority Tasks");
        tasksLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        
        Button addTaskButton = new Button("➕");
        addTaskButton.getStyleClass().add("button-small");
        addTaskButton.setOnAction(e -> showAddTaskDialog());
        
        tasksHeader.getChildren().addAll(tasksLabel, addTaskButton);
        
        tasksList = new ListView<>();
        tasksList.setItems(tasksData);
        tasksList.setPrefHeight(200);
        tasksList.getStyleClass().add("tasks-list");
        
        // Custom cell factory for tasks
        tasksList.setCellFactory(listView -> new ListCell<com.smartcollections.model.Task>() {
            @Override
            protected void updateItem(com.smartcollections.model.Task task, boolean empty) {
                super.updateItem(task, empty);
                if (empty || task == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    setText(task.getPriority().getIcon() + " " + task.getTitle());
                    setStyle(task.isCompleted() ? 
                            "-fx-text-fill: #6c757d; -fx-strikethrough: true;" : 
                            "-fx-text-fill: #495057;");
                }
            }
        });
        
        tasksSection.getChildren().addAll(tasksHeader, tasksList);
        sidebar.getChildren().add(tasksSection);
    }
    
    private void createBottomStatusBar() {
        HBox statusBar = new HBox(15);
        statusBar.setAlignment(Pos.CENTER_LEFT);
        statusBar.setPadding(new Insets(10, 15, 10, 15));
        statusBar.getStyleClass().add("status-bar");
        
        statusLabel = new Label("Ready");
        statusLabel.setStyle("-fx-text-fill: #6c757d;");
        
        // Library statistics
        Label statsLabel = new Label();
        statsLabel.textProperty().bind(
                Bindings.format("Items: %d | Tasks: %d | Recent: %d", 
                        Bindings.size(itemsData),
                        Bindings.size(tasksData),
                        Bindings.size(recentlyViewedData))
        );
        statsLabel.setStyle("-fx-text-fill: #6c757d; -fx-font-style: italic;");
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        
        statusBar.getChildren().addAll(statusLabel, spacer, statsLabel);
        mainView.setBottom(statusBar);
    }
    
    private void setupEventHandlers() {
        // Search field handler
        searchField.textProperty().addListener((obs, oldText, newText) -> {
            refreshItemsTable();
        });
        
        // Filter handlers
        categoryFilter.setOnAction(e -> refreshItemsTable());
        tagFilter.setOnAction(e -> refreshItemsTable());
        
        // Table selection handler
        itemsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                selectItem(newSelection);
            }
        });
        
        // Recently viewed selection handler
        recentlyViewedList.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                selectItem(newSelection);
                // Also select in main table
                itemsTable.getSelectionModel().select(newSelection);
            }
        });
        
        // Tasks list handlers
        tasksList.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                com.smartcollections.model.Task selectedTask = tasksList.getSelectionModel().getSelectedItem();
                if (selectedTask != null) {
                    toggleTaskCompletion(selectedTask);
                }
            }
        });
        
        // Undo button handler
        undoButton.setOnAction(e -> performUndo());
        
        // Import button handler  
        importButton.setOnAction(e -> showImportDialog());
        
        // Update undo button state
        updateUndoButton();
    }
    
    // Event handler methods
    
    private void selectItem(Item item) {
        if (item == null) return;
        
        selectedItem = item;
        
        // Add to recently viewed
        libraryService.addToRecentlyViewed(item);
        refreshRecentlyViewed();
        
        // Update detail view
        itemDetailView.setItem(item);
        
        // Update media preview
        if (item.isMediaItem()) {
            mediaPreviewView.setMediaUrl(item.getMediaUrl());
        } else {
            mediaPreviewView.clear();
        }
        
        // Animate detail view
        animateDetailView();
    }
    
    private void animateDetailView() {
        AnimationUtils.fadeIn(itemDetailView, AnimationUtils.MEDIUM, null);
    }
    
    private void editSelectedItem() {
        if (selectedItem != null) {
            itemDetailView.setEditable(true);
        }
    }
    
    private void deleteSelectedItem() {
        if (selectedItem == null) return;
        
        Alert confirmDialog = new Alert(Alert.AlertType.CONFIRMATION);
        confirmDialog.setTitle("Delete Item");
        confirmDialog.setHeaderText("Delete \"" + selectedItem.getTitle() + "\"?");
        confirmDialog.setContentText("This action cannot be undone.");
        
        Optional<ButtonType> result = confirmDialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            libraryService.removeItem(selectedItem.getId());
            refreshViews();
            updateUndoButton();
            statusLabel.setText("Item deleted: " + selectedItem.getTitle());
        }
    }
    
    private void createTaskForItem(Item item) {
        if (item == null) return;
        
        // Show task creation dialog
        showAddTaskDialog(item);
    }
    
    private void saveItemDetails(Item item) {
        if (item != null) {
            libraryService.updateItem(item);
            refreshViews();
            updateUndoButton();
            statusLabel.setText("Item updated: " + item.getTitle());
        }
    }
    
    private void cancelItemEdit() {
        if (selectedItem != null) {
            itemDetailView.setItem(selectedItem); // Reset to original
            itemDetailView.setEditable(false);
        }
    }
    
    private void showAddTaskDialog() {
        showAddTaskDialog(null);
    }
    
    private void showAddTaskDialog(Item associatedItem) {
        // Create simple task input dialog
        Dialog<com.smartcollections.model.Task> taskDialog = new Dialog<>();
        taskDialog.setTitle("Create New Task");
        taskDialog.setHeaderText("Add a new priority task");
        
        // Create form fields
        VBox form = new VBox(10);
        form.setPadding(new Insets(20));
        
        TextField titleField = new TextField();
        titleField.setPromptText("Task title...");
        
        TextArea descriptionArea = new TextArea();
        descriptionArea.setPromptText("Task description (optional)...");
        descriptionArea.setPrefRowCount(3);
        
        ComboBox<com.smartcollections.model.Task.Priority> priorityCombo = new ComboBox<>();
        priorityCombo.getItems().addAll(com.smartcollections.model.Task.Priority.values());
        priorityCombo.setValue(com.smartcollections.model.Task.Priority.MEDIUM);
        
        form.getChildren().addAll(
                new Label("Title:"), titleField,
                new Label("Description:"), descriptionArea,
                new Label("Priority:"), priorityCombo
        );
        
        taskDialog.getDialogPane().setContent(form);
        taskDialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        
        // Convert result
        taskDialog.setResultConverter(buttonType -> {
            if (buttonType == ButtonType.OK && !titleField.getText().trim().isEmpty()) {
                String itemId = associatedItem != null ? associatedItem.getId() : null;
                return new com.smartcollections.model.Task(titleField.getText().trim(), 
                              descriptionArea.getText().trim(),
                              itemId,
                              priorityCombo.getValue(),
                              null);
            }
            return null;
        });
        
        Optional<com.smartcollections.model.Task> result = taskDialog.showAndWait();
        if (result.isPresent()) {
            libraryService.addTask(result.get());
            refreshTasks();
            statusLabel.setText("Task created: " + result.get().getTitle());
            // Animate the tasks list to show the new task
            AnimationUtils.pulse(tasksList, 1).play();
        }
    }
    
    private void toggleTaskCompletion(com.smartcollections.model.Task task) {
        task.setCompleted(!task.isCompleted());
        refreshTasks();
        statusLabel.setText("Task " + (task.isCompleted() ? "completed" : "reopened") + ": " + task.getTitle());
    }
    
    private void performUndo() {
        if (libraryService.undo()) {
            refreshViews();
            updateUndoButton();
            statusLabel.setText("Undo successful");
        } else {
            statusLabel.setText("Nothing to undo");
        }
    }
    
    private void startImport(Path directoryPath) {
        // Disable import button and show progress with animation
        importButton.setDisable(true);
        importProgressBar.setVisible(true);
        importProgressBar.setProgress(0);
        AnimationUtils.slideInFromRight(importProgressBar, AnimationUtils.MEDIUM);
        statusLabel.setText("Starting import from: " + directoryPath);
        
        // Setup progress listener
        FileImportService.ImportProgressListener progressListener = new FileImportService.ImportProgressListener() {
            @Override
            public void onProgressUpdate(int processed, int total, String currentFile) {
                Platform.runLater(() -> {
                    double progress = total > 0 ? (double) processed / total : 0;
                    importProgressBar.setProgress(progress);
                    statusLabel.setText("Importing: " + currentFile + " (" + processed + "/" + total + ")");
                });
            }
            
            @Override
            public void onImportComplete(int imported, int skipped, int total) {
                Platform.runLater(() -> {
                    importProgressBar.setVisible(false);
                    importButton.setDisable(false);
                    statusLabel.setText("Import complete: " + imported + " imported, " + skipped + " skipped");
                    refreshViews();
                    
                    // Auto-save after import
                    try {
                        persistenceService.saveLibrary(libraryService);
                    } catch (Exception e) {
                        showErrorAlert("Save Error", "Failed to save after import: " + e.getMessage());
                    }
                });
            }
            
            @Override
            public void onError(String message, Exception exception) {
                Platform.runLater(() -> {
                    importProgressBar.setVisible(false);
                    importButton.setDisable(false);
                    statusLabel.setText("Import error: " + message);
                    showErrorAlert("Import Error", message);
                });
            }
        };
        
        fileImportService.addProgressListener(progressListener);
        
        // Start import in background
        CompletableFuture<FileImportService.ImportResult> importFuture = 
                fileImportService.importFromDirectory(directoryPath);
        
        importFuture.whenComplete((result, throwable) -> {
            fileImportService.removeProgressListener(progressListener);
            
            if (throwable != null) {
                Platform.runLater(() -> {
                    importProgressBar.setVisible(false);
                    importButton.setDisable(false);
                    statusLabel.setText("Import failed: " + throwable.getMessage());
                    showErrorAlert("Import Failed", throwable.getMessage());
                });
            }
        });
    }
    
    // Refresh methods
    
    private void refreshViews() {
        refreshItemsTable();
        refreshTasks();
        refreshRecentlyViewed();
        refreshTagFilter();
    }
    
    private void refreshItemsTable() {
        List<Item> items = getFilteredItems();
        
        Platform.runLater(() -> {
            itemsData.setAll(items);
            
            // Animate table refresh using AnimationUtils
            AnimationUtils.fadeIn(itemsTable, AnimationUtils.FAST, null);
        });
    }
    
    private List<Item> getFilteredItems() {
        List<Item> items = libraryService.getAllItems();
        
        // Apply search filter
        String searchText = searchField.getText();
        if (searchText != null && !searchText.trim().isEmpty()) {
            items = libraryService.searchByKeyword(searchText.trim());
        }
        
        // Apply category filter
        Category selectedCategory = categoryFilter.getValue();
        if (selectedCategory != null) {
            items = items.stream()
                    .filter(item -> item.getCategory() == selectedCategory)
                    .collect(Collectors.toList());
        }
        
        // Apply tag filter
        String selectedTag = tagFilter.getValue();
        if (selectedTag != null && !selectedTag.trim().isEmpty()) {
            items = items.stream()
                    .filter(item -> item.hasTag(selectedTag.trim()))
                    .collect(Collectors.toList());
        }
        
        return items;
    }
    
    private void refreshTasks() {
        Platform.runLater(() -> {
            tasksData.setAll(libraryService.getAllTasks());
        });
    }
    
    private void refreshRecentlyViewed() {
        Platform.runLater(() -> {
            recentlyViewedData.setAll(libraryService.getRecentlyViewed());
        });
    }
    
    private void refreshTagFilter() {
        Platform.runLater(() -> {
            String currentValue = tagFilter.getValue();
            tagFilter.getItems().clear();
            
            // Add all available tags from tag frequencies
            List<String> tags = libraryService.getTagFrequencies().keySet()
                    .stream()
                    .sorted()
                    .collect(Collectors.toList());
            
            tagFilter.getItems().addAll(tags);
            
            // Restore selection if still valid
            if (currentValue != null && tags.contains(currentValue)) {
                tagFilter.setValue(currentValue);
            }
        });
    }
    
    private void updateUndoButton() {
        String undoDescription = libraryService.getUndoDescription();
        Platform.runLater(() -> {
            undoButton.setDisable(undoDescription == null);
            undoButton.setTooltip(undoDescription != null ? new Tooltip(undoDescription) : null);
        });
    }
    
    private void showErrorAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}