package com.smartcollections.util;

import javafx.animation.*;
import javafx.scene.Node;
import javafx.scene.control.TableView;
import javafx.util.Duration;

/**
 * Utility class for creating smooth animations and transitions throughout the application.
 * 
 * Features:
 * - Fade transitions for search results and content changes
 * - Slide animations for panel show/hide
 * - Scale animations for item selection
 * - Smooth expand/collapse for detail views
 * - Loading indicators and progress animations
 * - Bounce effects for user feedback
 * 
 * All animations follow modern UI principles with smooth easing curves.
 * 
 * @author Syarifah Haninah
 */
public class AnimationUtils {
    
    // Animation duration constants
    public static final Duration FAST = Duration.millis(150);
    public static final Duration MEDIUM = Duration.millis(300);
    public static final Duration SLOW = Duration.millis(500);
    public static final Duration VERY_SLOW = Duration.millis(800);
    
    // Easing interpolators
    public static final Interpolator EASE_OUT = Interpolator.SPLINE(0.25, 0.46, 0.45, 0.94);
    public static final Interpolator EASE_IN = Interpolator.SPLINE(0.55, 0.06, 0.68, 0.19);
    public static final Interpolator EASE_IN_OUT = Interpolator.SPLINE(0.42, 0, 0.58, 1);
    public static final Interpolator BOUNCE = Interpolator.SPLINE(0.68, -0.55, 0.265, 1.55);
    
    /**
     * Creates a fade-in animation for a node.
     * 
     * @param node The node to animate
     * @param duration Animation duration
     * @param onFinished Callback when animation completes
     * @return The fade transition
     */
    public static FadeTransition fadeIn(Node node, Duration duration, Runnable onFinished) {
        FadeTransition fade = new FadeTransition(duration, node);
        fade.setFromValue(0.0);
        fade.setToValue(1.0);
        fade.setInterpolator(EASE_OUT);
        
        if (onFinished != null) {
            fade.setOnFinished(e -> onFinished.run());
        }
        
        return fade;
    }
    
    /**
     * Creates a fade-out animation for a node.
     * 
     * @param node The node to animate
     * @param duration Animation duration
     * @param onFinished Callback when animation completes
     * @return The fade transition
     */
    public static FadeTransition fadeOut(Node node, Duration duration, Runnable onFinished) {
        FadeTransition fade = new FadeTransition(duration, node);
        fade.setFromValue(1.0);
        fade.setToValue(0.0);
        fade.setInterpolator(EASE_IN);
        
        if (onFinished != null) {
            fade.setOnFinished(e -> onFinished.run());
        }
        
        return fade;
    }
    
    /**
     * Creates a slide-in-from-right animation.
     * 
     * @param node The node to animate
     * @param duration Animation duration
     * @return The translate transition
     */
    public static TranslateTransition slideInFromRight(Node node, Duration duration) {
        TranslateTransition slide = new TranslateTransition(duration, node);
        slide.setFromX(300);
        slide.setToX(0);
        slide.setInterpolator(EASE_OUT);
        
        return slide;
    }
    
    /**
     * Creates a slide-in-from-left animation.
     * 
     * @param node The node to animate
     * @param duration Animation duration
     * @return The translate transition
     */
    public static TranslateTransition slideInFromLeft(Node node, Duration duration) {
        TranslateTransition slide = new TranslateTransition(duration, node);
        slide.setFromX(-300);
        slide.setToX(0);
        slide.setInterpolator(EASE_OUT);
        
        return slide;
    }
    
    /**
     * Creates a slide-out-to-right animation.
     * 
     * @param node The node to animate
     * @param duration Animation duration
     * @return The translate transition
     */
    public static TranslateTransition slideOutToRight(Node node, Duration duration) {
        TranslateTransition slide = new TranslateTransition(duration, node);
        slide.setFromX(0);
        slide.setToX(300);
        slide.setInterpolator(EASE_IN);
        
        return slide;
    }
    
    /**
     * Creates a scale-in animation with bounce effect.
     * 
     * @param node The node to animate
     * @param duration Animation duration
     * @return The scale transition
     */
    public static ScaleTransition scaleIn(Node node, Duration duration) {
        ScaleTransition scale = new ScaleTransition(duration, node);
        scale.setFromX(0.8);
        scale.setFromY(0.8);
        scale.setToX(1.0);
        scale.setToY(1.0);
        scale.setInterpolator(BOUNCE);
        
        return scale;
    }
    
