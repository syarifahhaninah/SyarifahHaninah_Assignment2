package com.smartcollections.view;

import com.smartcollections.model.Category;
import com.smartcollections.model.Item;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.Arrays;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Custom view component for displaying and editing item details.
 * 
 * Provides a comprehensive form interface for all item properties:
 * - Title and category selection
 * - Rating slider with visual feedback
 * - Tags management with add/remove functionality
 * - Content editing for text items
 * - File information display
 * - Save/cancel actions
 * 
 * Follows the component design patterns from Lab 1.
 * 
 * @author Syarifah Haninah
 */
public class ItemDetailView extends VBox {
    
    // Form controls
    private TextField titleField;
    private ComboBox<Category> categoryCombo;
    private Slider ratingSlider;
    private Label ratingDisplay;
    private TextField tagsField;
    private TextArea contentArea;
    private Label fileInfoLabel;
    private TextField mediaUrlField;
    
    // Action buttons
    private Button saveButton;
    private Button cancelButton;
    private Button editButton;
    
    // Current item and state
    private Item currentItem;
    private boolean isEditable = false;
    
    // Action handlers
    private Consumer<Item> onSaveAction;
    private Runnable onCancelAction;
    
    /**
     * Creates a new ItemDetailView.
     */
    public ItemDetailView() {
        initializeComponents();
        setupLayout();
        setupEventHandlers();
        setEditable(false);
    }
    
    /**
     * Sets the item to display/edit in this view.
     * 
     * @param item The item to display, or null to clear
     */
    public void setItem(Item item) {
        this.currentItem = item;
        updateDisplay();
    }
    
    /**
     * Gets the current item with any user modifications applied.
     * 
     * @return The current item with form data, or null if no item
     */
    public Item getItem() {
        if (currentItem == null) return null;
        
        // Apply form data to the current item
        applyFormDataToItem();
        return currentItem;
    }
    
    /**
     * Sets whether the form fields are editable.
     * 
     * @param editable true to enable editing, false for read-only
     */
    public void setEditable(boolean editable) {
        this.isEditable = editable;
        updateEditableState();
    }
    
    /**
     * Checks if the form is currently in editable mode.
     * 
     * @return true if editable
     */
    public boolean isEditable() {
        return isEditable;
    }
    
    /**
     * Sets the action to perform when save is clicked.
     * 
     * @param onSaveAction The save action handler
     */
    public void setOnSaveAction(Consumer<Item> onSaveAction) {
        this.onSaveAction = onSaveAction;
    }
    
    /**
     * Sets the action to perform when cancel is clicked.
     * 
     * @param onCancelAction The cancel action handler
     */
    public void setOnCancelAction(Runnable onCancelAction) {
        this.onCancelAction = onCancelAction;
    }
    
    // Private implementation methods
    
    private void initializeComponents() {
        // Title field
        titleField = new TextField();
        titleField.setPromptText("Item title...");
        
        // Category combo
        categoryCombo = new ComboBox<>();
        categoryCombo.getItems().addAll(Category.values());
        categoryCombo.setPromptText("Select category...");
        
        // Rating slider
        ratingSlider = new Slider(1, 5, 3);
        ratingSlider.setMajorTickUnit(1);
        ratingSlider.setMinorTickCount(0);
        ratingSlider.setSnapToTicks(true);
        ratingSlider.setShowTickLabels(true);
        ratingSlider.setShowTickMarks(true);
        
        ratingDisplay = new Label("★★★☆☆");
        ratingDisplay.setStyle("-fx-font-size: 16px; -fx-text-fill: #f39c12;");
        
        // Tags field
        tagsField = new TextField();
        tagsField.setPromptText("Enter tags separated by commas...");
        
        // Content area
        contentArea = new TextArea();
        contentArea.setPromptText("Item content or notes...");
        contentArea.setPrefRowCount(6);
        contentArea.setWrapText(true);
        
        // File info label
        fileInfoLabel = new Label();
        fileInfoLabel.setStyle("-fx-text-fill: #6c757d; -fx-font-style: italic;");
        
        // Media URL field
        mediaUrlField = new TextField();
        mediaUrlField.setPromptText("Media file path or URL...");
        
        // Action buttons
        saveButton = new Button("💾 Save");
        saveButton.getStyleClass().add("button-primary");
        
        cancelButton = new Button("✖ Cancel");
        cancelButton.getStyleClass().add("button-secondary");
        
        editButton = new Button("✏ Edit");
        editButton.getStyleClass().add("button-info");
    }
    
    private void setupLayout() {
        setSpacing(15);
        setPadding(new Insets(20));
        getStyleClass().add("detail-view");
        
        // Title section
        VBox titleSection = new VBox(5);
        titleSection.getChildren().addAll(
                new Label("Title:"),
                titleField
        );
        
        // Category and rating section
        GridPane categoryRatingGrid = new GridPane();
        categoryRatingGrid.setHgap(10);
        categoryRatingGrid.setVgap(5);
        
        categoryRatingGrid.add(new Label("Category:"), 0, 0);
        categoryRatingGrid.add(categoryCombo, 1, 0);
        categoryRatingGrid.add(new Label("Rating:"), 0, 1);
        
        HBox ratingBox = new HBox(10);
        ratingBox.setAlignment(Pos.CENTER_LEFT);
        ratingBox.getChildren().addAll(ratingSlider, ratingDisplay);
        categoryRatingGrid.add(ratingBox, 1, 1);
        
        // Tags section
        VBox tagsSection = new VBox(5);
        tagsSection.getChildren().addAll(
                new Label("Tags:"),
                tagsField
        );
        
        // Content section
        VBox contentSection = new VBox(5);
        contentSection.getChildren().addAll(
                new Label("Content:"),
                contentArea
        );
        
        // Media URL section
        VBox mediaSection = new VBox(5);
        mediaSection.getChildren().addAll(
                new Label("Media URL:"),
                mediaUrlField
        );
        
        // File info section
        VBox fileInfoSection = new VBox(5);
        fileInfoSection.getChildren().addAll(
                new Label("File Information:"),
                fileInfoLabel
        );
        
        // Action buttons
        HBox buttonBox = new HBox(10);
        buttonBox.setAlignment(Pos.CENTER_LEFT);
        buttonBox.getChildren().addAll(editButton, saveButton, cancelButton);
        
        // Add all sections
        getChildren().addAll(
                titleSection,
                categoryRatingGrid,
                tagsSection,
                contentSection,
                mediaSection,
                fileInfoSection,
                buttonBox
        );
    }
    
