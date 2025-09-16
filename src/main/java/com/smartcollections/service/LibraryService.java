package com.smartcollections.service;

import com.smartcollections.model.Item;
import com.smartcollections.model.Memento;
import com.smartcollections.model.Task;
import com.smartcollections.model.Category;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Core service class managing the Smart Collections library.
 * 
 * Uses efficient data structures as specified in requirements:
 * - ArrayList for main items storage (good for indexed access and iteration)
 * - LinkedList for recently viewed (efficient add/remove at ends)
 * - HashSet for duplicate detection by file path
 * - HashMap for keyword indexing (O(1) lookups)
 * - TreeMap for tag frequency (sorted access)
 * - Stack for undo operations
 * - PriorityQueue for task management
 * 
 * Thread-safe operations where needed for potential multi-threading.
 * 
 * @author Syarifah Haninah
 */
public class LibraryService {
    
    // Core data storage - ArrayList chosen for indexed access and efficient iteration
    // ArrayList vs LinkedList: ArrayList preferred here because we need frequent
    // random access for search/filter operations and indexed access for UI lists
    private final List<Item> items = new ArrayList<>();
    
    // Recently viewed items - LinkedList chosen for efficient add/remove at ends
    // LinkedList vs ArrayList: LinkedList preferred for queue-like operations
    // where we frequently add to front and remove from back
    private final LinkedList<Item> recentlyViewed = new LinkedList<>();
    
    // Undo stack - Stack for LIFO behavior
    private final Stack<Memento> undoStack = new Stack<>();
    
    // Task queue - PriorityQueue for automatic priority ordering
    private final PriorityQueue<Task> taskQueue = new PriorityQueue<>();
    
    // Duplicate detection - HashSet for O(1) lookups by file path
    private final Set<String> importedFilePaths = new HashSet<>();
    
    // Keyword indexing - HashMap for O(1) keyword lookups
    // Maps keyword -> Set of item IDs containing that keyword
    private final Map<String, Set<String>> keywordIndex = new ConcurrentHashMap<>();
    
    // Tag frequency tracking - TreeMap for sorted access by tag name
    private final Map<String, Integer> tagFrequency = new TreeMap<>();
    
    // Constants for recently viewed list management
    private static final int MAX_RECENTLY_VIEWED = 20;
    private static final int MAX_UNDO_STACK = 50;
    
    /**
     * Adds a new item to the library.
     * Updates all relevant indices and creates undo memento.
     * 
     * @param item The item to add
     * @throws IllegalArgumentException if item is null or already exists
     */
    public void addItem(Item item) {
        if (item == null) {
            throw new IllegalArgumentException("Item cannot be null");
        }
        
        // Check for duplicates by ID
        if (items.stream().anyMatch(existing -> existing.getId().equals(item.getId()))) {
            throw new IllegalArgumentException("Item with ID " + item.getId() + " already exists");
        }
        
        // Add to main collection
        items.add(item);
        
        // Update file path tracking if applicable
        if (item.getFilePath() != null) {
            importedFilePaths.add(item.getFilePath());
        }
        
        // Update keyword index
        updateKeywordIndexForItem(item, true);
        
        // Update tag frequencies
        updateTagFrequencies(item.getTags(), true);
        
        // Create undo memento
        addToUndoStack(Memento.createAddMemento(item));
    }
    
    /**
     * Removes an item from the library.
     * Updates all relevant indices and creates undo memento.
     * 
     * @param itemId The ID of the item to remove
     * @return true if item was removed, false if not found
     */
    public boolean removeItem(String itemId) {
        if (itemId == null) return false;
        
        Item itemToRemove = findItemById(itemId);
        if (itemToRemove == null) return false;
        
        // Remove from main collection
        items.removeIf(item -> item.getId().equals(itemId));
        
        // Remove from recently viewed
        recentlyViewed.removeIf(item -> item.getId().equals(itemId));
        
        // Update file path tracking
        if (itemToRemove.getFilePath() != null) {
            importedFilePaths.remove(itemToRemove.getFilePath());
        }
        
        // Update keyword index
        updateKeywordIndexForItem(itemToRemove, false);
        
        // Update tag frequencies
        updateTagFrequencies(itemToRemove.getTags(), false);
        
        // Remove associated tasks
        taskQueue.removeIf(task -> itemId.equals(task.getItemId()));
        
        // Create undo memento
        addToUndoStack(Memento.createDeleteMemento(itemToRemove));
        
        return true;
    }
    
