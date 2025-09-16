package com.smartcollections.service;

import com.smartcollections.model.Category;
import com.smartcollections.model.Item;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Service for recursively importing files from directories into the Smart Collections library.
 * 
 * Features:
 * - Recursive directory traversal using Java NIO.2
 * - Support for multiple file types (.txt, .md, .pdf, .mp3, .mp4, etc.)
 * - Duplicate detection using HashSet for O(1) lookup by absolute path
 * - Progress monitoring for UI feedback
 * - Concurrent processing for large directories
 * - Robust error handling and recovery
 * 
 * Supported file types:
 * - Text: .txt, .md, .rtf, .doc, .docx
 * - Documents: .pdf
 * - Audio: .mp3, .wav, .aac, .flac, .ogg, .wma
 * - Video: .mp4, .avi, .mov, .wmv, .flv, .mkv, .webm
 * - Images: .jpg, .jpeg, .png, .gif, .bmp, .svg, .tiff
 * 
 * @author Syarifah Haninah
 */
public class FileImportService {
    
    // Supported file extensions by category
    private static final Set<String> TEXT_EXTENSIONS = Set.of(
            ".txt", ".md", ".rtf", ".doc", ".docx", ".odt"
    );
    
    private static final Set<String> DOCUMENT_EXTENSIONS = Set.of(
            ".pdf"
    );
    
    private static final Set<String> AUDIO_EXTENSIONS = Set.of(
            ".mp3", ".wav", ".aac", ".flac", ".ogg", ".wma", ".m4a"
    );
    
    private static final Set<String> VIDEO_EXTENSIONS = Set.of(
            ".mp4", ".avi", ".mov", ".wmv", ".flv", ".mkv", ".webm", ".m4v"
    );
    
    private static final Set<String> IMAGE_EXTENSIONS = Set.of(
            ".jpg", ".jpeg", ".png", ".gif", ".bmp", ".svg", ".tiff", ".tif"
    );
    
    // All supported extensions combined
    private static final Set<String> ALL_SUPPORTED_EXTENSIONS;
    
    static {
        Set<String> allExtensions = new HashSet<>();
        allExtensions.addAll(TEXT_EXTENSIONS);
        allExtensions.addAll(DOCUMENT_EXTENSIONS);
        allExtensions.addAll(AUDIO_EXTENSIONS);
        allExtensions.addAll(VIDEO_EXTENSIONS);
        allExtensions.addAll(IMAGE_EXTENSIONS);
        ALL_SUPPORTED_EXTENSIONS = Collections.unmodifiableSet(allExtensions);
    }
    
    private final LibraryService libraryService;
    private final ExecutorService executorService;
    
    // Import progress tracking
    private volatile int totalFiles = 0;
    private volatile int processedFiles = 0;
    private volatile int importedFiles = 0;
    private volatile int skippedFiles = 0;
    private volatile boolean importInProgress = false;
    
    // Import listeners
    private final List<ImportProgressListener> progressListeners = new ArrayList<>();
    
    /**
     * Interface for receiving import progress updates.
     */
    public interface ImportProgressListener {
        void onProgressUpdate(int processed, int total, String currentFile);
        void onImportComplete(int imported, int skipped, int total);
        void onError(String message, Exception exception);
    }
    
    /**
     * Result class containing import statistics.
     */
    public static class ImportResult {
        public final int totalFiles;
        public final int importedFiles;
        public final int skippedFiles;
        public final int errorFiles;
        public final List<String> errors;
        
        public ImportResult(int totalFiles, int importedFiles, int skippedFiles, int errorFiles, List<String> errors) {
            this.totalFiles = totalFiles;
            this.importedFiles = importedFiles;
            this.skippedFiles = skippedFiles;
            this.errorFiles = errorFiles;
            this.errors = new ArrayList<>(errors);
        }
        
        public boolean hasErrors() {
            return errorFiles > 0;
        }
        
        public double getSuccessRate() {
            return totalFiles > 0 ? (double) importedFiles / totalFiles : 0.0;
        }
    }
    
