import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;

public final class WindowModeLock {
    private WindowModeLock() {
    }

    public static void switchScene(Stage stage, Scene scene, String title) {
        boolean wasFullScreen = stage.isFullScreen();
        boolean wasMaximized = stage.isMaximized();
        double previousWidth = stage.getWidth();
        double previousHeight = stage.getHeight();

        stage.setScene(scene);
        if (title != null) {
            stage.setTitle(title);
        }

        Platform.runLater(() -> {
            if (wasFullScreen) {
                stage.setFullScreenExitHint("");
                stage.setFullScreen(true);
            } else if (wasMaximized) {
                stage.setMaximized(true);
            } else if (previousWidth > 0 && previousHeight > 0) {
                stage.setWidth(previousWidth);
                stage.setHeight(previousHeight);
            }
        });
    }
}
