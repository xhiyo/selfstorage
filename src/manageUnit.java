import java.io.File;
import java.text.NumberFormat;
import java.util.Locale;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.scene.shape.Rectangle;

public class manageUnit {
	private final Stage stage;
	private final String currentUserName;
	private final Map<String, ApiClient.UnitItem> docCache = new HashMap<>();
    private static final Locale LOCALE_ID = new Locale("id", "ID");

	private StackPane overlayLayer;
	private TextField idField;
	private TextField nameField;
	private TextField priceField;
	private TextArea descArea;
	private TextField imagePathField;
	private ImageView preview;
	private FlowPane cardPane;
	private Label statLabel;
	private Label modalTitle;
	private String selectedDocId;
	private Stage imageViewerStage;
	private ImageView imageViewerView;

	public manageUnit(Stage stage) {
		this(stage, UserSession.getUserName());
	}

	public manageUnit(Stage stage, String currentUserName) {
		this.stage = stage;
		String sessionName = UserSession.getUserName();
		if (sessionName != null && !sessionName.trim().isEmpty()) {
			this.currentUserName = sessionName.trim();
		} else {
			this.currentUserName = (currentUserName == null || currentUserName.trim().isEmpty()) ? "User" : currentUserName.trim();
		}
	}

	public Scene getScene() {
		BorderPane page = new BorderPane();
		page.setStyle("-fx-background-color: linear-gradient(to bottom, #07173D 0%, #0C2C73 100%);");
		page.setPadding(new Insets(18));
		page.setTop(buildTopBar());
		page.setCenter(buildListPanel());
		BorderPane.setMargin(page.getTop(), new Insets(0, 0, 14, 0));

		overlayLayer = buildOverlay();

		StackPane root = new StackPane(page, overlayLayer);

		loadAllUnits();
		return new Scene(root);
	}

	private HBox buildTopBar() {
		Label title = new Label("Personal Storage");
		title.setStyle("-fx-text-fill: #E8F1FF; -fx-font-size: 38px; -fx-font-weight: bold;");

		Label subtitle = new Label("Upload Your Stuff");
		subtitle.setStyle("-fx-text-fill: #A8C2F2; -fx-font-size: 14px;");

		VBox titleBox = new VBox(4, title, subtitle);

		Button backButton = new Button("BACK");
		backButton.setStyle("-fx-background-color: #1D3A7B; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 16; -fx-padding: 8 16;");
		backButton.setOnAction(event -> {
			home homeScene = new home(stage, currentUserName);
			WindowModeLock.switchScene(stage, homeScene.getScene(), "Self Storage - Home");
		});

		Button addButton = createPrimaryButton("+ Add Product");
		addButton.setOnAction(event -> openCreateOverlay());

		Region spacer = new Region();
		HBox.setHgrow(spacer, Priority.ALWAYS);

		HBox rightActions = new HBox(12, addButton, backButton);
		rightActions.setAlignment(Pos.CENTER_RIGHT);

		HBox topBar = new HBox(16, titleBox, spacer, rightActions);
		topBar.setAlignment(Pos.CENTER_LEFT);
		return topBar;
	}

	private VBox buildListPanel() {
		Label listTitle = new Label("Take a Look of Your Stuff !");
		listTitle.setStyle("-fx-text-fill: #EAF2FF; -fx-font-size: 30px; -fx-font-weight: bold;");

		statLabel = new Label("Loading data...");
		statLabel.setStyle("-fx-text-fill: #9EC0F8; -fx-font-size: 13px;");

		Button refreshButton = createGhostButton("Refresh");
		refreshButton.setOnAction(event -> loadAllUnits());

		Region spacer = new Region();
		HBox.setHgrow(spacer, Priority.ALWAYS);
		HBox top = new HBox(10, listTitle, spacer, refreshButton);
		top.setAlignment(Pos.CENTER_LEFT);

		cardPane = new FlowPane();
		cardPane.setHgap(14);
		cardPane.setVgap(14);
		cardPane.setPadding(new Insets(4));
		cardPane.setPrefWrapLength(840);

		ScrollPane scroll = new ScrollPane(cardPane);
		scroll.setFitToWidth(true);
		scroll.setStyle("-fx-background: transparent; -fx-background-color: transparent;");

		VBox listPanel = new VBox(10, top, statLabel, scroll);
		listPanel.setPadding(new Insets(16));
		listPanel.setStyle("-fx-background-color: rgba(10,27,66,0.95); -fx-background-radius: 16; -fx-border-color: #2E4F8D; -fx-border-radius: 16;");
		VBox.setVgrow(scroll, Priority.ALWAYS);
		return listPanel;
	}

