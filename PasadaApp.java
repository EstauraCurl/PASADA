import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PasadaApp extends JFrame {

    // ==================== COLOR PALETTE (Matches PASADA UI) ====================
    private static final Color SLATE_900 = new Color(15, 23, 42);
    private static final Color SLATE_800 = new Color(30, 41, 59);
    private static final Color SLATE_700 = new Color(51, 65, 85);
    private static final Color SLATE_500 = new Color(100, 116, 139);
    private static final Color SLATE_200 = new Color(226, 232, 240);
    private static final Color SLATE_100 = new Color(241, 245, 249);
    private static final Color SLATE_50  = new Color(248, 250, 252);
    private static final Color AMBER_400 = new Color(251, 191, 36);
    private static final Color AMBER_100 = new Color(254, 243, 199);
    private static final Color EMERALD_700 = new Color(4, 120, 87);
    private static final Color EMERALD_500 = new Color(16, 185, 129);
    private static final Color EMERALD_50  = new Color(236, 253, 245);
    private static final Color ROSE_700    = new Color(190, 18, 60);
    private static final Color ROSE_100    = new Color(255, 228, 230);
    private static final Color SKY_100     = new Color(224, 242, 254);

    // ==================== DATA MODELS ====================
    static class RouteInfo {
        String id, name, duration;
        int fare;
        RouteInfo(String id, String name, String duration, int fare) {
            this.id = id; this.name = name; this.duration = duration; this.fare = fare;
        }
    }

    static class Driver {
        String todaId, body, name, plate, brgy;
        Driver(String todaId, String body, String name, String plate, String brgy) {
            this.todaId = todaId; this.body = body; this.name = name; this.plate = plate; this.brgy = brgy;
        }
    }

    static class PassengerReg {
        String name, dest, contact, time;
        PassengerReg(String name, String dest, String contact, String time) {
            this.name = name; this.dest = dest; this.contact = contact; this.time = time;
        }
    }

    static class TripRecord {
        String tripNo, body, driver, todaId, route, time, date, notes;
        int pax, fare;
        boolean lostClaim;
        TripRecord(String tripNo, String body, String driver, String todaId, String route,
                   int pax, int fare, String time, String date, boolean lostClaim, String notes) {
            this.tripNo = tripNo; this.body = body; this.driver = driver; this.todaId = todaId;
            this.route = route; this.pax = pax; this.fare = fare; this.time = time;
            this.date = date; this.lostClaim = lostClaim; this.notes = notes;
        }
    }

    static class ReportItem {
        String id, category, actor, details, time;
        boolean resolved;
        ReportItem(String id, String category, String actor, String details, String time, boolean resolved) {
            this.id = id; this.category = category; this.actor = actor;
            this.details = details; this.time = time; this.resolved = resolved;
        }
    }

    // ==================== STATE ====================
    private final List<RouteInfo> routes = new ArrayList<>(List.of(
        new RouteInfo("poblacion", "POBLACION", "10 mins", 25),
        new RouteInfo("ustp", "USTP CAMPUS", "20 mins", 40),
        new RouteInfo("market", "PUBLIC MARKET", "15 mins", 30),
        new RouteInfo("lower", "BRGY. LOWER", "12 mins", 25)
    ));

    private final List<Driver> drivers = new ArrayList<>();
    private final List<Driver> queue = new ArrayList<>();
    private final List<PassengerReg> passengers = new ArrayList<>();
    private final List<TripRecord> trips = new ArrayList<>();
    private final List<ReportItem> reports = new ArrayList<>();

    private String selectedDriverTodaId = "";
    private final Map<String, Integer> routePax = new LinkedHashMap<>();
    private String logFilter = "TODAY";
    private String reportFilter = "ALL";
    private int dispatchedToday = 0;
    private int nextTripCounter = 1;
    private int nextReportCounter = 1;
    private boolean isCebuano = false;
    private boolean soundOn = true;
    private String activeMenu = "menu3";

    // ==================== UI COMPONENTS ====================
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel mainPanel = new JPanel(cardLayout);
    private final JButton[] navButtons = new JButton[6];
    private final String[] menuKeys = {"menu1", "menu2", "menu3", "menu4", "menu5", "menu6"};
    private JLabel clockLabel;
    private JButton langBtn, soundBtn;

    // Menu 1
    private JLabel m1TitleLabel, m1InQueueLabel, m1BoardedLabel;
    private JPanel m1QueueListPanel;

    // Menu 2
    private JLabel m2TitleLabel, m2DriverNameLabel, m2DriverMetaLabel, m2DriverBadgeLabel, m2LoadSummaryLabel;
    private JPanel m2RoutePanel;
    private JTextField m2NotesField, customDestNameField, customDestFareField;
    private JButton m2DispatchBtn;

    // Menu 3
    private JLabel m3TitleLabel, m3EmptyNoticeLabel, m3PaxCountLabel;
    private JButton m3BackQueueBtn;
    private JTextField m3DriverIdField, m3DriverBodyField;
    private JPanel m3QuickDriversPanel;
    private JTextField paxRegNameField, paxRegContactField;
    private JComboBox<String> paxRegDestCombo, paxRegSeatsCombo;
    private JTabbedPane m3RoleTabs;
    private JPanel pinGatePanel, registerDriverPanel;
    private JPasswordField adminPinField;
    private JTextField regNameField, regTodaIdField, regBodyField, regPlateField, regBrgyField;

    // Menu 4
    private JLabel m4TitleLabel;
    private JPanel m4StatsPanel, m4TripListPanel, m4PassengerPanel;
    private JTextField m4SearchField;
    private final JButton[] logFilterBtns = new JButton[3];

    // Menu 5
    private JLabel m5TitleLabel;
    private JPanel m5HistoryPanel;

    // Menu 6
    private JLabel m6TitleLabel, m6OpenLabel, m6ResolvedLabel;
    private JComboBox<String> repCategoryCombo;
    private JTextField repActorField;
    private JTextArea repDetailsArea;
    private JPanel m6ReportsListPanel;
    private final JButton[] repFilterBtns = new JButton[5];

    public PasadaApp() {
        super("PASADA — Offline Tricycle Terminal Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setIconImage(createAppIcon());
        setSize(1280, 720);
        setMinimumSize(new Dimension(1080, 640));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(buildSidebar(), BorderLayout.WEST);
        buildMainPanels();
        add(mainPanel, BorderLayout.CENTER);

        routePax.put("poblacion", 1);
        startClock();
        // Start on Login & Queue when queue is empty
        switchMenu(queue.isEmpty() ? "menu3" : "menu1");
    }

    // ==================== LEFT SIDEBAR ====================
    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(248, 720));
        sidebar.setBackground(SLATE_900);
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 4, AMBER_400));

        JPanel topWrap = new JPanel();
        topWrap.setLayout(new BoxLayout(topWrap, BoxLayout.Y_AXIS));
        topWrap.setBackground(SLATE_900);
        topWrap.setBorder(new EmptyBorder(20, 16, 16, 16));

        // Brand Identity (no box borders on plain text)
        JPanel brandPanel = new JPanel(new BorderLayout(10, 0));
        brandPanel.setBackground(SLATE_900);
        brandPanel.setMaximumSize(new Dimension(220, 48));
        brandPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel logoBadge = new JLabel("P", SwingConstants.CENTER);
        logoBadge.setOpaque(true);
        logoBadge.setBackground(new Color(30, 58, 138));
        logoBadge.setForeground(AMBER_400);
        logoBadge.setFont(new Font("SansSerif", Font.BOLD, 20));
        logoBadge.setPreferredSize(new Dimension(40, 40));

        JPanel brandText = new JPanel(new GridLayout(2, 1));
        brandText.setBackground(SLATE_900);
        JLabel titleLbl = new JLabel("PASADA");
        titleLbl.setForeground(AMBER_400);
        titleLbl.setFont(new Font("SansSerif", Font.BOLD, 18));
        JLabel offlineLbl = new JLabel("● OFFLINE");
        offlineLbl.setForeground(new Color(52, 211, 153));
        offlineLbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        brandText.add(titleLbl);
        brandText.add(offlineLbl);

        brandPanel.add(logoBadge, BorderLayout.WEST);
        brandPanel.add(brandText, BorderLayout.CENTER);
        topWrap.add(brandPanel);
        topWrap.add(Box.createVerticalStrut(24));

        // 6 Left Navigation Tabs
        String[] labels = {"Queue List (0)", "Passengers Load", "Login & Queue", "Full Records", "Board History", "Lost & Reports (0)"};
        for (int i = 0; i < 6; i++) {
            final String key = menuKeys[i];
            JButton btn = createFlatButton(labels[i], SLATE_800, Color.WHITE, 13);
            btn.setHorizontalAlignment(SwingConstants.LEFT);
            btn.setBorder(new EmptyBorder(12, 14, 12, 14));
            btn.setMaximumSize(new Dimension(216, 44));
            btn.setAlignmentX(Component.LEFT_ALIGNMENT);
            btn.addActionListener(e -> {
                beep();
                switchMenu(key);
            });
            navButtons[i] = btn;
            topWrap.add(btn);
            topWrap.add(Box.createVerticalStrut(8));
        }

        // Bottom Utilities
        JPanel bottomWrap = new JPanel();
        bottomWrap.setLayout(new BoxLayout(bottomWrap, BoxLayout.Y_AXIS));
        bottomWrap.setBackground(SLATE_900);
        bottomWrap.setBorder(new EmptyBorder(12, 16, 16, 16));

        clockLabel = new JLabel("--:--:--");
        clockLabel.setForeground(new Color(252, 211, 77));
        clockLabel.setFont(new Font("Monospaced", Font.BOLD, 12));
        clockLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        bottomWrap.add(clockLabel);
        bottomWrap.add(Box.createVerticalStrut(8));

        JPanel utilRow = new JPanel(new GridLayout(1, 2, 8, 0));
        utilRow.setBackground(SLATE_900);
        utilRow.setMaximumSize(new Dimension(216, 36));
        utilRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        langBtn = createFlatButton("EN / CEB", SLATE_800, Color.WHITE, 11);
        langBtn.addActionListener(e -> {
            isCebuano = !isCebuano;
            beep();
            renderAll();
        });
        soundBtn = createFlatButton("SFX: ON", SLATE_800, Color.WHITE, 11);
        soundBtn.addActionListener(e -> {
            soundOn = !soundOn;
            soundBtn.setText(soundOn ? "SFX: ON" : "SFX: OFF");
            beep();
        });
        utilRow.add(langBtn);
        utilRow.add(soundBtn);
        bottomWrap.add(utilRow);
        bottomWrap.add(Box.createVerticalStrut(8));

        JButton resetBtn = createFlatButton("Reset All Data", SLATE_800, SLATE_200, 11);
        resetBtn.setMaximumSize(new Dimension(216, 34));
        resetBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        resetBtn.addActionListener(e -> resetAllData());
        bottomWrap.add(resetBtn);

        sidebar.add(topWrap, BorderLayout.NORTH);
        sidebar.add(bottomWrap, BorderLayout.SOUTH);
        return sidebar;
    }

    private void buildMainPanels() {
        mainPanel.setBackground(SLATE_100);
        mainPanel.add(buildMenu1(), "menu1");
        mainPanel.add(buildMenu2(), "menu2");
        mainPanel.add(buildMenu3(), "menu3");
        mainPanel.add(buildMenu4(), "menu4");
        mainPanel.add(buildMenu5(), "menu5");
        mainPanel.add(buildMenu6(), "menu6");
    }

    // ==================== MENU 1: ACTIVE QUEUE ====================
    private JPanel buildMenu1() {
        JPanel p = new JPanel(new BorderLayout(0, 16));
        p.setBackground(SLATE_100);
        p.setBorder(new EmptyBorder(24, 24, 24, 24));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(SLATE_100);
        m1TitleLabel = new JLabel("ACTIVE QUEUE");
        m1TitleLabel.setFont(new Font("SansSerif", Font.BOLD, 24));
        m1TitleLabel.setForeground(SLATE_900);

        JPanel rightStats = new JPanel(new FlowLayout(FlowLayout.RIGHT, 16, 0));
        rightStats.setBackground(SLATE_100);
        m1InQueueLabel = new JLabel("In Queue: 0");
        m1InQueueLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        m1BoardedLabel = new JLabel("Boarded: 0");
        m1BoardedLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        m1BoardedLabel.setForeground(EMERALD_700);
        JButton clearBtn = createFlatButton("Clear Queue", SLATE_200, SLATE_700, 12);
        clearBtn.addActionListener(e -> {
            queue.clear();
            selectedDriverTodaId = "";
            beep();
            switchMenu("menu3");
        });
        rightStats.add(m1InQueueLabel);
        rightStats.add(m1BoardedLabel);
        rightStats.add(clearBtn);

        header.add(m1TitleLabel, BorderLayout.WEST);
        header.add(rightStats, BorderLayout.EAST);

        m1QueueListPanel = new JPanel();
        m1QueueListPanel.setLayout(new BoxLayout(m1QueueListPanel, BoxLayout.Y_AXIS));
        m1QueueListPanel.setBackground(Color.WHITE);
        m1QueueListPanel.setBorder(new EmptyBorder(16, 16, 16, 16));

        JScrollPane scroll = new JScrollPane(m1QueueListPanel);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        p.add(header, BorderLayout.NORTH);
        p.add(scroll, BorderLayout.CENTER);
        return p;
    }

    // ==================== MENU 2: PASSENGERS LOAD ====================
    private JPanel buildMenu2() {
        JPanel p = new JPanel(new BorderLayout(0, 16));
        p.setBackground(SLATE_100);
        p.setBorder(new EmptyBorder(24, 24, 24, 24));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(SLATE_100);
        m2TitleLabel = new JLabel("PASSENGERS LOAD");
        m2TitleLabel.setFont(new Font("SansSerif", Font.BOLD, 24));
        JButton backBtn = createFlatButton("← Queue List", SLATE_200, SLATE_900, 12);
        backBtn.addActionListener(ev -> switchMenu("menu1"));
        header.add(m2TitleLabel, BorderLayout.WEST);
        header.add(backBtn, BorderLayout.EAST);

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(new EmptyBorder(22, 24, 22, 24));

        // Active Driver Strip
        JPanel driverStrip = new JPanel(new BorderLayout());
        driverStrip.setBackground(Color.WHITE);
        driverStrip.setMaximumSize(new Dimension(960, 64));
        driverStrip.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel driverInfo = new JPanel(new GridLayout(3, 1));
        driverInfo.setBackground(Color.WHITE);
        JLabel loadingLbl = new JLabel("LOADING DRIVER");
        loadingLbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        loadingLbl.setForeground(EMERALD_700);
        m2DriverNameLabel = new JLabel("No driver in queue");
        m2DriverNameLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        m2DriverMetaLabel = new JLabel("Log a driver in Login & Queue first");
        m2DriverMetaLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        m2DriverMetaLabel.setForeground(SLATE_500);
        driverInfo.add(loadingLbl);
        driverInfo.add(m2DriverNameLabel);
        driverInfo.add(m2DriverMetaLabel);

        m2DriverBadgeLabel = new JLabel("—", SwingConstants.RIGHT);
        m2DriverBadgeLabel.setFont(new Font("SansSerif", Font.BOLD, 24));
        m2DriverBadgeLabel.setForeground(EMERALD_700);

        driverStrip.add(driverInfo, BorderLayout.WEST);
        driverStrip.add(m2DriverBadgeLabel, BorderLayout.EAST);
        card.add(driverStrip);
        card.add(Box.createVerticalStrut(16));

        // Multi-Destination Header
        JPanel routeHdr = new JPanel(new BorderLayout());
        routeHdr.setBackground(Color.WHITE);
        routeHdr.setMaximumSize(new Dimension(960, 22));
        routeHdr.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel routeLbl = new JLabel("PASSENGERS PER DESTINATION (MAX 4)");
        routeLbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        routeLbl.setForeground(SLATE_500);
        m2LoadSummaryLabel = new JLabel("1 / 4 pax • PHP 25");
        m2LoadSummaryLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        m2LoadSummaryLabel.setForeground(EMERALD_700);
        routeHdr.add(routeLbl, BorderLayout.WEST);
        routeHdr.add(m2LoadSummaryLabel, BorderLayout.EAST);
        card.add(routeHdr);
        card.add(Box.createVerticalStrut(8));

        m2RoutePanel = new JPanel();
        m2RoutePanel.setLayout(new BoxLayout(m2RoutePanel, BoxLayout.Y_AXIS));
        m2RoutePanel.setBackground(Color.WHITE);
        JScrollPane routeScroll = new JScrollPane(m2RoutePanel);
        routeScroll.setBorder(BorderFactory.createEmptyBorder());
        routeScroll.setMaximumSize(new Dimension(960, 220));
        routeScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(routeScroll);
        card.add(Box.createVerticalStrut(10));

        // Add Custom Destination Row
        JPanel customRow = new JPanel(new BorderLayout(8, 0));
        customRow.setBackground(Color.WHITE);
        customRow.setMaximumSize(new Dimension(960, 36));
        customRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        customDestNameField = new JTextField();
        customDestNameField.setToolTipText("Other destination (e.g. Brgy. Talic)");
        customDestFareField = new JTextField();
        customDestFareField.setPreferredSize(new Dimension(90, 34));
        customDestFareField.setToolTipText("Fare (PHP)");
        JButton addRouteBtn = createFlatButton("+ Add Route", SLATE_900, Color.WHITE, 11);
        addRouteBtn.addActionListener(ev -> addCustomRoute());
        JPanel rightCustom = new JPanel(new BorderLayout(8, 0));
        rightCustom.setBackground(Color.WHITE);
        rightCustom.add(customDestFareField, BorderLayout.WEST);
        rightCustom.add(addRouteBtn, BorderLayout.EAST);
        customRow.add(customDestNameField, BorderLayout.CENTER);
        customRow.add(rightCustom, BorderLayout.EAST);
        card.add(customRow);
        card.add(Box.createVerticalStrut(12));

        m2NotesField = new JTextField();
        m2NotesField.setMaximumSize(new Dimension(960, 38));
        m2NotesField.setAlignmentX(Component.LEFT_ALIGNMENT);
        m2NotesField.setToolTipText("Optional notes (e.g. students, cargo)");
        card.add(m2NotesField);
        card.add(Box.createVerticalStrut(14));

        m2DispatchBtn = createFlatButton("CONFIRM LOAD & DISPATCH", EMERALD_500, SLATE_900, 14);
        m2DispatchBtn.setMaximumSize(new Dimension(960, 48));
        m2DispatchBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        m2DispatchBtn.addActionListener(ev -> confirmDispatch());
        card.add(m2DispatchBtn);

        p.add(header, BorderLayout.NORTH);
        p.add(card, BorderLayout.CENTER);
        return p;
    }

    // ==================== MENU 3: LOGIN & STANDBY QUEUE ====================
    private JPanel buildMenu3() {
        JPanel p = new JPanel(new BorderLayout(0, 16));
        p.setBackground(SLATE_100);
        p.setBorder(new EmptyBorder(24, 24, 24, 24));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(SLATE_100);
        JPanel titleBox = new JPanel(new GridLayout(2, 1));
        titleBox.setBackground(SLATE_100);
        m3TitleLabel = new JLabel("LOGIN & STANDBY QUEUE");
        m3TitleLabel.setFont(new Font("SansSerif", Font.BOLD, 24));
        m3EmptyNoticeLabel = new JLabel("Queue is currently empty — register or sign in a driver below to start the active queue.");
        m3EmptyNoticeLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        m3EmptyNoticeLabel.setForeground(new Color(180, 83, 9));
        titleBox.add(m3TitleLabel);
        titleBox.add(m3EmptyNoticeLabel);

        m3BackQueueBtn = createFlatButton("← Queue List", SLATE_200, SLATE_900, 12);
        m3BackQueueBtn.addActionListener(e -> switchMenu("menu1"));
        header.add(titleBox, BorderLayout.WEST);
        header.add(m3BackQueueBtn, BorderLayout.EAST);

        // Guided 3-Step Flow Bar (Phase 4 UX Improvement)
        JPanel stepperBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        stepperBar.setBackground(Color.WHITE);
        JButton st1 = createFlatButton("1. Login & Queue", AMBER_400, SLATE_900, 11);
        JButton st2 = createFlatButton("2. Active Queue →", SLATE_100, SLATE_900, 11);
        JButton st3 = createFlatButton("3. Load & Dispatch →", SLATE_100, SLATE_900, 11);
        st1.addActionListener(e -> switchMenu("menu3"));
        st2.addActionListener(e -> switchMenu("menu1"));
        st3.addActionListener(e -> switchMenu("menu2"));
        stepperBar.add(st1);
        stepperBar.add(new JLabel("→"));
        stepperBar.add(st2);
        stepperBar.add(new JLabel("→"));
        stepperBar.add(st3);

        m3RoleTabs = new JTabbedPane();
        m3RoleTabs.setFont(new Font("SansSerif", Font.BOLD, 13));

        // Card 1: Driver Login -> Standby Queue
        JPanel c1 = createCardPanel("DRIVER LOGIN → STANDBY QUEUE");
        m3DriverIdField = new JTextField();
        m3DriverBodyField = new JTextField();
        m3QuickDriversPanel = new JPanel(new GridLayout(0, 2, 6, 6));
        m3QuickDriversPanel.setBackground(Color.WHITE);
        JButton loginQueueBtn = createFlatButton("SIGN IN & LOG TO STANDBY QUEUE", AMBER_400, SLATE_900, 12);
        loginQueueBtn.addActionListener(e -> logDriverToStandby());

        c1.add(labeledField("TODA ID (e.g. 2026-101)", m3DriverIdField));
        c1.add(Box.createVerticalStrut(10));
        c1.add(labeledField("Body # (e.g. #001)", m3DriverBodyField));
        c1.add(Box.createVerticalStrut(10));
        c1.add(m3QuickDriversPanel);
        c1.add(Box.createVerticalStrut(14));
        loginQueueBtn.setMaximumSize(new Dimension(400, 42));
        loginQueueBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        c1.add(loginQueueBtn);

        // Card 2: Passenger Registration
        JPanel c2 = createCardPanel("PASSENGER BOOKING & REGISTRATION");
        paxRegNameField = new JTextField();
        paxRegDestCombo = new JComboBox<>(new String[]{"POBLACION (PHP 25)", "USTP CAMPUS (PHP 40)", "PUBLIC MARKET (PHP 30)", "BRGY. LOWER (PHP 25)"});
        paxRegSeatsCombo = new JComboBox<>(new String[]{"1 Seat", "2 Seats", "3 Seats", "4 Seats (Full)"});
        paxRegContactField = new JTextField();
        JButton regPaxBtn = createFlatButton("BOOK SEAT & REGISTER PASSENGER", EMERALD_500, SLATE_900, 12);
        regPaxBtn.addActionListener(e -> registerPassenger());
        m3PaxCountLabel = new JLabel("Registered Today: 0");
        m3PaxCountLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        m3PaxCountLabel.setForeground(SLATE_500);

        c2.add(labeledField("Passenger Name", paxRegNameField));
        c2.add(Box.createVerticalStrut(10));
        c2.add(labeledField("Destination", paxRegDestCombo));
        c2.add(Box.createVerticalStrut(10));
        c2.add(labeledField("Seats to Book", paxRegSeatsCombo));
        c2.add(Box.createVerticalStrut(10));
        c2.add(labeledField("Contact #", paxRegContactField));
        c2.add(Box.createVerticalStrut(14));
        regPaxBtn.setMaximumSize(new Dimension(400, 42));
        regPaxBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        c2.add(regPaxBtn);
        c2.add(Box.createVerticalStrut(10));
        c2.add(m3PaxCountLabel);

        // Card 3: Admin Access
        JPanel c3 = createCardPanel("ADMIN ACCESS");
        pinGatePanel = new JPanel();
        pinGatePanel.setLayout(new BoxLayout(pinGatePanel, BoxLayout.Y_AXIS));
        pinGatePanel.setBackground(Color.WHITE);
        pinGatePanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        adminPinField = new JPasswordField();
        JButton unlockBtn = createFlatButton("UNLOCK ADMIN", SLATE_900, Color.WHITE, 12);
        unlockBtn.setMaximumSize(new Dimension(400, 42));
        unlockBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        unlockBtn.addActionListener(e -> {
            String pin = new String(adminPinField.getPassword()).trim();
            if ("1234".equals(pin)) {
                pinGatePanel.setVisible(false);
                registerDriverPanel.setVisible(true);
                beep();
            } else {
                JOptionPane.showMessageDialog(this, "Invalid PIN. Use 1234.", "Admin Access", JOptionPane.WARNING_MESSAGE);
            }
        });
        pinGatePanel.add(labeledField("Admin PIN (1234)", adminPinField));
        pinGatePanel.add(Box.createVerticalStrut(12));
        pinGatePanel.add(unlockBtn);

        registerDriverPanel = new JPanel();
        registerDriverPanel.setLayout(new BoxLayout(registerDriverPanel, BoxLayout.Y_AXIS));
        registerDriverPanel.setBackground(Color.WHITE);
        registerDriverPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        registerDriverPanel.setVisible(false);

        regNameField = new JTextField();
        regTodaIdField = new JTextField();
        regBodyField = new JTextField();
        regPlateField = new JTextField();
        regBrgyField = new JTextField();
        JButton saveDriverBtn = createFlatButton("SAVE DRIVER", EMERALD_500, SLATE_900, 12);
        saveDriverBtn.setMaximumSize(new Dimension(400, 40));
        saveDriverBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        saveDriverBtn.addActionListener(e -> saveNewDriver());

        registerDriverPanel.add(labeledField("Driver Full Name", regNameField));
        registerDriverPanel.add(Box.createVerticalStrut(6));
        registerDriverPanel.add(labeledField("TODA ID", regTodaIdField));
        registerDriverPanel.add(Box.createVerticalStrut(6));
        registerDriverPanel.add(labeledField("Body # (e.g. #001)", regBodyField));
        registerDriverPanel.add(Box.createVerticalStrut(6));
        registerDriverPanel.add(labeledField("Plate Number", regPlateField));
        registerDriverPanel.add(Box.createVerticalStrut(6));
        registerDriverPanel.add(labeledField("Barangay", regBrgyField));
        registerDriverPanel.add(Box.createVerticalStrut(10));
        registerDriverPanel.add(saveDriverBtn);

        c3.add(pinGatePanel);
        c3.add(registerDriverPanel);

        m3RoleTabs.addTab("1. Driver Queue", c1);
        m3RoleTabs.addTab("2. Passenger Booking", c2);
        m3RoleTabs.addTab("3. Admin Portal (PIN)", c3);

        JPanel topWrap = new JPanel(new BorderLayout(0, 10));
        topWrap.setBackground(SLATE_100);
        topWrap.add(header, BorderLayout.NORTH);
        topWrap.add(stepperBar, BorderLayout.SOUTH);

        p.add(topWrap, BorderLayout.NORTH);
        p.add(m3RoleTabs, BorderLayout.CENTER);
        return p;
    }

    // ==================== MENU 4: FULL RECORDS ====================
    private JPanel buildMenu4() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setBackground(SLATE_100);
        p.setBorder(new EmptyBorder(24, 24, 24, 24));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(SLATE_100);
        m4TitleLabel = new JLabel("FULL RECORDS & LOST ITEMS");
        m4TitleLabel.setFont(new Font("SansSerif", Font.BOLD, 24));
        JButton exportBtn = createFlatButton("Export CSV", AMBER_400, SLATE_900, 12);
        exportBtn.addActionListener(e -> exportCsv());
        header.add(m4TitleLabel, BorderLayout.WEST);
        header.add(exportBtn, BorderLayout.EAST);

        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setBackground(SLATE_100);

        m4StatsPanel = new JPanel(new GridLayout(0, 4, 12, 8));
        m4StatsPanel.setBackground(SLATE_100);
        m4StatsPanel.setMaximumSize(new Dimension(1200, 72));
        center.add(m4StatsPanel);
        center.add(Box.createVerticalStrut(12));

        JPanel searchBar = new JPanel(new BorderLayout(10, 0));
        searchBar.setBackground(Color.WHITE);
        searchBar.setBorder(new EmptyBorder(12, 14, 12, 14));
        searchBar.setMaximumSize(new Dimension(1200, 56));
        m4SearchField = new JTextField();
        m4SearchField.getDocument().addDocumentListener((SimpleDocumentListener) e -> renderMenu4());

        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        filterRow.setBackground(Color.WHITE);
        String[] fLabels = {"Today", "Lost Items", "All"};
        String[] fKeys = {"TODAY", "LOST_ITEM", "ALL"};
        for (int i = 0; i < 3; i++) {
            final String fk = fKeys[i];
            JButton fb = createFlatButton(fLabels[i], SLATE_100, SLATE_900, 11);
            fb.addActionListener(e -> {
                logFilter = fk;
                beep();
                renderMenu4();
            });
            logFilterBtns[i] = fb;
            filterRow.add(fb);
        }
        searchBar.add(m4SearchField, BorderLayout.CENTER);
        searchBar.add(filterRow, BorderLayout.EAST);
        center.add(searchBar);
        center.add(Box.createVerticalStrut(10));

        m4TripListPanel = new JPanel();
        m4TripListPanel.setLayout(new BoxLayout(m4TripListPanel, BoxLayout.Y_AXIS));
        m4TripListPanel.setBackground(Color.WHITE);
        m4TripListPanel.setBorder(new EmptyBorder(12, 12, 12, 12));
        JScrollPane tripScroll = new JScrollPane(m4TripListPanel);
        tripScroll.setBorder(BorderFactory.createEmptyBorder());
        center.add(tripScroll);
        center.add(Box.createVerticalStrut(10));

        m4PassengerPanel = new JPanel(new GridLayout(0, 2, 8, 8));
        m4PassengerPanel.setBackground(Color.WHITE);
        m4PassengerPanel.setBorder(new EmptyBorder(12, 12, 12, 12));
        m4PassengerPanel.setMaximumSize(new Dimension(1200, 120));
        center.add(m4PassengerPanel);

        p.add(header, BorderLayout.NORTH);
        p.add(center, BorderLayout.CENTER);
        return p;
    }

    // ==================== MENU 5: BOARD HISTORY ====================
    private JPanel buildMenu5() {
        JPanel p = new JPanel(new BorderLayout(0, 16));
        p.setBackground(SLATE_100);
        p.setBorder(new EmptyBorder(24, 24, 24, 24));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(SLATE_100);
        m5TitleLabel = new JLabel("BOARD HISTORY");
        m5TitleLabel.setFont(new Font("SansSerif", Font.BOLD, 24));
        JButton backBtn = createFlatButton("← Queue List", SLATE_200, SLATE_900, 12);
        backBtn.addActionListener(e -> switchMenu("menu1"));
        header.add(m5TitleLabel, BorderLayout.WEST);
        header.add(backBtn, BorderLayout.EAST);

        m5HistoryPanel = new JPanel();
        m5HistoryPanel.setLayout(new BoxLayout(m5HistoryPanel, BoxLayout.Y_AXIS));
        m5HistoryPanel.setBackground(Color.WHITE);
        m5HistoryPanel.setBorder(new EmptyBorder(16, 16, 16, 16));

        JScrollPane scroll = new JScrollPane(m5HistoryPanel);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        p.add(header, BorderLayout.NORTH);
        p.add(scroll, BorderLayout.CENTER);
        return p;
    }

    // ==================== MENU 6: LOST TIMES & REPORTS ====================
    private JPanel buildMenu6() {
        JPanel p = new JPanel(new BorderLayout(0, 16));
        p.setBackground(SLATE_100);
        p.setBorder(new EmptyBorder(24, 24, 24, 24));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(SLATE_100);
        m6TitleLabel = new JLabel("LOST TIMES & REPORTS");
        m6TitleLabel.setFont(new Font("SansSerif", Font.BOLD, 24));

        JPanel counts = new JPanel(new FlowLayout(FlowLayout.RIGHT, 16, 0));
        counts.setBackground(SLATE_100);
        m6OpenLabel = new JLabel("Open: 0");
        m6OpenLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        m6OpenLabel.setForeground(ROSE_700);
        m6ResolvedLabel = new JLabel("Resolved: 0");
        m6ResolvedLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        m6ResolvedLabel.setForeground(EMERALD_700);
        counts.add(m6OpenLabel);
        counts.add(m6ResolvedLabel);

        header.add(m6TitleLabel, BorderLayout.WEST);
        header.add(counts, BorderLayout.EAST);

        JPanel body = new JPanel(new BorderLayout(18, 0));
        body.setBackground(SLATE_100);

        JPanel formCard = createCardPanel("LOG LOST TIME OR REPORT");
        formCard.setPreferredSize(new Dimension(320, 420));
        repCategoryCombo = new JComboBox<>(new String[]{"Lost Time / Delay", "Lost Item", "Passenger Report", "Driver Report"});
        repActorField = new JTextField();
        repDetailsArea = new JTextArea(4, 20);
        repDetailsArea.setLineWrap(true);
        repDetailsArea.setWrapStyleWord(true);
        JButton submitRepBtn = createFlatButton("SUBMIT REPORT", AMBER_400, SLATE_900, 12);
        submitRepBtn.setMaximumSize(new Dimension(320, 42));
        submitRepBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        submitRepBtn.addActionListener(e -> submitReport());

        formCard.add(labeledField("Category", repCategoryCombo));
        formCard.add(Box.createVerticalStrut(10));
        formCard.add(labeledField("Driver / Passenger / Body #", repActorField));
        formCard.add(Box.createVerticalStrut(10));
        formCard.add(labeledField("Details", new JScrollPane(repDetailsArea)));
        formCard.add(Box.createVerticalStrut(14));
        formCard.add(submitRepBtn);

        JPanel listCard = new JPanel(new BorderLayout(0, 12));
        listCard.setBackground(Color.WHITE);
        listCard.setBorder(new EmptyBorder(16, 16, 16, 16));

        JPanel rFilterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        rFilterRow.setBackground(Color.WHITE);
        String[] rLabels = {"All", "Lost Times", "Lost Items", "Passengers", "Drivers"};
        String[] rKeys = {"ALL", "LOST_TIME", "LOST_ITEM", "PASSENGER", "DRIVER"};
        for (int i = 0; i < 5; i++) {
            final String rk = rKeys[i];
            JButton rb = createFlatButton(rLabels[i], SLATE_100, SLATE_900, 11);
            rb.addActionListener(e -> {
                reportFilter = rk;
                beep();
                renderMenu6();
            });
            repFilterBtns[i] = rb;
            rFilterRow.add(rb);
        }

        m6ReportsListPanel = new JPanel();
        m6ReportsListPanel.setLayout(new BoxLayout(m6ReportsListPanel, BoxLayout.Y_AXIS));
        m6ReportsListPanel.setBackground(Color.WHITE);
        JScrollPane rScroll = new JScrollPane(m6ReportsListPanel);
        rScroll.setBorder(BorderFactory.createEmptyBorder());

        listCard.add(rFilterRow, BorderLayout.NORTH);
        listCard.add(rScroll, BorderLayout.CENTER);

        body.add(formCard, BorderLayout.WEST);
        body.add(listCard, BorderLayout.CENTER);

        p.add(header, BorderLayout.NORTH);
        p.add(body, BorderLayout.CENTER);
        return p;
    }

    // ==================== ACTIONS & RENDERING ====================
    private void switchMenu(String menuId) {
        String target = menuId;
        if ("menu1".equals(target) && queue.isEmpty()) {
            target = "menu3";
        }
        activeMenu = target;
        cardLayout.show(mainPanel, target);
        renderAll();
    }

    private void resetAllData() {
        drivers.clear();
        queue.clear();
        passengers.clear();
        trips.clear();
        reports.clear();
        selectedDriverTodaId = "";
        routePax.clear();
        routePax.put("poblacion", 1);
        dispatchedToday = 0;
        nextTripCounter = 1;
        nextReportCounter = 1;
        m3DriverIdField.setText("");
        m3DriverBodyField.setText("");
        adminPinField.setText("");
        pinGatePanel.setVisible(true);
        registerDriverPanel.setVisible(false);
        beep();
        switchMenu("menu3");
        JOptionPane.showMessageDialog(this, "All data cleared for testing.", "PASADA", JOptionPane.INFORMATION_MESSAGE);
    }

    private void logDriverToStandby() {
        String id = m3DriverIdField.getText().trim().toLowerCase();
        String body = m3DriverBodyField.getText().trim().toLowerCase();
        if (id.isEmpty() && body.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter TODA ID or Body #.", "Driver Login", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Driver found = null;
        for (Driver d : drivers) {
            if ((!id.isEmpty() && d.todaId.equalsIgnoreCase(id)) || (!body.isEmpty() && d.body.equalsIgnoreCase(body))) {
                found = d;
                break;
            }
        }
        if (found == null) {
            JOptionPane.showMessageDialog(this, "Driver not found. Register via Admin (PIN 1234) first.", "Driver Login", JOptionPane.WARNING_MESSAGE);
            return;
        }
        for (Driver q : queue) {
            if (q.todaId.equalsIgnoreCase(found.todaId)) {
                switchMenu("menu1");
                return;
            }
        }
        queue.add(found);
        if (queue.size() == 1) selectedDriverTodaId = found.todaId;
        beep();
        switchMenu("menu1");
    }

    private void registerPassenger() {
        String name = paxRegNameField.getText().trim();
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter passenger name.", "Passenger Registration", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String dest = String.valueOf(paxRegDestCombo.getSelectedItem()) + " [" + String.valueOf(paxRegSeatsCombo.getSelectedItem()) + "]";
        String contact = paxRegContactField.getText().trim();
        if (contact.isEmpty()) contact = "N/A";
        String time = new SimpleDateFormat("hh:mm a").format(new Date());
        passengers.add(0, new PassengerReg(name, dest, contact, time));
        paxRegNameField.setText("");
        paxRegContactField.setText("");
        beep();
        renderAll();
    }

    private void saveNewDriver() {
        String name = regNameField.getText().trim().toUpperCase();
        String todaId = regTodaIdField.getText().trim();
        String body = regBodyField.getText().trim();
        String plate = regPlateField.getText().trim().toUpperCase();
        String brgy = regBrgyField.getText().trim();
        if (brgy.isEmpty()) brgy = "Poblacion";
        if (plate.isEmpty()) plate = "N/A";
        if (name.isEmpty() || todaId.isEmpty() || body.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Fill in all driver fields.", "Admin", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!body.startsWith("#")) body = "#" + body;
        drivers.add(new Driver(todaId, body, name, plate, brgy));
        m3DriverIdField.setText(todaId);
        m3DriverBodyField.setText(body);
        regNameField.setText("");
        regTodaIdField.setText("");
        regBodyField.setText("");
        regPlateField.setText("");
        regBrgyField.setText("");
        beep();
        if (m3RoleTabs != null) m3RoleTabs.setSelectedIndex(0);
        renderAll();
    }

    private int getTotalLoadPax() {
        int total = 0;
        for (RouteInfo r : routes) total += routePax.getOrDefault(r.id, 0);
        return total;
    }

    private int getTotalLoadFare() {
        int total = 0;
        for (RouteInfo r : routes) total += routePax.getOrDefault(r.id, 0) * r.fare;
        return total;
    }

    private String getRouteSummary() {
        List<String> parts = new ArrayList<>();
        for (RouteInfo r : routes) {
            int c = routePax.getOrDefault(r.id, 0);
            if (c > 0) parts.add(r.name + " (" + c + ")");
        }
        return String.join(", ", parts);
    }

    private void addCustomRoute() {
        String name = customDestNameField.getText().trim().toUpperCase();
        String fareStr = customDestFareField.getText().trim();
        if (name.isEmpty() || fareStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter destination name and fare.", "Add Route", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            int fare = Integer.parseInt(fareStr);
            if (fare <= 0) throw new NumberFormatException();
            String id = "custom_" + System.currentTimeMillis();
            routes.add(new RouteInfo(id, name, "Custom", fare));
            if (getTotalLoadPax() < 4) routePax.put(id, 1);
            customDestNameField.setText("");
            customDestFareField.setText("");
            beep();
            renderMenu2();
            revalidate();
            repaint();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter a valid numeric fare.", "Add Route", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void confirmDispatch() {
        if (queue.isEmpty()) {
            switchMenu("menu3");
            return;
        }
        int totalPax = getTotalLoadPax();
        if (totalPax == 0) {
            JOptionPane.showMessageDialog(this, "Add at least 1 passenger to a destination.", "Passengers Load", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int targetIdx = 0;
        for (int i = 0; i < queue.size(); i++) {
            if (queue.get(i).todaId.equals(selectedDriverTodaId)) {
                targetIdx = i;
                break;
            }
        }
        Driver d = queue.remove(targetIdx);
        int totalFare = getTotalLoadFare();
        String routeSummary = getRouteSummary();
        String notes = m2NotesField.getText().trim();
        if (notes.isEmpty()) notes = "Standard dispatch";
        String time = new SimpleDateFormat("hh:mm a").format(new Date());
        String tripNo = String.format("%03d", nextTripCounter++);

        trips.add(0, new TripRecord(tripNo, d.body, d.name, d.todaId, routeSummary, totalPax, totalFare, time, "TODAY", false, notes));
        dispatchedToday++;
        selectedDriverTodaId = queue.isEmpty() ? "" : queue.get(0).todaId;
        m2NotesField.setText("");
        routePax.clear();
        routePax.put("poblacion", 1);
        beep();
        switchMenu(queue.isEmpty() ? "menu3" : "menu1");
    }

    private void submitReport() {
        String actor = repActorField.getText().trim();
        String details = repDetailsArea.getText().trim();
        if (actor.isEmpty() || details.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter reporter/driver and details.", "Reports", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String[] cats = {"LOST_TIME", "LOST_ITEM", "PASSENGER", "DRIVER"};
        String cat = cats[repCategoryCombo.getSelectedIndex()];
        String time = new SimpleDateFormat("hh:mm a").format(new Date());
        String id = String.format("REP-%02d", nextReportCounter++);
        reports.add(0, new ReportItem(id, cat, actor, details, time, false));
        repActorField.setText("");
        repDetailsArea.setText("");
        beep();
        renderAll();
    }

    private String csvEscape(String val) {
        if (val == null) return "\"\"";
        return "\"" + val.replace("\"", "\"\"") + "\"";
    }

    private void exportCsv() {
        JFileChooser fc = new JFileChooser(new File(System.getProperty("user.home")));
        fc.setSelectedFile(new File(System.getProperty("user.home"), "pasada_trip_log.csv"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(
                    new FileOutputStream(fc.getSelectedFile()), StandardCharsets.UTF_8))) {
                pw.write('\uFEFF'); // UTF-8 BOM for clean Excel opening on Windows
                pw.println("RecordType,ID,BodyOrActor,DriverOrStatus,RouteOrDetails,Pax,Fare,Time,LostClaim");
                for (TripRecord t : trips) {
                    pw.printf("%s,%s,%s,%s,%s,%d,%d,%s,%s%n",
                        csvEscape("TRIP"),
                        csvEscape(t.tripNo),
                        csvEscape(t.body),
                        csvEscape(t.driver),
                        csvEscape(t.route),
                        t.pax,
                        t.fare,
                        csvEscape(t.time),
                        t.lostClaim ? "YES" : "NO");
                }
                for (ReportItem r : reports) {
                    if ("LOST_ITEM".equals(r.category)) {
                        pw.printf("%s,%s,%s,%s,%s,0,0,%s,YES%n",
                            csvEscape("LOST_ITEM"),
                            csvEscape(r.id),
                            csvEscape(r.actor),
                            csvEscape(r.resolved ? "RESOLVED" : "OPEN"),
                            csvEscape(r.details),
                            csvEscape(r.time));
                    }
                }
                JOptionPane.showMessageDialog(this, "Exported CSV successfully.");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage());
            }
        }
    }

    private void renderAll() {
        long openReports = reports.stream().filter(r -> !r.resolved).count();
        String[] enNav = {"Queue List (" + queue.size() + ")", "Passengers Load", "Login & Queue", "Full Records", "Board History", "Lost & Reports (" + openReports + ")"};
        String[] cebNav = {"Lista sa Linya (" + queue.size() + ")", "Karga Pasahero", "Login & Linya", "Tanan Rekord", "Kasaysayan", "Nawala & Report (" + openReports + ")"};
        for (int i = 0; i < 6; i++) {
            boolean active = menuKeys[i].equals(activeMenu);
            navButtons[i].setText(isCebuano ? cebNav[i] : enNav[i]);
            navButtons[i].setBackground(active ? AMBER_400 : SLATE_800);
            navButtons[i].setForeground(active ? SLATE_900 : Color.WHITE);
        }
        langBtn.setText(isCebuano ? "CEB / EN" : "EN / CEB");

        m1TitleLabel.setText(isCebuano ? "AKTIBONG LINYA" : "ACTIVE QUEUE");
        m2TitleLabel.setText(isCebuano ? "KARGA PASAHERO" : "PASSENGERS LOAD");
        m3TitleLabel.setText(isCebuano ? "LOGIN UG STANDBY LINYA" : "LOGIN & STANDBY QUEUE");
        m4TitleLabel.setText(isCebuano ? "TANANG REKORD UG NAWALA" : "FULL RECORDS & LOST ITEMS");
        m5TitleLabel.setText(isCebuano ? "KASAYSAYAN SA BIYAHE" : "BOARD HISTORY");
        m6TitleLabel.setText(isCebuano ? "NAWALANG ORAS UG REPORT" : "LOST TIMES & REPORTS");

        renderMenu1();
        renderMenu2();
        renderMenu3();
        renderMenu4();
        renderMenu5();
        renderMenu6();
        revalidate();
        repaint();
    }

    private void renderMenu1() {
        m1InQueueLabel.setText("In Queue: " + queue.size());
        m1BoardedLabel.setText("Boarded: " + dispatchedToday);
        m1QueueListPanel.removeAll();
        if (queue.isEmpty()) {
            JLabel empty = new JLabel("No drivers in queue.");
            empty.setForeground(SLATE_500);
            m1QueueListPanel.add(empty);
            return;
        }
        for (int i = 0; i < queue.size(); i++) {
            final Driver d = queue.get(i);
            boolean isBay1 = (i == 0);
            JPanel row = new JPanel(new BorderLayout(12, 0));
            row.setBackground(isBay1 ? EMERALD_50 : SLATE_50);
            row.setBorder(new EmptyBorder(14, 16, 14, 16));
            row.setMaximumSize(new Dimension(1100, 74));

            JLabel posLbl = new JLabel(String.format("#%02d", i + 1), SwingConstants.CENTER);
            posLbl.setOpaque(true);
            posLbl.setPreferredSize(new Dimension(44, 44));
            posLbl.setBackground(isBay1 ? EMERALD_700 : SLATE_900);
            posLbl.setForeground(isBay1 ? Color.WHITE : AMBER_400);
            posLbl.setFont(new Font("SansSerif", Font.BOLD, 15));

            JLabel nameLbl = new JLabel("<html><b>" + d.name + "</b><br><span style='color:#64748b'>" + d.todaId + " • " + d.brgy + " • " + d.body + " • " + d.plate + "</span></html>");
            JButton loadBtn = createFlatButton("Load Passengers →", isBay1 ? EMERALD_700 : SLATE_900, isBay1 ? Color.WHITE : AMBER_400, 12);
            loadBtn.addActionListener(e -> {
                selectedDriverTodaId = d.todaId;
                beep();
                switchMenu("menu2");
            });

            row.add(posLbl, BorderLayout.WEST);
            row.add(nameLbl, BorderLayout.CENTER);
            row.add(loadBtn, BorderLayout.EAST);
            m1QueueListPanel.add(row);
            m1QueueListPanel.add(Box.createVerticalStrut(8));
        }
    }

    private void renderMenu2() {
        Driver active = queue.stream().filter(d -> d.todaId.equals(selectedDriverTodaId)).findFirst().orElse(queue.isEmpty() ? null : queue.get(0));
        if (active != null) {
            m2DriverNameLabel.setText(active.name);
            m2DriverMetaLabel.setText("Body " + active.body + " • TODA ID " + active.todaId + " • Plate " + active.plate);
            m2DriverBadgeLabel.setText(active.body);
        } else {
            m2DriverNameLabel.setText("No driver in queue");
            m2DriverMetaLabel.setText("Log a driver in Login & Queue first");
            m2DriverBadgeLabel.setText("—");
        }
        int totalPax = getTotalLoadPax();
        int totalFare = getTotalLoadFare();
        m2LoadSummaryLabel.setText(totalPax + " / 4 pax • PHP " + totalFare);
        m2DispatchBtn.setText(totalPax > 0 ? "CONFIRM LOAD & DISPATCH (" + totalPax + " pax • PHP " + totalFare + ")" : "CONFIRM LOAD & DISPATCH");

        m2RoutePanel.removeAll();
        for (RouteInfo r : routes) {
            final int count = routePax.getOrDefault(r.id, 0);
            JPanel row = new JPanel(new BorderLayout(10, 0));
            row.setBackground(count > 0 ? AMBER_100 : SLATE_50);
            row.setBorder(new EmptyBorder(8, 12, 8, 12));
            row.setMaximumSize(new Dimension(940, 44));

            JLabel info = new JLabel(r.name + " (" + r.duration + ") — PHP " + r.fare + "/pax");
            info.setFont(new Font("SansSerif", Font.BOLD, 13));

            JPanel stepper = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            stepper.setBackground(count > 0 ? AMBER_100 : SLATE_50);
            JButton minusBtn = createFlatButton("-", Color.WHITE, SLATE_900, 12);
            JLabel countLbl = new JLabel(String.valueOf(count), SwingConstants.CENTER);
            countLbl.setPreferredSize(new Dimension(24, 24));
            countLbl.setFont(new Font("SansSerif", Font.BOLD, 13));
            JButton plusBtn = createFlatButton("+", SLATE_900, AMBER_400, 12);

            minusBtn.addActionListener(ev -> {
                if (count > 0) {
                    routePax.put(r.id, count - 1);
                    beep();
                    renderMenu2();
                    revalidate();
                    repaint();
                }
            });
            plusBtn.addActionListener(ev -> {
                if (getTotalLoadPax() >= 4) {
                    JOptionPane.showMessageDialog(this, "Maximum 4 passengers per tricycle.", "Passengers Load", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                routePax.put(r.id, count + 1);
                beep();
                renderMenu2();
                revalidate();
                repaint();
            });
            stepper.add(minusBtn);
            stepper.add(countLbl);
            stepper.add(plusBtn);

            row.add(info, BorderLayout.CENTER);
            row.add(stepper, BorderLayout.EAST);
            m2RoutePanel.add(row);
            m2RoutePanel.add(Box.createVerticalStrut(4));
        }
    }

    private void renderMenu3() {
        m3EmptyNoticeLabel.setVisible(queue.isEmpty());
        m3BackQueueBtn.setVisible(!queue.isEmpty());
        m3PaxCountLabel.setText("Registered Today: " + passengers.size());

        m3QuickDriversPanel.removeAll();
        if (drivers.isEmpty()) {
            JLabel msg = new JLabel("No drivers yet — unlock Admin (PIN 1234).");
            msg.setFont(new Font("SansSerif", Font.PLAIN, 11));
            msg.setForeground(SLATE_500);
            m3QuickDriversPanel.add(msg);
        } else {
            for (Driver d : drivers) {
                JButton qb = createFlatButton(d.body + " " + d.name.split(" ")[0], SLATE_100, SLATE_900, 11);
                qb.addActionListener(e -> {
                    m3DriverIdField.setText(d.todaId);
                    m3DriverBodyField.setText(d.body);
                    beep();
                });
                m3QuickDriversPanel.add(qb);
            }
        }
    }

    private void renderMenu4() {
        m4StatsPanel.removeAll();
        for (RouteInfo r : routes) {
            int cnt = 0, pax = 0;
            for (TripRecord t : trips) {
                if (t.route.contains(r.name)) { cnt++; pax += t.pax; }
            }
            JPanel card = new JPanel(new GridLayout(2, 1));
            card.setBackground(Color.WHITE);
            card.setBorder(new EmptyBorder(10, 14, 10, 14));
            JLabel l1 = new JLabel(r.name);
            l1.setFont(new Font("SansSerif", Font.BOLD, 10));
            l1.setForeground(SLATE_500);
            JLabel l2 = new JLabel(cnt + " trips • " + pax + " pax");
            l2.setFont(new Font("SansSerif", Font.BOLD, 15));
            card.add(l1);
            card.add(l2);
            m4StatsPanel.add(card);
        }

        String[] fKeys = {"TODAY", "LOST_ITEM", "ALL"};
        for (int i = 0; i < 3; i++) {
            boolean act = fKeys[i].equals(logFilter);
            logFilterBtns[i].setBackground(act ? SLATE_900 : SLATE_100);
            logFilterBtns[i].setForeground(act ? Color.WHITE : SLATE_900);
        }

        m4TripListPanel.removeAll();
        String q = m4SearchField.getText().trim().toLowerCase();
        int shown = 0;
        for (TripRecord t : trips) {
            if ("TODAY".equals(logFilter) && !"TODAY".equals(t.date)) continue;
            if ("LOST_ITEM".equals(logFilter) && !t.lostClaim) continue;
            if (!q.isEmpty() && !(t.tripNo + t.body + t.driver + t.route + t.time).toLowerCase().contains(q)) continue;
            shown++;
            JPanel row = new JPanel(new BorderLayout());
            row.setBackground(SLATE_50);
            row.setBorder(new EmptyBorder(8, 12, 8, 12));
            row.setMaximumSize(new Dimension(1150, 44));
            JLabel info = new JLabel("#" + t.tripNo + " • " + t.body + " • " + t.driver + " • " + t.route + " (" + t.pax + " pax) • " + t.time + (t.lostClaim ? " [LOST]" : ""));
            JButton detBtn = createFlatButton("Details", SLATE_900, Color.WHITE, 11);
            detBtn.addActionListener(e -> {
                int opt = JOptionPane.showConfirmDialog(this,
                    "Trip #" + t.tripNo + "\nDriver: " + t.driver + " (" + t.body + ")\nRoute: " + t.route + "\nNotes: " + t.notes + "\n\nToggle Lost Item flag?",
                    "Trip Details", JOptionPane.YES_NO_OPTION);
                if (opt == JOptionPane.YES_OPTION) {
                    t.lostClaim = !t.lostClaim;
                    renderMenu4();
                }
            });
            row.add(info, BorderLayout.CENTER);
            row.add(detBtn, BorderLayout.EAST);
            m4TripListPanel.add(row);
            m4TripListPanel.add(Box.createVerticalStrut(6));
        }
        if ("LOST_ITEM".equals(logFilter) || "ALL".equals(logFilter)) {
            for (final ReportItem r : reports) {
                if (!"LOST_ITEM".equals(r.category)) continue;
                if (!q.isEmpty() && !(r.id + " " + r.actor + " " + r.details + " " + r.time).toLowerCase().contains(q)) continue;
                shown++;
                JPanel row = new JPanel(new BorderLayout(8, 0));
                row.setBackground(r.resolved ? SLATE_50 : AMBER_100);
                row.setBorder(new EmptyBorder(8, 12, 8, 12));
                row.setMaximumSize(new Dimension(1150, 44));
                String statusTag = r.resolved ? "[RESOLVED]" : "[LOST ITEM]";
                JLabel info = new JLabel(statusTag + " " + r.id + " • " + r.actor + " • " + r.details + " • " + r.time);
                JButton toggleBtn = createFlatButton(r.resolved ? "Reopen" : "Resolve", r.resolved ? SLATE_200 : EMERALD_500, SLATE_900, 11);
                toggleBtn.addActionListener(e -> {
                    r.resolved = !r.resolved;
                    beep();
                    renderAll();
                });
                row.add(info, BorderLayout.CENTER);
                row.add(toggleBtn, BorderLayout.EAST);
                m4TripListPanel.add(row);
                m4TripListPanel.add(Box.createVerticalStrut(6));
            }
        }

        if (shown == 0) {
            JLabel none = new JLabel("No records found.");
            none.setForeground(SLATE_500);
            m4TripListPanel.add(none);
        }

        m4PassengerPanel.removeAll();
        if (passengers.isEmpty()) {
            JLabel none = new JLabel("No registered passengers yet.");
            none.setForeground(SLATE_500);
            m4PassengerPanel.add(none);
        } else {
            for (PassengerReg pr : passengers) {
                JLabel pl = new JLabel(pr.name + " — " + pr.dest + " (" + pr.time + ")");
                pl.setFont(new Font("SansSerif", Font.BOLD, 12));
                m4PassengerPanel.add(pl);
            }
        }
        m4StatsPanel.revalidate();
        m4StatsPanel.repaint();
        m4TripListPanel.revalidate();
        m4TripListPanel.repaint();
        m4PassengerPanel.revalidate();
        m4PassengerPanel.repaint();
    }

    private void renderMenu5() {
        m5HistoryPanel.removeAll();
        if (trips.isEmpty()) {
            JLabel none = new JLabel("No board history yet.");
            none.setForeground(SLATE_500);
            m5HistoryPanel.add(none);
            return;
        }
        for (TripRecord t : trips) {
            JPanel row = new JPanel(new BorderLayout());
            row.setBackground(SLATE_50);
            row.setBorder(new EmptyBorder(10, 14, 10, 14));
            row.setMaximumSize(new Dimension(1150, 44));
            row.add(new JLabel("#" + t.tripNo + " (" + t.body + ") " + t.driver), BorderLayout.WEST);
            row.add(new JLabel(t.route + " • " + t.pax + " pax (PHP " + t.fare + ") • " + t.time), BorderLayout.EAST);
            m5HistoryPanel.add(row);
            m5HistoryPanel.add(Box.createVerticalStrut(6));
        }
    }

    private void renderMenu6() {
        long open = reports.stream().filter(r -> !r.resolved).count();
        long resolved = reports.stream().filter(r -> r.resolved).count();
        m6OpenLabel.setText("Open: " + open);
        m6ResolvedLabel.setText("Resolved: " + resolved);

        String[] rKeys = {"ALL", "LOST_TIME", "LOST_ITEM", "PASSENGER", "DRIVER"};
        for (int i = 0; i < 5; i++) {
            boolean act = rKeys[i].equals(reportFilter);
            repFilterBtns[i].setBackground(act ? SLATE_900 : SLATE_100);
            repFilterBtns[i].setForeground(act ? Color.WHITE : SLATE_900);
        }

        m6ReportsListPanel.removeAll();
        int count = 0;
        for (ReportItem r : reports) {
            if (!"ALL".equals(reportFilter) && !r.category.equals(reportFilter)) continue;
            count++;
            JPanel row = new JPanel(new BorderLayout(10, 0));
            row.setBackground(SLATE_50);
            row.setBorder(new EmptyBorder(10, 12, 10, 12));
            row.setMaximumSize(new Dimension(900, 62));

            JLabel txt = new JLabel("<html><b>[" + r.category + "] " + r.actor + "</b> (" + r.time + ")<br>" + r.details + "</html>");
            JButton resBtn = createFlatButton(r.resolved ? "Reopen" : "Mark Resolved", r.resolved ? SLATE_200 : EMERALD_500, SLATE_900, 11);
            resBtn.addActionListener(e -> {
                r.resolved = !r.resolved;
                beep();
                renderAll();
            });
            row.add(txt, BorderLayout.CENTER);
            row.add(resBtn, BorderLayout.EAST);
            m6ReportsListPanel.add(row);
            m6ReportsListPanel.add(Box.createVerticalStrut(6));
        }
        if (count == 0) {
            JLabel none = new JLabel("No reports logged yet.");
            none.setForeground(SLATE_500);
            m6ReportsListPanel.add(none);
        }
    }

    // ==================== HELPERS ====================
    private JButton createFlatButton(String text, Color bg, Color fg, int fontSize) {
        JButton b = new JButton(text);
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFont(new Font("SansSerif", Font.BOLD, fontSize));
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private JPanel createCardPanel(String title) {
        JPanel c = new JPanel();
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.setBackground(Color.WHITE);
        c.setBorder(new EmptyBorder(18, 18, 18, 18));
        JLabel lbl = new JLabel(title);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        lbl.setForeground(SLATE_500);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.add(lbl);
        c.add(Box.createVerticalStrut(12));
        return c;
    }

    private JPanel labeledField(String label, JComponent field) {
        JPanel wrap = new JPanel(new BorderLayout(0, 4));
        wrap.setBackground(Color.WHITE);
        wrap.setMaximumSize(new Dimension(400, field instanceof JScrollPane ? 105 : 58));
        wrap.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        lbl.setForeground(SLATE_700);
        wrap.add(lbl, BorderLayout.NORTH);
        wrap.add(field, BorderLayout.CENTER);
        return wrap;
    }

    private void startClock() {
        new Timer(1000, e -> clockLabel.setText(new SimpleDateFormat("hh:mm:ss a").format(new Date()))).start();
    }

    private void beep() {
        if (soundOn) Toolkit.getDefaultToolkit().beep();
    }

    @FunctionalInterface
    interface SimpleDocumentListener extends javax.swing.event.DocumentListener {
        void update(javax.swing.event.DocumentEvent e);
        @Override default void insertUpdate(javax.swing.event.DocumentEvent e) { update(e); }
        @Override default void removeUpdate(javax.swing.event.DocumentEvent e) { update(e); }
        @Override default void changedUpdate(javax.swing.event.DocumentEvent e) { update(e); }
    }

    private static Image createAppIcon() {
        BufferedImage img = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(SLATE_900);
        g.fillRoundRect(4, 4, 120, 120, 26, 26);
        g.setColor(AMBER_400);
        g.setStroke(new BasicStroke(6f));
        g.drawRoundRect(7, 7, 114, 114, 24, 24);
        g.setFont(new Font("SansSerif", Font.BOLD, 68));
        FontMetrics fm = g.getFontMetrics();
        String s = "P";
        g.drawString(s, (128 - fm.stringWidth(s)) / 2, 82);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        fm = g.getFontMetrics();
        String sub = "PASADA";
        g.drawString(sub, (128 - fm.stringWidth(sub)) / 2, 108);
        g.dispose();
        return img;
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {}
        SwingUtilities.invokeLater(() -> new PasadaApp().setVisible(true));
    }
}
