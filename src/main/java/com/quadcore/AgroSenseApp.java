package com.quadcore;

import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class AgroSenseApp extends Application {

    // --- SRS & App State ---
    private boolean sunlightMode = false;       // REQ-P1
    private double fontScale = 1.0;             // REQ-P2
    private String currentLang = "EN";          // REQ-P3: EN, BM, ZH, TA
    private boolean isOffline = false;          // REQ-O3 / REQ-A1
    private int batteryPercent = 82;            // SR3 (<15% disables flash)
    private boolean flashOn = true;

    private String activeRole = "FARMER";       // FARMER vs AGRONOMIST
    private String activeScreen = "ONBOARDING"; // ONBOARDING, HOME, SCAN, RESULT, SCHEDULER, TASKS, HISTORY, SOS
    private String agroNav = "Dashboard";
    private String taskFilter = "Upcoming";
    private String cropFilter = "All Crops";
    private String selectedSchedulerCat = "Spray";
    private String selectedSosSeverity = "Medium";
    private boolean voiceNoteRecorded = false;
    private boolean rainConflictResolved = false;

    // Farmer Profile (Editable on Screen 1)
    private String farmerName = "Ahmad";
    private String farmerPhone = "012-3456789";
    private String farmerCrop = "Cabbage & Cili Kulai";
    private String farmPlotName = "USJ14 Garden • Plot A";

    // Shared Live Data Models
    private final ObservableList<ScanItem> scanHistory = FXCollections.observableArrayList();
    private final ObservableList<TaskItem> farmTasks = FXCollections.observableArrayList();
    private final ObservableList<SosReport> sosQueue = FXCollections.observableArrayList();
    private ScanItem activeDiagnosis;
    private ScanItem lastDeletedScan = null;

    private BorderPane rootLayout;
    private Scene mainScene;
    private Label voiceBannerLabel;

    private final Map<String, Map<String, String>> i18n = new HashMap<>();

    @Override
    public void start(Stage primaryStage) {
        initTranslations();
        seedInitialData();

        rootLayout = new BorderPane();
        mainScene = new Scene(rootLayout, 1180, 860);
        applyTheme();
        rebuildUI();

        primaryStage.setTitle("AgroSense+ v1.0 | QuadCore Labs (SSE3307 Interactive Prototype)");
        primaryStage.setScene(mainScene);
        primaryStage.show();
    }

    private void initTranslations() {
        i18n.put("EN", Map.ofEntries(
                Map.entry("tagline", "Smart Farming, Healthier Harvest"),
                Map.entry("hello", "Hello, "),
                Map.entry("subhello", "Let's grow together"),
                Map.entry("scanCrop", "Scan Crop"),
                Map.entry("todaysTasks", "Today's Tasks"),
                Map.entry("viewAll", "View All >"),
                Map.entry("scanHistory", "Scan History"),
                Map.entry("weatherAlerts", "Weather Alerts"),
                Map.entry("askSos", "Ask Officer (SOS)"),
                Map.entry("homeNav", "Home"),
                Map.entry("scanNav", "Scan"),
                Map.entry("tasksNav", "Tasks"),
                Map.entry("historyNav", "History")
        ));
        i18n.put("BM", Map.ofEntries(
                Map.entry("tagline", "Pertanian Pintar, Hasil Lebih Sihat"),
                Map.entry("hello", "Apa Khabar, "),
                Map.entry("subhello", "Mari bertani bersama"),
                Map.entry("scanCrop", "Imbas Tanaman"),
                Map.entry("todaysTasks", "Tugas Hari Ini"),
                Map.entry("viewAll", "Lihat Semua >"),
                Map.entry("scanHistory", "Rekod Imbasan"),
                Map.entry("weatherAlerts", "Amaran Cuaca"),
                Map.entry("askSos", "Tanya Pegawai (SOS)"),
                Map.entry("homeNav", "Utama"),
                Map.entry("scanNav", "Imbas"),
                Map.entry("tasksNav", "Tugas"),
                Map.entry("historyNav", "Rekod")
        ));
        i18n.put("ZH", Map.ofEntries(
                Map.entry("tagline", "智慧农业，健康丰收"),
                Map.entry("hello", "你好, "),
                Map.entry("subhello", "让我们一起耕耘"),
                Map.entry("scanCrop", "扫描作物"),
                Map.entry("todaysTasks", "今日农务"),
                Map.entry("viewAll", "查看全部 >"),
                Map.entry("scanHistory", "扫描记录"),
                Map.entry("weatherAlerts", "天气警报"),
                Map.entry("askSos", "紧急求助 (SOS)"),
                Map.entry("homeNav", "首页"),
                Map.entry("scanNav", "扫描"),
                Map.entry("tasksNav", "农务"),
                Map.entry("historyNav", "记录")
        ));
        i18n.put("TA", Map.ofEntries(
                Map.entry("tagline", "ஸ்மார்ட் விவசாயம், ஆரோக்கியமான அறுவடை"),
                Map.entry("hello", "வணக்கம், "),
                Map.entry("subhello", "ஒன்றாக வளர்வோம்"),
                Map.entry("scanCrop", "பயிரை ஸ்கேன் செய்"),
                Map.entry("todaysTasks", "இன்றைய பணிகள்"),
                Map.entry("viewAll", "அனைத்தும் >"),
                Map.entry("scanHistory", "ஸ்கேன் வரலாறு"),
                Map.entry("weatherAlerts", "வானிலை எச்சரிக்கை"),
                Map.entry("askSos", "அதிகாரியைக் கேள் (SOS)"),
                Map.entry("homeNav", "முகப்பு"),
                Map.entry("scanNav", "ஸ்கேன்"),
                Map.entry("tasksNav", "பணி"),
                Map.entry("historyNav", "வரலாறு")
        ));
    }

    private String t(String key) {
        return i18n.getOrDefault(currentLang, i18n.get("EN")).getOrDefault(key, key);
    }

    private void seedInitialData() {
        scanHistory.addAll(
                new ScanItem("Cabbage", "Leaf Spot", "94%", "Medium", "12 Nov 2026 • 3:20 PM",
                        "Use recommended fungicide.", "Improve air circulation and avoid overwatering.", "7 Days PHI • Wear Gloves & Mask"),
                new ScanItem("Cabbage", "Bacterial Spot", "91%", "Low", "10 Nov 2026 • 10:15 AM",
                        "Apply copper-based bactericide.", "Remove infected lower leaves promptly.", "5 Days PHI • Wear Nitrile Gloves"),
                new ScanItem("Lettuce", "Healthy Leaf", "99%", "Healthy", "8 Nov 2026 • 5:30 PM",
                        "No chemical treatment needed.", "Maintain balanced morning irrigation.", "Safe for Harvest")
        );
        activeDiagnosis = scanHistory.get(0);

        farmTasks.addAll(
                new TaskItem("Water", "Water Plants", "13 Nov 2026 • 9:00 AM", "Due Today", false),
                new TaskItem("Fertilize", "Apply Fertilizer", "13 Nov 2026 • 4:00 PM", "Upcoming", false),
                new TaskItem("Spray", "Fungicide Spray (Plot A)", "14 Nov 2026 • 3:00 PM", "Upcoming", false),
                new TaskItem("Harvest", "Inspect Mature Heads", "11 Nov 2026 • 8:00 AM", "Completed", true)
        );

        sosQueue.addAll(
                new SosReport("Ahmad Tan", "Cabbage", "Leaf Spot", "Medium", "3.1234, 101.5678", "Spots spreading after morning rain.", "09:20 AM", false),
                new SosReport("Lim Mei Ling", "Cabbage", "Bacterial Spot", "High", "3.1410, 101.5820", "Leaf edges turning yellow rapidly.", "08:45 AM", false),
                new SosReport("Ravi Kumar", "Lettuce", "Leaf Spot", "Low", "3.1105, 101.5512", "Minor lesions on outer leaves.", "Yesterday", false)
        );
    }

    private void applyTheme() {
        mainScene.getStylesheets().clear();
        String cssFile = sunlightMode ? "/sunlight.css" : "/standard.css";
        var url = getClass().getResource(cssFile);
        if (url != null) {
            mainScene.getStylesheets().add(url.toExternalForm());
        }
        int basePx = (int) Math.round(13.5 * fontScale);
        rootLayout.setStyle("-fx-font-size: " + basePx + "px;");
    }

    private void rebuildUI() {
        rootLayout.setTop(buildTopSimulatorBar());
        if ("FARMER".equals(activeRole)) {
            rootLayout.setCenter(buildFarmerPhoneContainer());
        } else {
            rootLayout.setCenter(buildAgronomistDashboard());
        }
        rootLayout.setBottom(buildVoiceAssistantBar());
    }

    // --- Top Simulator Controls (For Lecturer Evaluation & Accessibility Testing) ---
    private HBox buildTopSimulatorBar() {
        HBox bar = new HBox(8);
        bar.setPadding(new Insets(8, 14, 8, 14));
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("sim-bar");

        Label brand = new Label("AgroSense+ Studio");
        brand.setFont(Font.font("System", FontWeight.BOLD, 14));
        brand.setMinWidth(Region.USE_PREF_SIZE);

        ToggleButton roleFarmer = new ToggleButton("1–8. Farmer Mobile");
        ToggleButton roleAgro = new ToggleButton("9. Agronomist Portal");
        roleFarmer.setMinWidth(Region.USE_PREF_SIZE);
        roleAgro.setMinWidth(Region.USE_PREF_SIZE);
        ToggleGroup roleGroup = new ToggleGroup();
        roleFarmer.setToggleGroup(roleGroup);
        roleAgro.setToggleGroup(roleGroup);
        roleFarmer.setSelected("FARMER".equals(activeRole));
        roleAgro.setSelected("AGRONOMIST".equals(activeRole));
        roleFarmer.setOnAction(e -> { activeRole = "FARMER"; rebuildUI(); });
        roleAgro.setOnAction(e -> { activeRole = "AGRONOMIST"; rebuildUI(); });

        Button onboardJump = new Button("Onboarding");
        onboardJump.setMinWidth(Region.USE_PREF_SIZE);
        onboardJump.setOnAction(e -> { activeRole = "FARMER"; activeScreen = "ONBOARDING"; rebuildUI(); });

        ToggleButton sunToggle = new ToggleButton(sunlightMode ? "☀ Sunlight: ON" : "☀ Sunlight: OFF");
        sunToggle.setMinWidth(Region.USE_PREF_SIZE);
        sunToggle.setSelected(sunlightMode);
        sunToggle.setOnAction(e -> { sunlightMode = sunToggle.isSelected(); applyTheme(); rebuildUI(); });

        ComboBox<String> sizeBox = new ComboBox<>(FXCollections.observableArrayList("Text: Normal", "Text: Large", "Text: XL"));
        sizeBox.setMinWidth(Region.USE_PREF_SIZE);
        sizeBox.getSelectionModel().select(fontScale == 1.0 ? 0 : (fontScale < 1.3 ? 1 : 2));
        sizeBox.setOnAction(e -> {
            int idx = sizeBox.getSelectionModel().getSelectedIndex();
            fontScale = idx == 0 ? 1.0 : (idx == 1 ? 1.16 : 1.32);
            applyTheme();
            rebuildUI();
        });

        ComboBox<String> langBox = new ComboBox<>(FXCollections.observableArrayList("EN", "BM", "ZH", "TA"));
        langBox.setMinWidth(68);
        langBox.setValue(currentLang);
        langBox.setOnAction(e -> { currentLang = langBox.getValue(); rebuildUI(); });

        Button battBtn = new Button("Batt: " + batteryPercent + "%");
        battBtn.setMinWidth(Region.USE_PREF_SIZE);
        battBtn.setOnAction(e -> {
            batteryPercent = (batteryPercent == 82) ? 12 : 82;
            if (batteryPercent < 15) flashOn = false;
            rebuildUI();
        });

        ToggleButton offlineBtn = new ToggleButton(isOffline ? "Offline (SMS)" : "Online (4G)");
        offlineBtn.setMinWidth(Region.USE_PREF_SIZE);
        offlineBtn.setSelected(isOffline);
        offlineBtn.setOnAction(e -> { isOffline = offlineBtn.isSelected(); rebuildUI(); });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        bar.getChildren().addAll(brand, roleFarmer, roleAgro, onboardJump, spacer, langBox, sizeBox, sunToggle, battBtn, offlineBtn);
        return bar;
    }

    // --- Smartphone Frame Wrapper (Screens 1 to 8) ---
    private StackPane buildFarmerPhoneContainer() {
        StackPane wrapper = new StackPane();
        wrapper.setPadding(new Insets(10));

        BorderPane phoneFrame = new BorderPane();
        phoneFrame.setMaxWidth(405);
        phoneFrame.setPrefWidth(405);
        phoneFrame.getStyleClass().add("phone-frame");

        // iOS/Android Mobile Status Bar (9:41 + Signal/WiFi/Battery)
        HBox sysBar = new HBox(8);
        sysBar.setPadding(new Insets(8, 18, 4, 18));
        sysBar.setAlignment(Pos.CENTER_LEFT);
        Label timeLbl = new Label("9:41");
        timeLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 0.88em;");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Label sigLbl = new Label((isOffline ? "No Data • SMS" : "5G • WiFi") + " • " + batteryPercent + "%");
        sigLbl.setStyle("-fx-font-size: 0.82em; -fx-font-weight: bold;");
        sysBar.getChildren().addAll(timeLbl, sp, sigLbl);
        phoneFrame.setTop(sysBar);

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent;");
        VBox screenContent = switch (activeScreen) {
            case "ONBOARDING" -> buildScreen1Onboarding();
            case "SCAN" -> buildScreen3Scanner();
            case "RESULT" -> buildScreen4Results();
            case "SCHEDULER" -> buildScreen5Scheduler();
            case "TASKS" -> buildScreen6TasksAlerts();
            case "HISTORY" -> buildScreen7History();
            case "SOS" -> buildScreen8Sos();
            default -> buildScreen2Dashboard();
        };
        scrollPane.setContent(screenContent);
        phoneFrame.setCenter(scrollPane);

        // Hide bottom nav on Onboarding screen just like Screen 1 in mockup
        if (!"ONBOARDING".equals(activeScreen)) {
            HBox navBar = new HBox(6);
            navBar.setPadding(new Insets(8, 10, 10, 10));
            navBar.setAlignment(Pos.CENTER);
            navBar.getStyleClass().add("nav-bar");
            navBar.getChildren().addAll(
                    createNavButton(t("homeNav"), "HOME"),
                    createNavButton(t("scanNav"), "SCAN"),
                    createNavButton(t("tasksNav"), "TASKS"),
                    createNavButton(t("historyNav"), "HISTORY"),
                    createNavButton("SOS", "SOS")
            );
            phoneFrame.setBottom(navBar);
        }

        wrapper.getChildren().add(phoneFrame);
        return wrapper;
    }

    private Button createNavButton(String label, String screenId) {
        SVGPath icon = new SVGPath();
        icon.setContent(switch (screenId) {
            case "HOME" -> "M3 10.5L12 3l9 7.5V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1v-9.5z";
            case "SCAN" -> "M4 7V5a1 1 0 0 1 1-1h2M17 4h2a1 1 0 0 1 1 1v2M20 17v2a1 1 0 0 1-1 1h-2M7 20H5a1 1 0 0 1-1-1v-2M8 12h8M12 8v8";
            case "TASKS" -> "M9 11l3 3L22 4M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11";
            case "HISTORY" -> "M12 8v4l3 3m6-3a9 9 0 1 1-18 0 9 9 0 0 1 18 0z";
            default -> "M12 9v4m0 4h.01M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z";
        });
        icon.setScaleX(0.92);
        icon.setScaleY(0.92);
        icon.getStyleClass().add("nav-icon");

        Label textLbl = new Label(label);
        textLbl.getStyleClass().add("nav-label");
        textLbl.setMinWidth(Region.USE_PREF_SIZE);

        VBox content = new VBox(3, icon, textLbl);
        content.setAlignment(Pos.CENTER);

        Button btn = new Button();
        btn.setGraphic(content);
        btn.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        btn.setMinSize(64, 54);
        btn.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(btn, Priority.ALWAYS);

        boolean isActive = screenId.equals(activeScreen)
                || ("SCAN".equals(screenId) && "RESULT".equals(activeScreen))
                || ("TASKS".equals(screenId) && "SCHEDULER".equals(activeScreen));

        if ("SOS".equals(screenId)) {
            btn.getStyleClass().add(isActive ? "nav-btn-sos-active" : "nav-btn-sos");
        } else {
            btn.getStyleClass().add(isActive ? "nav-btn-active" : "nav-btn");
        }

        btn.setOnMouseEntered(e -> { btn.setScaleX(1.04); btn.setScaleY(1.04); });
        btn.setOnMouseExited(e -> { btn.setScaleX(1.0); btn.setScaleY(1.0); });
        btn.setOnAction(e -> { activeScreen = screenId; rebuildUI(); });
        return btn;
    }

    // =========================================================================
    // SCREEN 1: Welcome & Registration (SRS 3.1.1 / AG.1.0.P)
    // =========================================================================
    private VBox buildScreen1Onboarding() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(14, 18, 18, 18));
        box.setAlignment(Pos.TOP_CENTER);

        // AgroSense+ Leaf Emblem Canvas
        Canvas logoCanvas = new Canvas(76, 62);
        drawBrandLeafLogo(logoCanvas.getGraphicsContext2D());

        Label brandTitle = new Label("AgroSense+");
        brandTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 1.55em;");
        brandTitle.getStyleClass().add("accent-text");

        Label tagline = new Label(t("tagline"));
        tagline.getStyleClass().add("muted-text");

        // Language Pill Toggle (Bahasa Melayu | English)
        HBox langPills = new HBox(8);
        langPills.setAlignment(Pos.CENTER);
        Button bmBtn = new Button("Bahasa Melayu");
        Button enBtn = new Button("English");
        bmBtn.setMinHeight(42);
        enBtn.setMinHeight(42);
        bmBtn.setMaxWidth(Double.MAX_VALUE);
        enBtn.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(bmBtn, Priority.ALWAYS);
        HBox.setHgrow(enBtn, Priority.ALWAYS);
        bmBtn.getStyleClass().add("BM".equals(currentLang) ? "pill-active" : "pill-inactive");
        enBtn.getStyleClass().add(!"BM".equals(currentLang) ? "pill-active" : "pill-inactive");
        bmBtn.setOnAction(e -> { currentLang = "BM"; rebuildUI(); });
        enBtn.setOnAction(e -> { currentLang = "EN"; rebuildUI(); });
        langPills.getChildren().addAll(bmBtn, enBtn);

        TextField nameField = new TextField(farmerName);
        nameField.setPromptText("Full Name");
        nameField.setMinHeight(46);
        nameField.getStyleClass().add("input-box");

        TextField phoneField = new TextField(farmerPhone);
        phoneField.setPromptText("Phone Number");
        phoneField.setMinHeight(46);
        phoneField.getStyleClass().add("input-box");

        ComboBox<String> cropBox = new ComboBox<>(FXCollections.observableArrayList(
                "Cabbage & Cili Kulai", "Paddy MR297", "Leafy Lettuce", "Tomato & Brinjal"));
        cropBox.setValue(farmerCrop);
        cropBox.setMinHeight(46);
        cropBox.setMaxWidth(Double.MAX_VALUE);

        Button voiceSetupBtn = new Button("🎤  Voice Setup (REQ-O4)");
        voiceSetupBtn.setMinHeight(48);
        voiceSetupBtn.setMaxWidth(Double.MAX_VALUE);
        voiceSetupBtn.getStyleClass().add("soft-green-btn");
        voiceSetupBtn.setOnAction(e -> {
            nameField.setText("Ahmad Bin Ismail");
            phoneField.setText("013-9876543");
            triggerVoiceFeedback("Voice setup complete: Registered Ahmad Bin Ismail for Cabbage and Cili Kulai.");
        });

        Button continueBtn = new Button("Continue  →");
        continueBtn.setMinHeight(50);
        continueBtn.setMaxWidth(Double.MAX_VALUE);
        continueBtn.getStyleClass().add("primary-btn");
        continueBtn.setOnAction(e -> {
            if (!nameField.getText().isBlank()) farmerName = nameField.getText().trim();
            if (!phoneField.getText().isBlank()) farmerPhone = phoneField.getText().trim();
            farmerCrop = cropBox.getValue();
            activeScreen = "HOME";
            rebuildUI();
        });

        box.getChildren().addAll(logoCanvas, brandTitle, tagline, langPills, nameField, phoneField, cropBox, voiceSetupBtn, continueBtn);
        return box;
    }

    // =========================================================================
    // SCREEN 2: Farmer Dashboard (SRS 3.1.2)
    // =========================================================================
    private VBox buildScreen2Dashboard() {
        VBox box = new VBox(11);
        box.setPadding(new Insets(10, 16, 14, 16));

        // Top Bar (Hamburger + Notification Bell)
        HBox topRow = new HBox();
        topRow.setAlignment(Pos.CENTER_LEFT);
        Button menuBtn = new Button("☰");
        menuBtn.getStyleClass().add("ghost-btn");
        menuBtn.setOnAction(e -> { activeScreen = "ONBOARDING"; rebuildUI(); });
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Button bellBtn = new Button("🔔");
        bellBtn.getStyleClass().add("ghost-btn");
        bellBtn.setOnAction(e -> { activeScreen = "TASKS"; rebuildUI(); });
        topRow.getChildren().addAll(menuBtn, sp, bellBtn);

        // Greeting
        VBox greetBox = new VBox(2);
        Label helloLbl = new Label(t("hello") + farmerName + "!");
        helloLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 1.35em;");
        Label subLbl = new Label(t("subhello") + " 🌱");
        subLbl.getStyleClass().add("muted-text");
        greetBox.getChildren().addAll(helloLbl, subLbl);

        // My Farm Card
        HBox farmCard = new HBox(10);
        farmCard.getStyleClass().add("card");
        farmCard.setAlignment(Pos.CENTER_LEFT);
        Label farmIcon = new Label("👨‍🌾");
        farmIcon.setStyle("-fx-font-size: 1.5em;");
        VBox farmText = new VBox(2);
        Label myFarmTitle = new Label("My Farm");
        myFarmTitle.setStyle("-fx-font-weight: bold;");
        Label myFarmSub = new Label(farmPlotName + " • " + farmerCrop);
        myFarmSub.getStyleClass().add("muted-text");
        farmText.getChildren().addAll(myFarmTitle, myFarmSub);
        Region sp2 = new Region();
        HBox.setHgrow(sp2, Priority.ALWAYS);
        Label chev = new Label(">");
        farmCard.getChildren().addAll(farmIcon, farmText, sp2, chev);
        farmCard.setOnMouseClicked(e -> { activeScreen = "SCHEDULER"; rebuildUI(); });

        // Weather Card (28°C Mostly Cloudy | Humidity 78%)
        HBox weatherCard = new HBox(12);
        weatherCard.getStyleClass().add("weather-card");
        weatherCard.setAlignment(Pos.CENTER_LEFT);
        Label sunCloud = new Label("⛅");
        sunCloud.setStyle("-fx-font-size: 1.8em;");
        VBox tempBox = new VBox(1);
        Label tempLbl = new Label("28°C");
        tempLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 1.25em;");
        Label condLbl = new Label("Mostly Cloudy");
        condLbl.getStyleClass().add("muted-text");
        tempBox.getChildren().addAll(tempLbl, condLbl);
        Region sp3 = new Region();
        HBox.setHgrow(sp3, Priority.ALWAYS);
        VBox humBox = new VBox(1);
        humBox.setAlignment(Pos.CENTER_RIGHT);
        Label humTitle = new Label("Humidity");
        humTitle.getStyleClass().add("muted-text");
        Label humVal = new Label("78%");
        humVal.setStyle("-fx-font-weight: bold; -fx-font-size: 1.15em;");
        humBox.getChildren().addAll(humTitle, humVal);
        weatherCard.getChildren().addAll(sunCloud, tempBox, sp3, humBox);

        // Hero Scan Crop Button
        Button scanHeroBtn = new Button("📷   " + t("scanCrop"));
        scanHeroBtn.setMinHeight(58);
        scanHeroBtn.setMaxWidth(Double.MAX_VALUE);
        scanHeroBtn.getStyleClass().add("primary-btn");
        scanHeroBtn.setOnAction(e -> { activeScreen = "SCAN"; rebuildUI(); });

        // Today's Tasks Mini Section
        HBox taskHeader = new HBox();
        taskHeader.setAlignment(Pos.CENTER_LEFT);
        Label taskSecLbl = new Label(t("todaysTasks"));
        taskSecLbl.setStyle("-fx-font-weight: bold;");
        Region sp4 = new Region();
        HBox.setHgrow(sp4, Priority.ALWAYS);
        Hyperlink viewAllLink = new Hyperlink(t("viewAll"));
        viewAllLink.setOnAction(e -> { activeScreen = "TASKS"; rebuildUI(); });
        taskHeader.getChildren().addAll(taskSecLbl, sp4, viewAllLink);

        TaskItem firstTask = farmTasks.get(0);
        HBox miniTaskCard = new HBox(10);
        miniTaskCard.getStyleClass().add("card");
        miniTaskCard.setAlignment(Pos.CENTER_LEFT);
        Label dropIcon = new Label("💧");
        VBox miniTaskInfo = new VBox(2);
        Label mtTitle = new Label(firstTask.title);
        mtTitle.setStyle("-fx-font-weight: bold;");
        Label mtSub = new Label(firstTask.schedule);
        mtSub.getStyleClass().add("muted-text");
        miniTaskInfo.getChildren().addAll(mtTitle, mtSub);
        Region sp5 = new Region();
        HBox.setHgrow(sp5, Priority.ALWAYS);
        CheckBox quickDone = new CheckBox();
        quickDone.setSelected(firstTask.completed);
        quickDone.setOnAction(e -> { firstTask.completed = quickDone.isSelected(); rebuildUI(); });
        miniTaskCard.getChildren().addAll(dropIcon, miniTaskInfo, sp5, quickDone);

        // Two Quick Tiles (Scan History | Weather Alerts)
        HBox quickTiles = new HBox(10);
        Button histTile = new Button("🕒  " + t("scanHistory"));
        histTile.setMinHeight(46);
        histTile.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(histTile, Priority.ALWAYS);
        histTile.getStyleClass().add("card");
        histTile.setOnAction(e -> { activeScreen = "HISTORY"; rebuildUI(); });

        Button alertTile = new Button("⚠  " + t("weatherAlerts"));
        alertTile.setMinHeight(46);
        alertTile.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(alertTile, Priority.ALWAYS);
        alertTile.getStyleClass().add("warning-pill");
        alertTile.setOnAction(e -> { activeScreen = "SCHEDULER"; rebuildUI(); });
        quickTiles.getChildren().addAll(histTile, alertTile);

        // Ask Officer (SOS) Coral Red CTA
        Button sosBtn = new Button("🚨   " + t("askSos"));
        sosBtn.setMinHeight(52);
        sosBtn.setMaxWidth(Double.MAX_VALUE);
        sosBtn.getStyleClass().add("sos-btn");
        sosBtn.setOnAction(e -> { activeScreen = "SOS"; rebuildUI(); });

        box.getChildren().addAll(topRow, greetBox, farmCard, weatherCard, scanHeroBtn, taskHeader, miniTaskCard, quickTiles, sosBtn);
        return box;
    }

    // =========================================================================
    // SCREEN 3: Crop Scanner (SRS 3.1.3 / SR3)
    // =========================================================================
    private VBox buildScreen3Scanner() {
        VBox box = new VBox(14);
        box.setPadding(new Insets(10, 16, 16, 16));
        box.setAlignment(Pos.TOP_CENTER);

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        Button backBtn = new Button("←");
        backBtn.getStyleClass().add("ghost-btn");
        backBtn.setOnAction(e -> { activeScreen = "HOME"; rebuildUI(); });
        Label title = new Label("Crop Scanner");
        title.setStyle("-fx-font-weight: bold; -fx-font-size: 1.15em;");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Button flashBtn = new Button(batteryPercent < 15 ? "⚡ Off (<15%)" : (flashOn ? "⚡" : "⚡ Off"));
        flashBtn.setDisable(batteryPercent < 15);
        flashBtn.getStyleClass().add("ghost-btn");
        flashBtn.setOnAction(e -> { flashOn = !flashOn; rebuildUI(); });
        header.getChildren().addAll(backBtn, title, sp, flashBtn);

        // Live Leaf Viewfinder with Corner Brackets
        Canvas leafCanvas = new Canvas(340, 275);
        drawRealisticLeafCamera(leafCanvas.getGraphicsContext2D(), false);
        StackPane camFrame = new StackPane(leafCanvas);
        camFrame.setStyle("-fx-background-color: #14532d; -fx-background-radius: 16;");

        Label guideLbl = new Label("Place the leaf inside the frame");
        guideLbl.getStyleClass().add("muted-text");

        // Circular Camera Shutter Button
        Button shutterBtn = new Button("📷");
        shutterBtn.setStyle("-fx-font-size: 1.5em;");
        shutterBtn.setShape(new Circle(34));
        shutterBtn.setMinSize(68, 68);
        shutterBtn.setMaxSize(68, 68);
        shutterBtn.getStyleClass().add("primary-btn");
        shutterBtn.setOnAction(e -> {
            String now = LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy")) + " • "
                    + LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a"));
            ScanItem newScan = new ScanItem("Cabbage", "Leaf Spot", "94%", "Medium", now,
                    "Use recommended fungicide.", "Improve air circulation and avoid overwatering.",
                    "7 Days PHI • Wear Gloves & Mask");
            scanHistory.add(0, newScan);
            activeDiagnosis = newScan;
            activeScreen = "RESULT";
            rebuildUI();
        });

        box.getChildren().addAll(header, camFrame, guideLbl, shutterBtn);
        return box;
    }

    // =========================================================================
    // SCREEN 4: Diagnosis Results (SRS 3.1.4 / SR1)
    // =========================================================================
    private VBox buildScreen4Results() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(10, 16, 16, 16));

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        Button backBtn = new Button("←");
        backBtn.getStyleClass().add("ghost-btn");
        backBtn.setOnAction(e -> { activeScreen = "SCAN"; rebuildUI(); });
        Label title = new Label("Results");
        title.setStyle("-fx-font-weight: bold; -fx-font-size: 1.15em;");
        header.getChildren().addAll(backBtn, title);

        // Top Summary Card (Leaf Thumbnail + Disease + Confidence + Severity Pill)
        HBox summaryCard = new HBox(12);
        summaryCard.getStyleClass().add("card");
        summaryCard.setAlignment(Pos.CENTER_LEFT);
        Canvas thumb = new Canvas(84, 84);
        drawRealisticLeafCamera(thumb.getGraphicsContext2D(), true);

        VBox diagInfo = new VBox(4);
        Label disLbl = new Label(activeDiagnosis.disease);
        disLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 1.2em;");
        Label confLbl = new Label(activeDiagnosis.confidence + " Confidence");
        confLbl.getStyleClass().add("accent-text");
        confLbl.setStyle("-fx-font-weight: bold;");
        Label sevBadge = new Label(activeDiagnosis.severity + " Severity");
        sevBadge.getStyleClass().add("warning-pill");
        diagInfo.getChildren().addAll(disLbl, confLbl, sevBadge);
        summaryCard.getChildren().addAll(thumb, diagInfo);

        Label sugTitle = new Label("Treatment Suggestion");
        sugTitle.setStyle("-fx-font-weight: bold;");

        // Pictorial Suggestion Card 1 + Mandatory PPE/PHI Warning (SR1)
        HBox sug1 = new HBox(10);
        sug1.getStyleClass().add("card");
        sug1.setAlignment(Pos.CENTER_LEFT);
        Label ic1 = new Label("🌿");
        ic1.setStyle("-fx-font-size: 1.5em;");
        VBox s1Text = new VBox(2);
        Label s1Main = new Label(activeDiagnosis.treatment1);
        s1Main.setWrapText(true);
        Label ppeWarn = new Label("🧤😷 " + activeDiagnosis.safetyNote + " (SR1)");
        ppeWarn.setStyle("-fx-font-weight: bold; -fx-font-size: 0.85em;");
        ppeWarn.getStyleClass().add("danger-text");
        s1Text.getChildren().addAll(s1Main, ppeWarn);
        sug1.getChildren().addAll(ic1, s1Text);

       // Pictorial Suggestion Card 2
        HBox sug2 = new HBox(10);
        sug2.getStyleClass().add("card");
        sug2.setAlignment(Pos.CENTER_LEFT);
        Label ic2 = new Label("🌱");
        ic2.setStyle("-fx-font-size: 1.5em;");
        Label s2Main = new Label(activeDiagnosis.treatment2);
        s2Main.setWrapText(true);
        sug2.getChildren().addAll(ic2, s2Main);

        // Listen Button (TTS REQ-SC4)
        Button listenBtn = new Button("🔊   Listen (" + currentLang + ")");
        listenBtn.setMinHeight(46);
        listenBtn.setMaxWidth(Double.MAX_VALUE);
        listenBtn.getStyleClass().add("soft-green-btn");
        listenBtn.setOnAction(e -> triggerVoiceFeedback(
                activeDiagnosis.disease + " detected with " + activeDiagnosis.confidence
                        + " confidence. " + activeDiagnosis.treatment1 + " " + activeDiagnosis.safetyNote));

        // Ask Officer (SOS) Button
        Button sosBtn = new Button("🚨   " + t("askSos"));
        sosBtn.setMinHeight(50);
        sosBtn.setMaxWidth(Double.MAX_VALUE);
        sosBtn.getStyleClass().add("sos-btn");
        sosBtn.setOnAction(e -> { activeScreen = "SOS"; rebuildUI(); });

        box.getChildren().addAll(header, summaryCard, sugTitle, sug1, sug2, listenBtn, sosBtn);
        return box;
    }

    // =========================================================================
    // SCREEN 5: Farm Scheduler (SRS 3.1.5 / REQ-T1 & REQ-T2)
    // =========================================================================
    private VBox buildScreen5Scheduler() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(10, 16, 16, 16));

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        Button backBtn = new Button("←");
        backBtn.getStyleClass().add("ghost-btn");
        backBtn.setOnAction(e -> { activeScreen = "TASKS"; rebuildUI(); });
        Label title = new Label("Farm Scheduler");
        title.setStyle("-fx-font-weight: bold; -fx-font-size: 1.15em;");
        header.getChildren().addAll(backBtn, title);

        // 4 Category Icon Tiles (Water, Fertilize, Spray, Harvest)
        HBox catRow = new HBox(8);
        String[][] cats = {{"Water", "💧"}, {"Fertilize", "🌱"}, {"Spray", "🧴"}, {"Harvest", "🧺"}};
        for (String[] c : cats) {
            VBox tileContent = new VBox(4, new Label(c[1]), new Label(c[0]));
            tileContent.setAlignment(Pos.CENTER);
            Button catBtn = new Button();
            catBtn.setGraphic(tileContent);
            catBtn.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            catBtn.setMinHeight(68);
            catBtn.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(catBtn, Priority.ALWAYS);
            catBtn.getStyleClass().add(c[0].equals(selectedSchedulerCat) ? "cat-tile-active" : "card");
            catBtn.setOnAction(e -> { selectedSchedulerCat = c[0]; rebuildUI(); });
            catRow.getChildren().add(catBtn);
        }

        // Select Date Card
        DatePicker datePicker = new DatePicker(LocalDate.of(2026, 11, 13));
        datePicker.setMaxWidth(Double.MAX_VALUE);
        datePicker.setMinHeight(44);
        VBox dateCard = new VBox(4, new Label("📅  Select Date"), datePicker);
        dateCard.getStyleClass().add("card");

        // Select Time Card
        ComboBox<String> timeBox = new ComboBox<>(FXCollections.observableArrayList(
                "08:00 AM", "09:00 AM", "03:00 PM (Rain Risk)", "05:00 PM"));
        timeBox.setValue("09:00 AM");
        timeBox.setMaxWidth(Double.MAX_VALUE);
        timeBox.setMinHeight(44);
        VBox timeCard = new VBox(4, new Label("🕒  Select Time"), timeBox);
        timeCard.getStyleClass().add("card");

        // Weather Conflict Warning Banner (REQ-T2)
        HBox rainWarn = new HBox(10);
        rainWarn.getStyleClass().add("warning-card");
        rainWarn.setAlignment(Pos.CENTER_LEFT);
        Label warnIcon = new Label("⚠");
        warnIcon.setStyle("-fx-font-size: 1.4em;");
        Label warnTxt = new Label("Heavy rainfall expected tomorrow afternoon. Consider delaying spray.");
        warnTxt.setWrapText(true);
        rainWarn.getChildren().addAll(warnIcon, warnTxt);

        // Save Task Button
        Button saveBtn = new Button("Save Task");
        saveBtn.setMinHeight(50);
        saveBtn.setMaxWidth(Double.MAX_VALUE);
        saveBtn.getStyleClass().add("primary-btn");
        saveBtn.setOnAction(e -> {
            String formattedDate = datePicker.getValue().format(DateTimeFormatter.ofPattern("dd MMM yyyy"));
            String taskTitle = switch (selectedSchedulerCat) {
                case "Water" -> "Water Crops (Plot A)";
                case "Fertilize" -> "Apply Organic Fertilizer";
                case "Spray" -> "Apply Fungicide Spray";
                default -> "Harvest Mature Crop";
            };
            farmTasks.add(0, new TaskItem(selectedSchedulerCat, taskTitle, formattedDate + " • " + timeBox.getValue(), "Upcoming", false));
            triggerVoiceFeedback("Saved task: " + taskTitle);
            activeScreen = "TASKS";
            rebuildUI();
        });

        box.getChildren().addAll(header, catRow, dateCard, timeCard, rainWarn, saveBtn);
        return box;
    }

    // =========================================================================
    // SCREEN 6: Tasks & Alerts (SRS 3.1.6 / REQ-T3)
    // =========================================================================
    private VBox buildScreen6TasksAlerts() {
        VBox box = new VBox(11);
        box.setPadding(new Insets(10, 16, 16, 16));

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        Button backBtn = new Button("←");
        backBtn.getStyleClass().add("ghost-btn");
        backBtn.setOnAction(e -> { activeScreen = "HOME"; rebuildUI(); });
        Label title = new Label("Tasks & Alerts");
        title.setStyle("-fx-font-weight: bold; -fx-font-size: 1.15em;");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Button addTaskBtn = new Button("+ Add");
        addTaskBtn.getStyleClass().add("primary-btn");
        addTaskBtn.setOnAction(e -> { activeScreen = "SCHEDULER"; rebuildUI(); });
        header.getChildren().addAll(backBtn, title, sp, addTaskBtn);

        // Filter Pills (Upcoming | Due Today | Completed)
        HBox tabs = new HBox(6);
        for (String tabName : List.of("Upcoming", "Due Today", "Completed")) {
            Button pill = new Button(tabName);
            pill.setMinHeight(38);
            pill.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(pill, Priority.ALWAYS);
            pill.getStyleClass().add(tabName.equals(taskFilter) ? "pill-active" : "pill-inactive");
            pill.setOnAction(e -> { taskFilter = tabName; rebuildUI(); });
            tabs.getChildren().add(pill);
        }

        // Filtered Task Cards
        List<TaskItem> shown = farmTasks.stream()
                .filter(t -> "Completed".equals(taskFilter) ? t.completed : (!t.completed && (t.group.equals(taskFilter) || "Upcoming".equals(taskFilter))))
                .collect(Collectors.toList());

        VBox taskList = new VBox(8);
        for (TaskItem item : shown) {
            HBox card = new HBox(10);
            card.getStyleClass().add("card");
            card.setAlignment(Pos.CENTER_LEFT);
            String emoji = switch (item.category) {
                case "Water" -> "💧";
                case "Fertilize" -> "🌱";
                case "Spray" -> "🧴";
                default -> "🧺";
            };
            Label ic = new Label(emoji);
            ic.setStyle("-fx-font-size: 1.3em;");
            VBox info = new VBox(2);
            Label tLbl = new Label(item.title);
            tLbl.setStyle("-fx-font-weight: bold;");
            Label sLbl = new Label(item.schedule);
            sLbl.getStyleClass().add("muted-text");
            info.getChildren().addAll(tLbl, sLbl);
            Region sp2 = new Region();
            HBox.setHgrow(sp2, Priority.ALWAYS);
            CheckBox cb = new CheckBox();
            cb.setSelected(item.completed);
            cb.setOnAction(e -> { item.completed = cb.isSelected(); rebuildUI(); });
            card.getChildren().addAll(ic, info, sp2, cb);
            taskList.getChildren().add(card);
        }

        // Alerts Section
        Label alertHeader = new Label("Alerts");
        alertHeader.setStyle("-fx-font-weight: bold;");

        VBox alertCard = new VBox(6);
        alertCard.getStyleClass().add("warning-card");
        Label alTitle = new Label(rainConflictResolved
                ? "✅ Spraying Rescheduled to Clear Morning Window"
                : "⚠ Heavy Rainfall Expected (13 Nov – 14 Nov 2026)");
        alTitle.setStyle("-fx-font-weight: bold;");
        alTitle.setWrapText(true);
        if (!rainConflictResolved) {
            Button fixRain = new Button("Auto-Reschedule Spraying");
            fixRain.getStyleClass().add("primary-btn");
            fixRain.setOnAction(e -> {
                rainConflictResolved = true;
                triggerVoiceFeedback("Spraying automatically rescheduled to avoid rainfall.");
                rebuildUI();
            });
            alertCard.getChildren().addAll(alTitle, fixRain);
        } else {
            alertCard.getChildren().add(alTitle);
        }

        box.getChildren().addAll(header, tabs, taskList, alertHeader, alertCard);
        return box;
    }

    // =========================================================================
    // SCREEN 7: Scan History (SRS 3.1.6 / REQ-SC5 & SR2 Undo)
    // =========================================================================
    private VBox buildScreen7History() {
        VBox box = new VBox(11);
        box.setPadding(new Insets(10, 16, 16, 16));

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        Button backBtn = new Button("←");
        backBtn.getStyleClass().add("ghost-btn");
        backBtn.setOnAction(e -> { activeScreen = "HOME"; rebuildUI(); });
        Label title = new Label("Scan History");
        title.setStyle("-fx-font-weight: bold; -fx-font-size: 1.15em;");
        header.getChildren().addAll(backBtn, title);

        // Filter Dropdowns (All Crops | Last 30 Days)
        HBox filters = new HBox(8);
        ComboBox<String> cropDrop = new ComboBox<>(FXCollections.observableArrayList("All Crops", "Cabbage", "Lettuce"));
        cropDrop.setValue(cropFilter);
        cropDrop.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(cropDrop, Priority.ALWAYS);
        cropDrop.setOnAction(e -> { cropFilter = cropDrop.getValue(); rebuildUI(); });

        ComboBox<String> dateDrop = new ComboBox<>(FXCollections.observableArrayList("Last 30 Days", "Last 7 Days", "All Time"));
        dateDrop.setValue("Last 30 Days");
        dateDrop.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(dateDrop, Priority.ALWAYS);
        filters.getChildren().addAll(cropDrop, dateDrop);

        if (lastDeletedScan != null) {
            HBox undoBar = new HBox(10);
            undoBar.getStyleClass().add("warning-card");
            undoBar.setAlignment(Pos.CENTER_LEFT);
            Label uLbl = new Label("Scan deleted.");
            Button undoBtn = new Button("UNDO (SR2)");
            undoBtn.setOnAction(e -> { scanHistory.add(0, lastDeletedScan); lastDeletedScan = null; rebuildUI(); });
            undoBar.getChildren().addAll(uLbl, undoBtn);
            box.getChildren().add(undoBar);
        }

        VBox list = new VBox(9);
        for (ScanItem item : new ArrayList<>(scanHistory)) {
            if (!"All Crops".equals(cropFilter) && !item.crop.equalsIgnoreCase(cropFilter)) continue;

            HBox card = new HBox(10);
            card.getStyleClass().add("card");
            card.setAlignment(Pos.CENTER_LEFT);

            Canvas miniLeaf = new Canvas(56, 56);
            drawRealisticLeafCamera(miniLeaf.getGraphicsContext2D(), !"Healthy".equals(item.severity));

            VBox info = new VBox(2);
            Label dLbl = new Label(item.disease);
            dLbl.setStyle("-fx-font-weight: bold;");
            Label cLbl = new Label(item.confidence + " • " + item.severity);
            cLbl.getStyleClass().add("Healthy".equals(item.severity) ? "accent-text" : "danger-text");
            Label tLbl = new Label(item.timestamp);
            tLbl.getStyleClass().add("muted-text");
            info.getChildren().addAll(dLbl, cLbl, tLbl);
            HBox.setHgrow(info, Priority.ALWAYS);

            Button delBtn = new Button("🗑");
            delBtn.setMinSize(42, 42);
            delBtn.setOnAction(e -> {
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete '" + item.disease + "' scan?", ButtonType.YES, ButtonType.NO);
                confirm.showAndWait().ifPresent(r -> {
                    if (r == ButtonType.YES) { lastDeletedScan = item; scanHistory.remove(item); rebuildUI(); }
                });
            });

            card.setOnMouseClicked(e -> { activeDiagnosis = item; activeScreen = "RESULT"; rebuildUI(); });
            card.getChildren().addAll(miniLeaf, info, delBtn);
            list.getChildren().add(card);
        }

        box.getChildren().addAll(header, filters, list);
        return box;
    }

    // =========================================================================
    // SCREEN 8: Outbreak SOS (SRS 3.1.7 / REQ-A1)
    // =========================================================================
    private VBox buildScreen8Sos() {
        VBox box = new VBox(11);
        box.setPadding(new Insets(10, 16, 16, 16));

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        Button backBtn = new Button("←");
        backBtn.getStyleClass().add("ghost-btn");
        backBtn.setOnAction(e -> { activeScreen = "HOME"; rebuildUI(); });
        Label title = new Label("Outbreak SOS");
        title.setStyle("-fx-font-weight: bold; -fx-font-size: 1.15em;");
        header.getChildren().addAll(backBtn, title);

        // Leaf Preview + Severity Radio Buttons (Low, Medium, Critical)
        HBox topCard = new HBox(12);
        topCard.getStyleClass().add("card");
        topCard.setAlignment(Pos.CENTER_LEFT);
        Canvas leafThumb = new Canvas(95, 105);
        drawRealisticLeafCamera(leafThumb.getGraphicsContext2D(), true);

        VBox sevBox = new VBox(6);
        Label sevTitle = new Label("Select Severity:");
        sevTitle.setStyle("-fx-font-weight: bold;");
        ToggleGroup sevGroup = new ToggleGroup();
        for (String s : List.of("Low", "Medium", "Critical")) {
            RadioButton rb = new RadioButton(s);
            rb.setToggleGroup(sevGroup);
            rb.setSelected(s.equals(selectedSosSeverity));
            rb.setOnAction(e -> selectedSosSeverity = s);
            sevBox.getChildren().add(rb);
        }
        topCard.getChildren().addAll(leafThumb, sevBox);

        // Hold to Record (Voice Note)
        Button voiceNoteBtn = new Button(voiceNoteRecorded
                ? "✅ Voice Note Recorded (0:14s) — Tap to Re-record"
                : "🎤   Hold to Record (Voice Note)");
        voiceNoteBtn.setMinHeight(50);
        voiceNoteBtn.setMaxWidth(Double.MAX_VALUE);
        voiceNoteBtn.getStyleClass().add("card");
        voiceNoteBtn.setOnAction(e -> {
            voiceNoteRecorded = true;
            triggerVoiceFeedback("Voice note recorded for Agricultural Extension Officer.");
            rebuildUI();
        });

        // GPS Location Pill
        HBox gpsCard = new HBox(8);
        gpsCard.getStyleClass().add("soft-green-card");
        gpsCard.setAlignment(Pos.CENTER_LEFT);
        Label gpsLbl = new Label("📍  Location: 3.1234, 101.5678  (Serdang)");
        gpsLbl.setStyle("-fx-font-weight: bold;");
        gpsCard.getChildren().add(gpsLbl);

        if (isOffline) {
            Label smsWarn = new Label("📴 Offline Mode: Will auto-send via SMS Fallback (REQ-A1)");
            smsWarn.getStyleClass().add("warning-card");
            smsWarn.setWrapText(true);
            box.getChildren().add(smsWarn);
        }

        Button sendSosBtn = new Button(isOffline ? "📨  Send SOS via SMS" : "📨  Send SOS Alert");
        sendSosBtn.setMinHeight(52);
        sendSosBtn.setMaxWidth(Double.MAX_VALUE);
        sendSosBtn.getStyleClass().add("primary-btn");
        sendSosBtn.setOnAction(e -> {
            String timeNow = LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm a"));
            sosQueue.add(0, new SosReport(farmerName, farmerCrop, activeDiagnosis.disease, selectedSosSeverity,
                    "3.1234, 101.5678", voiceNoteRecorded ? "Voice note attached (14s)" : "Urgent leaf lesion spread", timeNow, isOffline));
            Alert ok = new Alert(Alert.AlertType.INFORMATION,
                    "SOS Alert Sent! Switch to '9. Agronomist Portal' in the top bar to view it on the dashboard.");
            ok.showAndWait();
        });

        box.getChildren().addAll(header, topCard, voiceNoteBtn, gpsCard, sendSosBtn);
        return box;
    }

    // =========================================================================
    // SCREEN 9: Agronomist Web Dashboard (SRS 3.1.8 / AG.7.0.A)
    // =========================================================================
    private BorderPane buildAgronomistDashboard() {
        BorderPane portal = new BorderPane();

        // Dark Green Left Sidebar (Dashboard, Farmers, Scan Reports, Advisories, Settings)
        VBox sidebar = new VBox(8);
        sidebar.setPrefWidth(195);
        sidebar.setPadding(new Insets(16, 12, 16, 12));
        sidebar.getStyleClass().add("agro-sidebar");

        Label sideBrand = new Label("🌿 AgroSense+");
        sideBrand.setStyle("-fx-font-weight: bold; -fx-font-size: 1.25em; -fx-text-fill: white;");
        sideBrand.setPadding(new Insets(0, 0, 14, 6));
        sidebar.getChildren().add(sideBrand);

        String[][] navItems = {{"Dashboard", "🏠"}, {"Farmers", "👨‍🌾"}, {"Scan Reports", "📋"}, {"Advisories", "✉"}, {"Settings", "⚙"}};
        for (String[] item : navItems) {
            Button nb = new Button(item[1] + "  " + item[0]);
            nb.setMinHeight(42);
            nb.setMaxWidth(Double.MAX_VALUE);
            nb.setAlignment(Pos.CENTER_LEFT);
            nb.getStyleClass().add(item[0].equals(agroNav) ? "agro-nav-active" : "agro-nav");
            nb.setOnAction(e -> { agroNav = item[0]; rebuildUI(); });
            sidebar.getChildren().add(nb);
        }
        portal.setLeft(sidebar);

        // Main Workspace
        VBox mainArea = new VBox(14);
        mainArea.setPadding(new Insets(16, 20, 16, 20));

        // Top Header Bar
        HBox topHeader = new HBox(12);
        topHeader.setAlignment(Pos.CENTER_LEFT);
        Label pageTitle = new Label("Agronomist Dashboard");
        pageTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 1.35em;");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Label officerBadge = new Label("👨‍🔬 Dr. Amer Kamal ▾");
        officerBadge.getStyleClass().add("card");
        topHeader.getChildren().addAll(pageTitle, sp, officerBadge);

        // Top Row: Regional Farm Map (Left) + 3 KPI Metric Cards (Right)
        HBox upperRow = new HBox(14);

        // Regional Farm Map Card
        VBox mapCard = new VBox(8);
        mapCard.getStyleClass().add("card");
        Label mapTitle = new Label("Regional Farm Map (SEC4 Anonymized Pins)");
        mapTitle.setStyle("-fx-font-weight: bold;");
        Canvas mapCanvas = new Canvas(310, 220);
        drawRegionalMap(mapCanvas.getGraphicsContext2D());
        mapCard.getChildren().addAll(mapTitle, mapCanvas);

        // Right Column: 3 KPI Cards + Recent Scans Table
        VBox rightCol = new VBox(12);
        HBox.setHgrow(rightCol, Priority.ALWAYS);

        HBox kpiRow = new HBox(10);
        kpiRow.getChildren().addAll(
                buildKpiCard("👥", "Linked Farmers", "128"),
                buildKpiCard("🚨", "Flagged Scans", String.valueOf(11 + sosQueue.size())),
                buildKpiCard("🌾", "Active Farms", "95")
        );

        // Recent Scans Table Card
        VBox tableCard = new VBox(8);
        tableCard.getStyleClass().add("card");
        Label recTitle = new Label("Recent Scans & Outbreak Queue");
        recTitle.setStyle("-fx-font-weight: bold;");
        tableCard.getChildren().add(recTitle);

        for (SosReport rep : sosQueue) {
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(6, 4, 6, 4));
            row.setStyle("-fx-border-color: #e2e8f0; -fx-border-width: 0 0 1 0;");

            Label fCol = new Label(rep.farmerName + (rep.viaSms ? " [SMS]" : ""));
            fCol.setPrefWidth(120);
            fCol.setStyle("-fx-font-weight: bold;");

            Label cCol = new Label(rep.crop);
            cCol.setPrefWidth(95);

            Label dCol = new Label(rep.disease);
            dCol.setPrefWidth(105);

            Label sBadge = new Label(rep.severity);
            sBadge.setPrefWidth(72);
            sBadge.setAlignment(Pos.CENTER);
            sBadge.getStyleClass().add("Low".equals(rep.severity) ? "soft-green-card" : "warning-pill");

            Region rSp = new Region();
            HBox.setHgrow(rSp, Priority.ALWAYS);

            Button sendAdvBtn = new Button("Send Advisory");
            sendAdvBtn.getStyleClass().add("primary-btn");
            sendAdvBtn.setOnAction(e -> {
                farmTasks.add(0, new TaskItem("Spray", "Officer Rx: Copper Fungicide (" + rep.disease + ")", "Tomorrow • 8:00 AM", "Due Today", false));
                Alert ok = new Alert(Alert.AlertType.INFORMATION,
                        "Verified treatment advisory sent to " + rep.farmerName + " and added to Today's Tasks!");
                ok.showAndWait();
            });

            row.getChildren().addAll(fCol, cCol, dCol, sBadge, rSp, sendAdvBtn);
            tableCard.getChildren().add(row);
        }

        rightCol.getChildren().addAll(kpiRow, tableCard);

        // Far-Right Quick Actions Panel
        VBox quickPanel = new VBox(10);
        quickPanel.setPrefWidth(195);
        quickPanel.getStyleClass().add("card");
        Label qaTitle = new Label("Quick Actions");
        qaTitle.setStyle("-fx-font-weight: bold;");

        Button qa1 = new Button("✉  Send Advisory");
        qa1.setMaxWidth(Double.MAX_VALUE);
        qa1.setMinHeight(44);
        qa1.getStyleClass().add("soft-green-btn");
        qa1.setOnAction(e -> triggerVoiceFeedback("Regional pest advisory broadcast sent to 128 linked farmers."));

        Button qa2 = new Button("📊  View Reports");
        qa2.setMaxWidth(Double.MAX_VALUE);
        qa2.setMinHeight(44);
        qa2.getStyleClass().add("card");

        Button qa3 = new Button("⚙  Manage Alerts");
        qa3.setMaxWidth(Double.MAX_VALUE);
        qa3.setMinHeight(44);
        qa3.getStyleClass().add("card");

        quickPanel.getChildren().addAll(qaTitle, qa1, qa2, qa3);

        upperRow.getChildren().addAll(mapCard, rightCol, quickPanel);
        mainArea.getChildren().addAll(topHeader, upperRow);
        portal.setCenter(mainArea);
        return portal;
    }

    private HBox buildKpiCard(String icon, String label, String value) {
        HBox card = new HBox(10);
        card.getStyleClass().add("card");
        card.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(card, Priority.ALWAYS);
        Label ic = new Label(icon);
        ic.setStyle("-fx-font-size: 1.6em;");
        VBox txt = new VBox(2);
        Label lbl = new Label(label);
        lbl.getStyleClass().add("muted-text");
        Label val = new Label(value);
        val.setStyle("-fx-font-weight: bold; -fx-font-size: 1.35em;");
        txt.getChildren().addAll(lbl, val);
        card.getChildren().addAll(ic, txt);
        return card;
    }

    // --- Custom Canvas Drawings (Leaf Logo, Camera Leaf, Regional Map) ---
    private void drawBrandLeafLogo(GraphicsContext gc) {
        gc.clearRect(0, 0, 76, 62);
        gc.setFill(Color.web("#22c55e"));
        gc.fillOval(12, 14, 28, 36);
        gc.setFill(Color.web("#15803d"));
        gc.fillOval(34, 8, 30, 42);
        gc.setStroke(Color.WHITE);
        gc.setLineWidth(2);
        gc.strokeLine(26, 48, 48, 16);
    }

    private void drawRealisticLeafCamera(GraphicsContext gc, boolean withLesions) {
        double w = gc.getCanvas().getWidth();
        double h = gc.getCanvas().getHeight();
        gc.setFill(Color.web("#1e3a29"));
        gc.fillRect(0, 0, w, h);

        // Leaf blade
        gc.setFill(Color.web("#4d7c0f"));
        gc.fillOval(w * 0.22, h * 0.14, w * 0.56, h * 0.72);
        gc.setStroke(Color.web("#a3e635"));
        gc.setLineWidth(2);
        gc.strokeLine(w * 0.5, h * 0.16, w * 0.5, h * 0.84);

        // Brown Leaf Spot lesions
        gc.setFill(Color.web("#713f12"));
        gc.fillOval(w * 0.42, h * 0.34, w * 0.08, h * 0.07);
        gc.fillOval(w * 0.54, h * 0.52, w * 0.09, h * 0.07);
        gc.fillOval(w * 0.38, h * 0.58, w * 0.06, h * 0.05);

        if (!withLesions && w > 200) {
            // White L-shaped corner alignment brackets
            gc.setStroke(Color.WHITE);
            gc.setLineWidth(3);
            double pad = 22, len = 26;
            gc.strokeLine(pad, pad, pad + len, pad);
            gc.strokeLine(pad, pad, pad, pad + len);
            gc.strokeLine(w - pad, pad, w - pad - len, pad);
            gc.strokeLine(w - pad, pad, w - pad, pad + len);
            gc.strokeLine(pad, h - pad, pad + len, h - pad);
            gc.strokeLine(pad, h - pad, pad, h - pad - len);
            gc.strokeLine(w - pad, h - pad, w - pad - len, h - pad);
            gc.strokeLine(w - pad, h - pad, w - pad, h - pad - len);
        }
    }

    private void drawRegionalMap(GraphicsContext gc) {
        gc.setFill(Color.web("#e2e8f0"));
        gc.fillRect(0, 0, 310, 220);
        // Green farm zones & river
        gc.setFill(Color.web("#bbf7d0"));
        gc.fillOval(30, 30, 140, 110);
        gc.fillOval(150, 80, 130, 110);
        gc.setStroke(Color.web("#93c5fd"));
        gc.setLineWidth(7);
        gc.strokeLine(0, 180, 310, 40);

        // Farm location pins
        double[][] pins = {{85, 75}, {145, 55}, {210, 110}, {120, 155}, {245, 65}};
        for (int i = 0; i < pins.length; i++) {
            gc.setFill(i == 2 ? Color.web("#ef4444") : Color.web("#15803d"));
            gc.fillOval(pins[i][0] - 7, pins[i][1] - 7, 14, 14);
            gc.setStroke(Color.WHITE);
            gc.setLineWidth(2);
            gc.strokeOval(pins[i][0] - 7, pins[i][1] - 7, 14, 14);
        }
    }

    // --- Persistent Voice Command & TTS Feedback Bar (REQ-P4) ---
    private HBox buildVoiceAssistantBar() {
        HBox bar = new HBox(12);
        bar.setPadding(new Insets(8, 16, 8, 16));
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("sim-bar");

        Button micBtn = new Button("🎤 Voice Command (REQ-P4)");
        micBtn.setMinHeight(42);
        micBtn.getStyleClass().add("primary-btn");
        micBtn.setOnAction(e -> {
            activeRole = "FARMER";
            activeScreen = "TASKS";
            rebuildUI();
            triggerVoiceFeedback("Voice command recognized: Showing today's farm tasks.");
        });

        voiceBannerLabel = new Label("TTS Ready (" + currentLang + ") — Tap microphone or Listen buttons for spoken guidance.");
        bar.getChildren().addAll(micBtn, voiceBannerLabel);
        return bar;
    }

    private void triggerVoiceFeedback(String spokenText) {
        if (voiceBannerLabel != null) {
            voiceBannerLabel.setText("🔊 Speaking (" + currentLang + "): \"" + spokenText + "\"");
            PauseTransition pause = new PauseTransition(Duration.seconds(5));
            pause.setOnFinished(e -> voiceBannerLabel.setText("TTS Ready (" + currentLang + ")"));
            pause.play();
        }
    }

    // --- Data Models ---
    static class ScanItem {
        String crop, disease, confidence, severity, timestamp, treatment1, treatment2, safetyNote;
        ScanItem(String cr, String d, String c, String s, String t, String t1, String t2, String n) {
            crop = cr; disease = d; confidence = c; severity = s; timestamp = t; treatment1 = t1; treatment2 = t2; safetyNote = n;
        }
    }

    static class TaskItem {
        String category, title, schedule, group;
        boolean completed;
        TaskItem(String cat, String t, String s, String g, boolean c) {
            category = cat; title = t; schedule = s; group = g; completed = c;
        }
    }

    static class SosReport {
        String farmerName, crop, disease, severity, gps, note, time;
        boolean viaSms;
        SosReport(String f, String cr, String d, String s, String g, String n, String t, boolean sms) {
            farmerName = f; crop = cr; disease = d; severity = s; gps = g; note = n; time = t; viaSms = sms;
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}