    /**
     * Updates an existing item in the library.
     * Handles index updates and creates undo memento.
     * 
     * @param updatedItem The updated item
     * @return true if item was updated, false if not found
     */
    public boolean updateItem(Item updatedItem) {
        if (updatedItem == null) return false;
        
        Item originalItem = findItemById(updatedItem.getId());
        if (originalItem == null) return false;
        
        // Create memento before changes
        Item originalCopy = createItemCopy(originalItem);
        
        // Find and replace in main collection
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getId().equals(updatedItem.getId())) {
                items.set(i, updatedItem);
                break;
            }
        }
        
        // Update keyword index (remove old, add new)
        updateKeywordIndexForItem(originalItem, false);
        updateKeywordIndexForItem(updatedItem, true);
        
        // Update tag frequencies
        updateTagFrequencies(originalItem.getTags(), false);
        updateTagFrequencies(updatedItem.getTags(), true);
        
        // Update file path tracking
        if (originalItem.getFilePath() != null) {
            importedFilePaths.remove(originalItem.getFilePath());
        }
        if (updatedItem.getFilePath() != null) {
            importedFilePaths.add(updatedItem.getFilePath());
        }
        
        // Create undo memento
        addToUndoStack(Memento.createEditMemento(originalCopy, updatedItem));
        
        return true;
    }
    
    /**
     * Finds an item by its ID.
     * 
     * @param itemId The item ID to search for
     * @return The item if found, null otherwise
     */
    public Item findItemById(String itemId) {
        if (itemId == null) return null;
        
        return items.stream()
                .filter(item -> item.getId().equals(itemId))
                .findFirst()
                .orElse(null);
    }
    
    /**
     * Searches items by keyword using the keyword index.
     * Returns results ranked by frequency using PriorityQueue.
     * 
     * @param keyword The keyword to search for (case-insensitive)
     * @return List of items containing the keyword, ranked by relevance
     */
    public List<Item> searchByKeyword(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return new ArrayList<>(items);
        }
        
        String normalizedKeyword = keyword.trim().toLowerCase();
        Set<String> matchingItemIds = keywordIndex.get(normalizedKeyword);
        
        if (matchingItemIds == null || matchingItemIds.isEmpty()) {
            return new ArrayList<>();
        }
        
        // Create priority queue for ranking results
        // Higher frequency (more keyword matches) = higher priority
        PriorityQueue<ItemScore> rankedResults = new PriorityQueue<>(
            (a, b) -> Integer.compare(b.score, a.score) // Descending order
        );
        
        for (String itemId : matchingItemIds) {
            Item item = findItemById(itemId);
            if (item != null) {
                int score = calculateRelevanceScore(item, normalizedKeyword);
                rankedResults.offer(new ItemScore(item, score));
            }
        }
        
        // Convert back to list maintaining ranking
        List<Item> results = new ArrayList<>();
        while (!rankedResults.isEmpty()) {
            results.add(rankedResults.poll().item);
        }
        
        return results;
    }
    
    /**
     * Filters items by category.
     * 
     * @param category The category to filter by
     * @return List of items in the specified category
     */
    public List<Item> filterByCategory(Category category) {
        if (category == null) {
            return new ArrayList<>(items);
        }
        
        return items.stream()
                .filter(item -> item.getCategory() == category)
                .collect(Collectors.toList());
    }
    
    /**
     * Filters items by tag.
     * 
     * @param tag The tag to filter by
     * @return List of items with the specified tag
     */
    public List<Item> filterByTag(String tag) {
        if (tag == null || tag.trim().isEmpty()) {
            return new ArrayList<>(items);
        }
        
        String normalizedTag = tag.trim().toLowerCase();
        return items.stream()
                .filter(item -> item.hasTag(normalizedTag))
                .collect(Collectors.toList());
    }
    
    /**
     * Adds an item to the recently viewed list.
     * Maintains maximum size and moves item to front if already present.
     * 
     * @param item The item that was viewed
     */
    public void addToRecentlyViewed(Item item) {
        if (item == null) return;
        
        // Remove if already present
        recentlyViewed.removeIf(existing -> existing.getId().equals(item.getId()));
        
        // Add to front
        recentlyViewed.addFirst(item);
        
        // Maintain maximum size
        while (recentlyViewed.size() > MAX_RECENTLY_VIEWED) {
            recentlyViewed.removeLast();
        }
    }
    
    /**
     * Gets the recently viewed items list.
     * 
     * @return Copy of recently viewed items (most recent first)
     */
    public List<Item> getRecentlyViewed() {
        return new ArrayList<>(recentlyViewed);
    }
    
    /**
     * Adds a task to the priority queue.
     * 
     * @param task The task to add
     */
    public void addTask(Task task) {
        if (task != null) {
            taskQueue.offer(task);
        }
    }
    
    /**
     * Gets the next task from the priority queue without removing it.
     * 
     * @return The highest priority task, or null if queue is empty
     */
    public Task peekNextTask() {
        return taskQueue.peek();
    }
    
    /**
     * Removes and returns the next task from the priority queue.
     * 
     * @return The highest priority task, or null if queue is empty
     */
    public Task processNextTask() {
        return taskQueue.poll();
    }
    
    /**
     * Gets all tasks as a list (for UI display).
     * 
     * @return List of all tasks sorted by priority
     */
    public List<Task> getAllTasks() {
        return new ArrayList<>(taskQueue);
    }
    
    /**
     * Removes a task by ID.
     * 
     * @param taskId The task ID to remove
     * @return true if task was removed
     */
    public boolean removeTask(String taskId) {
        return taskQueue.removeIf(task -> task.getId().equals(taskId));
    }
    
    /**
     * Attempts to undo the last operation.
     * 
     * @return true if undo was successful, false if nothing to undo
     */
    public boolean undo() {
        if (undoStack.isEmpty()) return false;
        
        Memento memento = undoStack.pop();
        
        switch (memento.getOperationType()) {
            case ADD:
                // Undo add by removing the item
                return removeItemSilently(memento.getItemId());
                
            case DELETE:
                // Undo delete by re-adding the item
                Item restoredItem = memento.getOriginalItemCopy();
                if (restoredItem != null) {
                    addItemSilently(restoredItem);
                    return true;
                }
                break;
                
            case EDIT:
                // Undo edit by restoring original version
                Item originalItem = memento.getOriginalItemCopy();
                if (originalItem != null) {
                    updateItemSilently(originalItem);
                    return true;
                }
                break;
                
            case IMPORT:
                // Import operations are complex to undo, would require tracking
                // all imported items. For now, return false (not supported).
                // This could be enhanced in future versions.
                return false;
        }
        
        return false;
    }
    
    /**
     * Gets description of what can be undone.
     * 
     * @return Description of last operation, or null if nothing to undo
     */
    public String getUndoDescription() {
        if (undoStack.isEmpty()) return null;
        return undoStack.peek().getUndoDescription();
    }
    
    /**
     * Checks if a file path has already been imported.
     * 
     * @param filePath The absolute file path to check
     * @return true if the file has been imported before
     */
    public boolean isFileAlreadyImported(String filePath) {
        return filePath != null && importedFilePaths.contains(filePath);
    }
    
    /**
     * Gets all items in the library.
     * 
     * @return Copy of all items
     */
    public List<Item> getAllItems() {
        return new ArrayList<>(items);
    }
    
    /**
     * Gets the total count of items.
     * 
     * @return Number of items in the library
     */
    public int getItemCount() {
        return items.size();
    }
    
    /**
     * Gets tag frequency map.
     * 
     * @return Copy of tag frequencies (sorted by tag name)
     */
    public Map<String, Integer> getTagFrequencies() {
        return new TreeMap<>(tagFrequency);
    }
    
    /**
     * Clears all data from the library.
     */
    public void clear() {
        items.clear();
        recentlyViewed.clear();
        undoStack.clear();
        taskQueue.clear();
        importedFilePaths.clear();
        keywordIndex.clear();
        tagFrequency.clear();
    }
    
    // Private helper methods
    
    private void updateKeywordIndexForItem(Item item, boolean add) {
        List<String> keywords = item.getKeywords();
        
        for (String keyword : keywords) {
            keywordIndex.computeIfAbsent(keyword, k -> new HashSet<>());
            
            if (add) {
                keywordIndex.get(keyword).add(item.getId());
            } else {
                keywordIndex.get(keyword).remove(item.getId());
                // Remove empty sets to save memory
                if (keywordIndex.get(keyword).isEmpty()) {
                    keywordIndex.remove(keyword);
                }
            }
        }
    }
    
    private void updateTagFrequencies(List<String> tags, boolean add) {
        for (String tag : tags) {
            if (add) {
                tagFrequency.merge(tag, 1, Integer::sum);
            } else {
                tagFrequency.computeIfPresent(tag, (key, count) -> {
                    int newCount = count - 1;
                    return newCount > 0 ? newCount : null; // Remove if count reaches 0
                });
            }
        }
    }
    
    private int calculateRelevanceScore(Item item, String keyword) {
        int score = 0;
        List<String> keywords = item.getKeywords();
        
        for (String itemKeyword : keywords) {
            if (itemKeyword.equals(keyword)) {
                score += 3; // Exact match
            } else if (itemKeyword.contains(keyword)) {
                score += 1; // Partial match
            }
        }
        
        return score;
    }
    
    private void addToUndoStack(Memento memento) {
        undoStack.push(memento);
        
        // Maintain maximum size
        while (undoStack.size() > MAX_UNDO_STACK) {
            undoStack.remove(0); // Remove oldest
        }
    }
    
    private boolean removeItemSilently(String itemId) {
        return items.removeIf(item -> item.getId().equals(itemId));
    }
    
    private void addItemSilently(Item item) {
        items.add(item);
        updateKeywordIndexForItem(item, true);
        updateTagFrequencies(item.getTags(), true);
    }
    
    private void updateItemSilently(Item updatedItem) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getId().equals(updatedItem.getId())) {
                Item oldItem = items.get(i);
                updateKeywordIndexForItem(oldItem, false);
                updateTagFrequencies(oldItem.getTags(), false);
                
                items.set(i, updatedItem);
                updateKeywordIndexForItem(updatedItem, true);
                updateTagFrequencies(updatedItem.getTags(), true);
                break;
            }
        }
    }
    
    private Item createItemCopy(Item original) {
        Item copy = new Item(original.getTitle(), original.getCategory());
        copy.setTags(original.getTags());
        copy.setRating(original.getRating());
        copy.setMediaUrl(original.getMediaUrl());
        copy.setFilePath(original.getFilePath());
        copy.setContent(original.getContent());
        copy.setFileSize(original.getFileSize());
        copy.setFileExtension(original.getFileExtension());
        return copy;
    }
    
    /**
     * Helper class for ranking search results.
     */
    private static class ItemScore {
        final Item item;
        final int score;
        
        ItemScore(Item item, int score) {
            this.item = item;
            this.score = score;
        }
    }
}