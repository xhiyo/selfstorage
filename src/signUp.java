import java.net.URL;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class signUp {
    private final Stage stage;

    public signUp(Stage stage) {
        this.stage = stage;
    }

    public Scene getScene() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: linear-gradient(to bottom right, #0A1F55, #0F3A8B);");

        Label title = new Label("Create Account");
        title.setStyle("-fx-text-fill: white; -fx-font-size: 28px; -fx-font-weight: bold;");

        Label subtitle = new Label("Buat username dan password baru");
        subtitle.setStyle("-fx-text-fill: #C8DAFF; -fx-font-size: 13px;");

        VBox topLeft = new VBox(4, title, subtitle);
        topLeft.setAlignment(Pos.CENTER_LEFT);

        Label signUpStatusLabel = new Label("Signed Up: -");
        signUpStatusLabel.setStyle("-fx-background-color: rgba(255,255,255,0.14); -fx-text-fill: #D7E6FF; -fx-font-size: 12px; -fx-font-weight: bold; -fx-padding: 6 12; -fx-background-radius: 14;");

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        HBox topBar = new HBox(12, topLeft, topSpacer, signUpStatusLabel);
        topBar.setAlignment(Pos.CENTER_LEFT);

        TextField usernameField = new TextField();
        usernameField.setPromptText("Username");
        usernameField.setMaxWidth(320);

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password");
        passwordField.setMaxWidth(320);

        PasswordField confirmPasswordField = new PasswordField();
        confirmPasswordField.setPromptText("Confirm Password");
        confirmPasswordField.setMaxWidth(320);

        Button createButton = new Button("Create Account");
        createButton.getStyleClass().add("button-login");
        createButton.setPrefWidth(320);

        Button backButton = new Button("Back to Login");
        backButton.setPrefWidth(320);
        backButton.setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-border-color: #A8C2FF; -fx-border-radius: 10;");

        createButton.setOnAction(event -> {
            try {
                String createdUserName = handleCreateAccount(usernameField.getText(), passwordField.getText(), confirmPasswordField.getText());
                signUpStatusLabel.setText("Signed Up: " + createdUserName);
                signUpStatusLabel.setStyle("-fx-background-color: rgba(57,196,129,0.22); -fx-text-fill: #C8FFE8; -fx-font-size: 12px; -fx-font-weight: bold; -fx-padding: 6 12; -fx-background-radius: 14;");
                passwordField.clear();
                confirmPasswordField.clear();
            } catch (Throwable ex) {
                String message = ex.getMessage() == null ? "Terjadi error tidak terduga." : ex.getMessage();
                showError("Sign up gagal", message);
            }
        });

        backButton.setOnAction(event -> {
            login loginScene = new login(stage);
            WindowModeLock.switchScene(stage, loginScene.getScene(), "Self Storage");
        });

        VBox form = new VBox(12, usernameField, passwordField, confirmPasswordField, createButton, backButton);
        form.setAlignment(Pos.CENTER);
        form.setPadding(new Insets(18));
        form.setStyle("-fx-background-color: rgba(255,255,255,0.10); -fx-background-radius: 14; -fx-border-color: rgba(255,255,255,0.25); -fx-border-radius: 14;");
        form.setMaxWidth(380);

        HBox center = new HBox(form);
        center.setAlignment(Pos.CENTER);

        root.setTop(topBar);
        root.setCenter(center);
        BorderPane.setMargin(topBar, new Insets(0, 0, 20, 0));

            Scene scene = new Scene(root);
            URL stylesheet = getClass().getResource("/style.css");
            if (stylesheet != null) {
                scene.getStylesheets().add(stylesheet.toExternalForm());
            } else {
                System.err.println("Peringatan: stylesheet '/style.css' tidak ditemukan. Menjalankan UI tanpa stylesheet.");
            }
        return scene;
    }

    private String handleCreateAccount(String username, String password, String confirmPassword) throws Exception {
        String normalizedUsername = username == null ? "" : username.trim();
        if (normalizedUsername.isEmpty()) {
            throw new IllegalArgumentException("Username wajib diisi.");
        }
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Password wajib diisi.");
        }
        if (password.length() < 6) {
            throw new IllegalArgumentException("Password minimal 6 karakter.");
        }
        if (!password.equals(confirmPassword)) {
            throw new IllegalArgumentException("Confirm password tidak sama.");
        }
        return ApiClient.register(normalizedUsername, password);
    }

    private void showError(String header, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Sign Up");
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
