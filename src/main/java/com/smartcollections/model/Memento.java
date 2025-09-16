package com.smartcollections.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Memento class for implementing undo functionality.
 * Stores snapshots of operations that can be reversed.
 * 
 * Supports different types of operations: ADD, DELETE, EDIT
 * 
 * @author Syarifah Haninah
 */
public class Memento implements Serializable {
    private static final long serialVersionUID = 1L;
    
    /**
     * Types of operations that can be undone.
     */
    public enum OperationType {
        ADD("Add Item"),
        DELETE("Delete Item"),
        EDIT("Edit Item"),
        IMPORT("Import Files");
        
        private final String displayName;
        
        OperationType(String displayName) {
            this.displayName = displayName;
        }
        
        public String getDisplayName() { return displayName; }
        
        @Override
        public String toString() { return displayName; }
    }
    
    private final OperationType operationType;
    private final LocalDateTime timestamp;
    private final String description;
    private final Item originalItem; // For DELETE and EDIT operations
    private final Item modifiedItem; // For ADD and EDIT operations
    private final String itemId; // The ID of the affected item
    
    /**
     * Creates a memento for an ADD operation.
     * 
     * @param addedItem The item that was added
     * @return Memento for the add operation
     */
    public static Memento createAddMemento(Item addedItem) {
        return new Memento(OperationType.ADD, 
                          "Added item: " + addedItem.getTitle(),
                          null, 
                          addedItem, 
                          addedItem.getId());
    }
    
    /**
     * Creates a memento for a DELETE operation.
     * 
     * @param deletedItem The item that was deleted
     * @return Memento for the delete operation
     */
    public static Memento createDeleteMemento(Item deletedItem) {
        return new Memento(OperationType.DELETE, 
                          "Deleted item: " + deletedItem.getTitle(),
                          deletedItem, 
                          null, 
                          deletedItem.getId());
    }
    
    /**
     * Creates a memento for an EDIT operation.
     * 
     * @param originalItem The item before editing
     * @param modifiedItem The item after editing
     * @return Memento for the edit operation
     */
    public static Memento createEditMemento(Item originalItem, Item modifiedItem) {
        return new Memento(OperationType.EDIT, 
                          "Edited item: " + modifiedItem.getTitle(),
                          originalItem, 
                          modifiedItem, 
                          modifiedItem.getId());
    }
    
    /**
     * Creates a memento for an IMPORT operation.
     * 
     * @param importCount Number of items imported
     * @return Memento for the import operation
     */
    public static Memento createImportMemento(int importCount) {
        return new Memento(OperationType.IMPORT, 
                          "Imported " + importCount + " items",
                          null, 
                          null, 
                          null);
    }
    
    /**
     * Private constructor for creating mementos.
     */
    private Memento(OperationType operationType, String description, 
                   Item originalItem, Item modifiedItem, String itemId) {
        this.operationType = operationType;
        this.description = description;
        this.originalItem = originalItem;
        this.modifiedItem = modifiedItem;
        this.itemId = itemId;
        this.timestamp = LocalDateTime.now();
    }
    
    /**
     * Gets a deep copy of the original item.
     * Used for undo operations to restore the previous state.
     * 
     * @return Deep copy of the original item, or null if not applicable
     */
    public Item getOriginalItemCopy() {
        if (originalItem == null) return null;
        
        // Create a deep copy by recreating the item with all properties
        Item copy = new Item(originalItem.getTitle(), originalItem.getCategory());
        copy.setTags(originalItem.getTags());
        copy.setRating(originalItem.getRating());
        copy.setMediaUrl(originalItem.getMediaUrl());
        copy.setFilePath(originalItem.getFilePath());
        copy.setContent(originalItem.getContent());
        copy.setFileSize(originalItem.getFileSize());
        copy.setFileExtension(originalItem.getFileExtension());
        
        return copy;
    }
    
    /**
     * Gets a deep copy of the modified item.
     * Used for redo operations or understanding what was changed.
     * 
     * @return Deep copy of the modified item, or null if not applicable
     */
    public Item getModifiedItemCopy() {
        if (modifiedItem == null) return null;
        
        // Create a deep copy by recreating the item with all properties
        Item copy = new Item(modifiedItem.getTitle(), modifiedItem.getCategory());
        copy.setTags(modifiedItem.getTags());
        copy.setRating(modifiedItem.getRating());
        copy.setMediaUrl(modifiedItem.getMediaUrl());
        copy.setFilePath(modifiedItem.getFilePath());
        copy.setContent(modifiedItem.getContent());
        copy.setFileSize(modifiedItem.getFileSize());
        copy.setFileExtension(modifiedItem.getFileExtension());
        
        return copy;
    }
    
    /**
     * Gets a user-friendly description of what can be undone.
     * 
     * @return Description for UI display
     */
    public String getUndoDescription() {
        switch (operationType) {
            case ADD:
                return "Undo: " + description;
            case DELETE:
                return "Undo: " + description + " (Restore)";
            case EDIT:
                return "Undo: " + description;
            case IMPORT:
                return "Undo: " + description;
            default:
                return "Undo: " + description;
        }
    }
    
    // Getters
    public OperationType getOperationType() { return operationType; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public String getDescription() { return description; }
    public String getItemId() { return itemId; }
    
    /**
     * Checks if this memento can be used for undo operations.
     * 
     * @return true if the memento contains enough information for undo
     */
    public boolean canUndo() {
        switch (operationType) {
            case ADD:
                return modifiedItem != null && itemId != null;
            case DELETE:
                return originalItem != null && itemId != null;
            case EDIT:
                return originalItem != null && modifiedItem != null && itemId != null;
            case IMPORT:
                return true; // Import operations can be undone (though complex)
            default:
                return false;
        }
    }
    
    @Override
    public String toString() {
        return String.format("Memento{type=%s, description='%s', timestamp=%s}", 
                           operationType, description, timestamp);
    }
}