    private void setupEventHandlers() {
        // Rating slider listener
        ratingSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            updateRatingDisplay(newVal.intValue());
        });
        
        // Button handlers
        editButton.setOnAction(e -> setEditable(true));
        
        saveButton.setOnAction(e -> {
            if (onSaveAction != null && currentItem != null) {
                applyFormDataToItem();
                onSaveAction.accept(currentItem);
                setEditable(false);
            }
        });
        
        cancelButton.setOnAction(e -> {
            if (onCancelAction != null) {
                onCancelAction.run();
            }
            setEditable(false);
            updateDisplay(); // Reset form to original values
        });
    }
    
    private void updateDisplay() {
        if (currentItem == null) {
            clearForm();
            return;
        }
        
        // Populate form fields
        titleField.setText(currentItem.getTitle());
        categoryCombo.setValue(currentItem.getCategory());
        ratingSlider.setValue(currentItem.getRating());
        updateRatingDisplay(currentItem.getRating());
        
        // Tags
        String tagsString = String.join(", ", currentItem.getTags());
        tagsField.setText(tagsString);
        
        // Content
        contentArea.setText(currentItem.getContent() != null ? currentItem.getContent() : "");
        
        // Media URL
        mediaUrlField.setText(currentItem.getMediaUrl() != null ? currentItem.getMediaUrl() : "");
        
        // File info
        updateFileInfoDisplay();
    }
    
    private void clearForm() {
        titleField.clear();
        categoryCombo.setValue(null);
        ratingSlider.setValue(3);
        updateRatingDisplay(3);
        tagsField.clear();
        contentArea.clear();
        mediaUrlField.clear();
        fileInfoLabel.setText("");
    }
    
    private void updateRatingDisplay(int rating) {
        String stars = "★".repeat(rating) + "☆".repeat(5 - rating);
        ratingDisplay.setText(stars);
    }
    
    private void updateFileInfoDisplay() {
        if (currentItem == null) {
            fileInfoLabel.setText("");
            return;
        }
        
        StringBuilder info = new StringBuilder();
        
        if (currentItem.isImportedFile()) {
            info.append("File: ").append(currentItem.getFileExtension())
                .append(" (").append(currentItem.getFormattedFileSize()).append(")\n");
            info.append("Path: ").append(currentItem.getFilePath()).append("\n");
        }
        
        info.append("Created: ").append(currentItem.getCreatedAt().toLocalDate()).append("\n");
        info.append("Modified: ").append(currentItem.getLastModified().toLocalDate());
        
        fileInfoLabel.setText(info.toString());
    }
    
    private void updateEditableState() {
        // Update field states
        titleField.setEditable(isEditable);
        categoryCombo.setDisable(!isEditable);
        ratingSlider.setDisable(!isEditable);
        tagsField.setEditable(isEditable);
        contentArea.setEditable(isEditable);
        mediaUrlField.setEditable(isEditable);
        
        // Update button visibility
        editButton.setVisible(!isEditable && currentItem != null);
        saveButton.setVisible(isEditable);
        cancelButton.setVisible(isEditable);
        
        // Update styling
        if (isEditable) {
            getStyleClass().add("editable");
        } else {
            getStyleClass().remove("editable");
        }
    }
    
    private void applyFormDataToItem() {
        if (currentItem == null) return;
        
        // Apply basic fields
        currentItem.setTitle(titleField.getText().trim());
        
        if (categoryCombo.getValue() != null) {
            currentItem.setCategory(categoryCombo.getValue());
        }
        
        currentItem.setRating((int) ratingSlider.getValue());
        
        // Apply tags
        String tagsText = tagsField.getText().trim();
        if (!tagsText.isEmpty()) {
            String[] tagArray = tagsText.split(",");
            currentItem.setTags(Arrays.stream(tagArray)
                    .map(String::trim)
                    .filter(tag -> !tag.isEmpty())
                    .collect(Collectors.toList()));
        } else {
            currentItem.setTags(Arrays.asList());
        }
        
        // Apply content
        String content = contentArea.getText().trim();
        currentItem.setContent(content.isEmpty() ? null : content);
        
        // Apply media URL
        String mediaUrl = mediaUrlField.getText().trim();
        currentItem.setMediaUrl(mediaUrl.isEmpty() ? null : mediaUrl);
    }
    
    /**
     * Validates the current form data.
     * 
     * @return true if form data is valid
     */
    public boolean validateForm() {
        if (titleField.getText().trim().isEmpty()) {
            showValidationError("Title is required");
            return false;
        }
        
        if (categoryCombo.getValue() == null) {
            showValidationError("Category is required");
            return false;
        }
        
        return true;
    }
    
    private void showValidationError(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Validation Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}