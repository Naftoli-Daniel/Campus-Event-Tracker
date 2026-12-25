package ui;
import model.*;
import model.Event;
import service.*;
import storage.*;
import util.*;
import service.WaitlistManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Desktop Swing interface for the SIT Campus Event Tracker.
 */
public class CampusEventGUI extends JFrame {
    private static final DateTimeFormatter DEFAULT_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final EventManager manager;
    private final StorageManager storage;
    private final ReportGenerator reportGenerator;
    private final Organizer mainOrganizer;
    private final List<Student> students;

    private JComboBox<User> userSelector;
    private JTextField searchField;
    private JComboBox<String> categoryFilter;
    private JTable eventsTable;
    private DefaultTableModel tableModel;
    private JTextArea detailsArea;
    private JLabel statusLabel;

    private JButton newEventBtn;
    private JButton editEventBtn;
    private JButton cancelEventBtn;
    private JButton myScheduleBtn;

    public CampusEventGUI(EventManager manager, StorageManager storage,
                          Organizer mainOrganizer, List<Student> students) {
        this.manager = manager;
        this.storage = storage;
        this.reportGenerator = new ReportGenerator(manager);
        this.mainOrganizer = mainOrganizer;
        this.students = students;

        setTitle("SIT Campus Event Tracker");
        setSize(1080, 650);
        setMinimumSize(new Dimension(900, 540));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);

