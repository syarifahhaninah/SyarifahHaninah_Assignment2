module smartcollections {
    requires transitive javafx.controls;
    requires transitive javafx.graphics;
    requires transitive javafx.base;
    requires transitive javafx.fxml;
    requires transitive javafx.media;
    requires java.desktop;
    
    exports com.smartcollections;
    exports com.smartcollections.controller;
    exports com.smartcollections.model;
    exports com.smartcollections.service;
    exports com.smartcollections.view;
    exports com.smartcollections.util;
}