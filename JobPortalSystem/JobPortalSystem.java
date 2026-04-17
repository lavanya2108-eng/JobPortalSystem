import java.io.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// ─── Toast Notification System ───
class ToastNotification extends JWindow {
    private float opacity = 1.0f;
    private Timer fadeTimer;
    private String message;
    private Color bgColor;
    private Color fgColor;
    private String icon;

    enum Type { SUCCESS, ERROR, WARNING, INFO }

    ToastNotification(Window parent, String message, Type type) {
        super(parent);
        this.message = message;
        switch (type) {
            case SUCCESS: bgColor = new Color(34, 197, 94); icon = "✓"; break;
            case ERROR: bgColor = new Color(239, 68, 68); icon = "✗"; break;
            case WARNING: bgColor = new Color(245, 158, 11); icon = "⚠"; break;
            default: bgColor = new Color(37, 99, 235); icon = "ℹ"; break;
        }
        fgColor = Color.WHITE;
        setSize(340, 56);
        setAlwaysOnTop(true);

        JPanel content = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, opacity));
                g2.setColor(bgColor);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 16, 16));
                g2.setColor(fgColor);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 15));
                g2.drawString(icon + "  " + ToastNotification.this.message, 18, getHeight() / 2 + 5);
                g2.dispose();
            }
        };
        content.setOpaque(false);
        setContentPane(content);
        setBackground(new Color(0, 0, 0, 0));
    }

    void show(int x, int y) {
        setLocation(x, y + 20);
        setVisible(true);
        Timer slideTimer = new Timer(12, null);
        final int targetY = y;
        slideTimer.addActionListener(e -> {
            int curY = getLocation().y;
            if (curY <= targetY) { setLocation(getLocation().x, targetY); slideTimer.stop(); }
            else setLocation(getLocation().x, curY - 3);
        });
        slideTimer.start();
        Timer dismissDelay = new Timer(3000, e -> startFade());
        dismissDelay.setRepeats(false);
        dismissDelay.start();
    }

    void startFade() {
        fadeTimer = new Timer(30, e -> {
            opacity -= 0.06f;
            if (opacity <= 0) { opacity = 0; fadeTimer.stop(); dispose(); }
            repaint();
        });
        fadeTimer.start();
    }
}

// ─── Animated Background Panel ───
class AnimatedBackgroundPanel extends JPanel {
    float t = 0f;
    javax.swing.Timer timer;

    AnimatedBackgroundPanel() {
        timer = new javax.swing.Timer(16, e -> {
            t += 0.02f;
            if (t > 6283f) t -= 6283f; // prevent float overflow (~1000 * 2PI)
            if (isShowing()) repaint();
        });
        timer.start();
        setOpaque(false);
        setDoubleBuffered(true);

        // Stop timer when not visible to prevent EDT overload
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0) {
                if (isShowing()) { if (!timer.isRunning()) timer.start(); }
                else { timer.stop(); }
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        float shift = (float) (Math.sin(t) * 0.5 + 0.5);
        Color c1, c2;
        if (JobPortalSystem.darkMode) { c1 = new Color(10, 14, 30); c2 = new Color(25, 35, 65); }
        else { c1 = new Color(205, 225, 255); c2 = new Color(255, 255, 255); }

        GradientPaint gp = new GradientPaint((int)(getWidth() * shift), 0, c1, getWidth(), getHeight(), c2);
        g2.setPaint(gp);
        g2.fillRect(0, 0, getWidth(), getHeight());

        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, JobPortalSystem.darkMode ? 0.08f : 0.12f));
        Color bubbleColor = JobPortalSystem.darkMode ? new Color(120, 170, 255) : new Color(70, 140, 255);
        g2.setColor(bubbleColor);
        for (int i = 0; i < 12; i++) {
            double angle = t + (i * 0.6);
            int size = 50 + (i % 4) * 20;
            int x = (int)(getWidth() / 2 + Math.sin(angle) * (120 + i * 8));
            int y = (int)(getHeight() / 2 + Math.cos(angle * 0.8) * (90 + i * 6));
            g2.fillOval(x, y, size, size);
        }
        g2.dispose();
    }
}

// ─── Status Badge Cell Renderer ───
class StatusCellRenderer extends DefaultTableCellRenderer {
    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 6));
        panel.setOpaque(true);
        String text = value != null ? value.toString() : "";
        final Color[] pillBg = new Color[1];
        final Color[] pillFg = new Color[1];

        if (text.contains("Approved") || text.contains("Hired")) { pillBg[0] = new Color(220, 252, 231); pillFg[0] = new Color(22, 101, 52); }
        else if (text.contains("Pending")) { pillBg[0] = new Color(254, 243, 199); pillFg[0] = new Color(146, 64, 14); }
        else if (text.contains("Shortlisted") || text.contains("Reviewed")) { pillBg[0] = new Color(219, 234, 254); pillFg[0] = new Color(30, 64, 175); }
        else if (text.contains("Rejected")) { pillBg[0] = new Color(254, 226, 226); pillFg[0] = new Color(153, 27, 27); }
        else if (text.contains("Applied")) { pillBg[0] = new Color(237, 233, 254); pillFg[0] = new Color(91, 33, 182); }
        else { pillBg[0] = new Color(229, 231, 235); pillFg[0] = new Color(55, 65, 81); }

        if (JobPortalSystem.darkMode) {
            pillBg[0] = new Color(pillFg[0].getRed(), pillFg[0].getGreen(), pillFg[0].getBlue(), 40);
            pillFg[0] = new Color(Math.min(255, pillFg[0].getRed() + 100), Math.min(255, pillFg[0].getGreen() + 100), Math.min(255, pillFg[0].getBlue() + 100));
        }

        String cleanText = text.replace("✅ ", "").replace("⏳ ", "").replace("✗ ", "");
        JLabel pill = new JLabel(cleanText) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(pillBg[0]);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        pill.setFont(new Font("Segoe UI", Font.BOLD, 11));
        pill.setForeground(pillFg[0]);
        pill.setOpaque(false);
        pill.setHorizontalAlignment(SwingConstants.CENTER);
        pill.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));

        if (isSelected) panel.setBackground(JobPortalSystem.PRIMARY_LIGHT);
        else panel.setBackground(row % 2 == 0 ? JobPortalSystem.CARD_BG : (JobPortalSystem.darkMode ? new Color(37, 47, 61) : new Color(248, 250, 252)));
        panel.add(pill);
        return panel;
    }
}

// ─── Confirm Dialog ───
class ConfirmDialog extends JDialog {
    private boolean confirmed = false;

    ConfirmDialog(JFrame parent, String title, String message, Color accentColor) {
        super(parent, title, true);
        setSize(400, 220);
        setLocationRelativeTo(parent);
        setUndecorated(true);
        setBackground(new Color(0, 0, 0, 0));

        JPanel content = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0, 0, 0, 60));
                g2.fill(new RoundRectangle2D.Float(4, 6, getWidth() - 8, getHeight() - 8, 20, 20));
                g2.setColor(JobPortalSystem.CARD_BG);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 6, getHeight() - 8, 20, 20));
                g2.dispose();
            }
        };
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(28, 30, 20, 30));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titleLabel.setForeground(accentColor);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel msgLabel = new JLabel("<html><center>" + message + "</center></html>");
        msgLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        msgLabel.setForeground(JobPortalSystem.TEXT_SECONDARY);
        msgLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        buttons.setOpaque(false);

        JButton cancelBtn = JobPortalSystem.createStyledButton("Cancel",
            JobPortalSystem.darkMode ? new Color(55, 65, 81) : new Color(226, 232, 240), JobPortalSystem.TEXT_PRIMARY);
        cancelBtn.setPreferredSize(new Dimension(120, 40));
        cancelBtn.addActionListener(e -> dispose());

        JButton confirmBtn = JobPortalSystem.createStyledButton("Confirm", accentColor, Color.WHITE);
        confirmBtn.setPreferredSize(new Dimension(120, 40));
        confirmBtn.addActionListener(e -> { confirmed = true; dispose(); });

        buttons.add(cancelBtn);
        buttons.add(confirmBtn);

        content.add(titleLabel);
        content.add(Box.createVerticalStrut(12));
        content.add(msgLabel);
        content.add(Box.createVerticalStrut(24));
        content.add(buttons);
        setContentPane(content);
    }

    boolean isConfirmed() { return confirmed; }
}

// ─── Styled Input Dialog ───
class StyledInputDialog extends JDialog {
    private String result = null;
    private JTextField inputField;

    StyledInputDialog(JFrame parent, String title, String label, String initialValue, Color accentColor) {
        super(parent, title, true);
        setSize(420, 230);
        setLocationRelativeTo(parent);
        setUndecorated(true);
        setBackground(new Color(0, 0, 0, 0));

        JPanel content = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0, 0, 0, 60));
                g2.fill(new RoundRectangle2D.Float(4, 6, getWidth() - 8, getHeight() - 8, 20, 20));
                g2.setColor(JobPortalSystem.CARD_BG);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 6, getHeight() - 8, 20, 20));
                g2.dispose();
            }
        };
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(24, 30, 20, 30));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titleLabel.setForeground(accentColor);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel fieldLabel = new JLabel(label);
        fieldLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        fieldLabel.setForeground(JobPortalSystem.TEXT_PRIMARY);
        fieldLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        inputField = new JTextField(initialValue);
        inputField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        inputField.setForeground(JobPortalSystem.TEXT_PRIMARY);
        inputField.setBackground(JobPortalSystem.darkMode ? new Color(55, 65, 81) : Color.WHITE);
        inputField.setCaretColor(JobPortalSystem.TEXT_PRIMARY);
        inputField.setMaximumSize(new Dimension(340, 42));
        inputField.setAlignmentX(Component.CENTER_ALIGNMENT);
        inputField.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(JobPortalSystem.BORDER, 1, true),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        buttons.setOpaque(false);

        JButton cancelBtn = JobPortalSystem.createStyledButton("Cancel",
            JobPortalSystem.darkMode ? new Color(55, 65, 81) : new Color(226, 232, 240), JobPortalSystem.TEXT_PRIMARY);
        cancelBtn.setPreferredSize(new Dimension(110, 40));
        cancelBtn.addActionListener(e -> dispose());

        JButton okBtn = JobPortalSystem.createStyledButton("Save", accentColor, Color.WHITE);
        okBtn.setPreferredSize(new Dimension(110, 40));
        okBtn.addActionListener(e -> { result = inputField.getText(); dispose(); });

        buttons.add(cancelBtn);
        buttons.add(okBtn);

        content.add(titleLabel);
        content.add(Box.createVerticalStrut(10));
        content.add(fieldLabel);
        content.add(Box.createVerticalStrut(6));
        content.add(inputField);
        content.add(Box.createVerticalStrut(18));
        content.add(buttons);
        setContentPane(content);
    }

    String getResult() { return result; }
}

// ─── Application Status Timeline Panel ───
class StatusTimelinePanel extends JPanel {
    private String currentStatus;
    private static final String[] STEPS = {"Applied", "Reviewed", "Shortlisted", "Hired"};
    private static final Color ACTIVE_COLOR = new Color(37, 99, 235);
    private static final Color DONE_COLOR = new Color(34, 197, 94);
    private static final Color INACTIVE_COLOR = new Color(200, 200, 200);

    StatusTimelinePanel(String status) {
        this.currentStatus = status;
        setOpaque(false);
        setPreferredSize(new Dimension(400, 70));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int currentIdx = -1;
        for (int i = 0; i < STEPS.length; i++) {
            if (currentStatus != null && currentStatus.contains(STEPS[i])) currentIdx = i;
        }
        if (currentStatus != null && currentStatus.contains("Rejected")) currentIdx = 1;

        int padding = 30;
        int totalW = getWidth() - padding * 2;
        int stepW = totalW / (STEPS.length - 1);
        int y = 22;

        for (int i = 0; i < STEPS.length - 1; i++) {
            int x1 = padding + i * stepW;
            int x2 = padding + (i + 1) * stepW;
            g2.setColor(i < currentIdx ? DONE_COLOR : INACTIVE_COLOR);
            g2.setStroke(new BasicStroke(3));
            g2.drawLine(x1, y, x2, y);
        }

        for (int i = 0; i < STEPS.length; i++) {
            int x = padding + i * stepW;
            Color c;
            if (i < currentIdx) c = DONE_COLOR;
            else if (i == currentIdx) c = ACTIVE_COLOR;
            else c = INACTIVE_COLOR;
            g2.setColor(c);
            g2.fillOval(x - 10, y - 10, 20, 20);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
            String num = String.valueOf(i + 1);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(num, x - fm.stringWidth(num) / 2, y + 4);
            g2.setColor(i <= currentIdx ? JobPortalSystem.TEXT_PRIMARY : JobPortalSystem.TEXT_SECONDARY);
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            String label = STEPS[i];
            fm = g2.getFontMetrics();
            g2.drawString(label, x - fm.stringWidth(label) / 2, y + 28);
        }
        g2.dispose();
    }
}

public class JobPortalSystem extends JFrame {
    // ─── Theme System ───
    static boolean darkMode = false;

    static Color PRIMARY = new Color(37, 99, 235);
    static Color PRIMARY_DARK = new Color(29, 78, 216);
    static Color PRIMARY_LIGHT = new Color(219, 234, 254);
    static Color ACCENT = new Color(16, 185, 129);
    static Color DANGER = new Color(239, 68, 68);
    static Color WARNING = new Color(245, 158, 11);
    static Color SUCCESS = new Color(34, 197, 94);

    static Color BG, CARD_BG, TEXT_PRIMARY, TEXT_SECONDARY, BORDER;

    static void applyTheme() {
        if (darkMode) {
            BG = new Color(17, 24, 39);
            CARD_BG = new Color(31, 41, 55);
            TEXT_PRIMARY = new Color(243, 244, 246);
            TEXT_SECONDARY = new Color(156, 163, 175);
            BORDER = new Color(55, 65, 81);
            PRIMARY_LIGHT = new Color(30, 58, 138);
        } else {
            BG = new Color(248, 250, 252);
            CARD_BG = Color.WHITE;
            TEXT_PRIMARY = new Color(15, 23, 42);
            TEXT_SECONDARY = new Color(100, 116, 139);
            BORDER = new Color(226, 232, 240);
            PRIMARY_LIGHT = new Color(219, 234, 254);
        }
    }

    static { applyTheme(); }

