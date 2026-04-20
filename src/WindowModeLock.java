import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public final class WindowModeLock {
    private WindowModeLock() {
    }

    public static void switchScene(Stage stage, Scene scene, String title) {
        boolean wasFullScreen = stage.isFullScreen();
        boolean wasMaximized = stage.isMaximized();
        double previousWidth = stage.getWidth();
        double previousHeight = stage.getHeight();

        Scene currentScene = stage.getScene();
        if (currentScene == null) {
            stage.setScene(scene);
        } else if (currentScene != scene) {
            Parent incomingRoot = scene.getRoot();
            // Lepas root dari scene sementara agar bisa dipasang ke scene aktif.
            scene.setRoot(new StackPane());
            currentScene.setRoot(incomingRoot);
            currentScene.getStylesheets().setAll(scene.getStylesheets());
            currentScene.setFill(scene.getFill());
        }

        if (title != null) {
            stage.setTitle(title);
        }

        Platform.runLater(() -> {
            if (wasFullScreen) {
                if (!stage.isFullScreen()) {
                    stage.setFullScreenExitHint("");
                    stage.setFullScreen(true);
                }
                return;
            }

            if (wasMaximized) {
                stage.setMaximized(true);
            } else if (previousWidth > 0 && previousHeight > 0) {
                stage.setWidth(previousWidth);
                stage.setHeight(previousHeight);
            }
        });
    }
}