    /**
     * Creates a new FileImportService.
     * 
     * @param libraryService The library service to import files into
     */
    public FileImportService(LibraryService libraryService) {
        this.libraryService = Objects.requireNonNull(libraryService, "Library service cannot be null");
        this.executorService = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());
    }
    
    /**
     * Recursively imports files from the specified directory.
     * 
     * @param directoryPath The root directory to import from
     * @return CompletableFuture containing the import result
     */
    public CompletableFuture<ImportResult> importFromDirectory(Path directoryPath) {
        if (importInProgress) {
            return CompletableFuture.failedFuture(
                new IllegalStateException("Import already in progress"));
        }
        
        return CompletableFuture.supplyAsync(() -> {
            importInProgress = true;
            resetCounters();
            
            try {
                return performImport(directoryPath);
            } finally {
                importInProgress = false;
            }
        }, executorService);
    }
    
    /**
     * Recursively imports files from the specified directory (synchronous version).
     * 
     * @param directoryPath The root directory to import from
     * @return ImportResult containing statistics
     * @throws IOException if directory access fails
     */
    public ImportResult importFromDirectorySync(Path directoryPath) throws IOException {
        if (importInProgress) {
            throw new IllegalStateException("Import already in progress");
        }
        
        importInProgress = true;
        resetCounters();
        
        try {
            return performImport(directoryPath);
        } finally {
            importInProgress = false;
        }
    }
    
    /**
     * Checks if the file extension is supported for import.
     * 
     * @param filePath The file path to check
     * @return true if the file type is supported
     */
    public boolean isSupportedFile(Path filePath) {
        String fileName = filePath.getFileName().toString().toLowerCase();
        int lastDot = fileName.lastIndexOf('.');
        
        if (lastDot == -1) return false;
        
        String extension = fileName.substring(lastDot);
        return ALL_SUPPORTED_EXTENSIONS.contains(extension);
    }
    
    /**
     * Gets the set of all supported file extensions.
     * 
     * @return Unmodifiable set of supported extensions
     */
    public Set<String> getSupportedExtensions() {
        return ALL_SUPPORTED_EXTENSIONS;
    }
    
    /**
     * Adds a progress listener.
     * 
     * @param listener The listener to add
     */
    public void addProgressListener(ImportProgressListener listener) {
        if (listener != null) {
            progressListeners.add(listener);
        }
    }
    
    /**
     * Removes a progress listener.
     * 
     * @param listener The listener to remove
     */
    public void removeProgressListener(ImportProgressListener listener) {
        progressListeners.remove(listener);
    }
    
    /**
     * Gets the current import progress.
     * 
     * @return Progress as percentage (0.0 to 1.0)
     */
    public double getProgress() {
        return totalFiles > 0 ? (double) processedFiles / totalFiles : 0.0;
    }
    
    /**
     * Checks if an import operation is currently in progress.
     * 
     * @return true if import is running
     */
    public boolean isImportInProgress() {
        return importInProgress;
    }
    
    /**
     * Shuts down the executor service. Call this when the service is no longer needed.
     */
    public void shutdown() {
        executorService.shutdown();
    }
    
    // Private implementation methods
    
    private ImportResult performImport(Path directoryPath) {
        List<String> errors = new ArrayList<>();
        
        try {
            // First pass: count total files for progress tracking
            totalFiles = countSupportedFiles(directoryPath);
            notifyProgressUpdate("Counting files...");
            
            if (totalFiles == 0) {
                return new ImportResult(0, 0, 0, 0, errors);
            }
            
            // Second pass: actually import the files
            ImportFileVisitor visitor = new ImportFileVisitor(errors);
            Files.walkFileTree(directoryPath, visitor);
            
            // Notify completion
            notifyImportComplete();
            
            return new ImportResult(totalFiles, importedFiles, skippedFiles, errors.size(), errors);
            
        } catch (IOException e) {
            String errorMsg = "Failed to traverse directory: " + e.getMessage();
            errors.add(errorMsg);
            notifyError(errorMsg, e);
            return new ImportResult(totalFiles, importedFiles, skippedFiles, errors.size(), errors);
        }
    }
    
    private int countSupportedFiles(Path directoryPath) throws IOException {
        CountingFileVisitor counter = new CountingFileVisitor();
        Files.walkFileTree(directoryPath, counter);
        return counter.getCount();
    }
    
    private Item createItemFromFile(Path filePath) throws IOException {
        // Get file information
        String fileName = filePath.getFileName().toString();
        String title = getFileNameWithoutExtension(fileName);
        String extension = getFileExtension(fileName);
        Category category = Category.fromFileExtension(extension);
        long fileSize = Files.size(filePath);
        String absolutePath = filePath.toAbsolutePath().toString();
        
        // Create item
        Item item = new Item(title, category, absolutePath, fileSize, extension);
        
        // Add basic tags based on file characteristics
        addAutomaticTags(item, filePath);
        
        // For text files, try to read some content
        if (TEXT_EXTENSIONS.contains(extension.toLowerCase()) && fileSize < 1024 * 1024) { // < 1MB
            try {
                String content = Files.readString(filePath);
                if (content.length() > 1000) {
                    content = content.substring(0, 1000) + "...";
                }
                item.setContent(content);
            } catch (IOException e) {
                // Content reading failed, but we can still import the file
                System.err.println("Warning: Could not read content from " + filePath + ": " + e.getMessage());
            }
        }
        
        return item;
    }
    
    private String getFileNameWithoutExtension(String fileName) {
        int lastDot = fileName.lastIndexOf('.');
        return lastDot > 0 ? fileName.substring(0, lastDot) : fileName;
    }
    
    private String getFileExtension(String fileName) {
        int lastDot = fileName.lastIndexOf('.');
        return lastDot >= 0 ? fileName.substring(lastDot) : "";
    }
    
    private void addAutomaticTags(Item item, Path filePath) {
        // Add parent directory as tag
        Path parent = filePath.getParent();
        if (parent != null) {
            String parentName = parent.getFileName().toString().toLowerCase();
            item.addTag(parentName);
        }
        
        // Add file extension as tag
        String extension = getFileExtension(filePath.getFileName().toString());
        if (!extension.isEmpty()) {
            item.addTag(extension.substring(1)); // Remove the dot
        }
        
        // Add category-based tags
        switch (item.getCategory()) {
            case NOTES:
                item.addTag("notes");
                break;
            case DOCUMENTS:
                item.addTag("document");
                break;
            case AUDIO:
                item.addTag("audio");
                item.addTag("media");
                break;
            case VIDEO:
                item.addTag("video");
                item.addTag("media");
                break;
            case IMAGES:
                item.addTag("image");
                item.addTag("visual");
                break;
            case SNIPPETS:
                item.addTag("snippet");
                item.addTag("text");
                break;
            case LINKS:
                item.addTag("link");
                item.addTag("web");
                break;
            case OTHER:
                item.addTag("misc");
                break;
        }
        
        // Add automatic import tag
        item.addTag("imported");
    }
    
    private void resetCounters() {
        totalFiles = 0;
        processedFiles = 0;
        importedFiles = 0;
        skippedFiles = 0;
    }
    
    private void notifyProgressUpdate(String currentFile) {
        for (ImportProgressListener listener : progressListeners) {
            try {
                listener.onProgressUpdate(processedFiles, totalFiles, currentFile);
            } catch (Exception e) {
                System.err.println("Error in progress listener: " + e.getMessage());
            }
        }
    }
    
    private void notifyImportComplete() {
        for (ImportProgressListener listener : progressListeners) {
            try {
                listener.onImportComplete(importedFiles, skippedFiles, totalFiles);
            } catch (Exception e) {
                System.err.println("Error in progress listener: " + e.getMessage());
            }
        }
    }
    
    private void notifyError(String message, Exception exception) {
        for (ImportProgressListener listener : progressListeners) {
            try {
                listener.onError(message, exception);
            } catch (Exception e) {
                System.err.println("Error in progress listener: " + e.getMessage());
            }
        }
    }
    
    // File visitor classes
    
    /**
     * File visitor for counting supported files.
     */
    private class CountingFileVisitor extends SimpleFileVisitor<Path> {
        private int count = 0;
        
        @Override
        public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
            if (isSupportedFile(file)) {
                count++;
            }
            return FileVisitResult.CONTINUE;
        }
        
        @Override
        public FileVisitResult visitFileFailed(Path file, IOException exc) {
            // Continue traversing even if some files can't be accessed
            return FileVisitResult.CONTINUE;
        }
        
        public int getCount() {
            return count;
        }
    }
    
    /**
     * File visitor for importing files.
     */
    private class ImportFileVisitor extends SimpleFileVisitor<Path> {
        private final List<String> errors;
        
        ImportFileVisitor(List<String> errors) {
            this.errors = errors;
        }
        
        @Override
        public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
            if (!isSupportedFile(file)) {
                return FileVisitResult.CONTINUE;
            }
            
            processedFiles++;
            String absolutePath = file.toAbsolutePath().toString();
            
            try {
                // Check for duplicates using the library service
                if (libraryService.isFileAlreadyImported(absolutePath)) {
                    skippedFiles++;
                } else {
                    // Create and add the item
                    Item item = createItemFromFile(file);
                    libraryService.addItem(item);
                    importedFiles++;
                }
                
                notifyProgressUpdate(file.getFileName().toString());
                
            } catch (Exception e) {
                String errorMsg = "Failed to import " + file + ": " + e.getMessage();
                errors.add(errorMsg);
                System.err.println(errorMsg);
            }
            
            return FileVisitResult.CONTINUE;
        }
        
        @Override
        public FileVisitResult visitFileFailed(Path file, IOException exc) {
            String errorMsg = "Failed to access " + file + ": " + exc.getMessage();
            errors.add(errorMsg);
            return FileVisitResult.CONTINUE;
        }
    }
}