package com.smartcollections.service;

import com.smartcollections.model.Item;
import com.smartcollections.model.Task;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Service for handling persistent storage of library data using binary/object I/O.
 * 
 * Features:
 * - Versioned file format for future compatibility
 * - Robust error handling with try-with-resources
 * - Automatic backup functionality
 * - Integrity checks for data validation
 * - Support for incremental saves
 * 
 * File Format:
 * - Header: Magic number (4 bytes) + Version (4 bytes) + Timestamp (8 bytes)
 * - Data: Serialized LibraryData object
 * - Footer: Checksum for integrity verification
 * 
 * @author Syarifah Haninah
 */
public class PersistenceService {
    
    // File format constants
    private static final int MAGIC_NUMBER = 0x534D4152; // "SMAR" in hex
    private static final int CURRENT_VERSION = 1;
    private static final String DATA_FILE = "library.dat";
    private static final String BACKUP_DIR = "backups";
    private static final String DATA_DIR = "data";
    
    // Paths
    private final Path dataFile;
    private final Path backupDirectory;
    
    /**
     * Creates a new PersistenceService with default data directory.
     */
    public PersistenceService() {
        this(Paths.get(System.getProperty("user.home"), ".smartcollections"));
    }
    
    /**
     * Creates a new PersistenceService with custom data directory.
     * 
     * @param dataDirectory The directory to store data files
     */
    public PersistenceService(Path dataDirectory) {
        this.dataFile = dataDirectory.resolve(DATA_DIR).resolve(DATA_FILE);
        this.backupDirectory = dataDirectory.resolve(BACKUP_DIR);
        
        // Ensure directories exist
        initializeDirectories();
    }
    
