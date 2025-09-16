package com.smartcollections.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.util.Duration;

import java.io.File;
import java.net.URI;

/**
 * Custom view component for previewing media files (audio/video).
 * 
 * Features:
 * - MediaView for video display
 * - Audio-only mode for audio files
 * - Basic media controls (play, pause, stop, seek)
 * - Volume control
 * - Progress indicator
 * - Error handling for invalid media files
 * - Graceful fallbacks for unsupported formats
 * 
 * Follows JavaFX best practices for media handling.
 * 
 * @author Syarifah Haninah
 */
public class MediaPreviewView extends VBox {
    
    // Media components
    private MediaView mediaView;
    private MediaPlayer mediaPlayer;
    private Media media;
    
    // Control components
    private Button playPauseButton;
    private Button stopButton;
    private Slider progressSlider;
    private Slider volumeSlider;
    private Label statusLabel;
    private Label durationLabel;
    
    // State
    private boolean isPlaying = false;
    private boolean isDraggingProgress = false;
    private String currentMediaUrl;
    
    /**
     * Creates a new MediaPreviewView.
     */
    public MediaPreviewView() {
        initializeComponents();
        setupLayout();
        setupEventHandlers();
        clear();
    }
    
    /**
     * Sets the media URL to preview.
     * 
     * @param mediaUrl The media file URL or path
     */
    public void setMediaUrl(String mediaUrl) {
        if (mediaUrl == null || mediaUrl.trim().isEmpty()) {
            clear();
            return;
        }
        
        // Don't reload if it's the same URL
        if (mediaUrl.equals(currentMediaUrl)) {
            return;
        }
        
        currentMediaUrl = mediaUrl;
        loadMedia(mediaUrl);
    }
    
    /**
     * Clears the media preview and resets controls.
     */
    public void clear() {
        stopMedia();
        currentMediaUrl = null;
        statusLabel.setText("No media selected");
        durationLabel.setText("--:--");
        progressSlider.setValue(0);
        setVisible(false);
    }
    
    /**
     * Stops media playback and releases resources.
     */
    public void stopMedia() {
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.dispose();
            mediaPlayer = null;
        }
        
        if (mediaView != null) {
            mediaView.setMediaPlayer(null);
        }
        