    /**
     * Creates a scale-out animation.
     * 
     * @param node The node to animate
     * @param duration Animation duration
     * @return The scale transition
     */
    public static ScaleTransition scaleOut(Node node, Duration duration) {
        ScaleTransition scale = new ScaleTransition(duration, node);
        scale.setFromX(1.0);
        scale.setFromY(1.0);
        scale.setToX(0.8);
        scale.setToY(0.8);
        scale.setInterpolator(EASE_IN);
        
        return scale;
    }
    
    /**
     * Creates a combined fade and scale in animation.
     * 
     * @param node The node to animate
     * @param duration Animation duration
     * @return The parallel transition
     */
    public static ParallelTransition fadeScaleIn(Node node, Duration duration) {
        FadeTransition fade = fadeIn(node, duration, null);
        ScaleTransition scale = scaleIn(node, duration);
        
        return new ParallelTransition(fade, scale);
    }
    
    /**
     * Creates a combined fade and scale out animation.
     * 
     * @param node The node to animate
     * @param duration Animation duration
     * @return The parallel transition
     */
    public static ParallelTransition fadeScaleOut(Node node, Duration duration) {
        FadeTransition fade = fadeOut(node, duration, null);
        ScaleTransition scale = scaleOut(node, duration);
        
        return new ParallelTransition(fade, scale);
    }
    
    /**
     * Creates a pulse animation for attention.
     * 
     * @param node The node to animate
     * @param pulses Number of pulses
     * @return The scale transition
     */
    public static ScaleTransition pulse(Node node, int pulses) {
        ScaleTransition pulse = new ScaleTransition(Duration.millis(100), node);
        pulse.setFromX(1.0);
        pulse.setFromY(1.0);
        pulse.setToX(1.1);
        pulse.setToY(1.1);
        pulse.setAutoReverse(true);
        pulse.setCycleCount(pulses * 2);
        pulse.setInterpolator(EASE_IN_OUT);
        
        return pulse;
    }
    
    /**
     * Creates a shake animation for error feedback.
     * 
     * @param node The node to animate
     * @param intensity Shake intensity in pixels
     * @return The translate transition
     */
    public static TranslateTransition shake(Node node, double intensity) {
        TranslateTransition shake = new TranslateTransition(Duration.millis(50), node);
        shake.setFromX(0);
        shake.setToX(intensity);
        shake.setAutoReverse(true);
        shake.setCycleCount(6);
        shake.setInterpolator(Interpolator.LINEAR);
        
        // Reset position after shake
        shake.setOnFinished(e -> node.setTranslateX(0));
        
        return shake;
    }
    
    /**
     * Creates a rotate animation.
     * 
     * @param node The node to animate
     * @param degrees Rotation degrees
     * @param duration Animation duration
     * @return The rotate transition
     */
    public static RotateTransition rotate(Node node, double degrees, Duration duration) {
        RotateTransition rotate = new RotateTransition(duration, node);
        rotate.setFromAngle(0);
        rotate.setToAngle(degrees);
        rotate.setInterpolator(EASE_IN_OUT);
        
        return rotate;
    }
    
    /**
     * Creates a continuous rotation animation.
     * 
     * @param node The node to animate
     * @param duration Duration for one full rotation
     * @return The rotate transition
     */
    public static RotateTransition spin(Node node, Duration duration) {
        RotateTransition spin = new RotateTransition(duration, node);
        spin.setFromAngle(0);
        spin.setToAngle(360);
        spin.setCycleCount(Timeline.INDEFINITE);
        spin.setInterpolator(Interpolator.LINEAR);
        
        return spin;
    }
    
    /**
     * Animates table row changes with fade effect.
     * 
     * @param tableView The table view to animate
     * @param duration Animation duration
     */
    public static void animateTableRefresh(TableView<?> tableView, Duration duration) {
        FadeTransition fade = new FadeTransition(duration, tableView);
        fade.setFromValue(1.0);
        fade.setToValue(0.3);
        fade.setAutoReverse(true);
        fade.setCycleCount(2);
        fade.setInterpolator(EASE_IN_OUT);
        fade.play();
    }
    
