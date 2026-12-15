import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.regex.Pattern;

public class StudentGradeTracker extends JFrame {

    private JTextField nameField, marksField, searchField;
    private JTable table;
    private DefaultTableModel model;
    private TableRowSorter<DefaultTableModel> sorter;

    private JLabel totalLabel, averageLabel;
    private JLabel highestLabel, lowestLabel;

    private ArrayList<String> namesList = new ArrayList<>();
    private ArrayList<Integer> marksList = new ArrayList<>();

    private final String FILE_NAME = "student_records.txt";

    private final Color blue = new Color(35, 90, 160);
    private final Color light = new Color(240, 245, 252);

    public StudentGradeTracker() {

        setTitle("Student Grade Tracker");
        setSize(1000, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(15, 15));

        // HEADER
        JPanel header = new JPanel();
        header.setBackground(blue);
        header.setPreferredSize(new Dimension(1000, 80));

        JLabel title = new JLabel("STUDENT GRADE TRACKER");
        title.setFont(new Font("Arial", Font.BOLD, 28));
        title.setForeground(Color.WHITE);

        header.add(title);
        add(header, BorderLayout.NORTH);

        // MAIN PANEL
        JPanel main = new JPanel(new BorderLayout(15, 15));
        main.setBackground(light);
        main.setBorder(
            BorderFactory.createEmptyBorder(15, 20, 15, 20)
        );

        // STUDENT INPUT PANEL
        JPanel inputPanel = new JPanel(
            new GridLayout(2, 2, 15, 12)
        );

        inputPanel.setBackground(Color.WHITE);
        inputPanel.setBorder(
            BorderFactory.createTitledBorder("Student Details")
        );

        nameField = new JTextField();
        marksField = new JTextField();

        inputPanel.add(new JLabel("Student Name:"));
        inputPanel.add(nameField);

        inputPanel.add(new JLabel("Student Marks (0-100):"));
        inputPanel.add(marksField);

        // BUTTONS
        JButton addButton = new JButton("Add Student");
        JButton deleteButton = new JButton("Delete Student");
        JButton clearButton = new JButton("Clear Fields");

        addButton.setBackground(blue);
        addButton.setForeground(Color.WHITE);

        deleteButton.setBackground(new Color(190, 55, 55));
        deleteButton.setForeground(Color.WHITE);

        JPanel buttonPanel = new JPanel();
        buttonPanel.setBackground(Color.WHITE);

        buttonPanel.add(addButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(clearButton);

        JPanel topPanel = new JPanel(new BorderLayout(10, 10));
        topPanel.setBackground(light);

        topPanel.add(inputPanel, BorderLayout.CENTER);
        topPanel.add(buttonPanel, BorderLayout.SOUTH);

        // SEARCH PANEL
        JPanel searchPanel = new JPanel(
            new FlowLayout(FlowLayout.LEFT)
        );

        searchPanel.setBackground(Color.WHITE);
        searchPanel.setBorder(
            BorderFactory.createTitledBorder("Search Student")
        );

        searchField = new JTextField(20);

        JButton searchButton = new JButton("Search");
        JButton showAllButton = new JButton("Show All");

        searchPanel.add(new JLabel("Enter Name:"));
        searchPanel.add(searchField);
        searchPanel.add(searchButton);
        searchPanel.add(showAllButton);

        JPanel northPanel = new JPanel(new BorderLayout(10, 10));
        northPanel.setBackground(light);

        northPanel.add(topPanel, BorderLayout.NORTH);
        northPanel.add(searchPanel, BorderLayout.SOUTH);

        main.add(northPanel, BorderLayout.NORTH);

        // STUDENT TABLE
        model = new DefaultTableModel(
            new String[]{"S.No", "Student Name", "Marks", "Grade"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(model);
        table.setRowHeight(30);
        table.setFont(new Font("Arial", Font.PLAIN, 14));

        table.getTableHeader().setFont(
            new Font("Arial", Font.BOLD, 14)
        );

        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        JScrollPane scrollPane = new JScrollPane(table);

        scrollPane.setBorder(
            BorderFactory.createTitledBorder("Student Records")
        );

        main.add(scrollPane, BorderLayout.CENTER);

        // SUMMARY PANEL
        JPanel summary = new JPanel(
            new GridLayout(2, 2, 15, 12)
        );

        summary.setBackground(Color.WHITE);
        summary.setBorder(
            BorderFactory.createTitledBorder("Performance Summary")
        );

        totalLabel = new JLabel("Total Students: 0");
        averageLabel = new JLabel("Average Marks: 0");
        highestLabel = new JLabel("Highest Marks: 0");
        lowestLabel = new JLabel("Lowest Marks: 0");

        summary.add(totalLabel);
        summary.add(averageLabel);
        summary.add(highestLabel);
        summary.add(lowestLabel);

        main.add(summary, BorderLayout.SOUTH);

        add(main, BorderLayout.CENTER);

        // LOAD SAVED STUDENT RECORDS
        loadRecords();

        // BUTTON ACTIONS
        addButton.addActionListener(e -> addStudent());

        deleteButton.addActionListener(e -> deleteStudent());

        clearButton.addActionListener(e -> clearFields());

        searchButton.addActionListener(e -> searchStudent());

        showAllButton.addActionListener(e -> {
            sorter.setRowFilter(null);
            searchField.setText("");
        });

        // ENTER KEY SUPPORT
        nameField.addActionListener(e -> marksField.requestFocus());

        marksField.addActionListener(e -> addStudent());

        searchField.addActionListener(e -> searchStudent());

        updateSummary();

        setVisible(true);
    }

    // ADD STUDENT
    private void addStudent() {

        String name = nameField.getText().trim();
        String marksText = marksField.getText().trim();

        if (name.isEmpty() || marksText.isEmpty()) {

            JOptionPane.showMessageDialog(
                this, "Please enter student name and marks!"
            );
            return;
        }

        if (name.contains("\t") || name.contains("\n")) {

            JOptionPane.showMessageDialog(
                this, "Please enter a valid student name!"
            );
            return;
        }

        int marks;

        try {

            marks = Integer.parseInt(marksText);

        } catch (NumberFormatException ex) {

            JOptionPane.showMessageDialog(
                this, "Please enter valid numeric marks!"
            );
            return;
        }

        if (marks < 0 || marks > 100) {

            JOptionPane.showMessageDialog(
                this, "Marks must be between 0 and 100!"
            );
            return;
        }

        namesList.add(name);
        marksList.add(marks);

        updateTable();
        updateSummary();
        saveRecords();

        nameField.setText("");
        marksField.setText("");

        sorter.setRowFilter(null);
        nameField.requestFocus();
    }

    // CALCULATE GRADE
    private String calculateGrade(int marks) {

        if (marks >= 90) {
            return "A";
        } else if (marks >= 80) {
            return "B";
        } else if (marks >= 70) {
            return "C";
        } else if (marks >= 50) {
            return "D";
        } else {
            return "Fail";
        }
    }

    // UPDATE TABLE
    private void updateTable() {

        model.setRowCount(0);

        for (int i = 0; i < namesList.size(); i++) {

            model.addRow(new Object[]{
                i + 1,
                namesList.get(i),
                marksList.get(i),
                calculateGrade(marksList.get(i))
            });
        }
    }

    // DELETE STUDENT
    private void deleteStudent() {

        int selectedRow = table.getSelectedRow();

        if (selectedRow == -1) {

            JOptionPane.showMessageDialog(
                this, "Please select a student from the table!"
            );
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Are you sure you want to delete this student?",
            "Confirm Delete",
            JOptionPane.YES_NO_OPTION
        );

        if (confirm == JOptionPane.YES_OPTION) {

            int modelRow =
                table.convertRowIndexToModel(selectedRow);

            namesList.remove(modelRow);
            marksList.remove(modelRow);

            updateTable();
            updateSummary();
            saveRecords();
        }
    }

    // SEARCH STUDENT
    private void searchStudent() {

        String search = searchField.getText().trim();

        if (search.isEmpty()) {

            JOptionPane.showMessageDialog(
                this, "Please enter a student name!"
            );
            return;
        }

        sorter.setRowFilter(
            RowFilter.regexFilter(
                "(?i)" + Pattern.quote(search), 1
            )
        );

        if (table.getRowCount() == 0) {

            JOptionPane.showMessageDialog(
                this, "Student not found!"
            );
        }
    }

    // CLEAR FIELDS
    private void clearFields() {

        nameField.setText("");
        marksField.setText("");
        searchField.setText("");

        sorter.setRowFilter(null);
        nameField.requestFocus();
    }

    // UPDATE SUMMARY
    private void updateSummary() {

        int n = marksList.size();

        if (n == 0) {

            totalLabel.setText("Total Students: 0");
            averageLabel.setText("Average Marks: 0");
            highestLabel.setText("Highest Marks: 0");
            lowestLabel.setText("Lowest Marks: 0");

            return;
        }

        int total = 0;
        int highest = marksList.get(0);
        int lowest = marksList.get(0);

        for (int marks : marksList) {

            total += marks;

            if (marks > highest) {
                highest = marks;
            }

            if (marks < lowest) {
                lowest = marks;
            }
        }

        double average = (double) total / n;

        totalLabel.setText("Total Students: " + n);

        averageLabel.setText(
            String.format("Average Marks: %.2f", average)
        );

        highestLabel.setText("Highest Marks: " + highest);

        lowestLabel.setText("Lowest Marks: " + lowest);
    }

    // SAVE RECORDS
    private void saveRecords() {

        try (
            BufferedWriter writer = Files.newBufferedWriter(
                Paths.get(FILE_NAME),
                StandardCharsets.UTF_8
            )
        ) {

            for (int i = 0; i < namesList.size(); i++) {

                writer.write(
                    namesList.get(i) + "\t" + marksList.get(i)
                );

                writer.newLine();
            }

        } catch (IOException ex) {

            JOptionPane.showMessageDialog(
                this, "Unable to save student records!"
            );
        }
    }

    // LOAD RECORDS
    private void loadRecords() {

        Path path = Paths.get(FILE_NAME);

        if (!Files.exists(path)) {
            return;
        }

        try (
            BufferedReader reader = Files.newBufferedReader(
                path, StandardCharsets.UTF_8
            )
        ) {

            String line;

            while ((line = reader.readLine()) != null) {

                String[] data = line.split("\t", -1);

                if (data.length != 2) {
                    continue;
                }

                try {

                    int marks = Integer.parseInt(data[1]);

                    if (!data[0].trim().isEmpty()
                            && marks >= 0 && marks <= 100) {

                        namesList.add(data[0]);
                        marksList.add(marks);
                    }

                } catch (NumberFormatException ex) {
                    // Ignore invalid saved record
                }
            }

        } catch (IOException ex) {

            JOptionPane.showMessageDialog(
                this, "Unable to load saved records!"
            );
        }

        updateTable();
    }

    // MAIN METHOD
    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {
            new StudentGradeTracker();
        });
    }
}