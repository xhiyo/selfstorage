import java.text.NumberFormat;
import java.util.Locale;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class home {
	private final Stage stage;
	private final String currentUserName;
	private static final Locale LOCALE_ID = new Locale("id", "ID");

	public home(Stage stage) {
		this(stage, "User");
	}

	public home(Stage stage, String currentUserName) {
		this.stage = stage;
		String sessionName = UserSession.getUserName();
		if (sessionName != null && !sessionName.trim().isEmpty()) {
			this.currentUserName = sessionName.trim();
		} else {
			this.currentUserName = (currentUserName == null || currentUserName.trim().isEmpty()) ? "User" : currentUserName.trim();
		}
	}

	public Scene getScene() {
		DashboardStats stats = loadStats();

		BorderPane root = new BorderPane();
		root.setStyle("-fx-background-color: linear-gradient(to bottom right, #071B4D, #0A2E70);");
		root.setPadding(new Insets(24));
		root.setMinWidth(1000);

		Label appTitle = new Label("Self Storage Dashboard");
		appTitle.setStyle("-fx-text-fill: white; -fx-font-size: 28px; -fx-font-weight: bold;");

		Label subtitle = new Label("Kelola unit, transaksi, dan pelanggan dalam satu halaman");
		subtitle.setStyle("-fx-text-fill: #C6D6FF; -fx-font-size: 13px;");

		VBox titleBox = new VBox(6, appTitle, subtitle);

		Button logoutButton = new Button("LOGOUT");
		logoutButton.setStyle("-fx-background-color: white; -fx-text-fill: #0A2E70; -fx-font-weight: bold; -fx-background-radius: 16px; -fx-padding: 8 18;");
		logoutButton.setOnAction(event -> {
			UserSession.clearSession();
			login loginScene = new login(stage);
			WindowModeLock.switchScene(stage, loginScene.getScene(), "Self Storage");
		});

		Region spacer = new Region();
		HBox.setHgrow(spacer, Priority.ALWAYS);

		HBox topBar = new HBox(16, titleBox, spacer, logoutButton);
		topBar.setAlignment(Pos.CENTER_LEFT);

		VBox quickStats = new VBox(14,
				createCard("Total Barang", String.valueOf(stats.totalItems), "Jumlah item tersimpan"),
				createCard("Total Asset", formatRupiah(stats.totalAsset), "Akumulasi nilai seluruh item"));
		quickStats.setMinWidth(360);

		Button manageUnitButton = createMenuButton("Manage Unit");
		manageUnitButton.setOnAction(event -> {
			manageUnit manageUnitScene = new manageUnit(stage, currentUserName);
			WindowModeLock.switchScene(stage, manageUnitScene.getScene(), "Self Storage - Manage Unit");
		});

		VBox menuPanel = new VBox(14,
				manageUnitButton);
		menuPanel.setMinWidth(360);
		menuPanel.setFillWidth(true);
		menuPanel.minHeightProperty().bind(quickStats.heightProperty());
		menuPanel.prefHeightProperty().bind(quickStats.heightProperty());
		menuPanel.maxHeightProperty().bind(quickStats.heightProperty());
		menuPanel.setPadding(new Insets(18));
		menuPanel.setStyle("-fx-background-color: rgba(255,255,255,0.12); -fx-background-radius: 18; -fx-border-color: rgba(255,255,255,0.25); -fx-border-radius: 18;");

		HBox content = new HBox(18, quickStats, menuPanel);
		content.setAlignment(Pos.TOP_LEFT);
		content.setFillHeight(false);
		HBox.setHgrow(quickStats, Priority.ALWAYS);
		HBox.setHgrow(menuPanel, Priority.ALWAYS);

		Label footer = new Label("Author : Fabian Ardana");
		footer.setStyle("-fx-text-fill: #DCE7FF; -fx-font-size: 12px;");

		Label signedAsLabel = new Label("Signed As: " + currentUserName);
		signedAsLabel.setStyle("-fx-background-color: rgba(255,255,255,0.18); -fx-text-fill: #E6F0FF; -fx-font-size: 12px; -fx-font-weight: bold; -fx-padding: 8 14; -fx-background-radius: 12; -fx-border-color: rgba(255,255,255,0.35); -fx-border-radius: 12;");

		Region bottomSpacer = new Region();
		HBox.setHgrow(bottomSpacer, Priority.ALWAYS);
		HBox bottomBar = new HBox(12, footer, bottomSpacer, signedAsLabel);
		bottomBar.setAlignment(Pos.CENTER_LEFT);

		root.setTop(topBar);
		root.setCenter(content);
		root.setBottom(bottomBar);
		BorderPane.setMargin(topBar, new Insets(0, 0, 20, 0));
		BorderPane.setMargin(content, new Insets(10, 0, 20, 0));

		return new Scene(root);
	}

	private DashboardStats loadStats() {
		DashboardStats stats = new DashboardStats();
		if (UserSession.getUserDocId() == null || UserSession.getUserDocId().isEmpty()) {
			return stats;
		}

		try {
			ApiClient.DashboardStats response = ApiClient.getStats(UserSession.getUserDocId());
			stats.totalItems = response.totalItems;
			stats.totalAsset = response.totalAsset;
		} catch (Throwable ignored) {
		}

		return stats;
	}

	private String formatRupiah(long value) {
		NumberFormat formatter = NumberFormat.getCurrencyInstance(LOCALE_ID);
		return formatter.format(value).replace(",00", "");
	}

	private VBox createCard(String title, String value, String note) {
		Label titleLabel = new Label(title);
		titleLabel.setStyle("-fx-text-fill: #C8D8FF; -fx-font-size: 13px;");

		Label valueLabel = new Label(value);
		valueLabel.setStyle("-fx-text-fill: white; -fx-font-size: 24px; -fx-font-weight: bold;");

		Label noteLabel = new Label(note);
		noteLabel.setStyle("-fx-text-fill: #9FB7F5; -fx-font-size: 12px;");

		VBox card = new VBox(6, titleLabel, valueLabel, noteLabel);
		card.setPadding(new Insets(18));
		card.setStyle("-fx-background-color: rgba(255,255,255,0.10); -fx-background-radius: 16; -fx-border-color: rgba(255,255,255,0.2); -fx-border-radius: 16;");
		return card;
	}

	private Button createMenuButton(String text) {
		Button button = new Button(text);
		button.setMaxWidth(Double.MAX_VALUE);
		button.setStyle("-fx-background-color: rgba(255,255,255,0.18); -fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: bold; -fx-background-radius: 14; -fx-padding: 12 18; -fx-cursor: hand;");
		return button;
	}

	private static class DashboardStats {
		int totalItems = 0;
		long totalAsset = 0L;
	}
}