        media = null;
        isPlaying = false;
        updatePlayPauseButton();
    }
    
    // Private implementation methods
    
    private void initializeComponents() {
        // Media view for video
        mediaView = new MediaView();
        mediaView.setFitWidth(300);
        mediaView.setFitHeight(200);
        mediaView.setPreserveRatio(true);
        mediaView.setSmooth(true);
        
        // Control buttons
        playPauseButton = new Button("▶");
        playPauseButton.getStyleClass().add("media-button");
        playPauseButton.setPrefWidth(40);
        
        stopButton = new Button("⏹");
        stopButton.getStyleClass().add("media-button");
        stopButton.setPrefWidth(40);
        
        // Progress slider
        progressSlider = new Slider(0, 100, 0);
        progressSlider.getStyleClass().add("progress-slider");
        
        // Volume slider
        volumeSlider = new Slider(0, 1, 0.5);
        volumeSlider.getStyleClass().add("volume-slider");
        volumeSlider.setPrefWidth(80);
        
        // Status labels
        statusLabel = new Label("No media");
        statusLabel.getStyleClass().add("media-status");
        
        durationLabel = new Label("--:--");
        durationLabel.getStyleClass().add("media-duration");
    }
    
    private void setupLayout() {
        setSpacing(10);
        setPadding(new Insets(15));
        getStyleClass().add("media-preview");
        
        // Header
        Label headerLabel = new Label("🎬 Media Preview");
        headerLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        
        // Media view container
        VBox mediaContainer = new VBox();
        mediaContainer.setAlignment(Pos.CENTER);
        mediaContainer.getStyleClass().add("media-container");
        mediaContainer.getChildren().add(mediaView);
        
        // Controls layout
        HBox controlsBox = new HBox(10);
        controlsBox.setAlignment(Pos.CENTER);
        controlsBox.getChildren().addAll(playPauseButton, stopButton);
        
        // Progress layout
        HBox progressBox = new HBox(10);
        progressBox.setAlignment(Pos.CENTER);
        Label progressLabel = new Label("Progress:");
        progressBox.getChildren().addAll(progressLabel, progressSlider, durationLabel);
        
        // Volume layout
        HBox volumeBox = new HBox(10);
        volumeBox.setAlignment(Pos.CENTER);
        Label volumeLabel = new Label("🔊");
        volumeBox.getChildren().addAll(volumeLabel, volumeSlider);
        
        // Status layout
        HBox statusBox = new HBox();
        statusBox.setAlignment(Pos.CENTER);
        statusBox.getChildren().add(statusLabel);
        
        getChildren().addAll(
                headerLabel,
                mediaContainer,
                controlsBox,
                progressBox,
                volumeBox,
                statusBox
        );
    }
    
    private void setupEventHandlers() {
        // Play/pause button
        playPauseButton.setOnAction(e -> togglePlayPause());
        
        // Stop button
        stopButton.setOnAction(e -> stopPlayback());
        
        // Progress slider
        progressSlider.setOnMousePressed(e -> isDraggingProgress = true);
        progressSlider.setOnMouseReleased(e -> {
            isDraggingProgress = false;
            seekToPosition();
        });
        
        // Volume slider
        volumeSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (mediaPlayer != null) {
                mediaPlayer.setVolume(newVal.doubleValue());
            }
        });
    }
    
    private void loadMedia(String mediaUrl) {
        try {
            // Clean up previous media
            stopMedia();
            
            // Prepare URL
            String url = normalizeMediaUrl(mediaUrl);
            
            // Create media
            media = new Media(url);
            
            // Handle media errors
            media.setOnError(() -> {
                String error = media.getError() != null ? 
                        media.getError().getMessage() : "Unknown media error";
                handleMediaError("Failed to load media: " + error);
            });
            
            // Create media player
            mediaPlayer = new MediaPlayer(media);
            
            // Setup media player event handlers
            setupMediaPlayerHandlers();
            
            // Set media player to view
            mediaView.setMediaPlayer(mediaPlayer);
            
            statusLabel.setText("Loading...");
            setVisible(true);
            
        } catch (Exception e) {
            handleMediaError("Failed to load media: " + e.getMessage());
        }
    }
    
    private void setupMediaPlayerHandlers() {
        if (mediaPlayer == null) return;
        
        // Ready handler
        mediaPlayer.setOnReady(() -> {
            Duration duration = mediaPlayer.getTotalDuration();
            if (duration != null) {
                durationLabel.setText(formatDuration(duration));
                progressSlider.setMax(duration.toSeconds());
            }
            
            // Set initial volume
            mediaPlayer.setVolume(volumeSlider.getValue());
            
            statusLabel.setText("Ready");
            
            // Determine if this is video or audio
            if (mediaPlayer.getMedia().getWidth() > 0) {
                mediaView.setVisible(true);
                statusLabel.setText("Video ready");
            } else {
                mediaView.setVisible(false);
                statusLabel.setText("Audio ready");
            }
        });
        
        // Playing handler
        mediaPlayer.setOnPlaying(() -> {
            isPlaying = true;
            updatePlayPauseButton();
            statusLabel.setText("Playing");
        });
        
        // Paused handler
        mediaPlayer.setOnPaused(() -> {
            isPlaying = false;
            updatePlayPauseButton();
            statusLabel.setText("Paused");
        });
        
        // Stopped handler
        mediaPlayer.setOnStopped(() -> {
            isPlaying = false;
            updatePlayPauseButton();
            statusLabel.setText("Stopped");
            progressSlider.setValue(0);
        });
        
        // End of media handler
        mediaPlayer.setOnEndOfMedia(() -> {
            isPlaying = false;
            updatePlayPauseButton();
            statusLabel.setText("Finished");
            progressSlider.setValue(0);
        });
        
        // Error handler
        mediaPlayer.setOnError(() -> {
            String error = mediaPlayer.getError() != null ? 
                    mediaPlayer.getError().getMessage() : "Unknown playback error";
            handleMediaError("Playback error: " + error);
        });
        
        // Time update handler
        mediaPlayer.currentTimeProperty().addListener((obs, oldTime, newTime) -> {
            if (!isDraggingProgress && newTime != null) {
                progressSlider.setValue(newTime.toSeconds());
            }
        });
    }
    
    private String normalizeMediaUrl(String mediaUrl) {
        // Handle file paths
        if (mediaUrl.startsWith("file:")) {
            return mediaUrl;
        }
        
        // Handle absolute file paths
        File file = new File(mediaUrl);
        if (file.exists()) {
            return file.toURI().toString();
        }
        
        // Handle URLs
        if (mediaUrl.startsWith("http://") || mediaUrl.startsWith("https://")) {
            return mediaUrl;
        }
        
        // Try to create URI
        try {
            URI uri = new URI(mediaUrl);
            return uri.toString();
        } catch (Exception e) {
            // Last resort: assume it's a file path
            return new File(mediaUrl).toURI().toString();
        }
    }
    
    private void togglePlayPause() {
        if (mediaPlayer == null) return;
        
        if (isPlaying) {
            mediaPlayer.pause();
        } else {
            mediaPlayer.play();
        }
    }
    
    private void stopPlayback() {
        if (mediaPlayer != null) {
            mediaPlayer.stop();
        }
    }
    
    private void seekToPosition() {
        if (mediaPlayer == null) return;
        
        Duration seekTime = Duration.seconds(progressSlider.getValue());
        mediaPlayer.seek(seekTime);
    }
    
    private void updatePlayPauseButton() {
        playPauseButton.setText(isPlaying ? "⏸" : "▶");
        playPauseButton.setDisable(mediaPlayer == null);
        stopButton.setDisable(mediaPlayer == null);
    }
    
    private String formatDuration(Duration duration) {
        if (duration == null) return "--:--";
        
        int totalSeconds = (int) duration.toSeconds();
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        
        return String.format("%d:%02d", minutes, seconds);
    }
    
    private void handleMediaError(String errorMessage) {
        statusLabel.setText("Error: " + errorMessage);
        statusLabel.setStyle("-fx-text-fill: #dc3545;");
        
        // Hide media view on error
        mediaView.setVisible(false);
        
        // Reset controls
        playPauseButton.setDisable(true);
        stopButton.setDisable(true);
        progressSlider.setValue(0);
        progressSlider.setDisable(true);
        
        System.err.println("Media error: " + errorMessage);
    }
    
    /**
     * Gets the current playback position.
     * 
     * @return Current position in seconds, or 0 if no media
     */
    public double getCurrentPosition() {
        if (mediaPlayer != null && mediaPlayer.getCurrentTime() != null) {
            return mediaPlayer.getCurrentTime().toSeconds();
        }
        return 0;
    }
    
    /**
     * Gets the total duration of the media.
     * 
     * @return Total duration in seconds, or 0 if no media
     */
    public double getTotalDuration() {
        if (mediaPlayer != null && mediaPlayer.getTotalDuration() != null) {
            return mediaPlayer.getTotalDuration().toSeconds();
        }
        return 0;
    }
    
    /**
     * Checks if media is currently playing.
     * 
     * @return true if playing
     */
    public boolean isPlaying() {
        return isPlaying;
    }
    
    /**
     * Sets the volume level.
     * 
     * @param volume Volume level (0.0 to 1.0)
     */
    public void setVolume(double volume) {
        volume = Math.max(0.0, Math.min(1.0, volume)); // Clamp to valid range
        volumeSlider.setValue(volume);
        
        if (mediaPlayer != null) {
            mediaPlayer.setVolume(volume);
        }
    }
    
    /**
     * Gets the current volume level.
     * 
     * @return Volume level (0.0 to 1.0)
     */
    public double getVolume() {
        return volumeSlider.getValue();
    }
}