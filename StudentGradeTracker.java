import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.regex.Pattern;

public class StudentGradeTracker extends JFrame {
    // Dark navy + charcoal + gold theme inspired by HotelReservation.java.
    private static final Color NAVY = new Color(12, 16, 25);       // Main background
    private static final Color NAVY_DARK = new Color(24, 31, 45);  // Header and panels
    private static final Color TEAL = new Color(255, 193, 7);      // Gold accent
    private static final Color TEAL_DARK = new Color(230, 165, 0); // Deep gold
    private static final Color PAGE = new Color(12, 16, 25);
    private static final Color WHITE = new Color(24, 31, 45);
    private static final Color TEXT = new Color(255, 255, 255);
    private static final Color MUTED = new Color(190, 201, 218);
    private static final Color LINE = new Color(54, 65, 82);
    private static final Color RED = new Color(220, 80, 80);

    private final String FILE_NAME = "student_records.txt";
    private final ArrayList<Student> students = new ArrayList<>();
    private final CardLayout pageLayout = new CardLayout();
    private JPanel pageHolder;
    private JButton dashboardNav, recordsNav;
    private JTextField nameField, marksField, searchField;
    private JTable table;
    private DefaultTableModel model;
    private TableRowSorter<DefaultTableModel> sorter;
    private JLabel totalValue, averageValue, highestValue, lowestValue;
    private JLabel dashboardMessage;
    private int editingIndex = -1;

    private static class Student {
        String name;
        int marks;
        Student(String name, int marks) { this.name = name; this.marks = marks; }
    }

    public StudentGradeTracker() {
        setTitle("Student Grade Tracker");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1180, 760);
        setMinimumSize(new Dimension(980, 650));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(PAGE);

        add(createHeader(), BorderLayout.NORTH);
        add(createSidebar(), BorderLayout.WEST);

        pageHolder = new JPanel(pageLayout);
        pageHolder.setBackground(PAGE);
        pageHolder.add(createDashboardPage(), "DASHBOARD");
        pageHolder.add(createStudentRecordsPage(), "RECORDS");
        add(pageHolder, BorderLayout.CENTER);