        buildLayout();
        reloadUserSelector(mainOrganizer);
        refreshEventsTable();
        updateRoleButtons();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                saveDataSilently();
                dispose();
                System.exit(0);
            }
        });
    }

    private void buildLayout() {
        setLayout(new BorderLayout(8, 8));

        // Header bar with app title and active user switcher
        JPanel headerPanel = new JPanel(new BorderLayout(10, 10));
        headerPanel.setBackground(new Color(28, 56, 92));
        headerPanel.setBorder(new EmptyBorder(12, 16, 12, 16));

        JLabel titleLabel = new JLabel("SIT Campus Event Tracker");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        titleLabel.setForeground(Color.WHITE);
        headerPanel.add(titleLabel, BorderLayout.WEST);

        JPanel userPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        userPanel.setOpaque(false);

        JLabel userLabel = new JLabel("Active User:");
        userLabel.setForeground(Color.WHITE);
        userLabel.setFont(new Font("SansSerif", Font.BOLD, 12));

        userSelector = new JComboBox<>();
        userSelector.setPreferredSize(new Dimension(340, 28));
        userSelector.addActionListener(e -> updateRoleButtons());

        JButton addStudentBtn = new JButton("+ New Student");
        addStudentBtn.addActionListener(e -> showAddStudentDialog());

        userPanel.add(userLabel);
        userPanel.add(userSelector);
        userPanel.add(addStudentBtn);
        headerPanel.add(userPanel, BorderLayout.EAST);

        // Search and category filter bar
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        filterPanel.setBorder(new EmptyBorder(4, 10, 0, 10));

        filterPanel.add(new JLabel("Search:"));
        searchField = new JTextField(24);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { refreshEventsTable(); }
            @Override
            public void removeUpdate(DocumentEvent e) { refreshEventsTable(); }
            @Override
            public void changedUpdate(DocumentEvent e) { refreshEventsTable(); }
        });
        filterPanel.add(searchField);

        filterPanel.add(new JLabel("Category:"));
        categoryFilter = new JComboBox<>();
        categoryFilter.addItem("All Categories");
        for (EventCategory cat : EventCategory.values()) {
            categoryFilter.addItem(cat.getLabel());
        }
        categoryFilter.addActionListener(e -> refreshEventsTable());
        filterPanel.add(categoryFilter);

        JButton clearFilterBtn = new JButton("Clear");
        clearFilterBtn.addActionListener(e -> {
            searchField.setText("");
            categoryFilter.setSelectedIndex(0);
            refreshEventsTable();
        });
        filterPanel.add(clearFilterBtn);

        JPanel topContainer = new JPanel(new BorderLayout());
        topContainer.add(headerPanel, BorderLayout.NORTH);
        topContainer.add(filterPanel, BorderLayout.SOUTH);
        add(topContainer, BorderLayout.NORTH);

        // Center split pane: left events table, right event details & live roster
        String[] columns = {"ID", "Title", "Category", "Date & Time", "Location", "Seats", "Waitlist", "Status"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        eventsTable = new JTable(tableModel);
        eventsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        eventsTable.setRowHeight(26);
        eventsTable.getColumnModel().getColumn(0).setPreferredWidth(70);
        eventsTable.getColumnModel().getColumn(1).setPreferredWidth(210);
        eventsTable.getColumnModel().getColumn(2).setPreferredWidth(95);
        eventsTable.getColumnModel().getColumn(3).setPreferredWidth(120);
        eventsTable.getColumnModel().getColumn(5).setPreferredWidth(65);
        eventsTable.getColumnModel().getColumn(6).setPreferredWidth(60);
        eventsTable.getColumnModel().getColumn(7).setPreferredWidth(75);
        eventsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateDetailsPanel();
            }
        });

        JScrollPane tableScroll = new JScrollPane(eventsTable);
        tableScroll.setBorder(BorderFactory.createTitledBorder("Campus Events"));

        detailsArea = new JTextArea();
        detailsArea.setEditable(false);
        detailsArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        detailsArea.setMargin(new Insets(10, 10, 10, 10));
        JScrollPane detailsScroll = new JScrollPane(detailsArea);
        detailsScroll.setBorder(BorderFactory.createTitledBorder("Event Details & Live Roster"));

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableScroll, detailsScroll);
        splitPane.setResizeWeight(0.60);
        splitPane.setBorder(new EmptyBorder(0, 10, 0, 10));
        add(splitPane, BorderLayout.CENTER);

        // Bottom buttons + status bar
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        buttonPanel.setBorder(new EmptyBorder(0, 10, 0, 10));

        JButton registerBtn = new JButton("Register Student");
        registerBtn.addActionListener(e -> handleRegister());

        JButton cancelRegBtn = new JButton("Cancel Registration");
        cancelRegBtn.addActionListener(e -> handleCancelRegistration());

        myScheduleBtn = new JButton("My Schedule");
        myScheduleBtn.addActionListener(e -> showStudentSchedule());

        newEventBtn = new JButton("New Event");
        newEventBtn.addActionListener(e -> showCreateEventDialog());

        editEventBtn = new JButton("Edit Event");
        editEventBtn.addActionListener(e -> showEditEventDialog());

        cancelEventBtn = new JButton("Cancel Event");
        cancelEventBtn.addActionListener(e -> handleCancelEvent());

        JButton exportRosterBtn = new JButton("Export Roster (.txt)");
        exportRosterBtn.addActionListener(e -> handleExportAttendance());

        JButton statsBtn = new JButton("Campus Stats");
        statsBtn.addActionListener(e -> showCampusStatsDialog());

        JButton saveBtn = new JButton("Save Data");
        saveBtn.addActionListener(e -> handleManualSave());

        buttonPanel.add(registerBtn);
        buttonPanel.add(cancelRegBtn);
        buttonPanel.add(myScheduleBtn);
        buttonPanel.add(new JSeparator(SwingConstants.VERTICAL));
        buttonPanel.add(newEventBtn);
        buttonPanel.add(editEventBtn);
        buttonPanel.add(cancelEventBtn);
        buttonPanel.add(new JSeparator(SwingConstants.VERTICAL));
        buttonPanel.add(exportRosterBtn);
        buttonPanel.add(statsBtn);
        buttonPanel.add(saveBtn);

        statusLabel = new JLabel("Ready. Select an event to view its roster.");
        statusLabel.setBorder(new EmptyBorder(4, 14, 8, 14));
        statusLabel.setForeground(new Color(70, 70, 70));

        JPanel bottomContainer = new JPanel(new BorderLayout());
        bottomContainer.add(buttonPanel, BorderLayout.NORTH);
        bottomContainer.add(statusLabel, BorderLayout.SOUTH);
        add(bottomContainer, BorderLayout.SOUTH);
    }

    private void reloadUserSelector(User selectedUser) {
        userSelector.removeAllItems();
        userSelector.addItem(mainOrganizer);
        for (Student s : students) {
            userSelector.addItem(s);
        }
        if (selectedUser != null) {
            userSelector.setSelectedItem(selectedUser);
        }
    }

    private User getActiveUser() {
        return (User) userSelector.getSelectedItem();
    }

    private void updateRoleButtons() {
        User active = getActiveUser();
        boolean isOrganizer = (active != null && active.canManageEvents());

        newEventBtn.setEnabled(isOrganizer);
        editEventBtn.setEnabled(isOrganizer);
        cancelEventBtn.setEnabled(isOrganizer);
        myScheduleBtn.setEnabled(!isOrganizer);

        if (active != null) {
            setStatus("Switched to " + active.getRole() + ": " + active.getFullName());
        }
    }

    private Event getSelectedEvent() {
        int row = eventsTable.getSelectedRow();
        if (row < 0) {
            return null;
        }
        String eventId = (String) tableModel.getValueAt(row, 0);
        return manager.getEventById(eventId);
    }

    private void refreshEventsTable() {
        String previousId = (getSelectedEvent() != null) ? getSelectedEvent().getEventId() : null;
        String keyword = searchField.getText().trim();
        int catIndex = categoryFilter.getSelectedIndex();
        EventCategory selectedCat = (catIndex <= 0) ? null : EventCategory.values()[catIndex - 1];

        List<Event> matching = manager.searchEvents(keyword);
        tableModel.setRowCount(0);

        int rowToSelect = -1;
        for (Event event : matching) {
            if (selectedCat != null && event.getCategory() != selectedCat) {
                continue;
            }
            WaitlistManager wm = manager.getWaitlistManager(event.getEventId());
            int confirmed = (wm == null) ? 0 : wm.getConfirmedCount();
            int waitlisted = (wm == null) ? 0 : wm.getWaitlistCount();
            String status = event.isCancelled() ? "CANCELLED" : (confirmed >= event.getCapacity() ? "FULL" : "OPEN");

            tableModel.addRow(new Object[]{
                    event.getEventId(),
                    event.getTitle(),
                    event.getCategory().getLabel(),
                    event.getDateTime(),
                    event.getLocation(),
                    confirmed + "/" + event.getCapacity(),
                    waitlisted,
                    status
            });

            if (event.getEventId().equals(previousId)) {
                rowToSelect = tableModel.getRowCount() - 1;
            }
        }

        if (rowToSelect >= 0) {
            eventsTable.setRowSelectionInterval(rowToSelect, rowToSelect);
        } else if (tableModel.getRowCount() > 0) {
            eventsTable.setRowSelectionInterval(0, 0);
        }
        updateDetailsPanel();
    }

    private void updateDetailsPanel() {
        Event event = getSelectedEvent();
        if (event == null) {
            detailsArea.setText("No event selected.");
            return;
        }

        WaitlistManager wm = manager.getWaitlistManager(event.getEventId());
        StringBuilder sb = new StringBuilder();
        sb.append(event.getTitle()).append(" (").append(event.getEventId()).append(")\n");
        sb.append("----------------------------------------------\n");
        sb.append("Category:    ").append(event.getCategory().getLabel()).append("\n");
        sb.append("Date & Time: ").append(event.getDateTime()).append("\n");
        sb.append("Location:    ").append(event.getLocation()).append("\n");
        sb.append("Organizer:   ").append(event.getOrganizer().getFullName()).append("\n");
        sb.append("Status:      ").append(event.isCancelled() ? "CANCELLED" : "ACTIVE").append("\n");
        sb.append("Description: ").append(event.getDescription().isEmpty() ? "(None)" : event.getDescription()).append("\n\n");

        if (wm != null) {
            sb.append("CONFIRMED (").append(wm.getConfirmedCount()).append("/")
                    .append(event.getCapacity()).append("):\n");
            List<Registration> confirmed = wm.getConfirmedRegistrations();
            if (confirmed.isEmpty()) {
                sb.append("  (No confirmed students yet)\n");
            } else {
                int i = 1;
                for (Registration reg : confirmed) {
                    sb.append(String.format("  %d. %s (%s)%n",
                            i++, reg.getStudent().getFullName(), reg.getStudent().getUserId()));
                }
            }

            sb.append("\nWAITLIST QUEUE (").append(wm.getWaitlistCount()).append("):\n");
            List<Registration> waitlisted = wm.getWaitlistedRegistrations();
            if (waitlisted.isEmpty()) {
                sb.append("  (Empty)\n");
            } else {
                int pos = 1;
                for (Registration reg : waitlisted) {
                    sb.append(String.format("  %d. %s (%s)%n",
                            pos++, reg.getStudent().getFullName(), reg.getStudent().getUserId()));
                }
            }
        }

        detailsArea.setText(sb.toString());
        detailsArea.setCaretPosition(0);
    }

    private void handleRegister() {
        Event event = getSelectedEvent();
        if (event == null) {
            JOptionPane.showMessageDialog(this, "Please select an event first.", "No Event Selected", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        Student targetStudent = pickStudentForAction("Select student to register:");
        if (targetStudent == null) {
            return;
        }

        try {
            Registration reg = manager.registerStudent(event.getEventId(), targetStudent);
            refreshEventsTable();
            saveDataSilently();

            String msg = targetStudent.getFullName() + " registered for " + event.getTitle()
                    + "\nStatus: " + reg.getStatus();
            JOptionPane.showMessageDialog(this, msg, "Registration Successful", JOptionPane.INFORMATION_MESSAGE);
            setStatus("Registered " + targetStudent.getFullName() + " (" + reg.getStatus() + ")");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Registration Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void handleCancelRegistration() {
        Event event = getSelectedEvent();
        if (event == null) {
            JOptionPane.showMessageDialog(this, "Please select an event first.", "No Event Selected", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        User active = getActiveUser();
        Student targetStudent;

        if (active instanceof Student) {
            targetStudent = (Student) active;
        } else {
            WaitlistManager wm = manager.getWaitlistManager(event.getEventId());
            List<Student> registered = new ArrayList<>();
            if (wm != null) {
                for (Registration r : wm.getConfirmedRegistrations()) {
                    registered.add(r.getStudent());
                }
                for (Registration r : wm.getWaitlistedRegistrations()) {
                    registered.add(r.getStudent());
                }
            }
            if (registered.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No students are registered for this event.", "Empty Roster", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            targetStudent = (Student) JOptionPane.showInputDialog(
                    this, "Choose student registration to cancel:", "Cancel Registration",
                    JOptionPane.PLAIN_MESSAGE, null, registered.toArray(), registered.get(0));
            if (targetStudent == null) {
                return;
            }
        }

        try {
            Registration promoted = manager.cancelStudentRegistration(event.getEventId(), targetStudent.getUserId());
            refreshEventsTable();
            saveDataSilently();

            if (promoted != null) {
                String msg = "Cancelled registration for " + targetStudent.getFullName() + ".\n\n"
                        + "AUTO-PROMOTED FROM WAITLIST:\n"
                        + promoted.getStudent().getFullName() + " (" + promoted.getStudent().getUserId() + ") is now CONFIRMED!";
                JOptionPane.showMessageDialog(this, msg, "Waitlist Auto-Promotion", JOptionPane.INFORMATION_MESSAGE);
                setStatus("Auto-promoted " + promoted.getStudent().getFullName() + " to Confirmed!");
            } else {
                JOptionPane.showMessageDialog(this, "Cancelled registration for " + targetStudent.getFullName() + ".",
                        "Cancelled", JOptionPane.INFORMATION_MESSAGE);
                setStatus("Cancelled registration for " + targetStudent.getFullName());
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Cancellation Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void showCreateEventDialog() {
        JTextField idField = new JTextField(manager.generateNextEventId());
        JTextField titleField = new JTextField();
        JComboBox<EventCategory> catBox = new JComboBox<>(EventCategory.values());
        JTextField descField = new JTextField();
        String suggestedDate = LocalDateTime.now().plusDays(7).format(DEFAULT_DATE) + " 14:00";
        JTextField dateField = new JTextField(suggestedDate);
        JTextField locationField = new JTextField();
        JTextField capacityField = new JTextField("30");

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Event ID:"));
        form.add(idField);
        form.add(new JLabel("Title:"));
        form.add(titleField);
        form.add(new JLabel("Category:"));
        form.add(catBox);
        form.add(new JLabel("Description:"));
        form.add(descField);
        form.add(new JLabel("Date & Time (yyyy-MM-dd HH:mm):"));
        form.add(dateField);
        form.add(new JLabel("Location:"));
        form.add(locationField);
        form.add(new JLabel("Seat Capacity:"));
        form.add(capacityField);

        int result = JOptionPane.showConfirmDialog(this, form, "Create New Campus Event",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            InputValidator.validateNotEmpty(idField.getText(), "Event ID");
            InputValidator.validateNotEmpty(titleField.getText(), "Event title");
            InputValidator.validateNotEmpty(locationField.getText(), "Location");
            InputValidator.validateFutureDateTime(dateField.getText());
            int capacity = Integer.parseInt(capacityField.getText().trim());
            InputValidator.validateCapacity(capacity);

            Event created = manager.createEvent(
                    getActiveUser(),
                    idField.getText().trim(),
                    titleField.getText().trim(),
                    descField.getText().trim(),
                    dateField.getText().trim(),
                    locationField.getText().trim(),
                    capacity,
                    (EventCategory) catBox.getSelectedItem()
            );

            refreshEventsTable();
            saveDataSilently();
            setStatus("Created event " + created.getEventId() + " - " + created.getTitle());
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Seat capacity must be a whole number.", "Invalid Input", JOptionPane.WARNING_MESSAGE);
        } catch (EventException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Validation Error", JOptionPane.WARNING_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showEditEventDialog() {
        Event event = getSelectedEvent();
        if (event == null) {
            JOptionPane.showMessageDialog(this, "Please select an event to edit.", "No Event Selected", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (event.isCancelled()) {
            JOptionPane.showMessageDialog(this, "Cancelled events cannot be edited.", "Event Cancelled", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JTextField titleField = new JTextField(event.getTitle());
        JComboBox<EventCategory> catBox = new JComboBox<>(EventCategory.values());
        catBox.setSelectedItem(event.getCategory());
        JTextField dateField = new JTextField(event.getDateTime());
        JTextField locationField = new JTextField(event.getLocation());
        JTextField capacityField = new JTextField(String.valueOf(event.getCapacity()));

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Title:"));
        form.add(titleField);
        form.add(new JLabel("Category:"));
        form.add(catBox);
        form.add(new JLabel("Date & Time (yyyy-MM-dd HH:mm):"));
        form.add(dateField);
        form.add(new JLabel("Location:"));
        form.add(locationField);
        form.add(new JLabel("Seat Capacity:"));
        form.add(capacityField);

        int result = JOptionPane.showConfirmDialog(this, form, "Edit Event " + event.getEventId(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            InputValidator.validateNotEmpty(titleField.getText(), "Event title");
            InputValidator.validateNotEmpty(locationField.getText(), "Location");
            int newCapacity = Integer.parseInt(capacityField.getText().trim());
            InputValidator.validateCapacity(newCapacity);

            manager.editEvent(
                    getActiveUser(),
                    event.getEventId(),
                    titleField.getText().trim(),
                    dateField.getText().trim(),
                    locationField.getText().trim(),
                    newCapacity,
                    (EventCategory) catBox.getSelectedItem()
            );

            refreshEventsTable();
            saveDataSilently();
            setStatus("Updated event " + event.getEventId());
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Seat capacity must be a whole number.", "Invalid Input", JOptionPane.WARNING_MESSAGE);
        } catch (EventException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Validation Error", JOptionPane.WARNING_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void handleCancelEvent() {
        Event event = getSelectedEvent();
        if (event == null) {
            JOptionPane.showMessageDialog(this, "Please select an event first.", "No Event Selected", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to cancel '" + event.getTitle() + "'?",
                "Confirm Event Cancellation",
                JOptionPane.YES_NO_OPTION);

        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            manager.cancelEvent(getActiveUser(), event.getEventId());
            refreshEventsTable();
            saveDataSilently();
            setStatus("Cancelled event " + event.getEventId());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showStudentSchedule() {
        User active = getActiveUser();
        if (!(active instanceof Student)) {
            return;
        }
        List<Registration> regs = manager.getRegistrationsForStudent(active.getUserId());
        StringBuilder sb = new StringBuilder();
        sb.append("Schedule for ").append(active.getFullName()).append("\n");
        sb.append("==================================================\n\n");

        if (regs.isEmpty()) {
            sb.append("You are not registered for any events yet.");
        } else {
            for (Registration reg : regs) {
                Event ev = reg.getEvent();
                sb.append(String.format("[%s] %s%n  Date: %s | Location: %s%n  Status: %s%n%n",
                        ev.getEventId(), ev.getTitle(), ev.getDateTime(), ev.getLocation(), reg.getStatus()));
            }
        }

        JTextArea area = new JTextArea(sb.toString(), 14, 48);
        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "My Event Schedule", JOptionPane.PLAIN_MESSAGE);
    }

    private void showAddStudentDialog() {
        JTextField idField = new JTextField("SIT-ST-2029-");
        JTextField nameField = new JTextField();
        JTextField emailField = new JTextField("@sit.edu");
        JTextField deptField = new JTextField("Mechanical Engineering");

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Student ID:"));
        form.add(idField);
        form.add(new JLabel("Full Name:"));
        form.add(nameField);
        form.add(new JLabel("Email:"));
        form.add(emailField);
        form.add(new JLabel("Department:"));
        form.add(deptField);

        int result = JOptionPane.showConfirmDialog(this, form, "Add New Student Account",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            InputValidator.validateNotEmpty(idField.getText(), "Student ID");
            InputValidator.validateNotEmpty(nameField.getText(), "Full name");
            InputValidator.validateEmail(emailField.getText());

            String newId = idField.getText().trim();
            for (Student existing : students) {
                if (existing.getUserId().equalsIgnoreCase(newId)) {
                    throw new EventException("A student with ID '" + newId + "' already exists.");
                }
            }

            Student created = new Student(newId, nameField.getText().trim(),
                    emailField.getText().trim(), deptField.getText().trim());
            students.add(created);
            reloadUserSelector(created);
            saveDataSilently();
            setStatus("Added new student: " + created.getFullName());
        } catch (EventException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Validation Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void handleExportAttendance() {
        Event event = getSelectedEvent();
        if (event == null) {
            JOptionPane.showMessageDialog(this, "Please select an event first.", "No Event Selected", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        try {
            File saved = reportGenerator.exportAttendanceSheet(event.getEventId());
            setStatus("Exported attendance sheet to " + saved.getPath());
            JOptionPane.showMessageDialog(this,
                    "Attendance sheet saved successfully to:\n" + saved.getAbsolutePath(),
                    "Export Complete", JOptionPane.INFORMATION_MESSAGE);
        } catch (EventException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Export Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showCampusStatsDialog() {
        String summary = reportGenerator.buildCampusSummary();
        JTextArea area = new JTextArea(summary, 18, 68);
        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 12));

        Object[] options = {"Export Summary (.txt)", "Close"};
        int choice = JOptionPane.showOptionDialog(
                this,
                new JScrollPane(area),
                "Campus Event Statistics",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.PLAIN_MESSAGE,
                null,
                options,
                options[1]
        );

        if (choice == 0) {
            try {
                File saved = reportGenerator.exportCampusSummary();
                setStatus("Exported summary report to " + saved.getPath());
                JOptionPane.showMessageDialog(this,
                        "Summary report saved to:\n" + saved.getAbsolutePath(),
                        "Export Complete", JOptionPane.INFORMATION_MESSAGE);
            } catch (EventException e) {
                JOptionPane.showMessageDialog(this, e.getMessage(), "Export Failed", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void handleManualSave() {
        try {
            storage.saveAll(manager, students);
            setStatus("All data saved to data/ folder.");
            JOptionPane.showMessageDialog(this, "Events, students, and registrations saved to CSV.",
                    "Saved", JOptionPane.INFORMATION_MESSAGE);
        } catch (EventException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Save Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void saveDataSilently() {
        try {
            storage.saveAll(manager, students);
        } catch (EventException ignored) {
            // Keep UI responsive; manual save shows detailed errors
        }
    }

    private Student pickStudentForAction(String prompt) {
        User active = getActiveUser();
        if (active instanceof Student) {
            return (Student) active;
        }
        if (students.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No student accounts available.", "No Students", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        return (Student) JOptionPane.showInputDialog(
                this, prompt, "Choose Student",
                JOptionPane.PLAIN_MESSAGE, null, students.toArray(), students.get(0));
    }

    private void setStatus(String text) {
        statusLabel.setText(text);
    }
}