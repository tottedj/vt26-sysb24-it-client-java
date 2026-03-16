module netsentinel {
    requires javafx.base;
    requires transitive javafx.controls;
    requires javafx.fxml;
    requires transitive javafx.graphics;
    requires java.net.http;
    requires com.google.gson;

    exports see.hashtag;
    opens see.hashtag to javafx.fxml;
    opens see.hashtag.controller to javafx.fxml;
    opens see.hashtag.model to com.google.gson;
}