    /**
     * Saves the entire library to persistent storage.
     * 
     * @param libraryService The library service to save
     * @throws IOException if save operation fails
     */
    public void saveLibrary(LibraryService libraryService) throws IOException {
        // Create temporary file for atomic write
        Path tempFile = dataFile.getParent().resolve(DATA_FILE + ".tmp");
        
        try (FileOutputStream fos = new FileOutputStream(tempFile.toFile());
             BufferedOutputStream bos = new BufferedOutputStream(fos);
             ObjectOutputStream oos = new ObjectOutputStream(bos)) {
            
            // Write file header
            writeHeader(oos);
            
            // Create and write library data
            LibraryData libraryData = createLibraryData(libraryService);
            oos.writeObject(libraryData);
            
            // Write footer (simple checksum)
            long checksum = calculateChecksum(libraryData);
            oos.writeLong(checksum);
            
            // Ensure all data is written
            oos.flush();
            bos.flush();
            fos.flush();
            fos.getFD().sync(); // Force OS to write to disk
            
        } catch (IOException e) {
            // Clean up temp file on error
            try {
                Files.deleteIfExists(tempFile);
            } catch (IOException cleanupEx) {
                e.addSuppressed(cleanupEx);
            }
            throw new IOException("Failed to save library data", e);
        }
        
        // Atomic move - replace old file with new one
        try {
            Files.move(tempFile, dataFile, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IOException("Failed to finalize save operation", e);
        }
    }
    
    /**
     * Loads the library from persistent storage.
     * 
     * @param libraryService The library service to populate
     * @throws IOException if load operation fails
     */
    public void loadLibrary(LibraryService libraryService) throws IOException {
        if (!Files.exists(dataFile)) {
            // No existing data file - this is normal for first run
            return;
        }
        
        try (FileInputStream fis = new FileInputStream(dataFile.toFile());
             BufferedInputStream bis = new BufferedInputStream(fis);
             ObjectInputStream ois = new ObjectInputStream(bis)) {
            
            // Read and validate header
            FileHeader header = readHeader(ois);
            validateHeader(header);
            
            // Read library data
            LibraryData libraryData = (LibraryData) ois.readObject();
            
            // Read and validate checksum
            long storedChecksum = ois.readLong();
            long calculatedChecksum = calculateChecksum(libraryData);
            
            if (storedChecksum != calculatedChecksum) {
                throw new IOException("Data integrity check failed - file may be corrupted");
            }
            
            // Populate library service
            populateLibraryService(libraryService, libraryData);
            
        } catch (ClassNotFoundException e) {
            throw new IOException("Failed to load library data - incompatible format", e);
        } catch (IOException e) {
            throw new IOException("Failed to load library data", e);
        }
    }
    
    /**
     * Creates an automatic backup of the current library.
     * 
     * @throws IOException if backup operation fails
     */
    public void autoBackup() throws IOException {
        if (!Files.exists(dataFile)) {
            return; // Nothing to backup
        }
        
        // Create backup filename with timestamp
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String backupFileName = "library_" + timestamp + ".dat";
        Path backupFile = backupDirectory.resolve(backupFileName);
        
        try {
            Files.copy(dataFile, backupFile, StandardCopyOption.REPLACE_EXISTING);
            
            // Clean up old backups (keep last 10)
            cleanupOldBackups();
            
        } catch (IOException e) {
            throw new IOException("Failed to create backup", e);
        }
    }
    
    /**
     * Restores library from a specific backup file.
     * 
     * @param backupFileName The backup file name to restore from
     * @param libraryService The library service to populate
     * @throws IOException if restore operation fails
     */
    public void restoreFromBackup(String backupFileName, LibraryService libraryService) throws IOException {
        Path backupFile = backupDirectory.resolve(backupFileName);
        
        if (!Files.exists(backupFile)) {
            throw new IOException("Backup file not found: " + backupFileName);
        }
        
        // Save current state as emergency backup
        String emergencyBackup = "emergency_" + 
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".dat";
        if (Files.exists(dataFile)) {
            Files.copy(dataFile, backupDirectory.resolve(emergencyBackup), StandardCopyOption.REPLACE_EXISTING);
        }
        
        try {
            // Copy backup to main data file
            Files.copy(backupFile, dataFile, StandardCopyOption.REPLACE_EXISTING);
            
            // Load the restored data
            loadLibrary(libraryService);
            
        } catch (IOException e) {
            throw new IOException("Failed to restore from backup: " + backupFileName, e);
        }
    }
    
    /**
     * Lists available backup files.
     * 
     * @return List of backup file names sorted by date (newest first)
     * @throws IOException if unable to list backups
     */
    public List<String> listBackups() throws IOException {
        List<String> backups = new ArrayList<>();
        
        if (!Files.exists(backupDirectory)) {
            return backups;
        }
        
        try {
            Files.list(backupDirectory)
                    .filter(path -> path.getFileName().toString().endsWith(".dat"))
                    .sorted((p1, p2) -> p2.getFileName().compareTo(p1.getFileName())) // Newest first
                    .forEach(path -> backups.add(path.getFileName().toString()));
        } catch (IOException e) {
            throw new IOException("Failed to list backup files", e);
        }
        
        return backups;
    }
    
    /**
     * Gets the size of the main data file.
     * 
     * @return File size in bytes, or 0 if file doesn't exist
     */
    public long getDataFileSize() {
        try {
            return Files.exists(dataFile) ? Files.size(dataFile) : 0;
        } catch (IOException e) {
            return 0;
        }
    }
    
    /**
     * Checks if a data file exists.
     * 
     * @return true if data file exists
     */
    public boolean dataFileExists() {
        return Files.exists(dataFile);
    }
    
    // Private helper methods
    
    private void initializeDirectories() {
        try {
            Files.createDirectories(dataFile.getParent());
            Files.createDirectories(backupDirectory);
        } catch (IOException e) {
            throw new RuntimeException("Failed to create data directories", e);
        }
    }
    
    private void writeHeader(ObjectOutputStream oos) throws IOException {
        oos.writeInt(MAGIC_NUMBER);
        oos.writeInt(CURRENT_VERSION);
        oos.writeLong(System.currentTimeMillis());
    }
    
    private FileHeader readHeader(ObjectInputStream ois) throws IOException {
        int magic = ois.readInt();
        int version = ois.readInt();
        long timestamp = ois.readLong();
        return new FileHeader(magic, version, timestamp);
    }
    
    private void validateHeader(FileHeader header) throws IOException {
        if (header.magic != MAGIC_NUMBER) {
            throw new IOException("Invalid file format - magic number mismatch");
        }
        
        if (header.version > CURRENT_VERSION) {
            throw new IOException("Unsupported file version: " + header.version + 
                                ". This version of the application supports up to version " + CURRENT_VERSION);
        }
    }
    
    private LibraryData createLibraryData(LibraryService libraryService) {
        return new LibraryData(
                libraryService.getAllItems(),
                libraryService.getAllTasks(),
                libraryService.getRecentlyViewed(),
                libraryService.getTagFrequencies()
        );
    }
    
    private void populateLibraryService(LibraryService libraryService, LibraryData data) {
        // Clear existing data
        libraryService.clear();
        
        // Add items
        for (Item item : data.items) {
            libraryService.addItem(item);
        }
        
        // Add tasks
        for (Task task : data.tasks) {
            libraryService.addTask(task);
        }
        
        // Restore recently viewed (in reverse order to maintain correct sequence)
        List<Item> recentlyViewed = data.recentlyViewed;
        for (int i = recentlyViewed.size() - 1; i >= 0; i--) {
            libraryService.addToRecentlyViewed(recentlyViewed.get(i));
        }
    }
    
    private long calculateChecksum(LibraryData data) {
        // Simple checksum based on data characteristics
        long checksum = 0;
        
        checksum += data.items.size() * 31;
        checksum += data.tasks.size() * 37;
        checksum += data.recentlyViewed.size() * 41;
        checksum += data.tagFrequencies.size() * 43;
        
        // Add hash codes of first few items for more uniqueness
        int itemCount = Math.min(3, data.items.size());
        for (int i = 0; i < itemCount; i++) {
            checksum += data.items.get(i).getId().hashCode();
        }
        
        return checksum;
    }
    
    private void cleanupOldBackups() throws IOException {
        List<String> backups = listBackups();
        
        // Keep only the 10 most recent backups
        if (backups.size() > 10) {
            for (int i = 10; i < backups.size(); i++) {
                try {
                    Files.deleteIfExists(backupDirectory.resolve(backups.get(i)));
                } catch (IOException e) {
                    // Log warning but don't fail the backup operation
                    System.err.println("Warning: Failed to delete old backup: " + backups.get(i));
                }
            }
        }
    }
    
    // Helper classes
    
    private static class FileHeader {
        final int magic;
        final int version;
        @SuppressWarnings("unused") // Stored for future use in file format evolution
        final long timestamp;
        
        FileHeader(int magic, int version, long timestamp) {
            this.magic = magic;
            this.version = version;
            this.timestamp = timestamp;
        }
    }
    
    /**
     * Container class for serializing library data.
     */
    private static class LibraryData implements Serializable {
        private static final long serialVersionUID = 1L;
        
        final List<Item> items;
        final List<Task> tasks;
        final List<Item> recentlyViewed;
        final java.util.Map<String, Integer> tagFrequencies;
        
        LibraryData(List<Item> items, List<Task> tasks, List<Item> recentlyViewed, 
                   java.util.Map<String, Integer> tagFrequencies) {
            this.items = new ArrayList<>(items);
            this.tasks = new ArrayList<>(tasks);
            this.recentlyViewed = new ArrayList<>(recentlyViewed);
            this.tagFrequencies = new java.util.HashMap<>(tagFrequencies);
        }
    }
}