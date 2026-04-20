import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;
import javafx.geometry.Pos;
import javafx.stage.Stage;
import javafx.scene.control.Label;
import javafx.geometry.Insets;
import javafx.scene.control.TextField;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.animation.ScaleTransition;
import javafx.util.Duration;
import java.net.URL;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;

public class login {
    private Stage stage;

    public login(Stage stage) { 
        this.stage = stage;
    }

    public Scene getScene() {
         
        Label label = new Label("SELF STORAGE APPLICATION");
        label.setStyle("-fx-font-size: 20px;" +"-fx-font-weight: bold;" + "-fx-text-fill: rgb(7, 7, 10);" + "-fx-padding: 10px 10px;" + "-fx-background-radius: 10px;"+"-fx-border-color: #ffffff7e;" + "-fx-border-radius: 20px;");
        label.setTextAlignment(TextAlignment.CENTER);
        label.setWrapText(true); 

        VBox leftBox = new VBox();
        leftBox.setMinWidth(360);
        leftBox.setMinHeight(650);
        leftBox.setMaxWidth(Double.MAX_VALUE);
        leftBox.setAlignment(Pos.CENTER);
        leftBox.setStyle("-fx-background-color: rgb(0,0,128)");
        StackPane logoContainer = new StackPane();
        logoContainer.setAlignment(Pos.CENTER);
        
        
        URL logoUrl = getClass().getResource("/LogoSelf.png");
        if (logoUrl != null) {
        ImageView logoView = new ImageView(new Image(logoUrl.toExternalForm()));
        logoView.setPreserveRatio(true);
        logoView.setFitWidth(300); // ubah ukuran kalau perlu
        logoContainer.getChildren().add(logoView);
        } else {
        System.err.println("Logo tidak ditemukan: /LogoSelf.png");
        }

        leftBox.getChildren().add(logoContainer);
        BorderPane rightBox = new BorderPane();
        rightBox.setMinWidth(360);
        rightBox.setMinHeight(650);
        rightBox.setMaxWidth(Double.MAX_VALUE);
        rightBox.setStyle("-fx-background-color: #FFFF");
      

        TextField usernameField = new TextField();
        usernameField.setPromptText("Username");
        usernameField.setMaxWidth(300); 
        String lineStyle = "-fx-background-color: transparent; " + // Hilangkan background kotak
        "-fx-border-color: transparent transparent rgba(0, 0, 128, 0.47) transparent; " + // Warna garis bawah navy
        "-fx-border-width: 0 0 2 0; " + // Ketebalan garis (hanya bawah 2px)
        "-fx-padding: 5 0 5 0;"; // Atur jarak teks ke garis
        usernameField.setStyle(lineStyle);
        
        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password");
        passwordField.setMaxWidth(300);
        String passwordStyle = "-fx-background-color: transparent; -fx-border-color:  transparent transparent rgba(0, 0, 128, 0.47) transparent; " +
        "-fx-border-width: 0 0 2 0; -fx-padding: 5 0 5 0;"; 
        passwordField.setStyle(passwordStyle);
        
        Button loginButton = new Button("LOGIN");
        loginButton.getStyleClass().add("button-login");
        loginButton.setPrefWidth(200);
        loginButton.setOnAction(event -> {
            try {
                String authenticatedUserName = authenticateUser(usernameField.getText(), passwordField.getText());
                if (authenticatedUserName == null) {
                    showError("Login gagal", "Username atau password salah.");
                    return;
                }

                home homeScene = new home(stage, authenticatedUserName);
                WindowModeLock.switchScene(stage, homeScene.getScene(), "Self Storage - Home");
            } catch (Throwable ex) {
                String message = ex.getMessage() == null ? "Terjadi error tidak terduga." : ex.getMessage();
                showError("Login gagal", message);
            }
        });

        Label signupLabel = new Label("Belum punya akun? Daftar sekarang");
        signupLabel.setStyle("-fx-text-fill: rgb(0,0,128); -fx-cursor: hand; -fx-font-size: 11px;");
        signupLabel.setOnMouseClicked(event -> {
            signUp signUpScene = new signUp(stage);
            WindowModeLock.switchScene(stage, signUpScene.getScene(), "Self Storage - Sign Up");
        });

        VBox formBox = new VBox(30, label, usernameField, passwordField, loginButton, signupLabel);
        formBox.setAlignment(Pos.CENTER);
        formBox.setMaxWidth(420);
        formBox.setMinHeight(420);
        formBox.setPadding(new Insets(10));
        VBox.setMargin(loginButton, new Insets(8, 0, 0, 0));
        rightBox.setCenter(formBox);
        HBox root = new HBox(leftBox, rightBox);
        root.setMinSize(1000, 650);
        HBox.setHgrow(leftBox, Priority.ALWAYS);
        HBox.setHgrow(rightBox, Priority.ALWAYS);

        Scene scene = new Scene(root);
        URL stylesheet = getClass().getResource("/style.css");
        if (stylesheet != null) {
            scene.getStylesheets().add(stylesheet.toExternalForm());
        } else {
            System.err.println("Peringatan: stylesheet '/style.css' tidak ditemukan. Menjalankan UI tanpa stylesheet.");
        }
        return scene;
    }

    private String authenticateUser(String username, String password) throws Exception {
        String normalizedUsername = username == null ? "" : username.trim();
        if (normalizedUsername.isEmpty()) {
            throw new IllegalArgumentException("Username wajib diisi.");
        }
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Password wajib diisi.");
        }

        ApiClient.LoginResponse response = ApiClient.login(normalizedUsername, password);
        String resolvedName = response.userName == null || response.userName.trim().isEmpty()
                ? normalizedUsername
                : response.userName.trim();

        UserSession.setSession(response.userDocId, resolvedName, response.userId);
        return resolvedName;
    }

    private void showError(String header, String content) {
        Alert alert = new Alert(AlertType.ERROR);
        alert.setTitle("Login");
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }


}