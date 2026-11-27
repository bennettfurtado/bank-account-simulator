package com.bankapp.BankAppSimulator;
import java.sql.*;
import java.util.Scanner;

public class BankApp {

    // Database details
    static String url = "jdbc:mysql://localhost:3306/bank_db";
    static String user = "root";
    static String password = "your_password";

    // These are shared by all methods below
    static Connection con;
    static Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {

        // 1. Connect to the database
        try {
            con = DriverManager.getConnection(url, user, password);
            System.out.println("Connected to database!");
        } catch (SQLException e) {
            System.out.println("Could not connect: " + e.getMessage());
            return; // stop the program
        }

        // 2. Show the menu again and again until the user chooses 0
        boolean running = true;
        while (running) {
            System.out.println("\n--- Bank Simulator ---");
            System.out.println("1. Create account");
            System.out.println("2. Deposit");
            System.out.println("3. Withdraw");
            System.out.println("4. Check balance");
            System.out.println("0. Exit");
            System.out.print("Choose: ");
            String choice = sc.nextLine();

            try {
                if (choice.equals("1")) {
                    createAccount();
                } else if (choice.equals("2")) {
                    deposit();
                } else if (choice.equals("3")) {
                    withdraw();
                } else if (choice.equals("4")) {
                    checkBalance();
                } else if (choice.equals("0")) {
                    running = false;
                    System.out.println("Goodbye!");
                } else {
                    System.out.println("Invalid choice.");
                }
            } catch (NumberFormatException e) {
                // happens if the user types letters where a number is needed
                System.out.println("Please enter a valid number.");
            } catch (SQLException e) {
                // happens if something goes wrong with the database
                System.out.println("Database error: " + e.getMessage());
            }
        }
    }

    // ---------- Create account ----------
    static void createAccount() throws SQLException {
        System.out.print("Holder name: ");
        String name = sc.nextLine();
        System.out.print("Opening balance: ");
        double openingBalance = Double.parseDouble(sc.nextLine());

        if (name.isEmpty() || openingBalance < 0) {
            System.out.println("Name is required and balance cannot be negative.");
            return;
        }

        String sql = "INSERT INTO accounts (holder_name, balance) VALUES (?, ?)";
        // RETURN_GENERATED_KEYS lets us read the new account id
        PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        ps.setString(1, name);          // first ? = name
        ps.setDouble(2, openingBalance); // second ? = balance
        ps.executeUpdate();

        ResultSet rs = ps.getGeneratedKeys();
        if (rs.next()) {
            System.out.println("Account created! Your account id is " + rs.getInt(1));
        }
    }

    // ---------- Deposit ----------
    static void deposit() throws SQLException {
        System.out.print("Account id: ");
        int accountId = Integer.parseInt(sc.nextLine());
        System.out.print("Amount to deposit: ");
        double amount = Double.parseDouble(sc.nextLine());

        if (amount <= 0) {
            System.out.println("Amount must be more than 0.");
            return;
        }

        String sql = "UPDATE accounts SET balance = balance + ? WHERE account_id = ?";
        PreparedStatement ps = con.prepareStatement(sql);
        ps.setDouble(1, amount);
        ps.setInt(2, accountId);
        int rowsChanged = ps.executeUpdate(); // how many rows were updated

        if (rowsChanged == 0) {
            System.out.println("Account not found.");
        } else {
            saveTransaction(accountId, "DEPOSIT", amount);
            System.out.println("Deposited " + amount);
        }
    }

    // ---------- Withdraw ----------
    static void withdraw() throws SQLException {
        System.out.print("Account id: ");
        int accountId = Integer.parseInt(sc.nextLine());
        System.out.print("Amount to withdraw: ");
        double amount = Double.parseDouble(sc.nextLine());

        if (amount <= 0) {
            System.out.println("Amount must be more than 0.");
            return;
        }

        // "AND balance >= ?" means the update only happens if there is enough money
        String sql = "UPDATE accounts SET balance = balance - ? WHERE account_id = ? AND balance >= ?";
        PreparedStatement ps = con.prepareStatement(sql);
        ps.setDouble(1, amount);
        ps.setInt(2, accountId);
        ps.setDouble(3, amount);
        int rowsChanged = ps.executeUpdate();

        if (rowsChanged == 0) {
            System.out.println("Not enough balance, or account not found.");
        } else {
            saveTransaction(accountId, "WITHDRAW", amount);
            System.out.println("Withdrew " + amount);
        }
    }

    // ---------- Check balance ----------
    static void checkBalance() throws SQLException {
        System.out.print("Account id: ");
        int accountId = Integer.parseInt(sc.nextLine());

        String sql = "SELECT holder_name, balance FROM accounts WHERE account_id = ?";
        PreparedStatement ps = con.prepareStatement(sql);
        ps.setInt(1, accountId);
        ResultSet rs = ps.executeQuery();

        if (rs.next()) { // true if a matching account was found
            System.out.println(rs.getString("holder_name") + " has balance: " + rs.getDouble("balance"));
        } else {
            System.out.println("Account not found.");
        }
    }

    // ---------- Save a record in the transactions table ----------
    static void saveTransaction(int accountId, String type, double amount) throws SQLException {
        String sql = "INSERT INTO transactions (account_id, txn_type, amount) VALUES (?, ?, ?)";
        PreparedStatement ps = con.prepareStatement(sql);
        ps.setInt(1, accountId);
        ps.setString(2, type);
        ps.setDouble(3, amount);
        ps.executeUpdate();
    }
}