        loadRecords();
        refreshTable();
        refreshSummary();
        showPage("DASHBOARD");
        setVisible(true);
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(NAVY_DARK);
        header.setBorder(new EmptyBorder(17, 25, 17, 25));
        JLabel title = new JLabel("STUDENT GRADE TRACKER");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(WHITE);
        JLabel subtitle = new JLabel("ACADEMIC PERFORMANCE MANAGEMENT SYSTEM");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        subtitle.setForeground(MUTED);
        JPanel brand = new JPanel();
        brand.setOpaque(false);
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        brand.add(title);
        brand.add(Box.createVerticalStrut(3));
        brand.add(subtitle);
        header.add(brand, BorderLayout.WEST);
        return header;
    }

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setBackground(NAVY);
        sidebar.setPreferredSize(new Dimension(215, 0));
        sidebar.setBorder(new EmptyBorder(27, 14, 20, 14));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));

        JLabel menuTitle = new JLabel("MAIN MENU");
        menuTitle.setFont(new Font("Segoe UI", Font.BOLD, 11));
        menuTitle.setForeground(TEAL);
        menuTitle.setBorder(new EmptyBorder(0, 10, 17, 0));
        menuTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(menuTitle);

        dashboardNav = navButton("Dashboard");
        recordsNav = navButton("Student Records");
        JButton exportNav = navButton("Export Report");

        sidebar.add(dashboardNav);
        sidebar.add(Box.createVerticalStrut(9));
        sidebar.add(recordsNav);
        sidebar.add(Box.createVerticalStrut(9));
        sidebar.add(exportNav);
        sidebar.add(Box.createVerticalGlue());

        dashboardNav.addActionListener(e -> showPage("DASHBOARD"));
        recordsNav.addActionListener(e -> showPage("RECORDS"));
        exportNav.addActionListener(e -> exportCSV());
        return sidebar;
    }

    private JButton navButton(String text) {
        JButton button = new JButton(text);
        button.setUI(new BasicButtonUI());
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
        button.setForeground(WHITE);
        button.setBackground(NAVY_DARK);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setMaximumSize(new Dimension(190, 47));
        button.setPreferredSize(new Dimension(190, 47));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setBorder(new EmptyBorder(12, 15, 12, 8));
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return button;
    }

    private void showPage(String page) {
        pageLayout.show(pageHolder, page);
        boolean dashboard = page.equals("DASHBOARD");
        dashboardNav.setBackground(dashboard ? TEAL : NAVY_DARK);
        recordsNav.setBackground(dashboard ? NAVY_DARK : TEAL);
        dashboardNav.setForeground(dashboard ? NAVY : WHITE);
        recordsNav.setForeground(dashboard ? WHITE : NAVY);
        if (dashboard) refreshSummary();
        else refreshTable();
    }

    // ---------------- DASHBOARD PAGE ----------------
    private JPanel createDashboardPage() {
        JPanel page = new JPanel(new BorderLayout(16, 16));
        page.setBackground(PAGE);
        page.setBorder(new EmptyBorder(27, 28, 25, 28));

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel title = pageTitle("Dashboard Overview");
        JLabel sub = pageSubtitle("A quick overview of student academic performance.");
        heading.add(title);
        heading.add(Box.createVerticalStrut(5));
        heading.add(sub);
        heading.add(Box.createVerticalStrut(22));

        JPanel cards = new JPanel(new GridLayout(1, 4, 14, 0));
        cards.setOpaque(false);
        totalValue = new JLabel("0");
        averageValue = new JLabel("0.00");
        highestValue = new JLabel("0");
        lowestValue = new JLabel("0");
        cards.add(statCard("TOTAL STUDENTS", totalValue, NAVY));
        cards.add(statCard("AVERAGE MARKS", averageValue, TEAL_DARK));
        cards.add(statCard("HIGHEST MARKS", highestValue, new Color(47, 135, 91)));
        cards.add(statCard("LOWEST MARKS", lowestValue, new Color(177, 117, 55)));

        JPanel content = new JPanel(new BorderLayout(12, 12));
        content.setBackground(NAVY_DARK);
        content.setBorder(cardBorder());
        JLabel welcome = new JLabel("Welcome to Student Grade Tracker");
        welcome.setFont(new Font("Segoe UI", Font.BOLD, 19));
        welcome.setForeground(TEXT);
        JLabel description = new JLabel("Manage student information and review academic results in one place.");
        description.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        description.setForeground(MUTED);

        JButton openRecords = primaryButton("Open Student Records", TEAL);
        openRecords.addActionListener(e -> showPage("RECORDS"));
        dashboardMessage = new JLabel("Your student summary will update automatically when records are added or edited.");
        dashboardMessage.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        dashboardMessage.setForeground(MUTED);

        JPanel welcomeText = new JPanel();
        welcomeText.setOpaque(false);
        welcomeText.setLayout(new BoxLayout(welcomeText, BoxLayout.Y_AXIS));
        welcomeText.add(welcome);
        welcomeText.add(Box.createVerticalStrut(9));
        welcomeText.add(description);
        welcomeText.add(Box.createVerticalStrut(22));
        welcomeText.add(openRecords);
        welcomeText.add(Box.createVerticalStrut(20));
        welcomeText.add(dashboardMessage);
        content.add(welcomeText, BorderLayout.NORTH);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(heading, BorderLayout.NORTH);
        top.add(cards, BorderLayout.CENTER);
        page.add(top, BorderLayout.NORTH);
        page.add(content, BorderLayout.CENTER);
        return page;
    }

    // ---------------- STUDENT RECORDS PAGE ----------------
    private JPanel createStudentRecordsPage() {
        JPanel page = new JPanel(new BorderLayout(14, 14));
        page.setBackground(PAGE);
        page.setBorder(new EmptyBorder(25, 27, 22, 27));

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.add(pageTitle("Student Records"));
        heading.add(Box.createVerticalStrut(5));
        heading.add(pageSubtitle("Add, edit, search and manage student performance records."));
        heading.add(Box.createVerticalStrut(17));

        JPanel form = new JPanel(new BorderLayout(12, 12));
        form.setBackground(NAVY_DARK);
        form.setBorder(cardBorder());
        JLabel formTitle = new JLabel("Student Registration");
        formTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        formTitle.setForeground(TEXT);
        JLabel formHint = new JLabel("Enter the student's name and marks (0 - 100)");
        formHint.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        formHint.setForeground(MUTED);
        JPanel formHeading = new JPanel();
        formHeading.setOpaque(false);
        formHeading.setLayout(new BoxLayout(formHeading, BoxLayout.Y_AXIS));
        formHeading.add(formTitle);
        formHeading.add(Box.createVerticalStrut(4));
        formHeading.add(formHint);

        nameField = new JTextField();
        marksField = new JTextField();
        styleField(nameField);
        styleField(marksField);
        JPanel fields = new JPanel(new GridLayout(1, 2, 14, 0));
        fields.setOpaque(false);
        fields.add(inputGroup("STUDENT NAME", nameField));
        fields.add(inputGroup("MARKS (0 - 100)", marksField));

        JButton add = primaryButton("Add Student", TEAL);
        JButton update = primaryButton("Update", TEAL);
        JButton delete = primaryButton("Delete", RED);
        JButton clear = primaryButton("Clear Fields", new Color(105, 119, 130));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(add); actions.add(update); actions.add(delete); actions.add(clear);
        JPanel formCenter = new JPanel(new BorderLayout(10, 12));
        formCenter.setOpaque(false);
        formCenter.add(fields, BorderLayout.CENTER);
        formCenter.add(actions, BorderLayout.SOUTH);
        form.add(formHeading, BorderLayout.NORTH);
        form.add(formCenter, BorderLayout.CENTER);

        JPanel records = new JPanel(new BorderLayout(10, 12));
        records.setBackground(NAVY_DARK);
        records.setBorder(cardBorder());
        JPanel recordsTop = new JPanel(new BorderLayout(10, 8));
        recordsTop.setOpaque(false);
        JLabel recordsTitle = new JLabel("Student Performance Records");
        recordsTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        recordsTitle.setForeground(TEXT);
        JLabel recordsSub = new JLabel("Select a row to edit or delete a student.");
        recordsSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        recordsSub.setForeground(MUTED);
        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
        labels.add(recordsTitle);
        labels.add(Box.createVerticalStrut(4));
        labels.add(recordsSub);

        searchField = new JTextField(14);
        styleField(searchField);
        searchField.setPreferredSize(new Dimension(175, 36));
        JButton search = primaryButton("Search", TEAL);
        JButton showAll = primaryButton("Show All", TEAL);
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        searchPanel.setOpaque(false);
        searchPanel.add(searchField); searchPanel.add(search); searchPanel.add(showAll);
        recordsTop.add(labels, BorderLayout.WEST);
        recordsTop.add(searchPanel, BorderLayout.EAST);

        model = new DefaultTableModel(new String[]{"S.No", "Student Name", "Marks", "Grade", "Result"}, 0) {
            public boolean isCellEditable(int row, int col) { return false; }
        };
        table = new JTable(model);
        table.setRowHeight(36);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setForeground(TEXT);
        table.setBackground(NAVY_DARK);
        table.setSelectionBackground(new Color(78, 65, 28));
        table.setSelectionForeground(WHITE);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(54, 65, 82));
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JTableHeader th = table.getTableHeader();
        th.setFont(new Font("Segoe UI", Font.BOLD, 13));
        th.setBackground(new Color(34, 43, 60));
        th.setForeground(TEAL);
        th.setPreferredSize(new Dimension(0, 42));
        th.setReorderingAllowed(false);
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        table.getColumnModel().getColumn(3).setCellRenderer(new GradeRenderer());
        table.getColumnModel().getColumn(4).setCellRenderer(new ResultRenderer());
        table.getColumnModel().getColumn(0).setPreferredWidth(55);
        table.getColumnModel().getColumn(1).setPreferredWidth(280);
        table.getColumnModel().getColumn(2).setPreferredWidth(100);
        table.getColumnModel().getColumn(3).setPreferredWidth(100);
        table.getColumnModel().getColumn(4).setPreferredWidth(100);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(new LineBorder(LINE));
        scroll.getViewport().setBackground(NAVY_DARK);
        records.add(recordsTop, BorderLayout.NORTH);
        records.add(scroll, BorderLayout.CENTER);

        JPanel body = new JPanel(new BorderLayout(0, 15));
        body.setOpaque(false);
        body.add(form, BorderLayout.NORTH);
        body.add(records, BorderLayout.CENTER);
        page.add(heading, BorderLayout.NORTH);
        page.add(body, BorderLayout.CENTER);

        add.addActionListener(e -> addStudent());
        update.addActionListener(e -> updateStudent());
        delete.addActionListener(e -> deleteStudent());
        clear.addActionListener(e -> clearFields());
        search.addActionListener(e -> searchStudents());
        showAll.addActionListener(e -> showAllRecords());
        nameField.addActionListener(e -> marksField.requestFocusInWindow());
        marksField.addActionListener(e -> addStudent());
        searchField.addActionListener(e -> searchStudents());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) loadSelectedStudent();
        });
        return page;
    }

    // ---------------- COMPONENT HELPERS ----------------
    private JLabel pageTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, 25));
        label.setForeground(TEXT);
        return label;
    }

    private JLabel pageSubtitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        label.setForeground(MUTED);
        return label;
    }

    private Border cardBorder() {
        return BorderFactory.createCompoundBorder(
            new LineBorder(LINE, 1, true), new EmptyBorder(16, 17, 16, 17));
    }

    private JPanel statCard(String heading, JLabel value, Color accent) {
        JPanel card = new JPanel(new BorderLayout(5, 10));
        card.setBackground(NAVY_DARK);
        card.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(LINE, 1, true), new EmptyBorder(15, 15, 15, 15)));
        JLabel label = new JLabel(heading);
        label.setFont(new Font("Segoe UI", Font.BOLD, 10));
        label.setForeground(MUTED);
        value.setFont(new Font("Segoe UI", Font.BOLD, 27));
        value.setForeground(TEAL);
        card.add(label, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private JPanel inputGroup(String title, JTextField field) {
        JPanel panel = new JPanel(new BorderLayout(5, 6));
        panel.setOpaque(false);
        JLabel label = new JLabel(title);
        label.setFont(new Font("Segoe UI", Font.BOLD, 10));
        label.setForeground(MUTED);
        panel.add(label, BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    private void styleField(JTextField field) {
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setForeground(TEXT);
        field.setBackground(new Color(34, 43, 60));
        field.setCaretColor(TEAL);
        field.setPreferredSize(new Dimension(180, 39));
        field.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(LINE, 1, true),
            new EmptyBorder(8, 10, 8, 10)));
    }

    private JButton primaryButton(String text, Color bg) {
        JButton button = new JButton(text);
        button.setUI(new BasicButtonUI());
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setForeground((bg.equals(TEAL) || bg.equals(TEAL_DARK)) ? NAVY : WHITE);
        button.setBackground(bg);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(10, 15, 10, 15));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return button;
    }

    // ---------------- STUDENT OPERATIONS ----------------
    private String gradeFor(int marks) {
        if (marks >= 90) return "A+";
        if (marks >= 80) return "A";
        if (marks >= 70) return "B";
        if (marks >= 60) return "C";
        if (marks >= 50) return "D";
        return "F";
    }
    private String resultFor(int marks) { return marks >= 50 ? "PASS" : "FAIL"; }

    private boolean validateInput() {
        String name = nameField.getText().trim();
        String value = marksField.getText().trim();
        if (name.isEmpty() || value.isEmpty()) {
            message("Please enter student name and marks."); return false;
        }
        if (name.contains("\t") || name.contains("\n") || name.contains("\r")) {
            message("Please enter a valid student name."); return false;
        }
        try {
            int marks = Integer.parseInt(value);
            if (marks < 0 || marks > 100) {
                message("Marks must be between 0 and 100."); return false;
            }
        } catch (NumberFormatException ex) {
            message("Please enter marks as a whole number."); return false;
        }
        return true;
    }

    private void addStudent() {
        if (!validateInput()) return;
        students.add(new Student(nameField.getText().trim(), Integer.parseInt(marksField.getText().trim())));
        saveRecords(); refreshTable(); refreshSummary(); clearFields();
    }

    private void loadSelectedStudent() {
        if (table == null) return;
        int selected = table.getSelectedRow();
        if (selected < 0) return;
        editingIndex = table.convertRowIndexToModel(selected);
        Student s = students.get(editingIndex);
        nameField.setText(s.name);
        marksField.setText(String.valueOf(s.marks));
    }

    private void updateStudent() {
        if (editingIndex < 0) {
            message("Select a student row before updating."); return;
        }
        if (!validateInput()) return;
        Student s = students.get(editingIndex);
        s.name = nameField.getText().trim();
        s.marks = Integer.parseInt(marksField.getText().trim());
        saveRecords(); refreshTable(); refreshSummary(); clearFields();
    }

    private void deleteStudent() {
        int selected = table.getSelectedRow();
        if (selected < 0) { message("Select a student row to delete."); return; }
        int row = table.convertRowIndexToModel(selected);
        String studentName = students.get(row).name;
        int answer = JOptionPane.showConfirmDialog(this,
            "Delete student record for " + studentName + "?", "Confirm Delete",
            JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) {
            students.remove(row); saveRecords(); refreshTable(); refreshSummary(); clearFields();
        }
    }

    private void clearFields() {
        if (nameField == null) return;
        nameField.setText(""); marksField.setText(""); editingIndex = -1;
        if (table != null) table.clearSelection();
        nameField.requestFocusInWindow();
    }

    private void searchStudents() {
        String query = searchField.getText().trim();
        if (query.isEmpty()) { message("Enter a student name to search."); return; }
        sorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(query), 1));
        if (table.getRowCount() == 0) message("Student not found.");
    }

    private void showAllRecords() {
        searchField.setText("");
        sorter.setRowFilter(null);
    }

    private void refreshTable() {
        if (model == null) return;
        model.setRowCount(0);
        for (int i = 0; i < students.size(); i++) {
            Student s = students.get(i);
            model.addRow(new Object[]{i + 1, s.name, s.marks, gradeFor(s.marks), resultFor(s.marks)});
        }
    }

    private void refreshSummary() {
        if (totalValue == null) return;
        int count = students.size();
        if (count == 0) {
            totalValue.setText("0"); averageValue.setText("0.00");
            highestValue.setText("0"); lowestValue.setText("0");
            return;
        }
        int total = 0, high = students.get(0).marks, low = students.get(0).marks;
        for (Student s : students) {
            total += s.marks; high = Math.max(high, s.marks); low = Math.min(low, s.marks);
        }
        totalValue.setText(String.valueOf(count));
        averageValue.setText(String.format("%.2f", (double) total / count));
        highestValue.setText(String.valueOf(high));
        lowestValue.setText(String.valueOf(low));
    }

    private void message(String text) {
        JOptionPane.showMessageDialog(this, text, "Student Grade Tracker", JOptionPane.INFORMATION_MESSAGE);
    }

    // ---------------- TABLE RENDERERS ----------------
    private class GradeRenderer extends DefaultTableCellRenderer {
        public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                boolean focus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(t, value, selected, focus, row, column);
            label.setHorizontalAlignment(SwingConstants.CENTER);
            label.setFont(new Font("Segoe UI", Font.BOLD, 12));
            if (!selected) label.setForeground("F".equals(value) ? RED : TEAL);
            return label;
        }
    }

    private class ResultRenderer extends DefaultTableCellRenderer {
        public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                boolean focus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(t, value, selected, focus, row, column);
            label.setHorizontalAlignment(SwingConstants.CENTER);
            label.setFont(new Font("Segoe UI", Font.BOLD, 11));
            if (!selected) label.setForeground("PASS".equals(value) ? new Color(105, 210, 145) : RED);
            return label;
        }
    }

    // ---------------- FILE STORAGE ----------------
    private void saveRecords() {
        try (BufferedWriter writer = Files.newBufferedWriter(Paths.get(FILE_NAME), StandardCharsets.UTF_8)) {
            for (Student s : students) {
                String safeName = s.name.replace("\t", " ").replace("\r", " ").replace("\n", " ");
                writer.write(safeName + "\t" + s.marks);
                writer.newLine();
            }
        } catch (IOException ex) { message("Unable to save student records."); }
    }

    private void loadRecords() {
        Path path = Paths.get(FILE_NAME);
        if (!Files.exists(path)) return;
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] data = line.split("\t", -1);
                if (data.length != 2) continue;
                try {
                    String name = data[0].trim();
                    int marks = Integer.parseInt(data[1].trim());
                    if (!name.isEmpty() && marks >= 0 && marks <= 100) students.add(new Student(name, marks));
                } catch (NumberFormatException ignored) { }
            }
        } catch (IOException ex) { message("Unable to load saved student records."); }
    }

    private void exportCSV() {
        if (students.isEmpty()) { message("There are no student records to export."); return; }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export Student Report");
        chooser.setSelectedFile(new File("Student_Report.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) file = new File(file.getAbsolutePath() + ".csv");
        try (BufferedWriter writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            writer.write("S.No,Student Name,Marks,Grade,Result"); writer.newLine();
            for (int i = 0; i < students.size(); i++) {
                Student s = students.get(i);
                String quotedName = "\"" + s.name.replace("\"", "\"\"") + "\"";
                writer.write((i + 1) + "," + quotedName + "," + s.marks + "," + gradeFor(s.marks) + "," + resultFor(s.marks));
                writer.newLine();
            }
            message("Student report exported successfully.");
        } catch (IOException ex) { message("Unable to export CSV report."); }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
            catch (Exception ignored) { }
            new StudentGradeTracker();
        });
    }
}
