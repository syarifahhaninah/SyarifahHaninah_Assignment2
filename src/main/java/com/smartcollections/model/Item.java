package com.smartcollections.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Represents an item in the Smart Collections library.
 * Items can be notes, PDFs, audio/video files, or quick text snippets.
 * 
 * This class implements Serializable for binary I/O persistence.
 * Uses UUID for unique identification to avoid conflicts.
 * 
 * @author Syarifah Haninah
 */
public class Item implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private final String id;
    private String title;
    private Category category;
    private List<String> tags;
    private int rating; // 1-5 scale
    private LocalDateTime createdAt;
    private LocalDateTime lastModified;
    private String mediaUrl; // Optional: file path or URL for media
    private String filePath; // Optional: absolute path for imported files
    private String content; // Optional: text content for notes/snippets
    private long fileSize; // File size in bytes (for imported files)
    private String fileExtension; // File extension (.txt, .pdf, .mp3, etc.)
    
    /**
     * Constructor for creating a new item with basic information.
     * 
     * @param title The title of the item
     * @param category The category classification
     */
    public Item(String title, Category category) {
        this.id = UUID.randomUUID().toString();
        this.title = Objects.requireNonNull(title, "Title cannot be null");
        this.category = Objects.requireNonNull(category, "Category cannot be null");
        this.tags = new ArrayList<>();
        this.rating = 1;
        this.createdAt = LocalDateTime.now();
        this.lastModified = LocalDateTime.now();
    }
    
    /**
     * Constructor for creating an item from an imported file.
     * 
     * @param title The title of the item
     * @param category The category classification
     * @param filePath The absolute path to the file
     * @param fileSize The size of the file in bytes
     * @param fileExtension The file extension
     */
    public Item(String title, Category category, String filePath, long fileSize, String fileExtension) {
        this(title, category);
        this.filePath = filePath;
        this.fileSize = fileSize;
        this.fileExtension = fileExtension;
        
        // Set media URL for supported media files
        if (isMediaFile(fileExtension)) {
            this.mediaUrl = "file:" + filePath;
        }
    }
    
    /**
     * Check if the file extension represents a supported media file.
     * 
     * @param extension The file extension
     * @return true if it's a supported media file
     */
    private boolean isMediaFile(String extension) {
        if (extension == null) return false;
        String ext = extension.toLowerCase();
        return ext.equals(".mp3") || ext.equals(".mp4") || ext.equals(".wav") || 
               ext.equals(".avi") || ext.equals(".mov") || ext.equals(".wmv");
    }
    
    /**
     * Updates the last modified timestamp.
     * Should be called whenever the item is modified.
     */
    public void updateLastModified() {
        this.lastModified = LocalDateTime.now();
    }
    
    /**
     * Adds a tag to the item if it doesn't already exist.
     * Tags are stored in lowercase for consistent searching.
     * 
     * @param tag The tag to add
     */
    public void addTag(String tag) {
        if (tag != null && !tag.trim().isEmpty()) {
            String normalizedTag = tag.trim().toLowerCase();
            if (!tags.contains(normalizedTag)) {
                tags.add(normalizedTag);
                updateLastModified();
            }
        }
    }
    
    /**
     * Removes a tag from the item.
     * 
     * @param tag The tag to remove
     */
    public void removeTag(String tag) {
        if (tag != null) {
            tags.remove(tag.trim().toLowerCase());
            updateLastModified();
        }
    }
    
    /**
     * Checks if the item has a specific tag.
     * 
     * @param tag The tag to check for
     * @return true if the item has the tag
     */
    public boolean hasTag(String tag) {
        return tag != null && tags.contains(tag.trim().toLowerCase());
    }
    
    /**
     * Gets all keywords from this item for indexing purposes.
     * Includes title words, tags, and content words.
     * 
     * @return List of keywords in lowercase
     */
    public List<String> getKeywords() {
        List<String> keywords = new ArrayList<>();
        
        // Add title words
        if (title != null) {
            String[] titleWords = title.toLowerCase().split("\\s+");
            for (String word : titleWords) {
                if (!word.trim().isEmpty()) {
                    keywords.add(word.trim());
                }
            }
        }
        
        // Add tags
        keywords.addAll(tags);
        
        // Add content words if available
        if (content != null) {
            String[] contentWords = content.toLowerCase().split("\\s+");
            for (String word : contentWords) {
                if (!word.trim().isEmpty() && word.length() > 2) { // Filter short words
                    keywords.add(word.trim());
                }
            }
        }
        
        return keywords;
    }
    
    // Getters and Setters
    public String getId() { return id; }
    
    public String getTitle() { return title; }
    public void setTitle(String title) { 
        this.title = Objects.requireNonNull(title, "Title cannot be null");
        updateLastModified();
    }
    
    public Category getCategory() { return category; }
    public void setCategory(Category category) { 
        this.category = Objects.requireNonNull(category, "Category cannot be null");
        updateLastModified();
    }
    
    public List<String> getTags() { return new ArrayList<>(tags); }
    public void setTags(List<String> tags) { 
        this.tags = new ArrayList<>();
        if (tags != null) {
            for (String tag : tags) {
                addTag(tag);
            }
        }
    }
    
    public int getRating() { return rating; }
    public void setRating(int rating) { 
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5");
        }
        this.rating = rating;
        updateLastModified();
    }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getLastModified() { return lastModified; }
    
    public String getMediaUrl() { return mediaUrl; }
    public void setMediaUrl(String mediaUrl) { 
        this.mediaUrl = mediaUrl;
        updateLastModified();
    }
    
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { 
        this.filePath = filePath;
        updateLastModified();
    }
    
    public String getContent() { return content; }
    public void setContent(String content) { 
        this.content = content;
        updateLastModified();
    }
    
    public long getFileSize() { return fileSize; }
    public void setFileSize(long fileSize) { 
        this.fileSize = fileSize;
        updateLastModified();
    }
    
    public String getFileExtension() { return fileExtension; }
    public void setFileExtension(String fileExtension) { 
        this.fileExtension = fileExtension;
        updateLastModified();
    }
    
    /**
     * Returns a formatted file size string.
     * 
     * @return Human-readable file size
     */
    public String getFormattedFileSize() {
        if (fileSize == 0) return "Unknown";
        
        String[] units = {"B", "KB", "MB", "GB"};
        int unitIndex = 0;
        double size = fileSize;
        
        while (size >= 1024 && unitIndex < units.length - 1) {
            size /= 1024;
            unitIndex++;
        }
        
        return String.format("%.1f %s", size, units[unitIndex]);
    }
    
    /**
     * Checks if this item represents a media file.
     * 
     * @return true if the item has media content
     */
    public boolean isMediaItem() {
        return mediaUrl != null && !mediaUrl.trim().isEmpty();
    }
    
    /**
     * Checks if this item represents an imported file.
     * 
     * @return true if the item was imported from a file
     */
    public boolean isImportedFile() {
        return filePath != null && !filePath.trim().isEmpty();
    }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Item item = (Item) obj;
        return Objects.equals(id, item.id);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
    
    @Override
    public String toString() {
        return String.format("Item{id='%s', title='%s', category=%s, rating=%d, tags=%s}", 
                           id, title, category, rating, tags);
    }
}