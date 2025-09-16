package com.smartcollections.model;

/**
 * Enumeration representing different categories of items in the Smart Collections library.
 * Each category helps organize and filter items by their primary purpose or content type.
 * 
 * @author Syarifah Haninah
 */
public enum Category {
    /**
     * Text-based notes, study materials, or documentation
     */
    NOTES("Notes", "📝"),
    
    /**
     * PDF documents, research papers, or reference materials
     */
    DOCUMENTS("Documents", "📄"),
    
    /**
     * Audio files, podcasts, music, or voice recordings
     */
    AUDIO("Audio", "🎵"),
    
    /**
     * Video files, tutorials, lectures, or multimedia content
     */
    VIDEO("Video", "🎬"),
    
    /**
     * Quick text snippets, code samples, or brief reminders
     */
    SNIPPETS("Snippets", "✂️"),
    
    /**
     * Images, diagrams, screenshots, or visual content
     */
    IMAGES("Images", "🖼️"),
    
    /**
     * Web links, bookmarks, or online resources
     */
    LINKS("Links", "🔗"),
    
    /**
     * Other or miscellaneous items that don't fit standard categories
     */
    OTHER("Other", "📦");
    
    private final String displayName;
    private final String icon;
    
    Category(String displayName, String icon) {
        this.displayName = displayName;
        this.icon = icon;
    }
    
    /**
     * Gets the human-readable display name for the category.
     * 
     * @return The display name
     */
    public String getDisplayName() {
        return displayName;
    }
    
    /**
     * Gets the emoji icon representing the category.
     * 
     * @return The icon emoji
     */
    public String getIcon() {
        return icon;
    }
    
    /**
     * Gets the display name with icon for UI purposes.
     * 
     * @return Formatted string with icon and name
     */
    public String getDisplayText() {
        return icon + " " + displayName;
    }
    
    /**
     * Attempts to determine the appropriate category based on file extension.
     * 
     * @param fileExtension The file extension (with or without dot)
     * @return The most appropriate category, or OTHER if undetermined
     */
    public static Category fromFileExtension(String fileExtension) {
        if (fileExtension == null || fileExtension.trim().isEmpty()) {
            return OTHER;
        }
        
        String ext = fileExtension.toLowerCase();
        if (!ext.startsWith(".")) {
            ext = "." + ext;
        }
        
        switch (ext) {
            case ".txt", ".md", ".rtf", ".doc", ".docx":
                return NOTES;
            case ".pdf":
                return DOCUMENTS;
            case ".mp3", ".wav", ".aac", ".flac", ".ogg", ".wma":
                return AUDIO;
            case ".mp4", ".avi", ".mov", ".wmv", ".flv", ".mkv", ".webm":
                return VIDEO;
            case ".jpg", ".jpeg", ".png", ".gif", ".bmp", ".svg", ".tiff":
                return IMAGES;
            case ".html", ".htm", ".url":
                return LINKS;
            default:
                return OTHER;
        }
    }
    
    @Override
    public String toString() {
        return getDisplayText();
    }
}