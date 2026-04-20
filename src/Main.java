import java.util.Scanner;
import java.util.ArrayList;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.ResultSet;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import javax.swing.JOptionPane;

public class Main extends Application {
    private static final double APP_WIDTH = 1000;
    private static final double APP_HEIGHT = 760;
    
    @Override
    public void start(Stage primaryStage) {
        login login = new login(primaryStage);
        applyWindowIcon(primaryStage);
        primaryStage.setWidth(APP_WIDTH);
        primaryStage.setHeight(APP_HEIGHT);
        primaryStage.setMinWidth(APP_WIDTH);
        primaryStage.setMinHeight(APP_HEIGHT);
        primaryStage.setResizable(true);
        primaryStage.maximizedProperty().addListener((obs, wasMaximized, isMaximized) -> {
            if (Boolean.TRUE.equals(isMaximized) && !primaryStage.isFullScreen()) {
                primaryStage.setFullScreenExitHint("");
                primaryStage.setFullScreen(true);
            }
        });
        primaryStage.setTitle("Self Storage");
        primaryStage.setScene(login.getScene());
        
        primaryStage.show();
        Platform.runLater(() -> {
            primaryStage.toFront();
            primaryStage.requestFocus();
        });
        showInstallSuccessNoticeOnce();
    }

    private void applyWindowIcon(Stage primaryStage) {
        String[] iconCandidates = new String[] { "/Logo Self Storage App.png", "/app-logo.png" };
        for (String iconPath : iconCandidates) {
            try (InputStream iconStream = getClass().getResourceAsStream(iconPath)) {
                if (iconStream != null) {
                    primaryStage.getIcons().add(new Image(iconStream));
                    return;
                }
            } catch (Exception ignored) {
            }
        }
    }

    private void showInstallSuccessNoticeOnce() {
        try {
            Path markerDir = Paths.get(System.getProperty("user.home"), ".selfstorage");
            Path markerFile = markerDir.resolve("first-run-notice-shown.txt");
            if (Files.exists(markerFile)) {
                return;
            }

            if (!Files.exists(markerDir)) {
                Files.createDirectories(markerDir);
            }
            Files.writeString(markerFile, "shown");

            JOptionPane.showMessageDialog(
                null,
                "Instalasi SelfStorage berhasil.\n" +
                "Buka aplikasi dari Start Menu: SelfStorage.",
                "Instalasi Berhasil",
                JOptionPane.INFORMATION_MESSAGE
            );
        } catch (Exception ignored) {
        }
    }


    public static void main(String[] args) {
        launch(args);
    }
}