    static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 36);
    static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.PLAIN, 16);
    static final Font FONT_HEADING = new Font("Segoe UI", Font.BOLD, 22);
    static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 14);
    static final Font FONT_BODY_BOLD = new Font("Segoe UI", Font.BOLD, 14);
    static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 12);
    static final Font FONT_BUTTON = new Font("Segoe UI", Font.BOLD, 15);

    CardLayout mainLayout;
    JPanel mainPanel;

    List<Map<String, String>> jobSeekers = new ArrayList<>();
    List<Map<String, String>> employers = new ArrayList<>();
    List<Map<String, String>> jobs = new ArrayList<>();
    List<Map<String, String>> applications = new ArrayList<>();
    List<Map<String, String>> notifications = new ArrayList<>();
    List<Map<String, String>> chatMessages = new ArrayList<>();
    String currentUser = null;
    String currentRole = null;
    int unreadCount = 0;

    // ─── Persistent Storage ───
    static class DataStore implements Serializable {
        private static final long serialVersionUID = 3L;
        List<Map<String, String>> jobSeekers;
        List<Map<String, String>> employers;
        List<Map<String, String>> jobs;
        List<Map<String, String>> applications;
        List<Map<String, String>> chatMessages;
        DataStore(List<Map<String, String>> js, List<Map<String, String>> em, List<Map<String, String>> j, List<Map<String, String>> a, List<Map<String, String>> ch) {
            this.jobSeekers = js; this.employers = em; this.jobs = j; this.applications = a; this.chatMessages = ch;
        }
    }

    final String DATA_FILE = "jobportal_data.ser";

    void saveData() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(DATA_FILE))) {
            oos.writeObject(new DataStore(jobSeekers, employers, jobs, applications, chatMessages));
        } catch (Exception e) { e.printStackTrace(); }
    }

    void loadData() {
        File f = new File(DATA_FILE);
        if (!f.exists()) { jobSeekers = new ArrayList<>(); employers = new ArrayList<>(); jobs = new ArrayList<>(); applications = new ArrayList<>(); chatMessages = new ArrayList<>(); return; }
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(f))) {
            DataStore store = (DataStore) ois.readObject();
            jobSeekers = store.jobSeekers != null ? store.jobSeekers : new ArrayList<>();
            employers = store.employers != null ? store.employers : new ArrayList<>();
            jobs = store.jobs != null ? store.jobs : new ArrayList<>();
            applications = store.applications != null ? store.applications : new ArrayList<>();
            chatMessages = store.chatMessages != null ? store.chatMessages : new ArrayList<>();
        } catch (Exception e) { jobSeekers = new ArrayList<>(); employers = new ArrayList<>(); jobs = new ArrayList<>(); applications = new ArrayList<>(); chatMessages = new ArrayList<>(); }
    }

    public JobPortalSystem() {
        setTitle("Job Portal System");
        setSize(1100, 750);
        setMinimumSize(new Dimension(900, 650));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        loadData();
        ((JPanel) getContentPane()).setOpaque(false);
        if (jobSeekers.isEmpty() && employers.isEmpty()) { seedData(); saveData(); }

        mainLayout = new CardLayout();
        mainPanel = new JPanel(mainLayout);
        mainPanel.setOpaque(false);

        mainPanel.add(createWelcomePanel(), "welcome");
        mainPanel.add(createRoleSelectPanel(), "roleSelect");
        mainPanel.add(createLoginPanel("seeker"), "loginSeeker");
        mainPanel.add(createLoginPanel("employer"), "loginEmployer");
        mainPanel.add(createLoginPanel("admin"), "loginAdmin");
        mainPanel.add(createRegisterPanel("seeker"), "registerSeeker");
        mainPanel.add(createRegisterPanel("employer"), "registerEmployer");
        mainPanel.add(createManageJobsPanel(), "manageJobs");

        add(mainPanel);
        mainLayout.show(mainPanel, "welcome");

        // ─── Keyboard Shortcuts ───
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(e -> {
            if (e.getID() != KeyEvent.KEY_PRESSED) return false;
            if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                Window[] windows = Window.getWindows();
                for (Window w : windows) {
                    if (w instanceof JDialog && w.isVisible()) { w.dispose(); return true; }
                }
            }
            if (e.isControlDown()) {
                if (e.getKeyCode() == KeyEvent.VK_F && currentUser != null) {
                    showMsg("Use the search bar above tables to filter");
                    return true;
                }
                if (e.getKeyCode() == KeyEvent.VK_N && "employer".equals(currentRole)) {
                    showMsg("Navigate to Post Job tab");
                    return true;
                }
                if (e.getKeyCode() == KeyEvent.VK_SLASH) {
                    showShortcutsHelp();
                    return true;
                }
            }
            return false;
        });
    }

    void showShortcutsHelp() {
        JDialog dialog = new JDialog(this, "Keyboard Shortcuts", true);
        dialog.setSize(380, 300);
        dialog.setLocationRelativeTo(this);
        dialog.getContentPane().setBackground(CARD_BG);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(CARD_BG);
        content.setBorder(BorderFactory.createEmptyBorder(25, 30, 25, 30));

        JLabel title = new JLabel("⌨ Keyboard Shortcuts");
        title.setFont(FONT_HEADING);
        title.setForeground(PRIMARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(title);
        content.add(Box.createVerticalStrut(16));

        String[][] shortcuts = {
            {"Ctrl + /", "Show this help"},
            {"Ctrl + F", "Focus search bar"},
            {"Ctrl + N", "New job (employer)"},
            {"Escape", "Close dialogs/panels"}
        };
        for (String[] s : shortcuts) {
            JPanel row = new JPanel(new BorderLayout());
            row.setOpaque(false);
            row.setMaximumSize(new Dimension(320, 30));
            JLabel key = new JLabel(s[0]);
            key.setFont(new Font("Consolas", Font.BOLD, 13));
            key.setForeground(PRIMARY);
            JLabel desc = new JLabel(s[1]);
            desc.setFont(FONT_BODY);
            desc.setForeground(TEXT_PRIMARY);
            row.add(key, BorderLayout.WEST);
            row.add(desc, BorderLayout.EAST);
            content.add(row);
            content.add(Box.createVerticalStrut(8));
        }

        JButton closeBtn = createStyledButton("Close", PRIMARY, Color.WHITE);
        closeBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        closeBtn.setMaximumSize(new Dimension(120, 40));
        closeBtn.addActionListener(e -> dialog.dispose());
        content.add(Box.createVerticalStrut(12));
        content.add(closeBtn);

        dialog.add(content);
        dialog.setVisible(true);
    }

    void seedData() {
        Map<String, String> s1 = new HashMap<>();
        s1.put("username", "john"); s1.put("password", "1234"); s1.put("name", "John Doe");
        s1.put("email", "john@email.com"); s1.put("phone", "9876543210");
        s1.put("skills", "Java, Python, SQL"); s1.put("resume", "Resume uploaded");
        jobSeekers.add(s1);

        Map<String, String> e1 = new HashMap<>();
        e1.put("username", "techcorp"); e1.put("password", "1234"); e1.put("name", "TechCorp Inc.");
        e1.put("email", "hr@techcorp.com"); e1.put("industry", "Information Technology");
        employers.add(e1);

        Map<String, String> j1 = new HashMap<>();
        j1.put("id", "1"); j1.put("title", "Software Engineer"); j1.put("company", "TechCorp Inc.");
        j1.put("location", "Bangalore"); j1.put("type", "Full-Time"); j1.put("salary", "₹12,00,000");
        j1.put("description", "Looking for a skilled Java developer with 2+ years experience in Spring Boot, microservices, and REST APIs.");
        j1.put("employer", "techcorp"); j1.put("approved", "true");
        jobs.add(j1);

        Map<String, String> j2 = new HashMap<>();
        j2.put("id", "2"); j2.put("title", "Data Analyst"); j2.put("company", "TechCorp Inc.");
        j2.put("location", "Mumbai"); j2.put("type", "Full-Time"); j2.put("salary", "₹8,00,000");
        j2.put("description", "Analyze datasets and create reports using Python and SQL. Experience with Tableau preferred.");
        j2.put("employer", "techcorp"); j2.put("approved", "false");
        jobs.add(j2);
    }

    void showMsg(String msg) {
        ToastNotification.Type type = ToastNotification.Type.INFO;
        if (msg.contains("✓") || msg.toLowerCase().contains("success")) type = ToastNotification.Type.SUCCESS;
        else if (msg.toLowerCase().contains("error") || msg.toLowerCase().contains("invalid")) type = ToastNotification.Type.ERROR;
        else if (msg.toLowerCase().contains("warning") || msg.toLowerCase().contains("already")) type = ToastNotification.Type.WARNING;
        ToastNotification toast = new ToastNotification(this, msg.replace("✓ ", ""), type);
        int x = getLocationOnScreen().x + getWidth() - 360;
        int y = getLocationOnScreen().y + getHeight() - 80;
        toast.show(x, y);
    }

    boolean showConfirm(String title, String message) {
        ConfirmDialog dialog = new ConfirmDialog(this, title, message, DANGER);
        dialog.setVisible(true);
        return dialog.isConfirmed();
    }

    void addNotification(String msg) {
        Map<String, String> n = new HashMap<>();
        n.put("message", msg);
        n.put("user", currentUser != null ? currentUser : "system");
        n.put("read", "false");
        notifications.add(n);
        unreadCount++;
    }

    // ─── Animated Transition ───
    void animatedShow(String target) {
        if ("roleSelect".equals(target) && currentUser != null) {
            return;
        }
        mainLayout.show(mainPanel, target);
        mainPanel.revalidate();
        mainPanel.repaint();

        JPanel glass = new JPanel() {
            @Override public boolean contains(int x, int y) { return false; }
        };
        glass.setOpaque(false);
        setGlassPane(glass);
        glass.setFocusable(false);
        glass.setVisible(true);

        Timer fadeOut = new Timer(12, null);
        final float[] alpha = {0f};
        fadeOut.addActionListener(e -> {
            alpha[0] += 0.08f;
            if (alpha[0] >= 1f) {
                alpha[0] = 1f; fadeOut.stop();
                mainLayout.show(mainPanel, target);
                Timer fadeIn = new Timer(12, null);
                fadeIn.addActionListener(e2 -> {
                    alpha[0] -= 0.08f;
                    if (alpha[0] <= 0f) { 
                        alpha[0] = 0f; 
                        fadeIn.stop(); 
                        glass.setVisible(false);
                        setGlassPane(new JPanel()); // remove blocking glass pane
                    }
                    glass.setBackground(new Color(BG.getRed(), BG.getGreen(), BG.getBlue(), Math.max(0, Math.min(255, (int)(alpha[0] * 255)))));
                    glass.repaint();
                });
                fadeIn.start();
            }
            glass.setBackground(new Color(BG.getRed(), BG.getGreen(), BG.getBlue(), Math.max(0, Math.min(255, (int)(alpha[0] * 255)))));
            glass.repaint();
        });
        fadeOut.start();
    }

    void rebuildUI() {
        applyTheme();
        mainPanel.removeAll();
        mainPanel.setOpaque(false);
        mainPanel.add(createWelcomePanel(), "welcome");
        mainPanel.add(createRoleSelectPanel(), "roleSelect");
        mainPanel.add(createLoginPanel("seeker"), "loginSeeker");
        mainPanel.add(createLoginPanel("employer"), "loginEmployer");
        mainPanel.add(createLoginPanel("admin"), "loginAdmin");
        mainPanel.add(createRegisterPanel("seeker"), "registerSeeker");
        mainPanel.add(createRegisterPanel("employer"), "registerEmployer");
        mainPanel.add(createManageJobsPanel(), "manageJobs");
        mainLayout.show(mainPanel, "roleSelect");
        mainPanel.revalidate();
        mainPanel.repaint();
    }

    JPanel createManageJobsPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG);

        JLabel title = new JLabel("Manage Jobs");
        title.setFont(FONT_HEADING);
        title.setForeground(TEXT_PRIMARY);
        title.setBorder(BorderFactory.createEmptyBorder(20, 20, 10, 20));

        JTextArea info = new JTextArea("This is the Manage Jobs panel.\n\nYou can later add job editing, deleting, and viewing features here.");
        info.setFont(FONT_BODY);
        info.setForeground(TEXT_PRIMARY);
        info.setBackground(CARD_BG);
        info.setEditable(false);
        info.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // --- Bottom action buttons panel (example) ---
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 10));
        buttonPanel.setOpaque(false);

        JButton viewBtn = createStyledButton("View Details", PRIMARY, Color.WHITE);
        viewBtn.setPreferredSize(new Dimension(140, 48));
        viewBtn.setMinimumSize(new Dimension(140, 48));
        viewBtn.setMaximumSize(new Dimension(160, 48));
        buttonPanel.add(viewBtn);

        buttonPanel.add(Box.createHorizontalStrut(12));

        JButton applyBtn = createStyledButton("Apply", ACCENT, Color.WHITE);
        applyBtn.setPreferredSize(new Dimension(140, 48));
        applyBtn.setMinimumSize(new Dimension(140, 48));
        applyBtn.setMaximumSize(new Dimension(160, 48));
        buttonPanel.add(applyBtn);

        buttonPanel.add(Box.createHorizontalStrut(12));

        // CSV button
        JButton csvBtn = createStyledButton("CSV", new Color(139, 92, 246), Color.WHITE);
        csvBtn.setPreferredSize(new Dimension(140, 48));
        csvBtn.setMinimumSize(new Dimension(140, 48));
        csvBtn.setMaximumSize(new Dimension(160, 48));
        buttonPanel.add(csvBtn);

        panel.add(title, BorderLayout.NORTH);
        panel.add(info, BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);

        return panel;
    }

    // ─── Styled Components ───

    static JButton createStyledButton(String text, Color bg, Color fg) {
        JButton btn = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isPressed()) g2.setColor(bg.darker());
                else if (getModel().isRollover()) g2.setColor(new Color(Math.min(255, bg.getRed() + 20), Math.min(255, bg.getGreen() + 20), Math.min(255, bg.getBlue() + 20)));
                else g2.setColor(bg);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 16, 16));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(FONT_BUTTON);
        btn.setForeground(fg);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(200, 48));
        return btn;
    }

    JTextField createStyledField(String placeholder) { return createStyledField(placeholder, PRIMARY); }

    JTextField createStyledField(String placeholder, Color accentColor) {
        JTextField field = new JTextField() {
            Color borderColor = BORDER;
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty() && !hasFocus()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setColor(TEXT_SECONDARY);
                    g2.setFont(FONT_BODY);
                    g2.drawString(placeholder, getInsets().left + 4, getHeight() / 2 + 5);
                    g2.dispose();
                }
            }
            @Override protected void paintBorder(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(hasFocus() ? 2f : 1f));
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 10, 10));
                if (hasFocus()) {
                    g2.setColor(accentColor);
                    g2.setStroke(new BasicStroke(2.5f));
                    g2.drawLine(4, getHeight() - 1, getWidth() - 5, getHeight() - 1);
                }
                g2.dispose();
            }
        };
        field.setFont(FONT_BODY);
        field.setForeground(TEXT_PRIMARY);
        field.setBackground(darkMode ? new Color(55, 65, 81) : Color.WHITE);
        field.setCaretColor(TEXT_PRIMARY);
        field.setPreferredSize(new Dimension(300, 42));
        field.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        field.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) { field.repaint(); }
            public void focusLost(FocusEvent e) { field.repaint(); }
        });
        return field;
    }

    JPasswordField createStyledPasswordField(String placeholder) { return createStyledPasswordField(placeholder, PRIMARY); }

    JPasswordField createStyledPasswordField(String placeholder, Color accentColor) {
        JPasswordField field = new JPasswordField() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getPassword().length == 0 && !hasFocus()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setColor(TEXT_SECONDARY);
                    g2.setFont(FONT_BODY);
                    g2.drawString(placeholder, getInsets().left + 4, getHeight() / 2 + 5);
                    g2.dispose();
                }
            }
            @Override protected void paintBorder(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BORDER);
                g2.setStroke(new BasicStroke(hasFocus() ? 2f : 1f));
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 10, 10));
                if (hasFocus()) {
                    g2.setColor(accentColor);
                    g2.setStroke(new BasicStroke(2.5f));
                    g2.drawLine(4, getHeight() - 1, getWidth() - 5, getHeight() - 1);
                }
                g2.dispose();
            }
        };
        field.setFont(FONT_BODY);
        field.setForeground(TEXT_PRIMARY);
        field.setBackground(darkMode ? new Color(55, 65, 81) : Color.WHITE);
        field.setCaretColor(TEXT_PRIMARY);
        field.setPreferredSize(new Dimension(300, 42));
        field.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        field.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) { field.repaint(); }
            public void focusLost(FocusEvent e) { field.repaint(); }
        });
        return field;
    }

    JPanel createPasswordFieldWithToggle(String placeholder, Color accentColor) {
        JPanel container = new JPanel(new BorderLayout());
        container.setOpaque(false);
        JPasswordField passField = createStyledPasswordField(placeholder, accentColor);
        final float[] btnOpacity = {1.0f};
        JButton eyeBtn = new JButton("Show") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, btnOpacity[0]))));
                g2.setColor(getModel().isRollover() ? (darkMode ? new Color(75, 85, 99) : new Color(226, 232, 240)) : new Color(0, 0, 0, 0));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 10, 10));
                g2.dispose();
                Graphics2D g3 = (Graphics2D) g.create();
                g3.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, btnOpacity[0]))));
                g3.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g3.setFont(getFont());
                g3.setColor(getForeground());
                FontMetrics fm = g3.getFontMetrics();
                String text = getText();
                int x = (getWidth() - fm.stringWidth(text)) / 2;
                int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g3.drawString(text, x, y);
                g3.dispose();
            }
        };
        eyeBtn.setFont(new Font("Segoe UI", Font.BOLD, 11));
        eyeBtn.setForeground(accentColor);
        eyeBtn.setContentAreaFilled(false); eyeBtn.setBorderPainted(false); eyeBtn.setFocusPainted(false);
        eyeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        eyeBtn.setPreferredSize(new Dimension(52, 42));
        final boolean[] visible = {false};
        final boolean[] animating = {false};
        final char defaultEcho = passField.getEchoChar();
        eyeBtn.addActionListener(e -> {
            if (animating[0]) return;
            animating[0] = true;
            // Fade out
            Timer fadeOut = new Timer(16, null);
            fadeOut.addActionListener(ev -> {
                btnOpacity[0] -= 0.12f;
                eyeBtn.repaint();
                if (btnOpacity[0] <= 0f) {
                    btnOpacity[0] = 0f;
                    fadeOut.stop();
                    // Switch state at the midpoint
                    visible[0] = !visible[0];
                    passField.setEchoChar(visible[0] ? (char) 0 : defaultEcho);
                    eyeBtn.setText(visible[0] ? "Hide" : "Show");
                    // Fade in
                    Timer fadeIn = new Timer(16, null);
                    fadeIn.addActionListener(ev2 -> {
                        btnOpacity[0] += 0.12f;
                        eyeBtn.repaint();
                        if (btnOpacity[0] >= 1f) {
                            btnOpacity[0] = 1f;
                            fadeIn.stop();
                            animating[0] = false;
                        }
                    });
                    fadeIn.start();
                }
            });
            fadeOut.start();
        });
        container.add(passField, BorderLayout.CENTER);
        container.add(eyeBtn, BorderLayout.EAST);
        container.setPreferredSize(new Dimension(300, 42));
        container.setMaximumSize(new Dimension(320, 42));
        container.putClientProperty("passwordField", passField);
        return container;
    }

    JPanel createCard() {
        JPanel card = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0, 0, 0, darkMode ? 40 : 15));
                g2.fill(new RoundRectangle2D.Float(2, 4, getWidth() - 4, getHeight() - 4, 20, 20));
                g2.setColor(CARD_BG);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 4, getHeight() - 6, 20, 20));
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBackground(new Color(0, 0, 0, 0));
        card.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));
        return card;
    }

    // ─── Avatar Initials ───
    JPanel createAvatarInitials(String name, Color color, int size) {
        String initials = "";
        if (name != null && !name.isEmpty()) {
            String[] parts = name.trim().split("\\s+");
            initials += parts[0].charAt(0);
            if (parts.length > 1) initials += parts[parts.length - 1].charAt(0);
            initials = initials.toUpperCase();
        }
        final String fin = initials;
        JPanel avatar = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, size / 3));
                FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(fin)) / 2;
                int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(fin, x, y);
                g2.dispose();
            }
        };
        avatar.setOpaque(false);
        avatar.setPreferredSize(new Dimension(size, size));
        avatar.setMinimumSize(new Dimension(size, size));
        avatar.setMaximumSize(new Dimension(size, size));
        return avatar;
    }

    // ─── Welcome Screen ───
    JPanel createWelcomePanel() {
        JPanel panel = new JPanel(new GridBagLayout()) {
            float animProgress = 0f;
            Timer anim;
            {
                setOpaque(false);
                anim = new Timer(16, e -> { animProgress += 0.015f; if (isShowing()) repaint(); });
                anim.start();
                addHierarchyListener(ev -> {
                    if ((ev.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0) {
                        if (isShowing()) { if (!anim.isRunning()) anim.start(); }
                        else { anim.stop(); }
                    }
                });
            }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                GradientPaint gp = new GradientPaint(0, 0, new Color(37, 99, 235), getWidth(), getHeight(), new Color(99, 102, 241));
                g2.setPaint(gp); g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.06f));
                g2.setColor(Color.WHITE);
                double offset = Math.sin(animProgress) * 30;
                double offset2 = Math.cos(animProgress * 0.7) * 20;
                g2.fillOval((int)(-80 + offset), (int)(-80 + offset2), 340, 340);
                g2.fillOval((int)(getWidth() - 220 - offset2), (int)(getHeight() - 270 + offset), 400, 400);
                g2.fillOval((int)(getWidth() / 2 - 120 + offset2), (int)(-60 - offset), 240, 240);
                g2.dispose();
            }
        };

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        JLabel icon = new JLabel("💼");
        icon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 72));
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("Job Portal System");
        title.setFont(new Font("Segoe UI", Font.BOLD, 48));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel divider = new JLabel("━━━━━━━━━━━━━━");
        divider.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        divider.setForeground(new Color(255, 255, 255, 80));
        divider.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel designedBy = new JLabel("Designed & Developed by");
        designedBy.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        designedBy.setForeground(new Color(255, 255, 255, 180));
        designedBy.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel name = new JLabel("Lavanya Arora");
        name.setFont(new Font("Segoe UI", Font.BOLD, 34));
        name.setForeground(Color.WHITE);
        name.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel tagline = new JLabel("Connecting Talent with Opportunity");
        tagline.setFont(new Font("Segoe UI", Font.ITALIC, 16));
        tagline.setForeground(new Color(255, 255, 255, 150));
        tagline.setAlignmentX(Component.CENTER_ALIGNMENT);

        // ─── Glowing Loader with Auto-Transition ───
        JPanel loaderPanel = new JPanel() {
            float angle = 0f;
            float glowPulse = 0f;
            float progress = 0f;
            boolean loaded = false;
            Timer spinTimer;
            {
                setOpaque(false);
                setPreferredSize(new Dimension(120, 120));
                setMaximumSize(new Dimension(120, 120));
                setAlignmentX(Component.CENTER_ALIGNMENT);
                spinTimer = new Timer(16, e -> {
                    angle += 3.5f;
                    if (angle >= 360) angle -= 360;
                    glowPulse += 0.05f;
                    progress += 0.006f;
                    if (progress >= 1f && !loaded) {
                        loaded = true;
                        spinTimer.stop();

                        // Only redirect if user is NOT logged in
                        if (currentUser == null) {
                            Timer fadeTimer = new Timer(20, null);
                            final float[] fadeAlpha = {1f};
                            fadeTimer.addActionListener(ev -> {
                                fadeAlpha[0] -= 0.05f;
                                if (fadeAlpha[0] <= 0) { fadeTimer.stop(); animatedShow("roleSelect"); }
                                repaint();
                            });
                            fadeTimer.start();
                        }
                    }
                    repaint();
                });
                spinTimer.start();
            }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int cx = getWidth() / 2;
                int cy = getHeight() / 2;
                int radius = 40;

                // Outer glow rings (pulsing)
                float glowAlpha = (float)(Math.sin(glowPulse) * 0.15 + 0.2);
                for (int r = 3; r >= 1; r--) {
                    g2.setColor(new Color(1f, 1f, 1f, glowAlpha * (0.3f / r)));
                    int glowR = radius + r * 12;
                    g2.fillOval(cx - glowR, cy - glowR, glowR * 2, glowR * 2);
                }

                // Background ring
                g2.setColor(new Color(255, 255, 255, 30));
                g2.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawOval(cx - radius, cy - radius, radius * 2, radius * 2);

                // Progress arc (fills as loading progresses)
                g2.setColor(new Color(255, 255, 255, 50));
                g2.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int progressAngle = (int)(progress * 360);
                g2.drawArc(cx - radius, cy - radius, radius * 2, radius * 2, 90, -progressAngle);

                // Spinning arc with gradient feel
                g2.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                for (int i = 0; i < 3; i++) {
                    float arcAngle = angle + i * 120;
                    float alpha = 0.9f - i * 0.25f;
                    g2.setColor(new Color(1f, 1f, 1f, Math.max(0.1f, alpha)));
                    g2.drawArc(cx - radius, cy - radius, radius * 2, radius * 2, (int) arcAngle, 35 - i * 8);
                }

                // Orbiting dots
                for (int i = 0; i < 4; i++) {
                    double dotAngle = Math.toRadians(angle * 1.2 + i * 90);
                    int dotR = radius + 8;
                    int dx = (int)(cx + Math.cos(dotAngle) * dotR);
                    int dy = (int)(cy - Math.sin(dotAngle) * dotR);
                    float dotAlpha = (float)(Math.sin(glowPulse + i) * 0.3 + 0.5);
                    g2.setColor(new Color(1f, 1f, 1f, dotAlpha));
                    g2.fillOval(dx - 3, dy - 3, 6, 6);
                    // Dot glow
                    g2.setColor(new Color(1f, 1f, 1f, dotAlpha * 0.3f));
                    g2.fillOval(dx - 6, dy - 6, 12, 12);
                }

                // Center percentage text
                g2.setFont(new Font("Segoe UI", Font.BOLD, 16));
                g2.setColor(new Color(255, 255, 255, 220));
                String pctText = ((int)(Math.min(progress, 1f) * 100)) + "%";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(pctText, cx - fm.stringWidth(pctText) / 2, cy + 6);

                g2.dispose();
            }
        };

        JLabel loadingText = new JLabel("Loading system...");
        loadingText.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        loadingText.setForeground(new Color(255, 255, 255, 140));
        loadingText.setAlignmentX(Component.CENTER_ALIGNMENT);

        content.add(icon); content.add(Box.createVerticalStrut(8));
        content.add(title); content.add(Box.createVerticalStrut(8));
        content.add(divider); content.add(Box.createVerticalStrut(12));
        content.add(designedBy); content.add(Box.createVerticalStrut(4));
        content.add(name); content.add(Box.createVerticalStrut(8));
        content.add(tagline); content.add(Box.createVerticalStrut(30));
        content.add(loaderPanel);
        content.add(Box.createVerticalStrut(10));
        content.add(loadingText);

        panel.add(content);
        return panel;
    }

    // ─── Role Select Panel ───
    JPanel createRoleSelectPanel() {
        AnimatedBackgroundPanel panel = new AnimatedBackgroundPanel();
        panel.setLayout(new GridBagLayout());

        JPanel card = createCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setPreferredSize(new Dimension(460, 440));

        JLabel heading = new JLabel("Select Your Role");
        heading.setFont(FONT_HEADING);
        heading.setForeground(TEXT_PRIMARY);
        heading.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel sub = new JLabel("Choose how you'd like to continue");
        sub.setFont(FONT_BODY);
        sub.setForeground(TEXT_SECONDARY);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton seekerBtn = createStyledButton("🔍  Job Seeker", PRIMARY, Color.WHITE);
        seekerBtn.setMaximumSize(new Dimension(320, 52));
        seekerBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        seekerBtn.addActionListener(e -> animatedShow("loginSeeker"));

        JButton empBtn = createStyledButton("🏢  Employer", ACCENT, Color.WHITE);
        empBtn.setMaximumSize(new Dimension(320, 52));
        empBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        empBtn.addActionListener(e -> animatedShow("loginEmployer"));

        JButton adminBtn = createStyledButton("🛡  Admin", new Color(139, 92, 246), Color.WHITE);
        adminBtn.setMaximumSize(new Dimension(320, 52));
        adminBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        adminBtn.addActionListener(e -> animatedShow("loginAdmin"));

        JButton themeToggle = createThemeToggle();
        themeToggle.setAlignmentX(Component.CENTER_ALIGNMENT);

        card.add(heading); card.add(Box.createVerticalStrut(6)); card.add(sub);
        card.add(Box.createVerticalStrut(30)); card.add(seekerBtn);
        card.add(Box.createVerticalStrut(12)); card.add(empBtn);
        card.add(Box.createVerticalStrut(12)); card.add(adminBtn);
        card.add(Box.createVerticalStrut(20)); card.add(themeToggle);

        panel.add(card);
        return panel;
    }

    JButton createThemeToggle() {
        JButton toggle = new JButton(darkMode ? "☀️ Light" : "🌙 Dark") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isRollover()) g2.setColor(darkMode ? new Color(75, 85, 99) : new Color(241, 245, 249));
                else g2.setColor(darkMode ? new Color(55, 65, 81) : new Color(226, 232, 240));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 24, 24));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        toggle.setFont(FONT_SMALL); toggle.setForeground(TEXT_PRIMARY);
        toggle.setContentAreaFilled(false); toggle.setBorderPainted(false); toggle.setFocusPainted(false);
        toggle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        toggle.setPreferredSize(new Dimension(100, 36));
        toggle.addActionListener(e -> { darkMode = !darkMode; rebuildUI(); });
        return toggle;
    }

    // ─── Login Panel ───
    JPanel createLoginPanel(String role) {
        AnimatedBackgroundPanel panel = new AnimatedBackgroundPanel();
        panel.setLayout(new GridBagLayout());

        JPanel card = createCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setPreferredSize(new Dimension(420, 460));

        String roleLabel = role.equals("seeker") ? "Job Seeker" : role.equals("employer") ? "Employer" : "Admin";
        Color roleColor = role.equals("seeker") ? PRIMARY : role.equals("employer") ? ACCENT : new Color(139, 92, 246);
        String emoji = role.equals("seeker") ? "🔍" : role.equals("employer") ? "🏢" : "🛡";

        JLabel emojiLabel = new JLabel(emoji);
        emojiLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 40));
        emojiLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel heading = new JLabel(roleLabel + " Login");
        heading.setFont(FONT_HEADING); heading.setForeground(roleColor); heading.setAlignmentX(Component.CENTER_ALIGNMENT);

        JTextField userField = createStyledField("Username", roleColor);
        userField.setMaximumSize(new Dimension(320, 42)); userField.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel passContainer = createPasswordFieldWithToggle("Password", roleColor);
        passContainer.setMaximumSize(new Dimension(320, 42)); passContainer.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel errorLabel = new JLabel(" ");
        errorLabel.setFont(FONT_SMALL); errorLabel.setForeground(DANGER); errorLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton loginBtn = createStyledButton("Login", roleColor, Color.WHITE);
        loginBtn.setMaximumSize(new Dimension(320, 48)); loginBtn.setAlignmentX(Component.CENTER_ALIGNMENT);

        loginBtn.addActionListener(e -> {
            String user = userField.getText().trim();
            JPasswordField pf = (JPasswordField) passContainer.getClientProperty("passwordField");
            String pass = new String(pf.getPassword());
            if (role.equals("admin")) {
                if (user.equals("admin") && pass.equals("admin")) { currentUser = "admin"; currentRole = "admin"; showAdminDashboard(); }
                else { errorLabel.setText("Invalid admin credentials"); shakeComponent(card); }
            } else if (role.equals("seeker")) {
                for (Map<String, String> s : jobSeekers) {
                    if (s.get("username").equals(user) && s.get("password").equals(pass)) {
                        currentUser = user; currentRole = "seeker"; showSeekerDashboard(); return;
                    }
                }
                errorLabel.setText("Invalid credentials"); shakeComponent(card);
            } else {
                for (Map<String, String> emp : employers) {
                    if (emp.get("username").equals(user) && emp.get("password").equals(pass)) {
                        currentUser = user; currentRole = "employer"; showEmployerDashboard(); return;
                    }
                }
                errorLabel.setText("Invalid credentials"); shakeComponent(card);
            }
        });

        card.add(emojiLabel); card.add(Box.createVerticalStrut(6)); card.add(heading); card.add(Box.createVerticalStrut(6));
        JLabel subLabel = new JLabel("Enter your credentials to continue");
        subLabel.setFont(FONT_SMALL); subLabel.setForeground(TEXT_SECONDARY); subLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(subLabel); card.add(Box.createVerticalStrut(24));
        JLabel uLabel = new JLabel("Username"); uLabel.setFont(FONT_BODY_BOLD); uLabel.setForeground(TEXT_PRIMARY); uLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(uLabel); card.add(Box.createVerticalStrut(6)); card.add(userField); card.add(Box.createVerticalStrut(14));
        JLabel pLabel = new JLabel("Password"); pLabel.setFont(FONT_BODY_BOLD); pLabel.setForeground(TEXT_PRIMARY); pLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(pLabel); card.add(Box.createVerticalStrut(6)); card.add(passContainer); card.add(Box.createVerticalStrut(6));
        card.add(errorLabel); card.add(Box.createVerticalStrut(10)); card.add(loginBtn);

        if (!role.equals("admin")) {
            card.add(Box.createVerticalStrut(12));
            JButton regBtn = new JButton("Don't have an account? Register");
            regBtn.setFont(FONT_SMALL); regBtn.setForeground(roleColor);
            regBtn.setContentAreaFilled(false); regBtn.setBorderPainted(false);
            regBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            regBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
            regBtn.addActionListener(e -> animatedShow(role.equals("seeker") ? "registerSeeker" : "registerEmployer"));
            card.add(regBtn);
        }

        JButton back = new JButton("← Back to roles");
        back.setFont(FONT_SMALL); back.setForeground(TEXT_SECONDARY);
        back.setContentAreaFilled(false); back.setBorderPainted(false);
        back.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        back.setAlignmentX(Component.CENTER_ALIGNMENT);
        back.addActionListener(e -> animatedShow("roleSelect"));
        card.add(Box.createVerticalStrut(8)); card.add(back);

        panel.add(card);
        return panel;
    }

    void shakeComponent(JComponent comp) {
        Point original = comp.getLocation();
        Timer shake = new Timer(30, null);
        int[] count = {0};
        int[] offsets = {10, -10, 8, -8, 5, -5, 2, -2, 0};
        shake.addActionListener(e -> {
            if (count[0] >= offsets.length) { comp.setLocation(original); shake.stop(); }
            else { comp.setLocation(original.x + offsets[count[0]], original.y); count[0]++; }
        });
        shake.start();
    }


    // ─── Password Strength Indicator ───
    JPanel createPasswordStrengthBar(JPanel passContainer) {
        JPanel wrapper = new JPanel();
        wrapper.setLayout(new BoxLayout(wrapper, BoxLayout.Y_AXIS));
        wrapper.setOpaque(false);
        wrapper.setMaximumSize(new Dimension(340, 62));
        wrapper.setAlignmentX(Component.CENTER_ALIGNMENT);

        var barPanel = new JPanel() {
            float strength = 0f;
            float displayStrength = 0f;
            Color barColor = new Color(200, 200, 200);
            Timer animTimer;
            {
                setOpaque(false);
                setPreferredSize(new Dimension(340, 6));
                setMaximumSize(new Dimension(340, 6));
                animTimer = new Timer(16, e -> {
                    if (Math.abs(displayStrength - strength) > 0.01f) {
                        displayStrength += (strength - displayStrength) * 0.15f;
                        repaint();
                    }
                });
                animTimer.start();
            }
            void setStrength(float s, Color c) { this.strength = s; this.barColor = c; }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Background track
                g2.setColor(darkMode ? new Color(55, 65, 81) : new Color(226, 232, 240));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 6, 6));
                // Filled bar with glow
                if (displayStrength > 0) {
                    int fillW = (int)(getWidth() * displayStrength);
                    g2.setColor(new Color(barColor.getRed(), barColor.getGreen(), barColor.getBlue(), 40));
                    g2.fill(new RoundRectangle2D.Float(0, -2, fillW, getHeight() + 4, 6, 6));
                    g2.setColor(barColor);
                    g2.fill(new RoundRectangle2D.Float(0, 0, fillW, getHeight(), 6, 6));
                }
                g2.dispose();
            }
        };

        JLabel strengthLabel = new JLabel(" ");
        strengthLabel.setFont(FONT_SMALL);
        strengthLabel.setForeground(TEXT_SECONDARY);
        strengthLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Listen to password changes
        JPasswordField pf = (JPasswordField) passContainer.getClientProperty("passwordField");
        pf.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            void update() {
                String pw = new String(pf.getPassword());
                if (pw.isEmpty()) {
                    barPanel.setStrength(0f, new Color(200, 200, 200));
                    strengthLabel.setText(" ");
                    strengthLabel.setForeground(TEXT_SECONDARY);
                    return;
                }
                int score = 0;
                if (pw.length() >= 4) score++;
                if (pw.length() >= 8) score++;
                if (pw.matches(".*[A-Z].*")) score++;
                if (pw.matches(".*[0-9].*")) score++;
                if (pw.matches(".*[^a-zA-Z0-9].*")) score++;

                if (score <= 1) {
                    barPanel.setStrength(0.2f, DANGER);
                    strengthLabel.setText("Weak password");
                    strengthLabel.setForeground(DANGER);
                } else if (score == 2) {
                    barPanel.setStrength(0.4f, WARNING);
                    strengthLabel.setText("Fair password");
                    strengthLabel.setForeground(WARNING);
                } else if (score == 3) {
                    barPanel.setStrength(0.65f, new Color(245, 158, 11));
                    strengthLabel.setText("Good password");
                    strengthLabel.setForeground(new Color(245, 158, 11));
                } else if (score == 4) {
                    barPanel.setStrength(0.85f, ACCENT);
                    strengthLabel.setText("Strong password");
                    strengthLabel.setForeground(ACCENT);
                } else {
                    barPanel.setStrength(1f, SUCCESS);
                    strengthLabel.setText("Very strong password ✓");
                    strengthLabel.setForeground(SUCCESS);
                }
            }
            public void insertUpdate(javax.swing.event.DocumentEvent e) { update(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { update(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { update(); }
        });

        wrapper.add(Box.createVerticalStrut(4));
        wrapper.add(barPanel);
        wrapper.add(Box.createVerticalStrut(3));
        wrapper.add(strengthLabel);
        return wrapper;
    }

    // ─── Register Panel ───
    JPanel createRegisterPanel(String role) {
        AnimatedBackgroundPanel panel = new AnimatedBackgroundPanel();
        panel.setLayout(new GridBagLayout());

        JPanel card = createCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setPreferredSize(new Dimension(460, 580));

        String roleLabel = role.equals("seeker") ? "Job Seeker" : "Employer";
        Color roleColor = role.equals("seeker") ? PRIMARY : ACCENT;

        JLabel heading = new JLabel("Register as " + roleLabel);
        heading.setFont(FONT_HEADING); heading.setForeground(roleColor); heading.setAlignmentX(Component.CENTER_ALIGNMENT);

        JTextField nameField = createStyledField("Full Name / Company Name", roleColor); nameField.setMaximumSize(new Dimension(340, 42)); nameField.setAlignmentX(Component.CENTER_ALIGNMENT);
        JTextField emailField = createStyledField("Email Address", roleColor); emailField.setMaximumSize(new Dimension(340, 42)); emailField.setAlignmentX(Component.CENTER_ALIGNMENT);
        JTextField userField = createStyledField("Username", roleColor); userField.setMaximumSize(new Dimension(340, 42)); userField.setAlignmentX(Component.CENTER_ALIGNMENT);
        JPanel passContainer = createPasswordFieldWithToggle("Password", roleColor);
        passContainer.setMaximumSize(new Dimension(340, 42)); passContainer.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel msgLabel = new JLabel(" "); msgLabel.setFont(FONT_SMALL); msgLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton regBtn = createStyledButton("Create Account", roleColor, Color.WHITE);
        regBtn.setMaximumSize(new Dimension(340, 48)); regBtn.setAlignmentX(Component.CENTER_ALIGNMENT);

        regBtn.addActionListener(e -> {
            JPasswordField pf = (JPasswordField) passContainer.getClientProperty("passwordField");
            String nm = nameField.getText().trim(), em = emailField.getText().trim(), us = userField.getText().trim(), ps = new String(pf.getPassword());
            if (nm.isEmpty() || em.isEmpty() || us.isEmpty() || ps.isEmpty()) { msgLabel.setForeground(DANGER); msgLabel.setText("All fields are required"); return; }
            Map<String, String> data = new HashMap<>();
            data.put("username", us); data.put("password", ps); data.put("name", nm); data.put("email", em);
            if (role.equals("seeker")) { data.put("phone", ""); data.put("skills", ""); data.put("resume", "No resume"); jobSeekers.add(data); }
            else { data.put("industry", ""); employers.add(data); }
            saveData();
            msgLabel.setForeground(SUCCESS); msgLabel.setText("✓ Registration successful! You can now login.");
            nameField.setText(""); emailField.setText(""); userField.setText(""); pf.setText("");
        });

        JPanel strengthBar = createPasswordStrengthBar(passContainer);

        card.add(heading); card.add(Box.createVerticalStrut(22));
        for (Object[] pair : new Object[][]{{"Name", nameField}, {"Email", emailField}, {"Username", userField}, {"Password", passContainer}}) {
            JLabel l = new JLabel((String) pair[0]); l.setFont(FONT_BODY_BOLD); l.setForeground(TEXT_PRIMARY); l.setAlignmentX(Component.CENTER_ALIGNMENT);
            card.add(l); card.add(Box.createVerticalStrut(4)); card.add((Component) pair[1]); card.add(Box.createVerticalStrut(10));
        }
        card.add(strengthBar); card.add(Box.createVerticalStrut(4));
        card.add(msgLabel); card.add(Box.createVerticalStrut(8)); card.add(regBtn);

        JButton back = new JButton("← Back to login");
        back.setFont(FONT_SMALL); back.setForeground(TEXT_SECONDARY);
        back.setContentAreaFilled(false); back.setBorderPainted(false);
        back.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        back.setAlignmentX(Component.CENTER_ALIGNMENT);
        back.addActionListener(e -> animatedShow(role.equals("seeker") ? "loginSeeker" : "loginEmployer"));
        card.add(Box.createVerticalStrut(10)); card.add(back);

        panel.add(card);
        return panel;
    }

    // ─── Sidebar Navigation with Avatar, Dark Mode Toggle, Notification Bell ───
    JPanel createSidebarNav(String[] labels, String[] icons, Color accentColor, JPanel contentPanel, CardLayout contentLayout, String userName) {
        JPanel sidebar = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(darkMode ? new Color(24, 33, 50) : new Color(255, 255, 255, 240));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(BORDER);
                g2.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());
                g2.dispose();
            }
        };
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setPreferredSize(new Dimension(210, 0));
        sidebar.setOpaque(false);
        sidebar.setBorder(BorderFactory.createEmptyBorder(12, 8, 12, 8));

        // ─── Avatar Header ───
        JPanel avatarRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        avatarRow.setOpaque(false);
        avatarRow.setMaximumSize(new Dimension(200, 52));
        JPanel avatar = createAvatarInitials(userName != null ? userName : "U", accentColor, 38);
        JLabel nameLabel = new JLabel(userName != null && userName.length() > 14 ? userName.substring(0, 14) + "…" : (userName != null ? userName : "User"));
        nameLabel.setFont(FONT_BODY_BOLD);
        nameLabel.setForeground(TEXT_PRIMARY);
        avatarRow.add(avatar);
        avatarRow.add(nameLabel);
        sidebar.add(avatarRow);
        sidebar.add(Box.createVerticalStrut(6));

        // ─── Notification Bell with Dropdown ───
        JPanel bellRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bellRow.setOpaque(false);
        bellRow.setMaximumSize(new Dimension(200, 36));
        final float[] bellShake = {0f};
        JButton bellBtn = new JButton("🔔") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? (darkMode ? new Color(55, 65, 81) : new Color(226, 232, 240)) : new Color(0,0,0,0));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 10, 10));
                g2.dispose();
                // Draw bell with shake animation
                Graphics2D g4 = (Graphics2D) g.create();
                g4.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                if (bellShake[0] > 0) {
                    double angle = Math.sin(bellShake[0] * 8) * 0.15;
                    g4.rotate(angle, getWidth() / 2.0, getHeight() / 2.0);
                }
                g4.setFont(getFont());
                g4.setColor(getForeground());
                FontMetrics fm4 = g4.getFontMetrics();
                g4.drawString(getText(), (getWidth() - fm4.stringWidth(getText())) / 2, (getHeight() + fm4.getAscent() - fm4.getDescent()) / 2);
                g4.dispose();
                // Badge
                if (unreadCount > 0) {
                    Graphics2D g3 = (Graphics2D) g.create();
                    g3.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    // Glow
                    g3.setColor(new Color(DANGER.getRed(), DANGER.getGreen(), DANGER.getBlue(), 60));
                    g3.fillOval(getWidth() - 19, -1, 20, 20);
                    g3.setColor(DANGER);
                    g3.fillOval(getWidth() - 16, 2, 14, 14);
                    g3.setColor(Color.WHITE);
                    g3.setFont(new Font("Segoe UI", Font.BOLD, 9));
                    String cnt = unreadCount > 9 ? "9+" : String.valueOf(unreadCount);
                    FontMetrics fm = g3.getFontMetrics();
                    g3.drawString(cnt, getWidth() - 16 + (14 - fm.stringWidth(cnt)) / 2, 13);
                    g3.dispose();
                }
            }
        };
        bellBtn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 16));
        bellBtn.setContentAreaFilled(false); bellBtn.setBorderPainted(false); bellBtn.setFocusPainted(false);
        bellBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        bellBtn.setPreferredSize(new Dimension(36, 30));

        // Bell shake animation when there are unread notifications
        if (unreadCount > 0) {
            bellShake[0] = 1f;
            Timer shakeTimer = new Timer(16, null);
            shakeTimer.addActionListener(ev -> {
                bellShake[0] -= 0.03f;
                if (bellShake[0] <= 0) { bellShake[0] = 0f; shakeTimer.stop(); }
                bellBtn.repaint();
            });
            Timer shakeDelay = new Timer(800, ev -> shakeTimer.start());
            shakeDelay.setRepeats(false); shakeDelay.start();
        }

        bellBtn.addActionListener(e -> {
            // Show notification dropdown popup
            JDialog dropdown = new JDialog((JFrame) SwingUtilities.getWindowAncestor(bellBtn), false);
            dropdown.setUndecorated(true);
            dropdown.setBackground(new Color(0, 0, 0, 0));
            dropdown.setSize(280, Math.min(320, 70 + notifications.size() * 50));

            JPanel dropPanel = new JPanel() {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(0, 0, 0, 20));
                    g2.fill(new RoundRectangle2D.Float(3, 5, getWidth() - 6, getHeight() - 5, 16, 16));
                    g2.setColor(CARD_BG);
                    g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 4, getHeight() - 6, 16, 16));
                    g2.setColor(BORDER);
                    g2.setStroke(new BasicStroke(1f));
                    g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 4, getHeight() - 6, 16, 16));
                    g2.dispose();
                }
            };
            dropPanel.setOpaque(false);
            dropPanel.setLayout(new BoxLayout(dropPanel, BoxLayout.Y_AXIS));
            dropPanel.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

            JPanel headerRow = new JPanel(new BorderLayout());
            headerRow.setOpaque(false);
            headerRow.setMaximumSize(new Dimension(260, 28));
            JLabel dropTitle = new JLabel("🔔 Notifications");
            dropTitle.setFont(FONT_BODY_BOLD);
            dropTitle.setForeground(TEXT_PRIMARY);
            JLabel countLabel = new JLabel(unreadCount > 0 ? unreadCount + " new" : "");
            countLabel.setFont(FONT_SMALL);
            countLabel.setForeground(PRIMARY);
            headerRow.add(dropTitle, BorderLayout.WEST);
            headerRow.add(countLabel, BorderLayout.EAST);
            dropPanel.add(headerRow);
            dropPanel.add(Box.createVerticalStrut(8));

            JSeparator dropSep = new JSeparator();
            dropSep.setForeground(BORDER);
            dropSep.setMaximumSize(new Dimension(260, 1));
            dropPanel.add(dropSep);
            dropPanel.add(Box.createVerticalStrut(6));

            if (notifications.isEmpty()) {
                JLabel emptyNotif = new JLabel("No notifications yet");
                emptyNotif.setFont(FONT_BODY);
                emptyNotif.setForeground(TEXT_SECONDARY);
                emptyNotif.setAlignmentX(Component.CENTER_ALIGNMENT);
                JLabel emptyIcon = new JLabel("🔕");
                emptyIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 28));
                emptyIcon.setAlignmentX(Component.CENTER_ALIGNMENT);
                dropPanel.add(Box.createVerticalStrut(12));
                dropPanel.add(emptyIcon);
                dropPanel.add(Box.createVerticalStrut(6));
                dropPanel.add(emptyNotif);
            } else {
                int shown = 0;
                for (int ni = notifications.size() - 1; ni >= 0 && shown < 5; ni--, shown++) {
                    Map<String, String> notif = notifications.get(ni);
                    JPanel notifItem = new JPanel(new BorderLayout(8, 0)) {
                        @Override protected void paintComponent(Graphics g) {
                            Graphics2D g2 = (Graphics2D) g.create();
                            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                            g2.setColor(darkMode ? new Color(55, 65, 81, 60) : new Color(241, 245, 249));
                            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 10, 10));
                            g2.dispose();
                        }
                    };
                    notifItem.setOpaque(false);
                    notifItem.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
                    notifItem.setMaximumSize(new Dimension(260, 44));
                    JLabel dot = new JLabel("●");
                    dot.setFont(new Font("Segoe UI", Font.PLAIN, 8));
                    dot.setForeground("false".equals(notif.get("read")) ? PRIMARY : TEXT_SECONDARY);
                    JLabel msg = new JLabel("<html>" + truncate(notif.get("message"), 35) + "</html>");
                    msg.setFont(FONT_SMALL);
                    msg.setForeground(TEXT_PRIMARY);
                    notifItem.add(dot, BorderLayout.WEST);
                    notifItem.add(msg, BorderLayout.CENTER);
                    dropPanel.add(notifItem);
                    dropPanel.add(Box.createVerticalStrut(4));
                }
            }

            // Mark all read
            unreadCount = 0;
            for (Map<String, String> n : notifications) n.put("read", "true");
            bellBtn.repaint();

            dropdown.setContentPane(dropPanel);
            Point btnLoc = bellBtn.getLocationOnScreen();
            dropdown.setLocation(btnLoc.x - 10, btnLoc.y + bellBtn.getHeight() + 4);
            dropdown.setVisible(true);

            // Auto-dismiss on click outside
            dropdown.addWindowFocusListener(new java.awt.event.WindowFocusListener() {
                public void windowGainedFocus(java.awt.event.WindowEvent e) {}
                public void windowLostFocus(java.awt.event.WindowEvent e) { dropdown.dispose(); }
            });
        });
        bellRow.add(bellBtn);
        JLabel bellLabel = new JLabel("Notifications");
        bellLabel.setFont(FONT_SMALL);
        bellLabel.setForeground(TEXT_SECONDARY);
        bellRow.add(bellLabel);
        sidebar.add(bellRow);
        sidebar.add(Box.createVerticalStrut(10));

        // ─── Separator ───
        JSeparator sep = new JSeparator();
        sep.setForeground(BORDER);
        sep.setMaximumSize(new Dimension(190, 1));
        sidebar.add(sep);
        sidebar.add(Box.createVerticalStrut(10));

        final int[] selectedIndex = {0};
        List<JPanel> navItems = new ArrayList<>();

        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            JPanel item = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0)) {
                boolean hover = false;
                {
                    addMouseListener(new MouseAdapter() {
                        public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                        public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                        public void mouseClicked(MouseEvent e) {
                            selectedIndex[0] = idx;
                            String key;
                            if (labels[idx].equals("Overview")) key = "overview";
                            // Job Seeker
                            else if (labels[idx].equals("Browse Jobs")) key = "browseJobs";
                            else if (labels[idx].equals("My Applications")) key = "myApplications";
                            else if (labels[idx].equals("Profile")) key = "profile";
                            // Employer
                            else if (labels[idx].equals("My Jobs")) key = "myJobs";
                            else if (labels[idx].equals("Post Job")) key = "postJob";
                            else if (labels[idx].equals("Manage Jobs")) key = "manageJobs";
                            else if (labels[idx].equals("Applicants")) key = "applicants";
                            // Admin
                            else if (labels[idx].equals("Manage Users")) key = "manageUsers";
                            else if (labels[idx].equals("Messages")) key = "messages";
                            else key = labels[idx];
                            contentLayout.show(contentPanel, key);
                            contentPanel.revalidate();
                            contentPanel.repaint();
                            for (JPanel ni : navItems) ni.repaint();
                        }
                    });
                }
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    boolean selected = selectedIndex[0] == idx;
                    if (selected) {
                        g2.setColor(new Color(accentColor.getRed(), accentColor.getGreen(), accentColor.getBlue(), 25));
                        g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                        g2.setColor(accentColor);
                        g2.fill(new RoundRectangle2D.Float(0, 4, 4, getHeight() - 8, 4, 4));
                    } else if (hover) {
                        g2.setColor(darkMode ? new Color(55, 65, 81, 100) : new Color(226, 232, 240, 150));
                        g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                    }
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            item.setOpaque(false);
            item.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            item.setMaximumSize(new Dimension(194, 42));
            item.setPreferredSize(new Dimension(194, 42));

            JLabel iconLabel = new JLabel(icons[i]);
            iconLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 16));
            JLabel textLabel = new JLabel(labels[i]);
            textLabel.setFont(FONT_BODY_BOLD);
            textLabel.setForeground(TEXT_PRIMARY);
            item.add(iconLabel); item.add(textLabel);
            navItems.add(item);
            sidebar.add(item);
            sidebar.add(Box.createVerticalStrut(4));
        }

        sidebar.add(Box.createVerticalGlue());


        return sidebar;
    }

    // ─── Export Table to CSV ───
    void exportTableToCSV(JTable table, String defaultName) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export to CSV");
        chooser.setSelectedFile(new File(defaultName + ".csv"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try (PrintWriter pw = new PrintWriter(new FileWriter(chooser.getSelectedFile()))) {
                TableModel model = table.getModel();
                for (int i = 0; i < model.getColumnCount(); i++) {
                    pw.print(model.getColumnName(i));
                    if (i < model.getColumnCount() - 1) pw.print(",");
                }
                pw.println();
                for (int r = 0; r < model.getRowCount(); r++) {
                    for (int c = 0; c < model.getColumnCount(); c++) {
                        Object val = model.getValueAt(r, c);
                        String cell = val != null ? val.toString().replace(",", " ") : "";
                        pw.print(cell);
                        if (c < model.getColumnCount() - 1) pw.print(",");
                    }
                    pw.println();
                }
                showMsg("✓ Exported successfully!");
            } catch (Exception ex) {
                showMsg("Error exporting: " + ex.getMessage());
            }
        }
    }

    // ─── Add Column Sorting to Table ───
    void addColumnSorting(JTable table, DefaultTableModel model) {
        final boolean[] ascending = {true};
        final int[] lastCol = {-1};
        table.getTableHeader().addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int col = table.columnAtPoint(e.getPoint());
                if (col < 0 || model.getRowCount() == 0) return;
                if (lastCol[0] == col) ascending[0] = !ascending[0];
                else { lastCol[0] = col; ascending[0] = true; }

                List<Object[]> rows = new ArrayList<>();
                for (int r = 0; r < model.getRowCount(); r++) {
                    Object[] row = new Object[model.getColumnCount()];
                    for (int c = 0; c < model.getColumnCount(); c++) row[c] = model.getValueAt(r, c);
                    rows.add(row);
                }
                final int sortCol = col;
                final boolean asc = ascending[0];
                rows.sort((a, b) -> {
                    String sa = a[sortCol] != null ? a[sortCol].toString() : "";
                    String sb = b[sortCol] != null ? b[sortCol].toString() : "";
                    int cmp = sa.compareToIgnoreCase(sb);
                    return asc ? cmp : -cmp;
                });
                model.setRowCount(0);
                for (Object[] row : rows) model.addRow(row);

                // Update header to show arrow
                for (int i = 0; i < table.getColumnCount(); i++) {
                    String name = model.getColumnName(i);
                    name = name.replace(" ▲", "").replace(" ▼", "");
                    if (i == sortCol) name += asc ? " ▲" : " ▼";
                    table.getColumnModel().getColumn(i).setHeaderValue(name);
                }
                table.getTableHeader().repaint();
            }
        });
    }

    // ─── Live Search Filter for Tables ───
    JPanel createSearchFilterBar(DefaultTableModel model, JTable table, Runnable refreshData) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bar.setOpaque(false);
        JTextField searchField = createStyledField("🔍 Type to search/filter...");
        searchField.setPreferredSize(new Dimension(350, 38));

        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            void filter() {
                SwingUtilities.invokeLater(() -> {
                    try {
                        refreshData.run();
                        String q = searchField.getText().trim().toLowerCase();
                        if (q.isEmpty()) return;
                        for (int r = model.getRowCount() - 1; r >= 0; r--) {
                            boolean match = false;
                            for (int c = 0; c < model.getColumnCount(); c++) {
                                Object val = model.getValueAt(r, c);
                                if (val != null && val.toString().toLowerCase().contains(q)) { match = true; break; }
                            }
                            if (!match) model.removeRow(r);
                        }
                    } catch (Exception ex) { /* ignore filter errors during rapid typing */ }
                });
            }
            public void insertUpdate(javax.swing.event.DocumentEvent e) { filter(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { filter(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { filter(); }
        });

        bar.add(searchField);
        return bar;
    }

    // ─── Scroll-to-Top Button for ScrollPanes ───
    JLayeredPane wrapWithScrollToTop(JScrollPane scrollPane) {
        JLayeredPane layered = new JLayeredPane();
        layered.setLayout(new OverlayLayout(layered));

        JButton scrollTopBtn = new JButton("↑") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? PRIMARY_DARK : PRIMARY);
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 18));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString("↑", (getWidth() - fm.stringWidth("↑")) / 2, getHeight() / 2 + 6);
                g2.dispose();
            }
        };
        scrollTopBtn.setContentAreaFilled(false); scrollTopBtn.setBorderPainted(false); scrollTopBtn.setFocusPainted(false);
        scrollTopBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        scrollTopBtn.setPreferredSize(new Dimension(40, 40));
        scrollTopBtn.setVisible(false);
        scrollTopBtn.addActionListener(e -> {
            scrollPane.getVerticalScrollBar().setValue(0);
        });

        scrollPane.getVerticalScrollBar().addAdjustmentListener(e -> {
            scrollTopBtn.setVisible(e.getValue() > 100);
        });

        // Use a wrapper panel to position the button
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(scrollPane, BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 0));
        btnPanel.setOpaque(false);
        btnPanel.add(scrollTopBtn);

        JPanel outer = new JPanel(new BorderLayout());
        outer.setOpaque(false);
        outer.add(wrapper, BorderLayout.CENTER);
        outer.add(btnPanel, BorderLayout.SOUTH);
        return layered; // not used, return outer via different approach
    }

    // Simplified: just add scroll-to-top as a south button
    JPanel createTablePanelWithScrollTop(JScrollPane scrollPane) {
        JButton scrollTopBtn = new JButton() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? PRIMARY_DARK : PRIMARY);
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 16));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString("▲", (getWidth() - fm.stringWidth("▲")) / 2, getHeight() / 2 + 6);
                g2.dispose();
            }
        };
        scrollTopBtn.setContentAreaFilled(false); scrollTopBtn.setBorderPainted(false); scrollTopBtn.setFocusPainted(false);
        scrollTopBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        scrollTopBtn.setPreferredSize(new Dimension(36, 36));
        scrollTopBtn.setVisible(false);
        scrollTopBtn.addActionListener(e -> scrollPane.getVerticalScrollBar().setValue(0));

        scrollPane.getVerticalScrollBar().addAdjustmentListener(e -> {
            scrollTopBtn.setVisible(e.getValue() > 50);
        });

        JPanel bottomRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        bottomRight.setOpaque(false);
        bottomRight.add(scrollTopBtn);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.add(scrollPane, BorderLayout.CENTER);
        // We'll return the button panel separately; caller adds it
        panel.putClientProperty("scrollTopPanel", bottomRight);
        return panel;
    }

    // ─── Job Detail Side Panel (slides in from right) ───
    void showJobDetailSidePanel(JPanel parentPanel, Map<String, String> job) {
        // Remove existing side panel if any
        for (Component c : parentPanel.getComponents()) {
            if (c instanceof JPanel && "detailSidePanel".equals(c.getName())) {
                parentPanel.remove(c);
                parentPanel.revalidate();
                parentPanel.repaint();
            }
        }

        JPanel sidePanel = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARD_BG);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(BORDER);
                g2.drawLine(0, 0, 0, getHeight());
                g2.dispose();
            }
        };
        sidePanel.setName("detailSidePanel");
        sidePanel.setLayout(new BoxLayout(sidePanel, BoxLayout.Y_AXIS));
        sidePanel.setPreferredSize(new Dimension(320, 0));
        sidePanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JButton closeBtn = new JButton("✕");
        closeBtn.setFont(FONT_BODY_BOLD); closeBtn.setForeground(TEXT_SECONDARY);
        closeBtn.setContentAreaFilled(false); closeBtn.setBorderPainted(false);
        closeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        closeBtn.setAlignmentX(Component.RIGHT_ALIGNMENT);
        closeBtn.addActionListener(e -> {
            parentPanel.remove(sidePanel);
            parentPanel.revalidate(); parentPanel.repaint();
        });

        // Gradient header for side panel
        JPanel headerPanel = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, PRIMARY, getWidth(), 0, new Color(99, 102, 241)));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                g2.dispose();
            }
        };
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));
        headerPanel.setOpaque(false);
        headerPanel.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        headerPanel.setMaximumSize(new Dimension(300, 60));
        headerPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel titleLabel = new JLabel(job.get("title"));
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel compLabel = new JLabel(job.get("company"));
        compLabel.setFont(FONT_SMALL);
        compLabel.setForeground(new Color(255, 255, 255, 180));
        compLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        headerPanel.add(titleLabel);
        headerPanel.add(compLabel);

        sidePanel.add(closeBtn);
        sidePanel.add(Box.createVerticalStrut(8));
        sidePanel.add(headerPanel);
        sidePanel.add(Box.createVerticalStrut(16));

        String[][] details = {{"📍 Location", job.get("location")}, {"💼 Type", job.get("type")}, {"💰 Salary", job.get("salary")}};
        for (String[] d : details) {
            JLabel l = new JLabel(d[0] + ":  " + (d[1] != null ? d[1] : "N/A"));
            l.setFont(FONT_BODY); l.setForeground(TEXT_PRIMARY); l.setAlignmentX(Component.LEFT_ALIGNMENT);
            sidePanel.add(l); sidePanel.add(Box.createVerticalStrut(6));
        }

        sidePanel.add(Box.createVerticalStrut(10));
        JLabel descTitle = new JLabel("Description");
        descTitle.setFont(FONT_BODY_BOLD); descTitle.setForeground(TEXT_PRIMARY); descTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidePanel.add(descTitle); sidePanel.add(Box.createVerticalStrut(4));

        JTextArea descArea = new JTextArea(job.get("description"));
        descArea.setFont(FONT_BODY); descArea.setForeground(TEXT_SECONDARY); descArea.setBackground(CARD_BG);
        descArea.setLineWrap(true); descArea.setWrapStyleWord(true); descArea.setEditable(false);
        descArea.setAlignmentX(Component.LEFT_ALIGNMENT);
        descArea.setMaximumSize(new Dimension(280, 200));
        sidePanel.add(descArea);

        parentPanel.add(sidePanel, BorderLayout.EAST);

        // Slide-in animation
        final int targetW = 320;
        sidePanel.setPreferredSize(new Dimension(0, 0));
        Timer slideIn = new Timer(12, null);
        final int[] curW = {0};
        slideIn.addActionListener(e -> {
            curW[0] += 20;
            if (curW[0] >= targetW) { curW[0] = targetW; slideIn.stop(); }
            sidePanel.setPreferredSize(new Dimension(curW[0], 0));
            parentPanel.revalidate(); parentPanel.repaint();
        });
        slideIn.start();
    }

    // ─── Dashboards ───


    // ─── Chat System ───
    JPanel createChatPanel(String myUser, String myRole, String myName, Color accentColor) {
        JPanel chatPanel = new JPanel(new BorderLayout());
        chatPanel.setOpaque(false);
        chatPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Left: contact list
        JPanel contactList = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARD_BG);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 16, 16));
                g2.setColor(BORDER);
                g2.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());
                g2.dispose();
            }
        };
        contactList.setLayout(new BoxLayout(contactList, BoxLayout.Y_AXIS));
        contactList.setOpaque(false);
        contactList.setBorder(BorderFactory.createEmptyBorder(10, 8, 10, 8));
        contactList.setPreferredSize(new Dimension(200, 0));

        // Right: chat area
        JPanel chatArea = new JPanel(new BorderLayout());
        chatArea.setOpaque(false);

        // Chat header
        JPanel chatHeader = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, accentColor, getWidth(), 0, new Color(99, 102, 241)));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));
                g2.dispose();
            }
        };
        chatHeader.setPreferredSize(new Dimension(0, 50));
        chatHeader.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        chatHeader.setOpaque(false);
        JLabel chatWith = new JLabel("Select a conversation");
        chatWith.setFont(FONT_BODY_BOLD);
        chatWith.setForeground(Color.WHITE);
        chatHeader.add(chatWith, BorderLayout.WEST);

        // Messages scroll area
        JPanel messagesPanel = new JPanel();
        messagesPanel.setLayout(new BoxLayout(messagesPanel, BoxLayout.Y_AXIS));
        messagesPanel.setOpaque(false);
        messagesPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JScrollPane msgScroll = new JScrollPane(messagesPanel);
        msgScroll.setOpaque(false);
        msgScroll.getViewport().setOpaque(false);
        msgScroll.setBorder(null);
        msgScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        // Input area
        JPanel inputArea = new JPanel(new BorderLayout(8, 0));
        inputArea.setOpaque(false);
        inputArea.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JTextField msgInput = createStyledField("Type a message...", accentColor);
        msgInput.setPreferredSize(new Dimension(0, 42));

        JButton sendBtn = createStyledButton("Send", accentColor, Color.WHITE);
        sendBtn.setPreferredSize(new Dimension(120, 42));

        inputArea.add(msgInput, BorderLayout.CENTER);
        inputArea.add(sendBtn, BorderLayout.EAST);
        inputArea.setVisible(false);

        chatArea.add(chatHeader, BorderLayout.NORTH);
        chatArea.add(msgScroll, BorderLayout.CENTER);
        chatArea.add(inputArea, BorderLayout.SOUTH);

        // Selected contact tracking
        final String[] selectedContact = {null};
        final String[] selectedContactName = {null};
        List<JPanel> contactItems = new ArrayList<>();

        // Refresh messages for selected contact
        Runnable refreshMessages = () -> {
            messagesPanel.removeAll();
            if (selectedContact[0] == null) {
                messagesPanel.revalidate(); messagesPanel.repaint();
                return;
            }
            boolean hasMessages = false;
            for (Map<String, String> msg : chatMessages) {
                boolean relevant = (msg.get("from").equals(myUser) && msg.get("to").equals(selectedContact[0]))
                    || (msg.get("to").equals(myUser) && msg.get("from").equals(selectedContact[0]));
                if (!relevant) continue;
                hasMessages = true;
                boolean isMine = msg.get("from").equals(myUser);

                JPanel bubble = new JPanel() {
                    @Override protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        if (isMine) {
                            g2.setPaint(new GradientPaint(0, 0, accentColor, getWidth(), 0, new Color(
                                Math.min(255, accentColor.getRed() + 30),
                                Math.min(255, accentColor.getGreen() + 30),
                                Math.min(255, accentColor.getBlue() + 30))));
                        } else {
                            g2.setColor(darkMode ? new Color(55, 65, 81) : new Color(241, 245, 249));
                        }
                        g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 16, 16));
                        g2.dispose();
                    }
                };
                bubble.setLayout(new BoxLayout(bubble, BoxLayout.Y_AXIS));
                bubble.setOpaque(false);
                bubble.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

                JLabel senderLabel = new JLabel(isMine ? "You" : msg.get("fromName"));
                senderLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
                senderLabel.setForeground(isMine ? new Color(255, 255, 255, 180) : accentColor);

                JLabel msgText = new JLabel("<html><body style='width:200px'>" + msg.get("text") + "</body></html>");
                msgText.setFont(FONT_BODY);
                msgText.setForeground(isMine ? Color.WHITE : TEXT_PRIMARY);

                JLabel timeLabel = new JLabel(msg.getOrDefault("time", ""));
                timeLabel.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                timeLabel.setForeground(isMine ? new Color(255, 255, 255, 130) : TEXT_SECONDARY);

                bubble.add(senderLabel);
                bubble.add(Box.createVerticalStrut(2));
                bubble.add(msgText);
                bubble.add(Box.createVerticalStrut(2));
                bubble.add(timeLabel);

                int maxBubbleW = 320;
                bubble.setMaximumSize(new Dimension(maxBubbleW, 200));

                JPanel row = new JPanel(new FlowLayout(isMine ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
                row.setOpaque(false);
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
                row.add(bubble);

                messagesPanel.add(row);
                messagesPanel.add(Box.createVerticalStrut(6));
            }

            if (!hasMessages) {
                JLabel noMsg = new JLabel("No messages yet. Say hello! 👋");
                noMsg.setFont(FONT_BODY);
                noMsg.setForeground(TEXT_SECONDARY);
                noMsg.setAlignmentX(Component.CENTER_ALIGNMENT);
                JPanel noMsgWrap = new JPanel(new GridBagLayout());
                noMsgWrap.setOpaque(false);
                noMsgWrap.add(noMsg);
                messagesPanel.add(noMsgWrap);
            }

            messagesPanel.revalidate();
            messagesPanel.repaint();
            // Scroll to bottom
            SwingUtilities.invokeLater(() -> {
                JScrollBar vBar = msgScroll.getVerticalScrollBar();
                vBar.setValue(vBar.getMaximum());
            });
        };

        // Build contact list
        JLabel contactTitle = new JLabel("💬 Chats");
        contactTitle.setFont(FONT_BODY_BOLD);
        contactTitle.setForeground(TEXT_PRIMARY);
        contactTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        contactList.add(contactTitle);
        contactList.add(Box.createVerticalStrut(8));

        // Determine contacts based on role
        List<Map<String, String>> contacts = new ArrayList<>();
        if ("seeker".equals(myRole)) {
            // Seekers can message employers they've applied to
            for (Map<String, String> app : applications) {
                if (app.get("seeker").equals(myUser)) {
                    String company = app.get("company");
                    for (Map<String, String> emp : employers) {
                        if (emp.get("name").equals(company)) {
                            boolean exists = false;
                            for (Map<String, String> c : contacts) if (c.get("username").equals(emp.get("username"))) exists = true;
                            if (!exists) contacts.add(emp);
                        }
                    }
                }
            }
        } else {
            // Employers can message seekers who applied to their jobs
            for (Map<String, String> app : applications) {
                for (Map<String, String> j : jobs) {
                    if (j.get("id").equals(app.get("jobId")) && j.get("employer").equals(myUser)) {
                        String seekerUser = app.get("seeker");
                        for (Map<String, String> sk : jobSeekers) {
                            if (sk.get("username").equals(seekerUser)) {
                                boolean exists = false;
                                for (Map<String, String> c : contacts) if (c.get("username").equals(sk.get("username"))) exists = true;
                                if (!exists) contacts.add(sk);
                            }
                        }
                    }
                }
            }
        }

        if (contacts.isEmpty()) {
            JLabel noContacts = new JLabel("<html><center>No contacts yet.<br>Apply to jobs to start chatting!</center></html>");
            noContacts.setFont(FONT_SMALL);
            noContacts.setForeground(TEXT_SECONDARY);
            noContacts.setAlignmentX(Component.CENTER_ALIGNMENT);
            contactList.add(Box.createVerticalStrut(20));
            contactList.add(noContacts);
        }

        final int[] selectedIdx = {-1};
        for (int ci = 0; ci < contacts.size(); ci++) {
            Map<String, String> contact = contacts.get(ci);
            final int idx = ci;
            // Count unread
            int unread = 0;
            for (Map<String, String> msg : chatMessages) {
                if (msg.get("from").equals(contact.get("username")) && msg.get("to").equals(myUser) && "false".equals(msg.get("read"))) unread++;
            }
            final int unreadFinal = unread;

            JPanel contactItem = new JPanel(new BorderLayout(6, 0)) {
                boolean hover = false;
                {
                    addMouseListener(new MouseAdapter() {
                        public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                        public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                        public void mouseClicked(MouseEvent e) {
                            selectedIdx[0] = idx;
                            selectedContact[0] = contact.get("username");
                            selectedContactName[0] = contact.get("name");
                            chatWith.setText("💬 " + contact.get("name"));
                            inputArea.setVisible(true);
                            // Mark messages as read
                            for (Map<String, String> msg : chatMessages) {
                                if (msg.get("from").equals(contact.get("username")) && msg.get("to").equals(myUser)) msg.put("read", "true");
                            }
                            refreshMessages.run();
                            for (JPanel ci : contactItems) ci.repaint();
                        }
                    });
                }
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    if (selectedIdx[0] == idx) {
                        g2.setColor(new Color(accentColor.getRed(), accentColor.getGreen(), accentColor.getBlue(), 25));
                        g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                        g2.setColor(accentColor);
                        g2.fill(new RoundRectangle2D.Float(0, 4, 3, getHeight() - 8, 3, 3));
                    } else if (hover) {
                        g2.setColor(darkMode ? new Color(55, 65, 81, 80) : new Color(226, 232, 240, 120));
                        g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                    }
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            contactItem.setOpaque(false);
            contactItem.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            contactItem.setMaximumSize(new Dimension(190, 50));
            contactItem.setPreferredSize(new Dimension(190, 50));
            contactItem.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));

            JPanel contactAvatar = createAvatarInitials(contact.get("name"), accentColor, 32);
            JPanel contactInfo = new JPanel();
            contactInfo.setLayout(new BoxLayout(contactInfo, BoxLayout.Y_AXIS));
            contactInfo.setOpaque(false);
            JLabel cName = new JLabel(truncate(contact.get("name"), 16));
            cName.setFont(FONT_BODY_BOLD);
            cName.setForeground(TEXT_PRIMARY);

            // Get last message preview
            String lastMsg = "";
            for (Map<String, String> msg : chatMessages) {
                boolean rel = (msg.get("from").equals(myUser) && msg.get("to").equals(contact.get("username")))
                    || (msg.get("to").equals(myUser) && msg.get("from").equals(contact.get("username")));
                if (rel) lastMsg = msg.get("text");
            }
            JLabel preview = new JLabel(truncate(lastMsg.isEmpty() ? "Start a conversation" : lastMsg, 20));
            preview.setFont(FONT_SMALL);
            preview.setForeground(TEXT_SECONDARY);

            contactInfo.add(cName);
            contactInfo.add(preview);

            contactItem.add(contactAvatar, BorderLayout.WEST);
            contactItem.add(contactInfo, BorderLayout.CENTER);

            if (unreadFinal > 0) {
                JPanel badge = new JPanel() {
                    @Override protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(accentColor);
                        g2.fillOval(0, 0, getWidth(), getHeight());
                        g2.setColor(Color.WHITE);
                        g2.setFont(new Font("Segoe UI", Font.BOLD, 9));
                        String t = String.valueOf(unreadFinal);
                        FontMetrics fm = g2.getFontMetrics();
                        g2.drawString(t, (getWidth() - fm.stringWidth(t)) / 2, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                        g2.dispose();
                    }
                };
                badge.setOpaque(false);
                badge.setPreferredSize(new Dimension(18, 18));
                contactItem.add(badge, BorderLayout.EAST);
            }

            contactItems.add(contactItem);
            contactList.add(contactItem);
            contactList.add(Box.createVerticalStrut(4));
        }

        // Send message action
        Runnable sendMessage = () -> {
            String text = msgInput.getText().trim();
            if (text.isEmpty() || selectedContact[0] == null) return;
            Map<String, String> msg = new HashMap<>();
            msg.put("from", myUser);
            msg.put("fromName", myName);
            msg.put("to", selectedContact[0]);
            msg.put("text", text);
            msg.put("read", "false");
            // Simple timestamp
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("hh:mm a");
            msg.put("time", sdf.format(new java.util.Date()));
            chatMessages.add(msg);
            saveData();
            msgInput.setText("");
            refreshMessages.run();
        };

        sendBtn.addActionListener(e -> sendMessage.run());
        msgInput.addActionListener(e -> sendMessage.run());

        JScrollPane contactScroll = new JScrollPane(contactList);
        contactScroll.setOpaque(false);
        contactScroll.getViewport().setOpaque(false);
        contactScroll.setBorder(null);
        contactScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        contactScroll.setPreferredSize(new Dimension(200, 0));

        chatPanel.add(contactScroll, BorderLayout.WEST);
        chatPanel.add(chatArea, BorderLayout.CENTER);
        return chatPanel;
    }

    void showSeekerDashboard() {
        Map<String, String> seeker = null;
        for (Map<String, String> s : jobSeekers) if (s.get("username").equals(currentUser)) seeker = s;
        if (seeker == null) return;
        final Map<String, String> sk = seeker;

        JPanel dashboard = new AnimatedBackgroundPanel();
        dashboard.setDoubleBuffered(true);
        dashboard.setLayout(new BorderLayout());
        dashboard.add(createHeader("Job Seeker Dashboard", "Welcome, " + sk.get("name")), BorderLayout.NORTH);

        CardLayout contentLayout = new CardLayout();
        JPanel contentPanel = new JPanel(contentLayout);
        contentPanel.setOpaque(false);

        String[] navLabels = {"Browse Jobs", "My Applications", "Messages", "Profile"};
        String[] navIcons = {"🔍", "📄", "💬", "👤"};

        // Browse Jobs
        JPanel jobsPanel = new JPanel(new BorderLayout(0, 10));
        jobsPanel.setOpaque(false);
        jobsPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        DefaultTableModel jobModel = new DefaultTableModel(new String[]{"ID", "Title", "Company", "Location", "Type", "Salary"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable jobTable = createStyledTable(jobModel);
        addColumnSorting(jobTable, jobModel);

        // Rich tooltip on hover
        addTableTooltips(jobTable, row -> {
            String id = jobModel.getValueAt(row, 0).toString();
            for (Map<String, String> j : jobs) {
                if (j.get("id").equals(id)) {
                    return "<html><b>" + j.get("title") + "</b><br>📍 " + j.get("location") + " | 💼 " + j.get("type") +
                           "<br>💰 " + j.get("salary") + "<br><i>" + truncate(j.get("description"), 80) + "</i></html>";
                }
            }
            return null;
        });

        Runnable refreshJobs = () -> {
            jobModel.setRowCount(0);
            for (Map<String, String> j : jobs) {
                if (!"true".equals(j.get("approved"))) continue;
                jobModel.addRow(new Object[]{j.get("id"), j.get("title"), j.get("company"), j.get("location"), j.get("type"), j.get("salary")});
            }
        };
        refreshJobs.run();

        JPanel searchBar = createSearchFilterBar(jobModel, jobTable, refreshJobs);
        jobsPanel.add(searchBar, BorderLayout.NORTH);

        JPanel jobBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        jobBtns.setOpaque(false);
        JButton viewBtn = createStyledButton("View Details", PRIMARY, Color.WHITE); viewBtn.setPreferredSize(new Dimension(140, 40));
        JButton applyBtn = createStyledButton("Apply", ACCENT, Color.WHITE); applyBtn.setPreferredSize(new Dimension(120, 40));
        JButton exportBtn = createStyledButton("📥 CSV", darkMode ? new Color(55,65,81) : new Color(226,232,240), TEXT_PRIMARY); exportBtn.setPreferredSize(new Dimension(90, 40));
        jobBtns.add(exportBtn); jobBtns.add(viewBtn); jobBtns.add(applyBtn);

        exportBtn.addActionListener(e -> exportTableToCSV(jobTable, "jobs_export"));

        viewBtn.addActionListener(e -> {
            int row = jobTable.getSelectedRow();
            if (row < 0) { showMsg("Select a job first"); return; }
            String id = jobModel.getValueAt(row, 0).toString();
            for (Map<String, String> j : jobs) {
                if (j.get("id").equals(id)) { showJobDetailSidePanel(jobsPanel, j); break; }
            }
        });

        applyBtn.addActionListener(e -> {
            int row = jobTable.getSelectedRow();
            if (row < 0) { showMsg("Select a job first"); return; }
            String jobId = jobModel.getValueAt(row, 0).toString();
            for (Map<String, String> a : applications) {
                if (a.get("jobId").equals(jobId) && a.get("seeker").equals(currentUser)) { showMsg("Already applied!"); return; }
            }
            Map<String, String> app = new HashMap<>();
            app.put("jobId", jobId); app.put("seeker", currentUser); app.put("seekerName", sk.get("name"));
            app.put("jobTitle", jobModel.getValueAt(row, 1).toString()); app.put("company", jobModel.getValueAt(row, 2).toString());
            app.put("status", "Applied");
            applications.add(app); saveData();
            addNotification("Applied to " + jobModel.getValueAt(row, 1).toString());
            showMsg("✓ Application submitted successfully!");
        });

        JScrollPane jobsScrollPane = new JScrollPane(jobTable);
        jobsScrollPane.setOpaque(false); jobsScrollPane.getViewport().setOpaque(false);
        jobsPanel.add(jobsScrollPane, BorderLayout.CENTER);
        jobsPanel.add(jobBtns, BorderLayout.SOUTH);
        contentPanel.add(jobsPanel, "browseJobs");

        // My Applications (with status timeline)
        JPanel appsPanel = new JPanel(new BorderLayout());
        appsPanel.setOpaque(false);
        appsPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        DefaultTableModel appModel = new DefaultTableModel(new String[]{"Job Title", "Company", "Status"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable appTable = createStyledTable(appModel);
        appTable.getColumnModel().getColumn(2).setCellRenderer(new StatusCellRenderer());
        addColumnSorting(appTable, appModel);

        Runnable refreshApps = () -> {
            appModel.setRowCount(0);
            for (Map<String, String> a : applications) {
                if (a.get("seeker").equals(currentUser))
                    appModel.addRow(new Object[]{a.get("jobTitle"), a.get("company"), a.get("status")});
            }
        };
        refreshApps.run();

        appsPanel.addComponentListener(new ComponentAdapter() {
            @Override public void componentShown(ComponentEvent e) { refreshApps.run(); }
        });

        // Timeline panel shown when row selected
        StatusTimelinePanel timelinePanel = new StatusTimelinePanel("Applied");
        timelinePanel.setMaximumSize(new Dimension(500, 70));

        JPanel appsBottom = new JPanel(new BorderLayout());
        appsBottom.setOpaque(false);

        JPanel timelineWrapper = new JPanel(new FlowLayout(FlowLayout.CENTER));
        timelineWrapper.setOpaque(false);
        timelineWrapper.add(timelinePanel);
        appsBottom.add(timelineWrapper, BorderLayout.CENTER);

        JPanel appBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        appBtns.setOpaque(false);
        JButton appExportBtn = createStyledButton("📥 CSV", darkMode ? new Color(55,65,81) : new Color(226,232,240), TEXT_PRIMARY);
        appExportBtn.setPreferredSize(new Dimension(90, 36));
        appExportBtn.addActionListener(e -> exportTableToCSV(appTable, "my_applications"));
        appBtns.add(appExportBtn);
        appsBottom.add(appBtns, BorderLayout.EAST);

        appTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && appTable.getSelectedRow() >= 0) {
                String status = appModel.getValueAt(appTable.getSelectedRow(), 2).toString();
                timelineWrapper.removeAll();
                StatusTimelinePanel tp = new StatusTimelinePanel(status);
                tp.setPreferredSize(new Dimension(400, 70));
                timelineWrapper.add(tp);
                timelineWrapper.revalidate(); timelineWrapper.repaint();
            }
        });

        JPanel searchApps = createSearchFilterBar(appModel, appTable, refreshApps);

        JScrollPane appsScrollPane = new JScrollPane(appTable);
        appsScrollPane.setOpaque(false); appsScrollPane.getViewport().setOpaque(false);
        appsPanel.add(searchApps, BorderLayout.NORTH);
        appsPanel.add(appsScrollPane, BorderLayout.CENTER);
        appsPanel.add(appsBottom, BorderLayout.SOUTH);
        contentPanel.add(appsPanel, "myApplications");

        // Profile
        JPanel profilePanel = new JPanel(new GridBagLayout());
        profilePanel.setOpaque(false);
        JPanel profCard = createCard();
        profCard.setLayout(new BoxLayout(profCard, BoxLayout.Y_AXIS));
        profCard.setPreferredSize(new Dimension(500, 620));

        // Avatar at top
        JPanel avatarCenter = new JPanel(new FlowLayout(FlowLayout.CENTER));
        avatarCenter.setOpaque(false);
        avatarCenter.add(createAvatarInitials(sk.get("name"), PRIMARY, 64));
        profCard.add(avatarCenter);
        profCard.add(Box.createVerticalStrut(8));

        JTextField pName = createStyledField(""); pName.setText(sk.get("name")); pName.setMaximumSize(new Dimension(400, 42)); pName.setAlignmentX(Component.CENTER_ALIGNMENT);
        JTextField pEmail = createStyledField(""); pEmail.setText(sk.get("email")); pEmail.setMaximumSize(new Dimension(400, 42)); pEmail.setAlignmentX(Component.CENTER_ALIGNMENT);
        JTextField pPhone = createStyledField("Phone"); pPhone.setText(sk.getOrDefault("phone", "")); pPhone.setMaximumSize(new Dimension(400, 42)); pPhone.setAlignmentX(Component.CENTER_ALIGNMENT);
        JTextField pSkills = createStyledField("Skills"); pSkills.setText(sk.getOrDefault("skills", "")); pSkills.setMaximumSize(new Dimension(400, 42)); pSkills.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Password change
        JPanel passChangeContainer = createPasswordFieldWithToggle("New Password (leave blank to keep)", PRIMARY);
        passChangeContainer.setMaximumSize(new Dimension(400, 42)); passChangeContainer.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel profTitle = new JLabel("👤 My Profile"); profTitle.setFont(FONT_HEADING); profTitle.setForeground(PRIMARY); profTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel resumeLabel = new JLabel("📎 Resume: " + sk.getOrDefault("resume", "None")); resumeLabel.setFont(FONT_SMALL); resumeLabel.setForeground(TEXT_SECONDARY); resumeLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Drag and Drop Resume Panel
        JPanel dropZone = new JPanel() {
            boolean dragOver = false;
            {
                setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
                setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createDashedBorder(PRIMARY, 2, 6, 4, true),
                    BorderFactory.createEmptyBorder(12, 20, 12, 20)));
                setOpaque(false);
                setMaximumSize(new Dimension(400, 80));
                setAlignmentX(Component.CENTER_ALIGNMENT);

                setTransferHandler(new TransferHandler() {
                    @Override public boolean canImport(TransferSupport support) {
                        return support.isDataFlavorSupported(java.awt.datatransfer.DataFlavor.javaFileListFlavor);
                    }
                    @Override public boolean importData(TransferSupport support) {
                        try {
                            @SuppressWarnings("unchecked")
                            java.util.List<File> files = (java.util.List<File>) support.getTransferable().getTransferData(java.awt.datatransfer.DataFlavor.javaFileListFlavor);
                            if (!files.isEmpty()) {
                                String fileName = files.get(0).getName();
                                sk.put("resume", fileName);
                                resumeLabel.setText("📎 Resume: " + fileName);
                                showMsg("✓ Resume uploaded: " + fileName);
                                saveData();
                                dragOver = false;
                                repaint();
                                return true;
                            }
                        } catch (Exception ex) { showMsg("Error uploading resume"); }
                        return false;
                    }
                });

                addMouseListener(new MouseAdapter() {
                    public void mouseEntered(MouseEvent e) { dragOver = true; repaint(); }
                    public void mouseExited(MouseEvent e) { dragOver = false; repaint(); }
                });
            }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(dragOver ? new Color(PRIMARY.getRed(), PRIMARY.getGreen(), PRIMARY.getBlue(), 20) : new Color(0,0,0,0));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        JLabel dropIcon = new JLabel("📁 Drag & drop resume here");
        dropIcon.setFont(FONT_BODY);
        dropIcon.setForeground(TEXT_SECONDARY);
        dropIcon.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel dropHint = new JLabel("or click the button below");
        dropHint.setFont(FONT_SMALL);
        dropHint.setForeground(new Color(TEXT_SECONDARY.getRed(), TEXT_SECONDARY.getGreen(), TEXT_SECONDARY.getBlue(), 150));
        dropHint.setAlignmentX(Component.CENTER_ALIGNMENT);
        dropZone.add(dropIcon);
        dropZone.add(Box.createVerticalStrut(4));
        dropZone.add(dropHint);

        JButton uploadResume = createStyledButton("📤 Upload Resume", darkMode ? new Color(55, 65, 81) : new Color(226, 232, 240), TEXT_PRIMARY);
        uploadResume.setMaximumSize(new Dimension(400, 40)); uploadResume.setAlignmentX(Component.CENTER_ALIGNMENT);
        uploadResume.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Select Resume");
            chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Documents (PDF, DOC, DOCX)", "pdf", "doc", "docx"));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                String fileName = chooser.getSelectedFile().getName();
                sk.put("resume", fileName);
                resumeLabel.setText("📎 Resume: " + fileName);
                showMsg("✓ Resume uploaded: " + fileName);
                saveData();
            }
        });

        JButton saveBtn = createStyledButton("Save Profile", PRIMARY, Color.WHITE);
        saveBtn.setMaximumSize(new Dimension(400, 48)); saveBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        saveBtn.addActionListener(e -> {
            sk.put("name", pName.getText()); sk.put("email", pEmail.getText()); sk.put("phone", pPhone.getText()); sk.put("skills", pSkills.getText());
            JPasswordField pwf = (JPasswordField) passChangeContainer.getClientProperty("passwordField");
            String newPass = new String(pwf.getPassword()).trim();
            if (!newPass.isEmpty()) sk.put("password", newPass);
            saveData(); showMsg("✓ Profile saved!");
        });

        profCard.add(profTitle); profCard.add(Box.createVerticalStrut(12));
        for (Object[] p : new Object[][]{{"Name", pName}, {"Email", pEmail}, {"Phone", pPhone}, {"Skills", pSkills}, {"Password", passChangeContainer}}) {
            JLabel l = new JLabel((String) p[0]); l.setFont(FONT_BODY_BOLD); l.setForeground(TEXT_PRIMARY); l.setAlignmentX(Component.CENTER_ALIGNMENT);
            profCard.add(l); profCard.add(Box.createVerticalStrut(4)); profCard.add((Component) p[1]); profCard.add(Box.createVerticalStrut(8));
        }
        profCard.add(resumeLabel); profCard.add(Box.createVerticalStrut(8)); profCard.add(dropZone); profCard.add(Box.createVerticalStrut(8)); profCard.add(uploadResume); profCard.add(Box.createVerticalStrut(12)); profCard.add(saveBtn);
        profilePanel.add(profCard);
        contentPanel.add(profilePanel, "profile");

        // Messages
        JPanel seekerChatPanel = createChatPanel(currentUser, "seeker", sk.get("name"), PRIMARY);
        contentPanel.add(seekerChatPanel, "messages");

        JPanel sidebarNav = createSidebarNav(navLabels, navIcons, PRIMARY, contentPanel, contentLayout, sk.get("name"));
        dashboard.add(sidebarNav, BorderLayout.WEST);
        dashboard.add(contentPanel, BorderLayout.CENTER);

        contentLayout.show(contentPanel, "browseJobs");

        mainPanel.add(dashboard, "seekerDash");
        animatedShow("seekerDash");
    }

    void showEmployerDashboard() {
        Map<String, String> employer = null;
        for (Map<String, String> emp : employers) if (emp.get("username").equals(currentUser)) employer = emp;
        if (employer == null) return;
        final Map<String, String> em = employer;

        JPanel dashboard = new AnimatedBackgroundPanel();
        dashboard.setDoubleBuffered(true);
        dashboard.setLayout(new BorderLayout());
        dashboard.add(createHeader("Employer Dashboard", em.get("name")), BorderLayout.NORTH);

        CardLayout contentLayout = new CardLayout();
        JPanel contentPanel = new JPanel(contentLayout);
        contentPanel.setOpaque(false);

        String[] navLabels = {"My Jobs", "Post Job", "Applicants", "Messages", "Profile"};
        String[] navIcons = {"📋", "➕", "👥", "💬", "👤"};

        // My Jobs
        JPanel myJobsPanel = new JPanel(new BorderLayout());
        myJobsPanel.setOpaque(false);
        myJobsPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        DefaultTableModel myJobModel = new DefaultTableModel(new String[]{"ID", "Title", "Location", "Type", "Status"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable myJobTable = createStyledTable(myJobModel);
        myJobTable.getColumnModel().getColumn(4).setCellRenderer(new StatusCellRenderer());
        addColumnSorting(myJobTable, myJobModel);

        Runnable refreshMyJobs = () -> {
            myJobModel.setRowCount(0);
            for (Map<String, String> j : jobs) {
                if (j.get("employer").equals(currentUser))
                    myJobModel.addRow(new Object[]{j.get("id"), j.get("title"), j.get("location"), j.get("type"), "true".equals(j.get("approved")) ? "✅ Approved" : "⏳ Pending"});
            }
        };
        refreshMyJobs.run();

        addTableTooltips(myJobTable, row -> {
            String id = myJobModel.getValueAt(row, 0).toString();
            for (Map<String, String> j : jobs) {
                if (j.get("id").equals(id)) return "<html><b>" + j.get("title") + "</b><br>" + truncate(j.get("description"), 100) + "</html>";
            }
            return null;
        });

        JPanel myJobsSearch = createSearchFilterBar(myJobModel, myJobTable, refreshMyJobs);
        myJobsPanel.add(myJobsSearch, BorderLayout.NORTH);

        JPanel jobActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        jobActions.setOpaque(false);
        JButton editJob = createStyledButton("✏️ Edit", WARNING, Color.WHITE); editJob.setPreferredSize(new Dimension(100, 38));
        JButton delJob = createStyledButton("🗑 Delete", DANGER, Color.WHITE); delJob.setPreferredSize(new Dimension(110, 38));
        JButton expJob = createStyledButton("📥 CSV", darkMode ? new Color(55,65,81) : new Color(226,232,240), TEXT_PRIMARY); expJob.setPreferredSize(new Dimension(90, 38));
        jobActions.add(expJob); jobActions.add(editJob); jobActions.add(delJob);

        expJob.addActionListener(e -> exportTableToCSV(myJobTable, "my_jobs"));

        delJob.addActionListener(e -> {
            int row = myJobTable.getSelectedRow();
            if (row < 0) return;
            if (!showConfirm("Delete Job", "Are you sure you want to delete this job posting?")) return;
            String id = myJobModel.getValueAt(row, 0).toString();
            jobs.removeIf(j -> j.get("id").equals(id));
            saveData(); refreshMyJobs.run();
            showMsg("✓ Job deleted successfully");
        });
        editJob.addActionListener(e -> {
            int row = myJobTable.getSelectedRow();
            if (row < 0) return;
            String id = myJobModel.getValueAt(row, 0).toString();
            for (Map<String, String> j : jobs) {
                if (j.get("id").equals(id)) {
                    StyledInputDialog dlg = new StyledInputDialog(this, "Edit Job", "Job Title:", j.get("title"), WARNING);
                    dlg.setVisible(true);
                    String newTitle = dlg.getResult();
                    if (newTitle != null) { j.put("title", newTitle); saveData(); refreshMyJobs.run(); }
                    break;
                }
            }
        });

        JScrollPane myJobsScrollPane = new JScrollPane(myJobTable);
        myJobsScrollPane.setOpaque(false); myJobsScrollPane.getViewport().setOpaque(false);
        myJobsPanel.add(myJobsScrollPane, BorderLayout.CENTER);
        myJobsPanel.add(jobActions, BorderLayout.SOUTH);
        contentPanel.add(myJobsPanel, "myJobs");

        // Post Job
        JPanel postPanel = new JPanel(new GridBagLayout());
        postPanel.setOpaque(false);
        JPanel postCard = createCard();
        postCard.setLayout(new BoxLayout(postCard, BoxLayout.Y_AXIS));
        postCard.setPreferredSize(new Dimension(500, 500));

        JTextField tTitle = createStyledField("Job Title"); tTitle.setMaximumSize(new Dimension(400, 42)); tTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        JTextField tLoc = createStyledField("Location"); tLoc.setMaximumSize(new Dimension(400, 42)); tLoc.setAlignmentX(Component.CENTER_ALIGNMENT);
        JTextField tSalary = createStyledField("Salary"); tSalary.setMaximumSize(new Dimension(400, 42)); tSalary.setAlignmentX(Component.CENTER_ALIGNMENT);

        JComboBox<String> tType = new JComboBox<>(new String[]{"Full-Time", "Part-Time", "Contract", "Internship"}) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(darkMode ? new Color(55, 65, 81) : Color.WHITE);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 10, 10));
                g2.setColor(BORDER);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 10, 10));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        tType.setFont(FONT_BODY); tType.setMaximumSize(new Dimension(400, 42)); tType.setAlignmentX(Component.CENTER_ALIGNMENT);
        tType.setBackground(darkMode ? new Color(55, 65, 81) : Color.WHITE); tType.setForeground(TEXT_PRIMARY);
        tType.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        tType.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setFont(FONT_BODY);
                setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
                if (isSelected) { setBackground(PRIMARY_LIGHT); setForeground(TEXT_PRIMARY); }
                else { setBackground(CARD_BG); setForeground(TEXT_PRIMARY); }
                return this;
            }
        });

        JTextArea tDesc = new JTextArea(4, 30); tDesc.setFont(FONT_BODY); tDesc.setLineWrap(true);
        tDesc.setBackground(darkMode ? new Color(55, 65, 81) : Color.WHITE); tDesc.setForeground(TEXT_PRIMARY); tDesc.setCaretColor(TEXT_PRIMARY);
        tDesc.setBorder(BorderFactory.createCompoundBorder(new LineBorder(BORDER, 1, true), BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        JScrollPane descScroll = new JScrollPane(tDesc); descScroll.setMaximumSize(new Dimension(400, 100)); descScroll.setAlignmentX(Component.CENTER_ALIGNMENT);
        descScroll.setOpaque(false); descScroll.getViewport().setOpaque(false);

        JButton postBtn = createStyledButton("📤 Post Job", ACCENT, Color.WHITE);
        postBtn.setMaximumSize(new Dimension(400, 48)); postBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        postBtn.addActionListener(e -> {
            if (tTitle.getText().trim().isEmpty()) { showMsg("Title required"); return; }
            Map<String, String> j = new HashMap<>();
            int maxId = 0; for (Map<String, String> jj : jobs) { try { int jid = Integer.parseInt(jj.get("id")); if (jid > maxId) maxId = jid; } catch (Exception ex) {} }
            j.put("id", String.valueOf(maxId + 1)); j.put("title", tTitle.getText().trim());
            j.put("company", em.get("name")); j.put("location", tLoc.getText().trim());
            j.put("type", (String) tType.getSelectedItem()); j.put("salary", tSalary.getText().trim());
            j.put("description", tDesc.getText().trim()); j.put("employer", currentUser); j.put("approved", "false");
            jobs.add(j); saveData();
            addNotification("New job posted: " + tTitle.getText().trim());
            showMsg("✓ Job posted! Pending admin approval.");
            tTitle.setText(""); tLoc.setText(""); tSalary.setText(""); tDesc.setText("");
            refreshMyJobs.run();
        });

        JLabel postTitle = new JLabel("➕ Post a New Job"); postTitle.setFont(FONT_HEADING); postTitle.setForeground(ACCENT); postTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        postCard.add(postTitle); postCard.add(Box.createVerticalStrut(18));
        for (Object[] p : new Object[][]{{"Job Title", tTitle}, {"Location", tLoc}, {"Salary", tSalary}, {"Job Type", tType}}) {
            JLabel l = new JLabel((String) p[0]); l.setFont(FONT_BODY_BOLD); l.setForeground(TEXT_PRIMARY); l.setAlignmentX(Component.CENTER_ALIGNMENT);
            postCard.add(l); postCard.add(Box.createVerticalStrut(4)); postCard.add((Component) p[1]); postCard.add(Box.createVerticalStrut(8));
        }
        JLabel dl = new JLabel("Description"); dl.setFont(FONT_BODY_BOLD); dl.setForeground(TEXT_PRIMARY); dl.setAlignmentX(Component.CENTER_ALIGNMENT);
        postCard.add(dl); postCard.add(Box.createVerticalStrut(4)); postCard.add(descScroll); postCard.add(Box.createVerticalStrut(14)); postCard.add(postBtn);
        postPanel.add(postCard);
        contentPanel.add(postPanel, "postJob");

        // View Applicants
        JPanel appPanel = new JPanel(new BorderLayout());
        appPanel.setOpaque(false);
        appPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        DefaultTableModel appModel = new DefaultTableModel(new String[]{"Applicant", "Job Title", "Status"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable appTable = createStyledTable(appModel);
        appTable.getColumnModel().getColumn(2).setCellRenderer(new StatusCellRenderer());
        addColumnSorting(appTable, appModel);

        Runnable refreshApplicants = () -> {
            appModel.setRowCount(0);
            for (Map<String, String> a : applications) {
                for (Map<String, String> j : jobs) {
                    if (j.get("id").equals(a.get("jobId")) && j.get("employer").equals(currentUser))
                        appModel.addRow(new Object[]{a.get("seekerName"), a.get("jobTitle"), a.get("status")});
                }
            }
        };
        refreshApplicants.run();

        addTableTooltips(appTable, row -> {
            String seekerName = appModel.getValueAt(row, 0).toString();
            for (Map<String, String> s : jobSeekers) {
                if (s.get("name").equals(seekerName)) {
                    return "<html><b>" + s.get("name") + "</b><br>📧 " + s.get("email") + "<br>📱 " + s.getOrDefault("phone", "N/A") +
                           "<br>🛠 " + s.getOrDefault("skills", "N/A") + "</html>";
                }
            }
            return null;
        });

        appPanel.addComponentListener(new ComponentAdapter() {
            @Override public void componentShown(ComponentEvent e) { refreshApplicants.run(); }
        });

        JPanel appSearch = createSearchFilterBar(appModel, appTable, refreshApplicants);
        appPanel.add(appSearch, BorderLayout.NORTH);

        JPanel appActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        appActions.setOpaque(false);
        JButton shortlist = createStyledButton("✅ Shortlist", SUCCESS, Color.WHITE); shortlist.setPreferredSize(new Dimension(130, 38));
        JButton reject = createStyledButton("✗ Reject", DANGER, Color.WHITE); reject.setPreferredSize(new Dimension(120, 38));
        JButton expApps = createStyledButton("📥 CSV", darkMode ? new Color(55,65,81) : new Color(226,232,240), TEXT_PRIMARY); expApps.setPreferredSize(new Dimension(90, 38));
        appActions.add(expApps); appActions.add(shortlist); appActions.add(reject);

        expApps.addActionListener(e -> exportTableToCSV(appTable, "applicants"));
        shortlist.addActionListener(e -> { updateAppStatus(appTable, appModel, "Shortlisted"); addNotification("Applicant shortlisted"); });
        reject.addActionListener(e -> {
            int row = appTable.getSelectedRow();
            if (row < 0) return;
            if (!showConfirm("Reject Application", "Are you sure you want to reject this application?")) return;
            updateAppStatus(appTable, appModel, "Rejected");
        });
        JScrollPane appScrollPane = new JScrollPane(appTable);
        appScrollPane.setOpaque(false); appScrollPane.getViewport().setOpaque(false);
        appPanel.add(appScrollPane, BorderLayout.CENTER);
        appPanel.add(appActions, BorderLayout.SOUTH);
        contentPanel.add(appPanel, "applicants");

        // Employer Profile
        JPanel empProfilePanel = new JPanel(new GridBagLayout());
        empProfilePanel.setOpaque(false);
        JPanel empProfCard = createCard();
        empProfCard.setLayout(new BoxLayout(empProfCard, BoxLayout.Y_AXIS));
        empProfCard.setPreferredSize(new Dimension(500, 400));

        JPanel empAvatarCenter = new JPanel(new FlowLayout(FlowLayout.CENTER));
        empAvatarCenter.setOpaque(false);
        empAvatarCenter.add(createAvatarInitials(em.get("name"), ACCENT, 64));
        empProfCard.add(empAvatarCenter);
        empProfCard.add(Box.createVerticalStrut(8));

        JLabel empProfTitle = new JLabel("🏢 Company Profile");
        empProfTitle.setFont(FONT_HEADING); empProfTitle.setForeground(ACCENT); empProfTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        empProfCard.add(empProfTitle); empProfCard.add(Box.createVerticalStrut(12));

        JTextField empNameField = createStyledField("Company Name"); empNameField.setText(em.get("name")); empNameField.setMaximumSize(new Dimension(400, 42)); empNameField.setAlignmentX(Component.CENTER_ALIGNMENT);
        JTextField empEmailField = createStyledField("Email"); empEmailField.setText(em.get("email")); empEmailField.setMaximumSize(new Dimension(400, 42)); empEmailField.setAlignmentX(Component.CENTER_ALIGNMENT);
        JPanel empPassContainer = createPasswordFieldWithToggle("New Password (leave blank to keep)", ACCENT);
        empPassContainer.setMaximumSize(new Dimension(400, 42)); empPassContainer.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton empSaveBtn = createStyledButton("Save Profile", ACCENT, Color.WHITE);
        empSaveBtn.setMaximumSize(new Dimension(400, 48)); empSaveBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        empSaveBtn.addActionListener(e -> {
            em.put("name", empNameField.getText()); em.put("email", empEmailField.getText());
            JPasswordField pwf = (JPasswordField) empPassContainer.getClientProperty("passwordField");
            String newPass = new String(pwf.getPassword()).trim();
            if (!newPass.isEmpty()) em.put("password", newPass);
            saveData(); showMsg("✓ Profile saved!");
        });

        for (Object[] p : new Object[][]{{"Company Name", empNameField}, {"Email", empEmailField}, {"Password", empPassContainer}}) {
            JLabel l = new JLabel((String) p[0]); l.setFont(FONT_BODY_BOLD); l.setForeground(TEXT_PRIMARY); l.setAlignmentX(Component.CENTER_ALIGNMENT);
            empProfCard.add(l); empProfCard.add(Box.createVerticalStrut(4)); empProfCard.add((Component) p[1]); empProfCard.add(Box.createVerticalStrut(8));
        }
        empProfCard.add(Box.createVerticalStrut(8)); empProfCard.add(empSaveBtn);
        empProfilePanel.add(empProfCard);
        contentPanel.add(empProfilePanel, "profile");

        // Messages
        JPanel empChatPanel = createChatPanel(currentUser, "employer", em.get("name"), ACCENT);
        contentPanel.add(empChatPanel, "messages");

        JPanel sidebarNav = createSidebarNav(navLabels, navIcons, ACCENT, contentPanel, contentLayout, em.get("name"));
        dashboard.add(sidebarNav, BorderLayout.WEST);
        dashboard.add(contentPanel, BorderLayout.CENTER);

        contentLayout.show(contentPanel, "myJobs");

        mainPanel.add(dashboard, "empDash");
        animatedShow("empDash");
    }

    void updateAppStatus(JTable table, DefaultTableModel model, String status) {
        int row = table.getSelectedRow();
        if (row < 0) return;
        String name = model.getValueAt(row, 0).toString();
        String jobTitle = model.getValueAt(row, 1).toString();
        for (Map<String, String> a : applications) {
            if (a.get("seekerName").equals(name) && a.get("jobTitle").equals(jobTitle)) {
                a.put("status", status); saveData(); model.setValueAt(status, row, 2); break;
            }
        }
    }

    void showAdminDashboard() {
        JPanel dashboard = new AnimatedBackgroundPanel();
        dashboard.setDoubleBuffered(true);
        dashboard.setLayout(new BorderLayout());
        dashboard.add(createHeader("Admin Dashboard", "System Administrator"), BorderLayout.NORTH);

        CardLayout contentLayout = new CardLayout();
        JPanel contentPanel = new JPanel(contentLayout);
        contentPanel.setOpaque(false);

        String[] navLabels = {"Overview", "Manage Jobs", "Manage Users"};
        String[] navIcons = {"📊", "🛠", "👥"};

        // Overview
        JPanel overview = new JPanel(new GridBagLayout());
        overview.setOpaque(false);
        JPanel statsRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 20));
        statsRow.setOpaque(false);
        statsRow.add(createAnimatedStatCard("👤 Job Seekers", jobSeekers.size(), PRIMARY));
        statsRow.add(createAnimatedStatCard("🏢 Employers", employers.size(), ACCENT));
        statsRow.add(createAnimatedStatCard("📋 Total Jobs", jobs.size(), WARNING));
        statsRow.add(createAnimatedStatCard("📄 Applications", applications.size(), new Color(139, 92, 246)));
        overview.add(statsRow);
        contentPanel.add(overview, "overview");

        // Manage Jobs
        JPanel manageJobs = new JPanel(new BorderLayout());
        manageJobs.setOpaque(false);
        manageJobs.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        DefaultTableModel jm = new DefaultTableModel(new String[]{"ID", "Title", "Company", "Status"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable jt = createStyledTable(jm);
        jt.getColumnModel().getColumn(3).setCellRenderer(new StatusCellRenderer());
        addColumnSorting(jt, jm);

        Runnable refreshAdminJobs = () -> {
            jm.setRowCount(0);
            for (Map<String, String> j : jobs)
                jm.addRow(new Object[]{j.get("id"), j.get("title"), j.get("company"), "true".equals(j.get("approved")) ? "✅ Approved" : "⏳ Pending"});
        };
        refreshAdminJobs.run();

        JPanel adminSearch = createSearchFilterBar(jm, jt, refreshAdminJobs);
        manageJobs.add(adminSearch, BorderLayout.NORTH);

        JPanel adminActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        adminActions.setOpaque(false);
        JButton approveBtn = createStyledButton("✅ Approve", SUCCESS, Color.WHITE); approveBtn.setPreferredSize(new Dimension(130, 38));
        JButton rejectBtn = createStyledButton("❌ Reject", DANGER, Color.WHITE); rejectBtn.setPreferredSize(new Dimension(130, 38));
        JButton expAdminJobs = createStyledButton("📥 CSV", darkMode ? new Color(55,65,81) : new Color(226,232,240), TEXT_PRIMARY); expAdminJobs.setPreferredSize(new Dimension(90, 38));
        adminActions.add(expAdminJobs); adminActions.add(approveBtn); adminActions.add(rejectBtn);

        expAdminJobs.addActionListener(e -> exportTableToCSV(jt, "all_jobs"));

        approveBtn.addActionListener(e -> {
            int row = jt.getSelectedRow();
            if (row < 0) return;
            String id = jm.getValueAt(row, 0).toString();
            for (Map<String, String> j : jobs) { if (j.get("id").equals(id)) { j.put("approved", "true"); break; } }
            saveData(); refreshAdminJobs.run();
            showMsg("✓ Job approved!");
        });
        rejectBtn.addActionListener(e -> {
            int row = jt.getSelectedRow();
            if (row < 0) return;
            if (!showConfirm("Reject Job", "Are you sure you want to reject and remove this job?")) return;
            String id = jm.getValueAt(row, 0).toString();
            jobs.removeIf(j -> j.get("id").equals(id));
            saveData(); refreshAdminJobs.run();
            showMsg("✓ Job rejected and removed");
        });
        JScrollPane manageJobsScrollPane = new JScrollPane(jt);
        manageJobsScrollPane.setOpaque(false); manageJobsScrollPane.getViewport().setOpaque(false);
        manageJobs.add(manageJobsScrollPane, BorderLayout.CENTER);
        manageJobs.add(adminActions, BorderLayout.SOUTH);
        contentPanel.add(manageJobs, "manageJobs");

        // Manage Users
        JPanel manageUsers = new JPanel(new BorderLayout());
        manageUsers.setOpaque(false);
        manageUsers.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        DefaultTableModel um = new DefaultTableModel(new String[]{"Username", "Name", "Email", "Role"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable ut = createStyledTable(um);
        addColumnSorting(ut, um);

        Runnable refreshUsers = () -> {
            um.setRowCount(0);
            for (Map<String, String> s : jobSeekers) um.addRow(new Object[]{s.get("username"), s.get("name"), s.get("email"), "Job Seeker"});
            for (Map<String, String> emp : employers) um.addRow(new Object[]{emp.get("username"), emp.get("name"), emp.get("email"), "Employer"});
        };
        refreshUsers.run();

        manageUsers.addComponentListener(new ComponentAdapter() {
            @Override public void componentShown(ComponentEvent e) { refreshUsers.run(); }
        });

        JPanel userSearch = createSearchFilterBar(um, ut, refreshUsers);
        manageUsers.add(userSearch, BorderLayout.NORTH);

        JPanel ua = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        ua.setOpaque(false);
        JButton removeUser = createStyledButton("🗑 Remove User", DANGER, Color.WHITE); removeUser.setPreferredSize(new Dimension(150, 38));
        JButton expUsers = createStyledButton("📥 CSV", darkMode ? new Color(55,65,81) : new Color(226,232,240), TEXT_PRIMARY); expUsers.setPreferredSize(new Dimension(90, 38));
        ua.add(expUsers); ua.add(removeUser);

        expUsers.addActionListener(e -> exportTableToCSV(ut, "users"));
        removeUser.addActionListener(e -> {
            int row = ut.getSelectedRow(); if (row < 0) return;
            if (!showConfirm("Remove User", "Are you sure you want to remove this user?")) return;
            String uname = um.getValueAt(row, 0).toString();
            String role = um.getValueAt(row, 3).toString();
            if (role.equals("Job Seeker")) jobSeekers.removeIf(s -> s.get("username").equals(uname));
            else employers.removeIf(emp -> emp.get("username").equals(uname));
            saveData(); refreshUsers.run();
            showMsg("✓ User removed");
        });
        JScrollPane manageUsersScrollPane = new JScrollPane(ut);
        manageUsersScrollPane.setOpaque(false); manageUsersScrollPane.getViewport().setOpaque(false);
        manageUsers.add(manageUsersScrollPane, BorderLayout.CENTER);
        manageUsers.add(ua, BorderLayout.SOUTH);
        contentPanel.add(manageUsers, "manageUsers");

        // Set default view to "overview"
        contentLayout.show(contentPanel, "overview");

        JPanel sidebarNav = createSidebarNav(navLabels, navIcons, new Color(139, 92, 246), contentPanel, contentLayout, "Admin");
        dashboard.add(sidebarNav, BorderLayout.WEST);
        dashboard.add(contentPanel, BorderLayout.CENTER);

        mainPanel.add(dashboard, "adminDash");
        animatedShow("adminDash");
    }

    JPanel createAnimatedStatCard(String label, int targetValue, Color color) {
        JLabel valueLabel = new JLabel("0");
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 40));
        valueLabel.setForeground(color);
        valueLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        Timer counter = new Timer(40, null);
        int[] current = {0};
        counter.addActionListener(e -> {
            current[0]++;
            if (current[0] >= targetValue) { current[0] = targetValue; counter.stop(); }
            valueLabel.setText(String.valueOf(current[0]));
        });
        Timer delay = new Timer(300, e -> counter.start());
        delay.setRepeats(false); delay.start();

        JPanel card = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0, 0, 0, darkMode ? 30 : 10));
                g2.fill(new RoundRectangle2D.Float(3, 5, getWidth() - 6, getHeight() - 5, 20, 20));
                g2.setColor(CARD_BG);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 4, getHeight() - 6, 20, 20));
                // Gradient top accent
                g2.setPaint(new GradientPaint(0, 0, color, getWidth(), 0, new Color(color.getRed(), color.getGreen(), color.getBlue(), 120)));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 4, 5, 4, 4));
                g2.dispose();
            }
        };
        card.setOpaque(false); card.setPreferredSize(new Dimension(190, 120));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(22, 20, 15, 20));

        JLabel l = new JLabel(label); l.setFont(FONT_SMALL); l.setForeground(TEXT_SECONDARY); l.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(valueLabel); card.add(Box.createVerticalStrut(6)); card.add(l);
        return card;
    }

    void showJobDialog(Map<String, String> job) {
        JDialog dialog = new JDialog(this, "Job Details", true);
        dialog.setSize(450, 380);
        dialog.setLocationRelativeTo(this);
        dialog.getContentPane().setBackground(CARD_BG);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(CARD_BG);
        content.setBorder(BorderFactory.createEmptyBorder(25, 30, 25, 30));

        JLabel title = new JLabel(job.get("title"));
        title.setFont(FONT_HEADING); title.setForeground(PRIMARY); title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel company = new JLabel("🏢 " + job.get("company"));
        company.setFont(FONT_BODY); company.setForeground(TEXT_PRIMARY); company.setAlignmentX(Component.LEFT_ALIGNMENT);

        String[][] details = {{"📍 Location", job.get("location")}, {"💼 Type", job.get("type")}, {"💰 Salary", job.get("salary")}};
        content.add(title); content.add(Box.createVerticalStrut(8)); content.add(company); content.add(Box.createVerticalStrut(16));

        JSeparator sep = new JSeparator(); sep.setForeground(BORDER); sep.setAlignmentX(Component.LEFT_ALIGNMENT); sep.setMaximumSize(new Dimension(400, 1));
        content.add(sep); content.add(Box.createVerticalStrut(16));

        for (String[] d : details) {
            JLabel l = new JLabel(d[0] + ":  " + d[1]);
            l.setFont(FONT_BODY); l.setForeground(TEXT_PRIMARY); l.setAlignmentX(Component.LEFT_ALIGNMENT);
            content.add(l); content.add(Box.createVerticalStrut(8));
        }

        content.add(Box.createVerticalStrut(8));
        JLabel descLabel = new JLabel("Description"); descLabel.setFont(FONT_BODY_BOLD); descLabel.setForeground(TEXT_PRIMARY); descLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(descLabel); content.add(Box.createVerticalStrut(4));
        JTextArea descArea = new JTextArea(job.get("description"));
        descArea.setFont(FONT_BODY); descArea.setForeground(TEXT_SECONDARY); descArea.setBackground(CARD_BG);
        descArea.setLineWrap(true); descArea.setWrapStyleWord(true); descArea.setEditable(false);
        descArea.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(descArea);

        dialog.add(content);
        dialog.setVisible(true);
    }

    JPanel createHeader(String title, String subtitle) {
        JPanel header = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new GradientPaint(0, 0, PRIMARY, getWidth(), 0, new Color(99, 102, 241)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        header.setPreferredSize(new Dimension(0, 70));
        header.setBorder(BorderFactory.createEmptyBorder(12, 25, 12, 25));

        JPanel leftCol = new JPanel();
        leftCol.setLayout(new BoxLayout(leftCol, BoxLayout.Y_AXIS));
        leftCol.setOpaque(false);
        JLabel t = new JLabel(title); t.setFont(new Font("Segoe UI", Font.BOLD, 20)); t.setForeground(Color.WHITE);
        JLabel s = new JLabel(subtitle); s.setFont(FONT_SMALL); s.setForeground(new Color(255, 255, 255, 180));
        leftCol.add(t); leftCol.add(s);
        header.add(leftCol, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 10));
        right.setOpaque(false);

        JButton themeBtn = new JButton(darkMode ? "☀ Light" : "🌙 Dark") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, getModel().isRollover() ? 50 : 30));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        themeBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        themeBtn.setForeground(Color.WHITE);
        themeBtn.setContentAreaFilled(false); themeBtn.setBorderPainted(false); themeBtn.setFocusPainted(false);
        themeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        themeBtn.setPreferredSize(new Dimension(120, 40));
        themeBtn.addActionListener(e -> { darkMode = !darkMode; applyTheme(); rebuildAndShowDashboard(); });

        // Shortcuts help button
        JButton helpBtn = new JButton("Shortcuts") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, getModel().isRollover() ? 50 : 30));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        helpBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        helpBtn.setForeground(Color.WHITE);
        helpBtn.setContentAreaFilled(false); helpBtn.setBorderPainted(false); helpBtn.setFocusPainted(false);
        helpBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        helpBtn.setPreferredSize(new Dimension(120, 40));
        helpBtn.setToolTipText("Keyboard Shortcuts (Ctrl+/)");
        helpBtn.addActionListener(e -> showShortcutsHelp());

        JButton logout = createStyledButton("Logout", new Color(255, 255, 255, 40), Color.WHITE);
        logout.setPreferredSize(new Dimension(120, 40));
        logout.addActionListener(e -> { currentUser = null; currentRole = null; unreadCount = 0; notifications.clear(); animatedShow("roleSelect"); });

        right.add(helpBtn); right.add(themeBtn); right.add(logout);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    void rebuildAndShowDashboard() {
        rebuildUI();
        if ("seeker".equals(currentRole)) showSeekerDashboard();
        else if ("employer".equals(currentRole)) showEmployerDashboard();
        else if ("admin".equals(currentRole)) showAdminDashboard();
    }

    // ─── Rich Tooltip on Table Rows ───
    interface TooltipProvider { String getTooltip(int row); }

    void addTableTooltips(JTable table, TooltipProvider provider) {
        table.addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row >= 0 && row < table.getRowCount()) {
                    String tip = provider.getTooltip(row);
                    table.setToolTipText(tip);
                } else {
                    table.setToolTipText(null);
                }
            }
        });
    }

    static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max) + "..." : s;
    }

    // ─── Styled Table ───
    JTable createStyledTable(DefaultTableModel model) {
        JTable table = new JTable(model) {
            int hoverRow = -1;
            {
                addMouseMotionListener(new MouseMotionAdapter() {
                    @Override public void mouseMoved(MouseEvent e) {
                        int row = rowAtPoint(e.getPoint());
                        if (row != hoverRow) { hoverRow = row; repaint(); }
                    }
                });
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseExited(MouseEvent e) { hoverRow = -1; repaint(); }
                });
            }
            @Override public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
                Component c = super.prepareRenderer(renderer, row, column);
                if (!isRowSelected(row)) {
                    if (row == hoverRow) c.setBackground(darkMode ? new Color(45, 55, 72) : new Color(237, 242, 252));
                    else c.setBackground(row % 2 == 0 ? CARD_BG : (darkMode ? new Color(37, 47, 61) : new Color(248, 250, 252)));
                }
                return c;
            }
        };
        table.setFont(FONT_BODY);
        table.setForeground(TEXT_PRIMARY);
        table.setBackground(CARD_BG);
        table.setRowHeight(40);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(PRIMARY_LIGHT);
        table.setSelectionForeground(TEXT_PRIMARY);
        table.setGridColor(BORDER);

        // Gradient header
        table.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel label = new JLabel(value != null ? value.toString() : "") {
                    @Override protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        Color start = darkMode ? new Color(31, 41, 55) : new Color(241, 245, 249);
                        Color end = darkMode ? new Color(40, 50, 70) : new Color(226, 232, 240);
                        g2.setPaint(new GradientPaint(0, 0, start, 0, getHeight(), end));
                        g2.fillRect(0, 0, getWidth(), getHeight());
                        g2.dispose();
                        super.paintComponent(g);
                    }
                };
                label.setFont(FONT_BODY_BOLD);
                label.setForeground(TEXT_SECONDARY);
                label.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 2, 0, BORDER),
                    BorderFactory.createEmptyBorder(0, 14, 0, 14)
                ));
                label.setOpaque(false);
                label.setPreferredSize(new Dimension(0, 44));
                return label;
            }
        });

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                if (t.getRowCount() == 0) {
                    JPanel emptyPanel = new JPanel(new GridBagLayout());
                    emptyPanel.setOpaque(false);
                    return emptyPanel;
                }
                super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
                setForeground(TEXT_PRIMARY);
                if (!sel) setBackground(r % 2 == 0 ? CARD_BG : (darkMode ? new Color(37, 47, 61) : new Color(248, 250, 252)));
                return this;
            }
        });

        table.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { checkEmpty(table, model); }
        });
        model.addTableModelListener(e -> {
            if (e.getType() == javax.swing.event.TableModelEvent.INSERT || e.getType() == javax.swing.event.TableModelEvent.DELETE || e.getFirstRow() == javax.swing.event.TableModelEvent.HEADER_ROW) {
                SwingUtilities.invokeLater(() -> {
                    try { checkEmpty(table, model); } catch (Exception ex) { /* ignore during batch updates */ }
                });
            }
        });

        return table;
    }

    void checkEmpty(JTable table, DefaultTableModel model) {
        try {
            Container parent = table.getParent();
            if (parent == null) return;
            // Guard: don't replace view while search filtering is in progress
            if (parent instanceof JViewport) {
                Component currentView = ((JViewport) parent).getView();
                if (currentView != table && model.getRowCount() > 0) {
                    ((JViewport) parent).setView(table);
                    return;
                }
            }
            for (Component c : parent.getComponents()) {
                if (c instanceof JPanel && "emptyOverlay".equals(c.getName())) parent.remove(c);
            }
            if (model.getRowCount() == 0) {
                JPanel overlay = new JPanel(new GridBagLayout());
                overlay.setName("emptyOverlay");
                overlay.setOpaque(false);

                // Beautiful empty state card with illustration
                JPanel emptyCard = new JPanel() {
                    float anim = 0f;
                    Timer floatTimer = new Timer(30, e -> { anim += 0.04f; repaint(); });
                    { floatTimer.start(); }
                    @Override protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        // Soft shadow
                        g2.setColor(new Color(0, 0, 0, darkMode ? 25 : 10));
                        g2.fill(new RoundRectangle2D.Float(4, 6, getWidth() - 8, getHeight() - 8, 24, 24));
                        // Card bg
                        g2.setColor(CARD_BG);
                        g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 6, getHeight() - 8, 24, 24));
                        // Soft gradient accent at top
                        g2.setPaint(new GradientPaint(0, 0, new Color(PRIMARY.getRed(), PRIMARY.getGreen(), PRIMARY.getBlue(), 15), getWidth(), 0, new Color(99, 102, 241, 10)));
                        g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 6, 60, 24, 24));
                        g2.fillRect(0, 30, getWidth() - 6, 30);
                        // Floating circles decoration
                        float offset = (float) Math.sin(anim) * 5;
                        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.06f));
                        g2.setColor(PRIMARY);
                        g2.fillOval(20, (int)(25 + offset), 40, 40);
                        g2.fillOval(getWidth() - 70, (int)(30 - offset), 35, 35);
                        g2.fillOval(getWidth() / 2 - 15, (int)(15 + offset * 0.7f), 25, 25);
                        g2.dispose();
                    }
                };
                emptyCard.setOpaque(false);
                emptyCard.setPreferredSize(new Dimension(280, 200));
                emptyCard.setLayout(new BoxLayout(emptyCard, BoxLayout.Y_AXIS));
                emptyCard.setBorder(BorderFactory.createEmptyBorder(30, 30, 25, 30));

                // Animated floating icon
                JPanel iconWrapper = new JPanel() {
                    float bobAnim = 0f;
                    Timer bobTimer = new Timer(40, e -> { bobAnim += 0.06f; repaint(); });
                    { bobTimer.start(); }
                    @Override protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        float yOff = (float) Math.sin(bobAnim) * 4;
                        // Soft shadow under icon
                        float shadowScale = 0.8f + (float) Math.sin(bobAnim) * 0.1f;
                        g2.setColor(new Color(0, 0, 0, 15));
                        int sw = (int)(40 * shadowScale);
                        g2.fillOval((getWidth() - sw) / 2, getHeight() - 10, sw, 6);
                        // Icon
                        g2.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 44));
                        String emoji = "📭";
                        FontMetrics fm = g2.getFontMetrics();
                        g2.drawString(emoji, (getWidth() - fm.stringWidth(emoji)) / 2, (int)(getHeight() / 2 + 10 + yOff));
                        g2.dispose();
                    }
                };
                iconWrapper.setOpaque(false);
                iconWrapper.setPreferredSize(new Dimension(280, 65));
                iconWrapper.setMaximumSize(new Dimension(280, 65));
                iconWrapper.setAlignmentX(Component.CENTER_ALIGNMENT);

                JLabel emptyText = new JLabel("Nothing here yet");
                emptyText.setFont(new Font("Segoe UI", Font.BOLD, 16));
                emptyText.setForeground(TEXT_PRIMARY);
                emptyText.setAlignmentX(Component.CENTER_ALIGNMENT);

                JLabel emptyHint = new JLabel("Items will appear here once added");
                emptyHint.setFont(FONT_SMALL);
                emptyHint.setForeground(new Color(TEXT_SECONDARY.getRed(), TEXT_SECONDARY.getGreen(), TEXT_SECONDARY.getBlue(), 180));
                emptyHint.setAlignmentX(Component.CENTER_ALIGNMENT);

                // Decorative dots
                JPanel dots = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
                dots.setOpaque(false);
                dots.setMaximumSize(new Dimension(280, 16));
                for (int di = 0; di < 3; di++) {
                    Color dotColor = new Color(PRIMARY.getRed(), PRIMARY.getGreen(), PRIMARY.getBlue(), 60 + di * 40);
                    JPanel dot = new JPanel() {
                        @Override protected void paintComponent(Graphics g) {
                            Graphics2D g2 = (Graphics2D) g.create();
                            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                            g2.setColor(dotColor);
                            g2.fillOval(0, 0, 6, 6);
                            g2.dispose();
                        }
                    };
                    dot.setOpaque(false);
                    dot.setPreferredSize(new Dimension(6, 6));
                    dots.add(dot);
                }

                emptyCard.add(iconWrapper);
                emptyCard.add(Box.createVerticalStrut(8));
                emptyCard.add(emptyText);
                emptyCard.add(Box.createVerticalStrut(6));
                emptyCard.add(emptyHint);
                emptyCard.add(Box.createVerticalStrut(10));
                emptyCard.add(dots);

                overlay.add(emptyCard);
                if (parent instanceof JViewport) { ((JViewport) parent).setView(overlay); }
            } else {
                if (parent instanceof JViewport && ((JViewport) parent).getView() != table) ((JViewport) parent).setView(table);
            }
        } catch (Exception ex) {
            // Silently handle layout issues during table refresh
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new JobPortalSystem().setVisible(true));
    }
}
