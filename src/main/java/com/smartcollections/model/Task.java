package com.smartcollections.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Represents a study task with priority for the priority queue system.
 * Tasks help users organize their study and work priorities.
 * 
 * Implements Comparable for priority queue ordering (highest priority first).
 * 
 * @author Syarifah Haninah
 */
public class Task implements Serializable, Comparable<Task> {
    private static final long serialVersionUID = 1L;
    
    private final String id;
    private String title;
    private String description;
    private String itemId; // Reference to associated Item
    private Priority priority;
    private LocalDateTime deadline;
    private LocalDateTime createdAt;
    private boolean completed;
    
    /**
     * Task priority levels for queue ordering.
     */
    public enum Priority {
        LOW(1, "Low", "🟢"),
        MEDIUM(2, "Medium", "🟡"),
        HIGH(3, "High", "🟠"),
        URGENT(4, "Urgent", "🔴");
        
        private final int value;
        private final String displayName;
        private final String icon;
        
        Priority(int value, String displayName, String icon) {
            this.value = value;
            this.displayName = displayName;
            this.icon = icon;
        }
        
        public int getValue() { return value; }
        public String getDisplayName() { return displayName; }
        public String getIcon() { return icon; }
        public String getDisplayText() { return icon + " " + displayName; }
        
        @Override
        public String toString() { return getDisplayText(); }
    }
    
    /**
     * Creates a new task with the specified details.
     * 
     * @param title The task title
     * @param description The task description
     * @param itemId The ID of the associated item (can be null)
     * @param priority The task priority
     * @param deadline The task deadline (can be null)
     */
    public Task(String title, String description, String itemId, Priority priority, LocalDateTime deadline) {
        this.id = UUID.randomUUID().toString();
        this.title = Objects.requireNonNull(title, "Title cannot be null");
        this.description = description;
        this.itemId = itemId;
        this.priority = Objects.requireNonNull(priority, "Priority cannot be null");
        this.deadline = deadline;
        this.createdAt = LocalDateTime.now();
        this.completed = false;
    }
    
    /**
     * Creates a simple task with just title and priority.
     * 
     * @param title The task title
     * @param priority The task priority
     */
    public Task(String title, Priority priority) {
        this(title, null, null, priority, null);
    }
    
    /**
     * Compares tasks for priority queue ordering.
     * Higher priority tasks come first, with deadline as secondary sort.
     * 
     * @param other The other task to compare to
     * @return Comparison result for priority queue ordering
     */
    @Override
    public int compareTo(Task other) {
        // First compare by priority (higher priority first)
        int priorityComparison = Integer.compare(other.priority.getValue(), this.priority.getValue());
        if (priorityComparison != 0) {
            return priorityComparison;
        }
        
        // If priorities are equal, compare by deadline (earlier deadlines first)
        if (this.deadline != null && other.deadline != null) {
            return this.deadline.compareTo(other.deadline);
        } else if (this.deadline != null) {
            return -1; // This task has deadline, other doesn't
        } else if (other.deadline != null) {
            return 1; // Other task has deadline, this doesn't
        }
        
        // If both have same priority and no deadlines, sort by creation time
        return this.createdAt.compareTo(other.createdAt);
    }
    
    /**
     * Marks the task as completed.
     */
    public void markCompleted() {
        this.completed = true;
    }
    
    /**
     * Marks the task as not completed.
     */
    public void markIncomplete() {
        this.completed = false;
    }
    
    /**
     * Checks if the task is overdue.
     * 
     * @return true if the task has a deadline that has passed
     */
    public boolean isOverdue() {
        return deadline != null && LocalDateTime.now().isAfter(deadline) && !completed;
    }
    
    /**
     * Gets the number of days until the deadline.
     * 
     * @return Days until deadline, or null if no deadline
     */
    public Long getDaysUntilDeadline() {
        if (deadline == null) return null;
        
        LocalDateTime now = LocalDateTime.now();
        return java.time.Duration.between(now, deadline).toDays();
    }
    
    // Getters and Setters
    public String getId() { return id; }
    
    public String getTitle() { return title; }
    public void setTitle(String title) { 
        this.title = Objects.requireNonNull(title, "Title cannot be null"); 
    }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }
    
    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { 
        this.priority = Objects.requireNonNull(priority, "Priority cannot be null"); 
    }
    
    public LocalDateTime getDeadline() { return deadline; }
    public void setDeadline(LocalDateTime deadline) { this.deadline = deadline; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    
    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Task task = (Task) obj;
        return Objects.equals(id, task.id);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
    
    @Override
    public String toString() {
        return String.format("Task{id='%s', title='%s', priority=%s, completed=%b}", 
                           id, title, priority, completed);
    }
}