
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.security.SecureRandom;

public class RailwayReservationSystem extends JFrame {

    JTextField sourceField, destinationField, dateField;
    JTable trainTable;
    DefaultTableModel model;

    public RailwayReservationSystem() {

        setTitle("Railway Reservation Management System");
        setSize(1000, 650);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();

        tabs.addTab("Train Checking", createTrainPanel());
        tabs.addTab("Ticket Booking", createBookingPanel());

        add(tabs);

        setVisible(true);
    }

    // ============== TRAIN CHECKING PANEL ==============

    private JPanel createTrainPanel() {

        JPanel panel = new JPanel(new BorderLayout(10, 10));

        panel.setBorder(
            BorderFactory.createEmptyBorder(20, 20, 20, 20)
        );

        JLabel heading = new JLabel(
            "TRAIN SEARCH AND AVAILABILITY"
        );

        heading.setFont(
            new Font("Arial", Font.BOLD, 22)
        );

        JPanel searchPanel =
            new JPanel(new GridLayout(2, 3, 10, 10));

        sourceField = new JTextField();
        destinationField = new JTextField();
        dateField = new JTextField("2026-12-20");

        searchPanel.add(new JLabel("Source Station"));
        searchPanel.add(new JLabel("Destination Station"));
        searchPanel.add(new JLabel("Journey Date (YYYY-MM-DD)"));

        searchPanel.add(sourceField);
        searchPanel.add(destinationField);
        searchPanel.add(dateField);

        JButton searchButton = new JButton("Search Trains");

        searchButton.addActionListener(
            e -> searchTrains()
        );

        JPanel top = new JPanel(new BorderLayout(10, 15));

        top.add(heading, BorderLayout.NORTH);
        top.add(searchPanel, BorderLayout.CENTER);
        top.add(searchButton, BorderLayout.SOUTH);

        String[] columns = {
            "Train ID",
            "Train Number",
            "Train Name",
            "Source",
            "Destination",
            "Departure",
            "Arrival",
            "Available Seats",
            "Fare"
        };

        model = new DefaultTableModel(columns, 0) {

            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        trainTable = new JTable(model);
        trainTable.setRowHeight(28);
        trainTable.setAutoCreateRowSorter(true);

        // Hide Train ID column
        trainTable.removeColumn(
            trainTable.getColumnModel().getColumn(0)
        );

        JScrollPane scrollPane =
            new JScrollPane(trainTable);

        panel.add(top, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    // ============== SEARCH TRAINS ==============

    private void searchTrains() {

        String source = sourceField.getText().trim();
        String destination = destinationField.getText().trim();
        String journeyDate = dateField.getText().trim();

        if (source.isEmpty() || destination.isEmpty()) {

            JOptionPane.showMessageDialog(
                this,
                "Enter source and destination!"
            );

            return;
        }

        Date date;

        try {
            date = Date.valueOf(journeyDate);

        } catch (IllegalArgumentException ex) {

            JOptionPane.showMessageDialog(
                this,
                "Enter date in YYYY-MM-DD format!"
            );

            return;
        }

        if (!date.after(new Date(System.currentTimeMillis()))) {

            JOptionPane.showMessageDialog(
                this,
                "Journey date must be in the future!"
            );

            return;
        }

        model.setRowCount(0);

        String sql =
            "SELECT t.train_id, t.train_number, t.train_name, " +
            "t.source, t.destination, t.departure_time, " +
            "t.arrival_time, " +
            "(t.total_seats - COALESCE(SUM(" +
            "CASE WHEN b.booking_status='CONFIRMED' " +
            "THEN b.number_of_seats ELSE 0 END),0)) AS available, " +
            "t.fare " +
            "FROM trains t " +
            "LEFT JOIN bookings b ON t.train_id=b.train_id " +
            "AND b.journey_date=? " +
            "GROUP BY t.train_id, t.train_number, t.train_name, " +
            "t.source, t.destination, t.departure_time, " +
            "t.arrival_time, t.total_seats, t.fare " +
            "HAVING LOWER(t.source)=LOWER(?) " +
            "AND LOWER(t.destination)=LOWER(?) " +
            "AND available > 0";

        try (Connection con = DBConnection.getConnection()) {

            if (con == null) {
                throw new SQLException(
                    "Cannot connect to database."
                );
            }

            try (PreparedStatement ps =
                     con.prepareStatement(sql)) {

                ps.setDate(1, date);
                ps.setString(2, source);
                ps.setString(3, destination);

                try (ResultSet rs = ps.executeQuery()) {

                    while (rs.next()) {

                        model.addRow(new Object[] {

                            rs.getInt("train_id"),
                            rs.getString("train_number"),
                            rs.getString("train_name"),
                            rs.getString("source"),
                            rs.getString("destination"),
                            rs.getTime("departure_time"),
                            rs.getTime("arrival_time"),
                            rs.getInt("available"),
                            rs.getDouble("fare")

                        });
                    }
                }
            }

            if (model.getRowCount() == 0) {

                JOptionPane.showMessageDialog(
                    this,
                    "No available trains found!"
                );
            }

        } catch (Exception e) {

            JOptionPane.showMessageDialog(
                this,
                "Search Error: " + e.getMessage()
            );

            e.printStackTrace();
        }
    }

    // ============== TICKET BOOKING PANEL ==============

    private JPanel createBookingPanel() {

        JPanel panel = new JPanel(new BorderLayout(15, 15));

        panel.setBorder(
            BorderFactory.createEmptyBorder(30, 30, 30, 30)
        );

        JLabel heading = new JLabel(
            "RAILWAY TICKET BOOKING"
        );

        heading.setFont(
            new Font("Arial", Font.BOLD, 25)
        );

        JLabel info = new JLabel(
            "<html><h2>Book Your Train Ticket</h2>" +
            "1. Open Train Checking.<br>" +
            "2. Search using source, destination and date.<br>" +
            "3. Select an available train.<br>" +
            "4. Return to this tab and click Book Ticket.<br>" +
            "5. Enter passenger details and confirm booking.</html>"
        );

        info.setFont(
            new Font("Arial", Font.PLAIN, 17)
        );

        JButton bookButton = new JButton("BOOK TICKET");

        bookButton.setFont(
            new Font("Arial", Font.BOLD, 18)
        );

        bookButton.addActionListener(
            e -> bookTicket()
        );

        panel.add(heading, BorderLayout.NORTH);
        panel.add(info, BorderLayout.CENTER);
        panel.add(bookButton, BorderLayout.SOUTH);

        return panel;
    }

    // ============== TICKET BOOKING ==============

    private void bookTicket() {

        int selectedRow = trainTable.getSelectedRow();

        if (selectedRow == -1) {

            JOptionPane.showMessageDialog(
                this,
                "First search and select a train in Train Checking!"
            );

            return;
        }

        int row =
            trainTable.convertRowIndexToModel(selectedRow);

        int trainId =
            (int) model.getValueAt(row, 0);

        String trainName =
            model.getValueAt(row, 2).toString();

        String trainNumber =
            model.getValueAt(row, 1).toString();

        String journeyDate =
            dateField.getText().trim();

        double fare =
            Double.parseDouble(
                model.getValueAt(row, 8).toString()
            );

        JTextField nameField = new JTextField();
        JTextField ageField = new JTextField();

        JComboBox<String> genderBox =
            new JComboBox<>(
                new String[]{"Male", "Female", "Other"}
            );

        JTextField seatsField = new JTextField("1");

        JPanel form =
            new JPanel(new GridLayout(0, 2, 10, 10));

        form.add(new JLabel("Passenger Name:"));
        form.add(nameField);

        form.add(new JLabel("Age:"));
        form.add(ageField);

        form.add(new JLabel("Gender:"));
        form.add(genderBox);

        form.add(new JLabel("Number of Seats:"));
        form.add(seatsField);

        form.add(new JLabel("Train:"));
        form.add(new JLabel(trainName));

        form.add(new JLabel("Journey Date:"));
        form.add(new JLabel(journeyDate));

        form.add(new JLabel("Fare Per Seat:"));
        form.add(new JLabel("Rs. " + fare));

        int option = JOptionPane.showConfirmDialog(
            this,
            form,
            "Enter Passenger Details",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        );

        if (option != JOptionPane.OK_OPTION) {
            return;
        }

        String passengerName =
            nameField.getText().trim();

        int age;
        int seats;

        try {

            age = Integer.parseInt(
                ageField.getText().trim()
            );

            seats = Integer.parseInt(
                seatsField.getText().trim()
            );

            if (passengerName.isEmpty() ||
                age < 1 || age > 120 ||
                seats < 1 || seats > 6) {

                throw new IllegalArgumentException();
            }

        } catch (Exception e) {

            JOptionPane.showMessageDialog(
                this,
                "Enter valid name, age and seat quantity (1-6)!"
            );

            return;
        }

        Date date;

        try {

            date = Date.valueOf(journeyDate);

        } catch (IllegalArgumentException e) {

            JOptionPane.showMessageDialog(
                this,
                "Invalid journey date!"
            );

            return;
        }

        if (!date.after(new Date(System.currentTimeMillis()))) {

            JOptionPane.showMessageDialog(
                this,
                "Journey date must be in the future!"
            );

            return;
        }

        double totalFare = fare * seats;

        int confirm = JOptionPane.showConfirmDialog(
            this,

            "Train: " + trainName +
            "\nTrain Number: " + trainNumber +
            "\nPassenger: " + passengerName +
            "\nSeats: " + seats +
            "\nTotal Fare: Rs. " + totalFare +
            "\n\nConfirm Booking?",

            "Booking Confirmation",

            JOptionPane.YES_NO_OPTION
        );

        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        saveBooking(
            trainId,
            passengerName,
            age,
            genderBox.getSelectedItem().toString(),
            date,
            seats,
            totalFare
        );
    }

    // ============== SAVE BOOKING IN DATABASE ==============

    private void saveBooking(
        int trainId,
        String name,
        int age,
        String gender,
        Date journeyDate,
        int seats,
        double totalFare
    ) {

        String checkSql =
            "SELECT total_seats, fare FROM trains " +
            "WHERE train_id=? FOR UPDATE";

        String availabilitySql =
            "SELECT COALESCE(SUM(number_of_seats),0) " +
            "FROM bookings " +
            "WHERE train_id=? AND journey_date=? " +
            "AND booking_status='CONFIRMED'";

        String insertSql =
            "INSERT INTO bookings " +
            "(pnr, passenger_name, age, gender, train_id, " +
            "journey_date, number_of_seats, total_fare, booking_status) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'CONFIRMED')";

        try (Connection con = DBConnection.getConnection()) {

            if (con == null) {

                throw new SQLException(
                    "Cannot connect to database."
                );
            }

            con.setAutoCommit(false);

            try {

                int totalSeats;
                double currentFare;

                try (PreparedStatement ps =
                         con.prepareStatement(checkSql)) {

                    ps.setInt(1, trainId);

                    try (ResultSet rs = ps.executeQuery()) {

                        if (!rs.next()) {
                            throw new SQLException("Train not found!");
                        }

                        totalSeats = rs.getInt("total_seats");
                        currentFare = rs.getDouble("fare");
                    }
                }

                int alreadyBooked = 0;

                try (PreparedStatement ps =
                         con.prepareStatement(availabilitySql)) {

                    ps.setInt(1, trainId);
                    ps.setDate(2, journeyDate);

                    try (ResultSet rs = ps.executeQuery()) {

                        if (rs.next()) {
                            alreadyBooked = rs.getInt(1);
                        }
                    }
                }

                int available =
                    totalSeats - alreadyBooked;

                if (available < seats) {

                    throw new SQLException(
                        "Only " + available +
                        " seats are available!"
                    );
                }

                totalFare = currentFare * seats;

                long pnr = 9000000000L +
                    new SecureRandom().nextInt(1000000000);

                try (PreparedStatement ps =
                         con.prepareStatement(insertSql)) {

                    ps.setLong(1, pnr);
                    ps.setString(2, name);
                    ps.setInt(3, age);
                    ps.setString(4, gender);
                    ps.setInt(5, trainId);
                    ps.setDate(6, journeyDate);
                    ps.setInt(7, seats);
                    ps.setDouble(8, totalFare);

                    ps.executeUpdate();
                }

                con.commit();

                JOptionPane.showMessageDialog(
                    this,

                    "TICKET BOOKED SUCCESSFULLY!\n\n" +
                    "PNR Number: " + pnr +
                    "\nPassenger: " + name +
                    "\nSeats: " + seats +
                    "\nTotal Fare: Rs. " + totalFare,

                    "Booking Successful",

                    JOptionPane.INFORMATION_MESSAGE
                );

                searchTrains();

            } catch (Exception e) {

                con.rollback();
                throw e;

            } finally {

                con.setAutoCommit(true);
            }

        } catch (Exception e) {

            JOptionPane.showMessageDialog(
                this,
                "Booking Failed: " + e.getMessage()
            );

            e.printStackTrace();
        }
    }

    // ============== MAIN METHOD ==============

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {
            new RailwayReservationSystem();
        });
    }
}