	private StackPane buildOverlay() {
		idField = createInput("Product ID (Auto)");
		idField.setEditable(false);
		idField.setFocusTraversable(false);
		nameField = createInput("Product name");
		priceField = createInput("Price (contoh: 150000)");
		priceField.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
			if (!isFocused) {
				String raw = priceField.getText();
				if (raw != null && !raw.trim().isEmpty()) {
					long value = parsePriceToLong(raw);
					if (value > 0) {
						priceField.setText(formatRupiah(value));
					}
				}
			}
		});
		descArea = new TextArea();
		descArea.setPromptText("Description");
		descArea.setPrefRowCount(3);
		descArea.setStyle("-fx-control-inner-background: #0A1E4F; -fx-text-fill: #E8F1FF; -fx-prompt-text-fill: #6B88C0; -fx-background-radius: 12; -fx-border-color: #335A9E; -fx-border-radius: 12;");
		imagePathField = createInput("Belum ada foto dipilih");
		imagePathField.setEditable(false);

		preview = new ImageView();
		preview.setFitWidth(360);
		preview.setFitHeight(220);
		preview.setPreserveRatio(true);
		Rectangle previewClip = new Rectangle(360, 220);
		
		previewClip.setArcWidth(28);
		previewClip.setArcHeight(28);
		preview.setClip(previewClip);

		Label previewHint = new Label("Click Upload to pick image");
		previewHint.setStyle("-fx-text-fill: #8EB0E8; -fx-font-size: 13px;");

		StackPane previewBox = new StackPane(preview, previewHint);
		previewBox.setPrefSize(380, 230);
		previewBox.setStyle("-fx-background-color: #0B214F; -fx-border-color: #365B9A; -fx-border-radius: 14; -fx-background-radius: 14;");

		Button uploadButton = createPrimaryButton("Upload Photo");
		uploadButton.setOnAction(event -> chooseImage());

		Button removeButton = createGhostButton("Remove");
		removeButton.setOnAction(event -> {
			imagePathField.clear();
			preview.setImage(null);
		});

		modalTitle = sectionLabel("Add Product");

		Button cancelButton = createGhostButton("Cancel");
		cancelButton.setOnAction(event -> closeOverlay());

		Button saveButton = createPrimaryButton("Save");
		saveButton.setOnAction(event -> saveOverlayData());

		HBox imageActionRow = new HBox(8, uploadButton, removeButton);
		HBox footerActions = new HBox(8, cancelButton, saveButton);
		footerActions.setAlignment(Pos.CENTER_RIGHT);

		VBox modalCard = new VBox(12,
				modalTitle,
				idField,
				nameField,
				priceField,
				descArea,
				previewBox,
				imagePathField,
				imageActionRow,
				footerActions);
		modalCard.setPadding(new Insets(18));
		modalCard.setMaxWidth(460);
		modalCard.setStyle("-fx-background-color: #0D255B; -fx-background-radius: 16; -fx-border-color: #2E4F8D; -fx-border-radius: 16;");
		modalCard.setOnMouseClicked(event -> event.consume());

		StackPane overlay = new StackPane(modalCard);
		overlay.setStyle("-fx-background-color: rgba(2,8,21,0.72);");
		overlay.setVisible(false);
		overlay.setManaged(false);
		overlay.setOnMouseClicked(event -> {
			if (event.getTarget() == overlay) {
				closeOverlay();
			}
		});
		return overlay;
	}

	private void chooseImage() {
		FileChooser chooser = new FileChooser();
		chooser.setTitle("Pilih Foto Barang");
		chooser.getExtensionFilters().addAll(
				new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg", "*.webp", "*.gif"));
		File selected = chooser.showOpenDialog(stage);
		if (selected == null) {
			return;
		}
		imagePathField.setText(selected.getAbsolutePath());
		showPreview(preview, selected.toURI().toString());
	}

	private void openCreateOverlay() {
		selectedDocId = null;
		idField.setDisable(false);
		idField.setText(generateNextProductId());
		nameField.clear();
		priceField.clear();
		descArea.clear();
		imagePathField.clear();
		preview.setImage(null);
		modalTitle.setText("Add Product");
		overlayLayer.setVisible(true);
		overlayLayer.setManaged(true);
	}

	private void openEditOverlay(String id) {
		ApiClient.UnitItem doc = docCache.get(id);
		if (doc == null) {
			return;
		}

		selectedDocId = id;
		idField.setDisable(true);
		String productId = safe(doc.productId);
		idField.setText("-".equals(productId) ? id : productId);
		nameField.setText(safe(doc.name));
		long priceValue = doc.price;
		priceField.setText(priceValue > 0 ? formatRupiah(priceValue) : "");
		descArea.setText(safe(doc.description));
		String imagePath = safe(doc.imagePath);
		if ("-".equals(imagePath)) {
			imagePathField.clear();
			preview.setImage(null);
		} else {
			imagePathField.setText(imagePath);
			showPreview(preview, toImageUri(imagePath));
		}

		modalTitle.setText("Edit Product");
		overlayLayer.setVisible(true);
		overlayLayer.setManaged(true);
	}

	private void closeOverlay() {
		overlayLayer.setVisible(false);
		overlayLayer.setManaged(false);
	}

	private void saveOverlayData() {
		try {
			validateFields();
			String productId = idField.getText().trim();
			String docId = selectedDocId;

			String selectedPath = imagePathField.getText().trim();
			String finalImagePath = selectedPath;
			if (selectedDocId != null) {
				ApiClient.UnitItem snapshot = docCache.get(docId);
				if (snapshot == null) {
					showError("Update gagal", "ID tidak ditemukan.");
					return;
				}
				String currentImagePath = safe(snapshot.imagePath);
				if (!selectedPath.equals(currentImagePath)) {
					finalImagePath = persistImage(selectedPath);
				}
			} else {
				finalImagePath = persistImage(selectedPath);
			}

			ApiClient.UnitItem item = new ApiClient.UnitItem();
			item.docId = docId;
			item.productId = productId;
			item.name = nameField.getText().trim();
			item.price = parsePriceToLong(priceField.getText().trim());
			item.description = descArea.getText().trim();
			item.imagePath = finalImagePath;
			item.ownerUserDocId = UserSession.getUserDocId();
			item.ownerUserName = currentUserName;
			item.ownerUserId = UserSession.getUserId();

			String mode = selectedDocId == null ? "create" : "edit";
			ApiClient.saveUnit(mode, item);
			showInfo("Sukses", selectedDocId == null ? "Item berhasil ditambahkan." : "Item berhasil diupdate.");
			closeOverlay();
			loadAllUnits();
		} catch (Throwable e) {
			showError("Save gagal", e.getMessage());
		}
	}

	private void deleteUnit(String id) {
		try {
			ApiClient.deleteUnit(id, UserSession.getUserDocId());
			showInfo("Sukses", "Item berhasil dihapus.");
			loadAllUnits();
		} catch (Throwable e) {
			showError("Delete gagal", e.getMessage());
		}
	}

	private void loadAllUnits() {
		try {
			docCache.clear();
			cardPane.getChildren().clear();

			if (UserSession.getUserDocId() == null || UserSession.getUserDocId().isEmpty()) {
				statLabel.setText("Session user tidak valid. Login ulang.");
				return;
			}

			List<ApiClient.UnitItem> snapshot = ApiClient.getUnits(UserSession.getUserDocId());

			if (snapshot.isEmpty()) {
				statLabel.setText("Belum ada data. Upload item pertama kamu.");
				return;
			}

			for (ApiClient.UnitItem doc : snapshot) {
				docCache.put(doc.docId, doc);
				cardPane.getChildren().add(buildCard(doc));
			}
			statLabel.setText("Total item: " + snapshot.size());
		} catch (Throwable e) {
			showError("Read gagal", e.getMessage());
		}
	}

	private VBox buildCard(ApiClient.UnitItem doc) {
		String id = doc.docId;
		String productId = safe(doc.productId);
		String name = safe(doc.name);
		long price = doc.price;
		String desc = safe(doc.description);
		String imagePath = safe(doc.imagePath);

		ImageView thumb = new ImageView();
		thumb.setFitWidth(250);
		thumb.setFitHeight(145);
		thumb.setPreserveRatio(true);
		thumb.setSmooth(true);
		Rectangle thumbClip = new Rectangle();
		thumbClip.setArcWidth(20);
		thumbClip.setArcHeight(20);
		thumb.setClip(thumbClip);
		thumb.layoutBoundsProperty().addListener((obs, oldBounds, newBounds) -> {
			thumbClip.setWidth(newBounds.getWidth());
			thumbClip.setHeight(newBounds.getHeight());
		});

		StackPane imageBox = new StackPane(thumb);
		imageBox.setPrefSize(250, 145);
		imageBox.setMinSize(250, 145);
		imageBox.setMaxSize(250, 145);
		imageBox.setAlignment(Pos.CENTER);
		imageBox.setStyle("-fx-background-color: #0E224F; -fx-background-radius: 20; -fx-border-radius: 20; -fx-cursor: hand;");
		Rectangle imageBoxClip = new Rectangle(250, 145);
		imageBoxClip.setArcWidth(40);
		imageBoxClip.setArcHeight(40);
		imageBox.setClip(imageBoxClip);

		Region spacer = new Region();
		VBox.setVgrow(spacer, Priority.ALWAYS);

		if (!"-".equals(imagePath)) {
			showPreview(thumb, toImageUri(imagePath));
			imageBox.setOnMouseClicked(event -> {
				event.consume();
				openImageViewer(toImageUri(imagePath));
			});
		}

		Label nameLabel = new Label(name);
		nameLabel.setStyle("-fx-text-fill: white; -fx-font-size: 18px; -fx-font-weight: bold;");

		Label descLabel = new Label(desc);
		descLabel.setWrapText(true);
		descLabel.setStyle("-fx-text-fill: #C2D6FF; -fx-font-size: 13px;");

		Label priceLabel = new Label(formatRupiah(price));
		priceLabel.setStyle("-fx-background-color: #1F7A4B; -fx-text-fill: #DFFFEF; -fx-padding: 4 10; -fx-background-radius: 10; -fx-font-weight: bold;");

		Label idBadge = new Label("ID " + ("-".equals(productId) ? id : productId));
		idBadge.setStyle("-fx-background-color: #284F95; -fx-text-fill: #DCECFF; -fx-padding: 4 10; -fx-background-radius: 10;");

		Button editButton = new Button("Edit");
		editButton.setStyle("-fx-background-color: #2E62BD; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 8;");
		editButton.setOnAction(event -> openEditOverlay(id));

		Button deleteButton = new Button("Delete");
		deleteButton.setStyle("-fx-background-color: #C6425B; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 8;");
		deleteButton.setOnAction(event -> deleteUnit(id));

		HBox footer = new HBox(8, idBadge, priceLabel, editButton, deleteButton);
		footer.setAlignment(Pos.CENTER_LEFT);

		VBox card = new VBox(10, imageBox, nameLabel, descLabel, footer);
		card.setPadding(new Insets(10));
		card.setPrefWidth(275);
		card.setPrefHeight(290);
		card.setAlignment(Pos.TOP_CENTER);
		card.setStyle("-fx-background-color: #122A63; -fx-background-radius: 14; -fx-border-color: #2A4D93; -fx-border-radius: 14;");
		return card;
		
	}

	private void validateFields() {
		if (nameField.getText().trim().isEmpty()
				|| priceField.getText().trim().isEmpty()
				|| descArea.getText().trim().isEmpty()) {
			throw new IllegalArgumentException("Nama, harga, dan deskripsi wajib diisi.");
		}
		if (parsePriceToLong(priceField.getText().trim()) <= 0) {
			throw new IllegalArgumentException("Harga harus lebih dari 0.");
		}
		if (imagePathField.getText().trim().isEmpty()) {
			throw new IllegalArgumentException("Upload foto barang terlebih dulu.");
		}
	}

	private long parsePriceToLong(String rawPrice) {
		if (rawPrice == null) {
			return 0L;
		}

		String cleaned = rawPrice.replace("Rp", "")
				.replace("rp", "")
				.replace(".", "")
				.replace(",", "")
				.replaceAll("[^0-9]", "")
				.trim();

		if (cleaned.isEmpty()) {
			return 0L;
		}

		try {
			return Long.parseLong(cleaned);
		} catch (NumberFormatException ex) {
			return 0L;
		}
	}

	private String formatRupiah(long value) {
		if (value <= 0) {
			return "Rp 0";
		}
		NumberFormat formatter = NumberFormat.getCurrencyInstance(LOCALE_ID);
		String formatted = formatter.format(value);
		return formatted.replace(",00", "");
	}

	private String buildUnitDocId(String productId) {
		String owner = UserSession.getUserDocId();
		if (owner == null || owner.trim().isEmpty()) {
			owner = currentUserName.toLowerCase();
		}
		return owner + "__" + productId;
	}

	private String generateNextProductId() {
		try {
			if (UserSession.getUserDocId() == null || UserSession.getUserDocId().isEmpty()) {
				return "001";
			}

			String value = ApiClient.getNextProductId(UserSession.getUserDocId());
			if (value == null || value.trim().isEmpty()) {
				return "001";
			}
			return value;
		} catch (Exception ex) {
			return "001";
		}
	}

	private String persistImage(String sourcePathText) throws Exception {
		Path sourcePath = Paths.get(sourcePathText).toAbsolutePath().normalize();
		if (!Files.exists(sourcePath)) {
			throw new IllegalArgumentException("File gambar tidak ditemukan.");
		}

		Path uploadDir = Paths.get(System.getProperty("user.home"), ".selfstorage", "uploads")
				.toAbsolutePath()
				.normalize();
		if (!Files.exists(uploadDir)) {
			Files.createDirectories(uploadDir);
		}

		if (sourcePath.startsWith(uploadDir)) {
			return sourcePath.toString();
		}

		String originalName = sourcePath.getFileName().toString();
		String extension = "";
		int dotIndex = originalName.lastIndexOf('.');
		if (dotIndex >= 0) {
			extension = originalName.substring(dotIndex);
		}

		Path targetPath = uploadDir.resolve(UUID.randomUUID().toString() + extension);
		Files.copy(sourcePath, targetPath, StandardCopyOption.REPLACE_EXISTING);
		return targetPath.toString();
	}

	private void showPreview(ImageView target, String uri) {
		try {
			target.setImage(new Image(uri, true));
		} catch (Exception ex) {
			target.setImage(null);
		}
	}

	private void openImageViewer(String imageUri) {
		if (imageViewerStage == null) {
			imageViewerView = new ImageView();
			imageViewerView.setPreserveRatio(true);
			imageViewerView.setFitWidth(960);
			imageViewerView.setFitHeight(700);

			StackPane container = new StackPane(imageViewerView);
			container.setStyle("-fx-background-color: rgba(0,0,0,0.88);");
			container.setOnMouseClicked(event -> {
				event.consume();
				imageViewerStage.hide();
			});

			Scene popupScene = new Scene(container, 1000, 740);
			imageViewerStage = new Stage();
			imageViewerStage.initOwner(stage);
			imageViewerStage.setTitle("Preview Image");
			imageViewerStage.setScene(popupScene);
		}

		imageViewerView.setImage(new Image(imageUri, true));
		if (!imageViewerStage.isShowing()) {
			imageViewerStage.show();
		}
		imageViewerStage.toFront();
	}

	private String toImageUri(String pathText) {
		return new File(pathText).toURI().toString();
	}

	private String safe(String value) {
		return value == null ? "-" : value;
	}

	private TextField createInput(String prompt) {
		TextField input = new TextField();
		input.setPromptText(prompt);
		input.setStyle("-fx-control-inner-background: #0A1E4F; -fx-text-fill: #E8F1FF; -fx-prompt-text-fill: #6B88C0; -fx-background-radius: 12; -fx-border-color: #335A9E; -fx-border-radius: 12;");
		return input;
	}

	private Label sectionLabel(String text) {
		Label label = new Label(text);
		label.setStyle("-fx-text-fill: #EAF2FF; -fx-font-size: 16px; -fx-font-weight: bold;");
		return label;
	}

	private Button createPrimaryButton(String text) {
		Button button = new Button(text);
		button.setStyle("-fx-background-color: #2D65C8; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 10; -fx-cursor: hand;");
		return button;
	}

	private Button createGhostButton(String text) {
		Button button = new Button(text);
		button.setStyle("-fx-background-color: transparent; -fx-text-fill: #B9D0FF; -fx-font-weight: bold; -fx-border-color: #5578B8; -fx-border-radius: 10; -fx-background-radius: 10; -fx-cursor: hand;");
		return button;
	}

	private void showInfo(String header, String content) {
		Alert alert = new Alert(Alert.AlertType.INFORMATION);
		alert.setTitle("Manage Unit");
		alert.setHeaderText(header);
		alert.setContentText(content);
		alert.showAndWait();
	}

	private void showError(String header, String content) {
		Alert alert = new Alert(Alert.AlertType.ERROR);
		alert.setTitle("Manage Unit");
		alert.setHeaderText(header);
		alert.setContentText(content);
		alert.showAndWait();
	}
}