    /**
     * Creates a smooth expand animation for collapsible content.
     * 
     * @param node The node to expand
     * @param targetHeight Target height
     * @param duration Animation duration
     * @return The timeline animation
     */
    public static Timeline expand(Node node, double targetHeight, Duration duration) {
        Timeline timeline = new Timeline();
        
        KeyValue heightValue = new KeyValue(node.scaleYProperty(), 1.0, EASE_OUT);
        KeyValue opacityValue = new KeyValue(node.opacityProperty(), 1.0, EASE_OUT);
        
        KeyFrame keyFrame = new KeyFrame(duration, heightValue, opacityValue);
        timeline.getKeyFrames().add(keyFrame);
        
        // Set initial values
        node.setScaleY(0.0);
        node.setOpacity(0.0);
        
        return timeline;
    }
    
    /**
     * Creates a smooth collapse animation for collapsible content.
     * 
     * @param node The node to collapse
     * @param duration Animation duration
     * @return The timeline animation
     */
    public static Timeline collapse(Node node, Duration duration) {
        Timeline timeline = new Timeline();
        
        KeyValue heightValue = new KeyValue(node.scaleYProperty(), 0.0, EASE_IN);
        KeyValue opacityValue = new KeyValue(node.opacityProperty(), 0.0, EASE_IN);
        
        KeyFrame keyFrame = new KeyFrame(duration, heightValue, opacityValue);
        timeline.getKeyFrames().add(keyFrame);
        
        return timeline;
    }
    
    /**
     * Creates a typewriter effect for text.
     * 
     * @param text The text to animate
     * @param duration Duration for complete text
     * @param onUpdate Callback for each character (receives current text)
     * @return The timeline animation
     */
    public static Timeline typeWriter(String text, Duration duration, Runnable onUpdate) {
        Timeline timeline = new Timeline();
        
        double charDuration = duration.toMillis() / text.length();
        
        for (int i = 0; i <= text.length(); i++) {
            final int index = i;
            KeyFrame keyFrame = new KeyFrame(
                Duration.millis(charDuration * i),
                e -> {
                    if (onUpdate != null) {
                        onUpdate.run();
                    }
                }
            );
            timeline.getKeyFrames().add(keyFrame);
        }
        
        return timeline;
    }
    
    /**
     * Creates a sequential animation that plays animations one after another.
     * 
     * @param animations Array of animations to play in sequence
     * @return The sequential transition
     */
    public static SequentialTransition sequence(Animation... animations) {
        return new SequentialTransition(animations);
    }
    
    /**
     * Creates a parallel animation that plays animations simultaneously.
     * 
     * @param animations Array of animations to play in parallel
     * @return The parallel transition
     */
    public static ParallelTransition parallel(Animation... animations) {
        return new ParallelTransition(animations);
    }
    
    /**
     * Stops all animations on a node.
     * 
     * @param node The node to stop animations on
     */
    public static void stopAllAnimations(Node node) {
        // Reset transform properties
        node.setTranslateX(0);
        node.setTranslateY(0);
        node.setScaleX(1.0);
        node.setScaleY(1.0);
        node.setRotate(0);
        node.setOpacity(1.0);
    }
    
    /**
     * Creates a loading spinner animation.
     * 
     * @param node The node to spin (usually a label with spinner character)
     * @return The rotating animation
     */
    public static RotateTransition createLoadingSpinner(Node node) {
        RotateTransition spinner = spin(node, Duration.seconds(1));
        return spinner;
    }
    
    /**
     * Creates a smooth color transition for highlighting.
     * 
     * @param duration Animation duration
     * @param fromColor Starting color (CSS string)
     * @param toColor Ending color (CSS string)
     * @param onUpdate Callback with interpolated color value
     * @return The timeline animation
     */
    public static Timeline colorTransition(Duration duration, String fromColor, String toColor, 
                                         java.util.function.Consumer<String> onUpdate) {
        Timeline timeline = new Timeline();
        
        // Simple color interpolation (this is a simplified version)
        KeyFrame startFrame = new KeyFrame(Duration.ZERO, e -> {
            if (onUpdate != null) {
                onUpdate.accept(fromColor);
            }
        });
        
        KeyFrame endFrame = new KeyFrame(duration, e -> {
            if (onUpdate != null) {
                onUpdate.accept(toColor);
            }
        });
        
        timeline.getKeyFrames().addAll(startFrame, endFrame);
        return timeline;
    }
}