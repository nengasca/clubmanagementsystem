package Main;

import config.Config;
import java.util.*;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.InputMismatchException;

public class Main {
    static Config db = new Config();
    private static String current_user_type = ""; 

    private static Map<String, Object> fetchUser(String sql, String username, String password) {
        try (Connection conn = db.connectDB();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            if (conn == null) {
                System.out.println("Database connection failed.");
                return null;
            }

            pstmt.setString(1, username);
            pstmt.setString(2, password);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    Map<String, Object> user = new HashMap<>();
                    ResultSetMetaData rsmd = rs.getMetaData();
                    int columnCount = rsmd.getColumnCount();
                    for (int i = 1; i <= columnCount; i++) {
                        Object value = rs.getObject(i);
                        user.put(rsmd.getColumnName(i).toLowerCase(), value != null ? value : "N/A"); 
                    }
                    return user;
                }
            }
        } catch (SQLException e) {
            System.out.println("Error validating login: " + e.getMessage());
        } catch (Exception e) {
             System.out.println("An unexpected error occurred during login: " + e.getMessage());
        }
        return null;
    }
    
    static void handleAdminDashboard(Scanner sc) {
        System.out.println("\n--- ADMIN DASHBOARD ---");
        boolean running = true;
        while(running) {
            System.out.println("1. View All Users (Excluding SuperAdmin)"); 
            System.out.println("2. Approve Pending Regular Users"); // New Option
            System.out.println("3. Log Out");
            System.out.print("Enter choice: ");
            
            int choice = -1;
            try {
                choice = sc.nextInt();
                sc.nextLine();
            } catch (InputMismatchException e) {
                System.out.println("Invalid input. Please enter a number.");
                sc.nextLine();
                continue;
            }
            
            switch(choice) {
                case 1:
                    viewAllUsersExcludingSuperAdmin();
                    break;
                case 2: 
                    approvePendingRegularUsers(sc);
                    break;
                case 3:
                    running = false;
                    current_user_type = "";
                    System.out.println("Logging out...");
                    break;
                default:
                    System.out.println("Invalid Admin choice.");
            }
        }
    }
   
    static void handleRegularDashboard(Scanner sc) {
        System.out.println("\n--- REGULAR USER DASHBOARD ---");
        boolean running = true;
        while(running) {
            System.out.println("1. Go to Regular User Menu");
            System.out.println("2. Log Out"); 
            System.out.print("Enter choice: ");
            
            int choice = -1;
            try {
                choice = sc.nextInt();
                sc.nextLine();
            } catch (InputMismatchException e) {
                System.out.println("Invalid input. Please enter a number.");
                sc.nextLine();
                continue;
            }
            
            switch(choice) {
                case 1:
                    running = false; 
                    System.out.println("Returning to main CMS menu...");
                    break;
                case 2:
                    running = false; 
                    current_user_type = ""; 
                    System.out.println("Logging out...");
                    break;
                default:
                    System.out.println("Invalid User choice.");
            }
        }
    }


static void viewAllUsersExcludingSuperAdmin() {
        String sql = "SELECT user_id, username, type, status FROM Users WHERE type <> 'SuperAdmin'";
        try (Connection conn = db.connectDB();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            if (conn == null) return;

            System.out.println("\n---------------- All Users (Excluding SuperAdmin) -------------------");
            if (!rs.isBeforeFirst()) {
                System.out.println("No user records found excluding SuperAdmin.");
                return;
            }

            System.out.println("ID || USERNAME || TYPE || STATUS");

            while (rs.next()) {
                System.out.printf("%-2s || %-8s || %-8s || %s\n", 
                                rs.getString("user_id"), 
                                rs.getString("username"), 
                                rs.getString("type"),
                                rs.getString("status"));
            }
            System.out.println("-------------------------------------");
        } catch (SQLException e) {
            System.out.println("Error viewing users: " + e.getMessage());
        }
    }

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);
        boolean runningApplication = true; 
        
        db.connectDB(); 

        while (runningApplication) {
            
            boolean authenticated = false;
            
            while (!authenticated) {
                System.out.println("====================================");
                System.out.println("Welcome User! Choose an option:");
                System.out.println("=====================================");
                System.out.println("1. Register");
                System.out.println("2. Login");
                System.out.println("3. Exit");
                System.out.print("Enter choice: ");

                int choice = -1;
                
                try {
                    choice = sc.nextInt(); 
                    sc.nextLine();
                } catch (InputMismatchException e) {
                    System.out.println("Invalid input. Please enter 1, 2, or 3.");
                    sc.nextLine();
                    continue;
                }

                switch (choice) {
                    case 1:
                        System.out.println("-------- REGISTRATION --------");
                        System.out.print("Enter Username: ");
                        String regUsername = sc.nextLine();
                        System.out.print("Enter Password: ");
                        String regPassword = sc.nextLine();
                        System.out.print("Enter User Type (SuperAdmin/Admin/Regular): ");
                        String regType = sc.nextLine();
                        
                        String initialStatus;
                        String typeLower = regType.trim().toLowerCase();
                        
                        if (typeLower.equals("superadmin")) {
                            initialStatus = "Approved";
                            System.out.println("Registration successful. SuperAdmin account is now active.");
                        } else if (typeLower.equals("admin") || typeLower.equals("regular")) {
                            initialStatus = "Pending";
                            System.out.println("Registration successful. Your account is pending approval by a SuperAdmin/Admin.");
                        } else {
                            initialStatus = "Pending";
                            System.out.println("Registration successful for unknown type. Your account is pending approval.");
                        }
                        
                        db.addRecord("INSERT INTO Users (username, password, type, status) VALUES (?, ?, ?, ?)", 
                                         regUsername, regPassword, regType, initialStatus);
                        break;
                        
                    case 2:
                        System.out.println("------------- LOGIN ---------");
                        System.out.print("Enter Username: ");
                        String username = sc.nextLine(); 
                        System.out.print("Enter Password: ");
                        String password = sc.nextLine(); 
                        
                        String sql = "SELECT username, type, status FROM Users WHERE username = ? AND password = ?";
                        
                        Map<String, Object> userMap = fetchUser(sql, username, password);
                        
                        if (userMap != null) {
                            
                            String userType = userMap.get("type").toString();
                            String userStatus = userMap.get("status").toString();

                            if (userStatus.equalsIgnoreCase("Approved")) {
                                System.out.println("Connection Successful");
                                System.out.println("Login Successful! Welcome, " + userType + "!");
                                
                                current_user_type = userType;
                                authenticated = true; 
                                
                            } else if (userStatus.equalsIgnoreCase("Pending")) {
                                System.out.println("Login Failed. Your account is PENDING approval by an Admin/SuperAdmin.");
                            } else {
                                System.out.println("Login Failed. Your account status is: " + userStatus);
                            }
                            
                        } else {
                            System.out.println("Invalid credentials or an error occurred.");
                        }
                        break;

                    case 3:
                        System.out.println("Exiting application.");
                        runningApplication = false;
                        return;
                        
                    default:
                        System.out.println("Invalid choice. Please try again.");
                }
            }
        
            boolean loggedIn = true;
            while (loggedIn) { 
                
                if (current_user_type.isEmpty()) {
                    loggedIn = false;
                    continue;
                }
                
                if (current_user_type.equalsIgnoreCase("SuperAdmin")) {
                    SuperAdminApprovalModule(sc); 
                    current_user_type = "";
                    loggedIn = false; 
                    continue;
                    
                } else if (current_user_type.equalsIgnoreCase("Admin")) {
                    handleAdminDashboard(sc);
                    if (current_user_type.isEmpty()) {
                         loggedIn = false;
                         continue;
                    }
                    
                }
                if (current_user_type.equalsIgnoreCase("Regular")) {
                    handleRegularDashboard(sc); 
                    if (current_user_type.isEmpty()) {
                        loggedIn = false;
                        continue;
                    }
                    
                    System.out.println("----------------------------");
                    System.out.println("Choose a module:");
                    System.out.println("------------------------------");
                    System.out.println("1. Staff");
                    System.out.println("2. Club");
                    System.out.println("3. Members");
                    System.out.println("4. Event");
                    System.out.println("5. Participation");
                    System.out.println("6. Logout"); 

                    System.out.print("Enter choice: ");
                    
                    int choice = -1;
                    try {
                        choice = sc.nextInt();
                        sc.nextLine();
                    } catch (InputMismatchException e) {
                        System.out.println("Invalid input. Please enter a number.");
                        sc.nextLine(); 
                        continue;
                    }

                    switch (choice) {
                        case 1:
                            Staff(sc);
                            break;
                        case 2:
                            Club(sc);
                            break;
                        case 3:
                            Member(sc);
                            break;
                        case 4:
                            Event(sc);
                            break;
                        case 5:
                            Participation(sc);
                            break;
                        case 6:
                            System.out.println("Logging out...");
                            current_user_type = "";
                            loggedIn = false;
                            break;
                        default:
                            System.out.println("Invalid choice. Returning to Regular Dashboard...");
                            break;
                    }
                } else {
                    loggedIn = false;
                }
            }
        }
    }
    
    static void SuperAdminApprovalModule(Scanner sc) {
        int adminChoice;
        do {
            System.out.println("--------------------------------");
            System.out.println("SUPERADMIN APPROVAL DASHBOARD:");
            System.out.println("-----------------------------");
            System.out.println("1. Approve Pending Admin Accounts");
            System.out.println("2. Delete User Account");
            System.out.println("3. Log Out");
            System.out.print("Enter choice: ");

            adminChoice = -1;
            try {
                adminChoice = sc.nextInt();
                sc.nextLine();
            } catch (InputMismatchException e) {
                System.out.println("Invalid input. Please enter a number.");
                sc.nextLine(); 
                continue;
            }

            if (adminChoice == 1) {
                viewPendingAdminUsers();
                System.out.print("Enter User ID to Approve: ");
                int ids = -1;
                try {
                    ids = sc.nextInt();
                    sc.nextLine();
                } catch (InputMismatchException e) {
                    System.out.println("Invalid ID format. Returning to Admin Menu.");
                    sc.nextLine();
                    continue;
                }
                
                db.updateRecord("UPDATE Users SET status = 'Approved' WHERE user_id = ?", ids);
                System.out.println("User ID " + ids + " has been Approved.");

            } else if (adminChoice == 2) {
                deleteUser(sc);
            } else if (adminChoice == 3) {
                System.out.println("Logging out...");
                break;
            } else {
                System.out.println("Invalid option. Please try again.");
            }
        } while (true);
    }
    
    static void approvePendingRegularUsers(Scanner sc) {
        try (Connection conn = db.connectDB();
             PreparedStatement pstmt = conn.prepareStatement("SELECT user_id, username, type, status FROM Users WHERE status = 'Pending' AND type = 'Regular'");
             ResultSet rs = pstmt.executeQuery()) {

            if (conn == null) return;
            
            System.out.println("\n---------------- Pending Regular Users -------------------");
            if (!rs.isBeforeFirst()) {
                System.out.println("No pending Regular user records found.");
                return;
            }
            
            System.out.println("ID || USERNAME || TYPE || STATUS");
            while (rs.next()) {
                System.out.printf("%s || %s || %s || %s\n", 
                                rs.getString("user_id"), 
                                rs.getString("username"), 
                                rs.getString("type"),
                                rs.getString("status"));
            }
            System.out.println("-------------------------------------");

            System.out.print("Enter User ID to Approve (or 0 to cancel): ");
            int idToApprove = -1;
            try {
                idToApprove = sc.nextInt();
                sc.nextLine();
            } catch (InputMismatchException e) {
                System.out.println("Invalid ID format. Returning to Admin Dashboard.");
                sc.nextLine();
                return;
            }

            if (idToApprove > 0) {
                db.updateRecord("UPDATE Users SET status = 'Approved' WHERE user_id = ? AND type = 'Regular' AND status = 'Pending'", idToApprove);
                System.out.println("User ID " + idToApprove + " (Regular User) has been Approved.");
            } else {
                System.out.println("Approval cancelled.");
            }
            
        } catch (SQLException e) {
            System.out.println("Error viewing or approving users: " + e.getMessage());
        }
    }


    static void viewPendingAdminUsers() {
        try (Connection conn = db.connectDB();
             PreparedStatement pstmt = conn.prepareStatement("SELECT user_id, username, type, status FROM Users WHERE status = 'Pending' AND type = 'Admin'");
             ResultSet rs = pstmt.executeQuery()) {

            if (conn == null) return;
            
            System.out.println("---------------- Pending Admin Users -------------------");
            if (!rs.isBeforeFirst()) {
                System.out.println("No pending Admin user records found.");
                return;
            }
            
            System.out.println("ID || USERNAME || TYPE || STATUS");
            while (rs.next()) {
                System.out.printf("%s || %s || %s || %s\n", 
                                rs.getString("user_id"), 
                                rs.getString("username"), 
                                rs.getString("type"),
                                rs.getString("status"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    static void deleteUser(Scanner sc) {
        int id = -1;
        System.out.print("Enter User ID to delete: ");
        try {
            id = sc.nextInt();
            sc.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid ID format.");
            sc.nextLine();
            return;
        }

        String checkSql = "SELECT type FROM Users WHERE user_id = ?";
        try (Connection conn = db.connectDB();
             PreparedStatement pstmt = conn.prepareStatement(checkSql)) {

            if (conn == null) {
                System.out.println("Database connection failed. Cannot check user type.");
                return;
            }

            pstmt.setInt(1, id);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    String userType = rs.getString("type");
                    if ("SuperAdmin".equalsIgnoreCase(userType)) {
                        System.out.println("Error: Cannot delete a SuperAdmin account.");
                        return;
                    }
                } else {
                    System.out.println("User ID not found.");
                    return;
                }
            }
        } catch (SQLException e) {
            System.out.println("Error checking user type: " + e.getMessage());
            return;
        }

        db.deleteRecord("DELETE FROM Users WHERE user_id = ?", id);
        System.out.println("User ID " + id + " deleted successfully.");
    }

    static void Staff(Scanner sc) {
        int staffChoice;
        do {
            System.out.println("--------------------------");
            System.out.println("Staff Module:");
            System.out.println("-------------------------");
            System.out.println("1. Add Staff");
            System.out.println("2. View Staff");
            System.out.println("3. Update Staff");
            System.out.println("4. Delete Staff");
            System.out.println("5. Back");
            System.out.print("Enter choice: ");

            staffChoice = -1;
            try {
                staffChoice = sc.nextInt();
                sc.nextLine();
            } catch (InputMismatchException e) {
                System.out.println("Invalid input. Please enter a number.");
                sc.nextLine();
                continue;
            }

            switch (staffChoice) {
                case 1:
                    addStaff(sc);
                    break;
                case 2:
                    viewStaff();
                    break;
                case 3:
                    updateStaff(sc);
                    break;
                case 4:
                    deleteStaff(sc);
                    break;
                case 5:
                    System.out.println("Returning to main menu.");
                    break;
                default:
                    System.out.println("Invalid option. Please try again.");
                    break;
            }
        } while (staffChoice != 5);
    }

    static void addStaff(Scanner sc) {
        System.out.print("Enter Staff Name: ");
        String name = sc.nextLine();
        System.out.print("Enter Position: ");
        String position = sc.nextLine();
        db.addRecord("INSERT INTO Staff (name, position) VALUES (?, ?)", name, position);
    }

    static void viewStaff() {
        try (Connection conn = db.connectDB();
             PreparedStatement pstmt = conn.prepareStatement("SELECT staff_id, name, position FROM Staff");
             ResultSet rs = pstmt.executeQuery()) {

            if (conn == null) return;
            
            System.out.println("\n-------------------- All Staff --------------------");
            if (!rs.isBeforeFirst()) {
                System.out.println("No staff records found.");
                return;
            }
            
            System.out.println("ID   || NAME                 || POSITION");
            while (rs.next()) {
                System.out.printf("%-4s || %-20s || %s\n", 
                                rs.getString("staff_id"), 
                                rs.getString("name"), 
                                rs.getString("position"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    static void updateStaff(Scanner sc) {
        int id = -1;
        System.out.print("Enter Staff ID to update: ");
        try {
            id = sc.nextInt();
            sc.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid ID format.");
            sc.nextLine();
            return;
        }
        
        System.out.print("Enter new Staff Name (or press Enter to skip): ");
        String name = sc.nextLine();
        System.out.print("Enter new Position (or press Enter to skip): ");
        String position = sc.nextLine();

        boolean updated = false;
        if (!name.isEmpty()) {
            db.updateRecord("UPDATE Staff SET name = ? WHERE staff_id = ?", name, id);
            updated = true;
        }
        if (!position.isEmpty()) {
            db.updateRecord("UPDATE Staff SET position = ? WHERE staff_id = ?", position, id);
            updated = true;
        }

        if (!updated) {
            System.out.println("No changes were made.");
        }
    }
    
    static void deleteStaff(Scanner sc) {
        int id = -1;
        System.out.print("Enter Staff ID to delete: ");
        try {
            id = sc.nextInt();
            sc.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid ID format.");
            sc.nextLine();
            return;
        }
        db.deleteRecord("DELETE FROM Staff WHERE staff_id = ?", id);
    }

    static void Club(Scanner sc) {
        int clubChoice;
        do {
            System.out.println("----------------------");
            System.out.println("Club Module:");
            System.out.println("-----------------------");
            System.out.println("1. Add Club");
            System.out.println("2. View Clubs");
            System.out.println("3. Update Club");
            System.out.println("4. Delete Club");
            System.out.println("5. Back");
            System.out.print("Enter choice: ");

            clubChoice = -1;
            try {
                clubChoice = sc.nextInt();
                sc.nextLine();
            } catch (InputMismatchException e) {
                System.out.println("Invalid input. Please enter a number.");
                sc.nextLine();
                continue;
            }

            switch (clubChoice) {
                case 1:
                    addClub(sc);
                    break;
                case 2:
                    viewClubs();
                    break;
                case 3:
                    updateClub(sc);
                    break;
                case 4:
                    deleteClub(sc);
                    break;
                case 5:
                    System.out.println("Returning to main menu.");
                    break;
                default:
                    System.out.println("Invalid option. Please try again.");
                    break;
            }
        } while (clubChoice != 5);
    }
    
    static void addClub(Scanner sc) {
        System.out.print("Enter Club Name: ");
        String name = sc.nextLine();
        System.out.print("Enter Club Type: ");
        String type = sc.nextLine();
        System.out.print("Enter Description: ");
        String desc = sc.nextLine();

        int staffId = -1;
        System.out.print("Enter Staff ID: ");
        try {
            staffId = sc.nextInt();
            sc.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid Staff ID format. Club not added.");
            sc.nextLine();
            return;
        }
       
        db.addRecord("INSERT INTO Clubs (club_name, club_type, description, staff_id) VALUES (?, ?, ?, ?)", name, type, desc, staffId);
    }
    
    static void viewClubs() {
        try (Connection conn = db.connectDB();
             PreparedStatement pstmt = conn.prepareStatement("SELECT club_id, club_name, club_type, description, staff_id FROM Clubs");
             ResultSet rs = pstmt.executeQuery()) {

            if (conn == null) return;
            
            System.out.println("\n--------------------------- All Clubs ----------------------------");
            if (!rs.isBeforeFirst()) {
                System.out.println("No club records found.");
                return;
            }

            System.out.println("ID   || NAME            || TYPE            || DESCRIPTION                  || STAFF ID");
            while (rs.next()) {
                System.out.printf("%-4s || %-15s || %-15s || %-30s || %s\n", 
                                rs.getString("club_id"), 
                                rs.getString("club_name"), 
                                rs.getString("club_type"),
                                rs.getString("description"),
                                rs.getString("staff_id"));
            }
          } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    static void updateClub(Scanner sc) {
        int id = -1;
        System.out.print("Enter Club ID to update: ");
        try {
            id = sc.nextInt();
            sc.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid ID format.");
            sc.nextLine();
            return;
        }
        
        System.out.print("Enter new Club Name (or press Enter to skip): ");
        String name = sc.nextLine();
        System.out.print("Enter new Club Type (or press Enter to skip): ");
        String type = sc.nextLine();
        System.out.print("Enter new Description (or press Enter to skip): ");
        String desc = sc.nextLine();

        int staffId = 0; 
        System.out.print("Enter new Staff ID (or press 0 to skip): ");
        try {
            staffId = sc.nextInt();
            sc.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid Staff ID format. Skipping Staff ID update.");
            sc.nextLine();
        }

        boolean updated = false;
        if (!name.isEmpty()) {
            db.updateRecord("UPDATE Clubs SET club_name = ? WHERE club_id = ?", name, id);
            updated = true;
        }
        if (!type.isEmpty()) {
            db.updateRecord("UPDATE Clubs SET club_type = ? WHERE club_id = ?", type, id);
            updated = true;
        }
        if (!desc.isEmpty()) {
            db.updateRecord("UPDATE Clubs SET description = ? WHERE club_id = ?", desc, id);
            updated = true;
        }
        if (staffId != 0) {
            db.updateRecord("UPDATE Clubs SET staff_id = ? WHERE club_id = ?", staffId, id);
            updated = true;
        }

        if (!updated) {
            System.out.println("No changes were made.");
        }
    }

    static void deleteClub(Scanner sc) {
        int id = -1;
        System.out.print("Enter Club ID to delete: ");
        try {
            id = sc.nextInt();
            sc.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid ID format.");
            sc.nextLine();
            return;
        }
        db.deleteRecord("DELETE FROM Clubs WHERE club_id = ?", id);
    }
    
    static void Member(Scanner sc) {
        int memberChoice;
        do {
            System.out.println("---------------------");
            System.out.println("Members Module:");
            System.out.println("----------------------");
            System.out.println("1. Add Member");
            System.out.println("2. View Members");
            System.out.println("3. Update Member");
            System.out.println("4. Delete Member");
            System.out.println("5. Back");
            System.out.print("Enter choice: ");

            memberChoice = -1;
            try {
                memberChoice = sc.nextInt();
                sc.nextLine();
            } catch (InputMismatchException e) {
                System.out.println("Invalid input. Please enter a number.");
                sc.nextLine();
                continue;
            }

            switch (memberChoice) {
                case 1:
                    addMember(sc);
                    break;
                case 2:
                    viewMembers();
                    break;
                case 3:
                    updateMember(sc);
                    break;
                case 4:
                    deleteMember(sc);
                    break;
                case 5:
                    System.out.println("Returning to main menu.");
                    break;
                default:
                    System.out.println("Invalid option. Please try again.");
                    break;
            }
        } while (memberChoice != 5);
    }
    
    static void addMember(Scanner sc) {
        System.out.print("Enter First Name: ");
        String fname = sc.nextLine();
        System.out.print("Enter Last Name: ");
        String lname = sc.nextLine();
        System.out.print("Enter Grade Level: ");
        String grade = sc.nextLine();
        System.out.print("Enter Section: ");
        String section = sc.nextLine();
        System.out.print("Enter Contact Number: ");
        String contact = sc.nextLine();
        System.out.print("Enter Email: ");
        String email = sc.nextLine();
        
        int clubId = -1;
        System.out.print("Enter Club ID: ");
        try {
            clubId = sc.nextInt();
            sc.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid Club ID format. Member not added.");
            sc.nextLine();
            return;
        }

        db.addRecord("INSERT INTO Members (first_name, last_name, grade_level, section, contact_no, email, club_id) VALUES (?, ?, ?, ?, ?, ?, ?)",
                 fname, lname, grade, section, contact, email, clubId);
    }

    static void viewMembers() {
        try (Connection conn = db.connectDB();
             PreparedStatement pstmt = conn.prepareStatement("SELECT member_id, first_name, last_name, grade_level, section, contact_no, email, club_id FROM Members");
             ResultSet rs = pstmt.executeQuery()) {

            if (conn == null) return;

            System.out.println("\n------------------------------------------- All Members ----------------------------------------------");
            if (!rs.isBeforeFirst()) {
                System.out.println("No member records found.");
                return;
            }
            
            System.out.println("ID   || FIRST NAME      || LAST NAME       || GRADE LEVEL  || SECTION  || EMAIL   || CONTACT NO                     || CLUB ID");
            while (rs.next()) {
                System.out.printf("%-4s || %-15s || %-15s || %-12s || %-10s || %-25s || %-13s || %s\n", 
                                rs.getString("member_id"), 
                                rs.getString("first_name"), 
                                rs.getString("last_name"),
                                rs.getString("grade_level"),
                                rs.getString("section"),
                                rs.getString("email"),
                                rs.getString("contact_no"),
                                rs.getString("club_id")); 
            }
           } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    static void updateMember(Scanner sc) {
        int id = -1;
        System.out.print("Enter Member ID to update: ");
        try {
            id = sc.nextInt();
            sc.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid ID format.");
            sc.nextLine();
            return;
        }

        System.out.print("Enter new First Name (or press Enter to skip): ");
        String fname = sc.nextLine();
        System.out.print("Enter new Last Name (or press Enter to skip): ");
        String lname = sc.nextLine();
        System.out.print("Enter new Grade Level (or press Enter to skip): ");
        String grade = sc.nextLine();
        System.out.print("Enter new Section (or press Enter to skip): ");
        String section = sc.nextLine();
        System.out.print("Enter new Contact Number (or press Enter to skip): ");
        String contact = sc.nextLine();
        System.out.print("Enter new Email (or press Enter to skip): ");
        String email = sc.nextLine();
        
        int clubId = 0;
        System.out.print("Enter new Club ID (or press 0 to skip): ");
        try {
            clubId = sc.nextInt();
            sc.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid Club ID format. Skipping Club ID update.");
            sc.nextLine();
        }

        boolean updated = false;
        if (!fname.isEmpty()) {
            db.updateRecord("UPDATE Members SET first_name = ? WHERE member_id = ?", fname, id);
            updated = true;
        }
        if (!lname.isEmpty()) {
            db.updateRecord("UPDATE Members SET last_name = ? WHERE member_id = ?", lname, id);
            updated = true;
        }
        if (!grade.isEmpty()) {
            db.updateRecord("UPDATE Members SET grade_level = ? WHERE member_id = ?", grade, id);
            updated = true;
        }
        if (!section.isEmpty()) {
            db.updateRecord("UPDATE Members SET section = ? WHERE member_id = ?", section, id);
            updated = true;
        }
        if (!email.isEmpty()) {
            db.updateRecord("UPDATE Members SET contact_no = ? WHERE member_id = ?", email, id);
            updated = true;
        }
        if (!contact.isEmpty()) {
            db.updateRecord("UPDATE Members SET email = ? WHERE member_id = ?", contact, id);
            updated = true;
        }
        if (clubId != 0) {
            db.updateRecord("UPDATE Members SET club_id = ? WHERE member_id = ?", clubId, id);
            updated = true;
        }
        
        if (!updated) {
            System.out.println("No changes were made.");
        }
    }

    static void deleteMember(Scanner sc) {
        int id = -1;
        System.out.print("Enter Member ID to delete: ");
        try {
            id = sc.nextInt();
            sc.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid ID format.");
            sc.nextLine();
            return;
        }
        db.deleteRecord("DELETE FROM Members WHERE member_id = ?", id);
    }

    static void Event(Scanner sc) {
        int eventChoice;
        do {
            System.out.println("------------------------");
            System.out.println("Event Module:");
            System.out.println("------------------------");
            System.out.println("1. Add Event");
            System.out.println("2. View Events");
            System.out.println("3. Update Event");
            System.out.println("4. Delete Event");
            System.out.println("5. Back");
            System.out.print("Enter choice: ");

            eventChoice = -1;
            try {
                eventChoice = sc.nextInt();
                sc.nextLine();
            } catch (InputMismatchException e) {
                System.out.println("Invalid input. Please enter a number.");
                sc.nextLine();
                continue;
            }

            switch (eventChoice) {
                case 1:
                    addEvent(sc);
                    break;
                case 2:
                    viewEvents();
                    break;
                case 3:
                    updateEvent(sc);
                    break;
                case 4:
                    deleteEvent(sc);
                    break;
                case 5:
                    System.out.println("Returning to main menu.");
                    break;
                default:
                    System.out.println("Invalid option. Please try again.");
                    break;
            }
        } while (eventChoice != 5);
    }
    
    static void addEvent(Scanner sc) {
        System.out.print("Enter Event Name: ");
        String name = sc.nextLine();
        System.out.print("Enter Event Date (YYYY-MM-DD): ");
        String date = sc.nextLine();
        System.out.print("Enter Location: ");
        String location = sc.nextLine();
        System.out.print("Enter Description: ");
        String desc = sc.nextLine();

        int clubId = -1;
        System.out.print("Enter Club ID: ");
        try {
            clubId = sc.nextInt();
            sc.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid Club ID format. Event not added.");
            sc.nextLine();
            return;
        }

        db.addRecord("INSERT INTO Events (event_name, event_date, location, description, club_id) VALUES (?, ?, ?, ?, ?)",
                 name, date, location, desc, clubId);
    }
    
    static void viewEvents() {
        try (Connection conn = db.connectDB();
             PreparedStatement pstmt = conn.prepareStatement("SELECT event_id, event_name, event_date, location, description, club_id FROM Events");
             ResultSet rs = pstmt.executeQuery()) {

            if (conn == null) return;
            
            System.out.println("\n------------------------------------------- All Events ------------------------------------------");
            if (!rs.isBeforeFirst()) {
                System.out.println("No event records found.");
                return;
            }
            
            System.out.println("ID   || EVENT NAME      || DATE         || LOCATION      || DESCRIPTION            || CLUB ID");
            while (rs.next()) {
                System.out.printf("%-4s || %-15s || %-12s || %-15s || %-25s || %s\n", 
                                rs.getString("event_id"), 
                                rs.getString("event_name"), 
                                rs.getString("event_date"),
                                rs.getString("location"),
                                rs.getString("description"),
                                rs.getString("club_id"));
            }
            } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    static void updateEvent(Scanner sc) {
        int id = -1;
        System.out.print("Enter Event ID to update: ");
        try {
            id = sc.nextInt();
            sc.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid ID format.");
            sc.nextLine();
            return;
        }
        
        System.out.print("Enter new Event Name (or press Enter to skip): ");
        String name = sc.nextLine();
        System.out.print("Enter new Event Date (YYYY-MM-DD, or press Enter to skip): ");
        String date = sc.nextLine();
        System.out.print("Enter new Location (or press Enter to skip): ");
        String location = sc.nextLine();
        System.out.print("Enter new Description (or press Enter to skip): ");
        String desc = sc.nextLine();
        
        int clubId = 0;
        System.out.print("Enter new Club ID (or press 0 to skip): ");
        try {
            clubId = sc.nextInt();
            sc.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid Club ID format. Skipping Club ID update.");
            sc.nextLine();
        }
        
        boolean updated = false;
        if (!name.isEmpty()) {
            db.updateRecord("UPDATE Events SET event_name = ? WHERE event_id = ?", name, id);
            updated = true;
        }
        if (!date.isEmpty()) {
            db.updateRecord("UPDATE Events SET event_date = ? WHERE event_id = ?", date, id);
            updated = true;
        }
        if (!location.isEmpty()) {
            db.updateRecord("UPDATE Events SET location = ? WHERE event_id = ?", location, id);
            updated = true;
        }
        if (!desc.isEmpty()) {
            db.updateRecord("UPDATE Events SET description = ? WHERE event_id = ?", desc, id);
            updated = true;
        }
        if (clubId != 0) {
            db.updateRecord("UPDATE Events SET club_id = ? WHERE event_id = ?", clubId, id);
            updated = true;
        }
        
        if (!updated) {
            System.out.println("No changes were made.");
        }
    }

    static void deleteEvent(Scanner sc) {
        int id = -1;
        System.out.print("Enter Event ID to delete: ");
        try {
            id = sc.nextInt();
            sc.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid ID format.");
            sc.nextLine();
            return;
        }
        db.deleteRecord("DELETE FROM Events WHERE event_id = ?", id);
    }
    
    static void Participation(Scanner sc) {
        int participationChoice;
        do {
            System.out.println("---------------------------");
            System.out.println("Participation Module:");
            System.out.println("----------------------------");
            System.out.println("1. Add Participation");
            System.out.println("2. View Participation");
            System.out.println("3. Update Participation");
            System.out.println("4. Delete Participation");
            System.out.println("5. Back");
            System.out.print("Enter choice: ");

            participationChoice = -1;
            try {
                participationChoice = sc.nextInt();
                sc.nextLine();
            } catch (InputMismatchException e) {
                System.out.println("Invalid input. Please enter a number.");
                sc.nextLine();
                continue;
            }

            switch (participationChoice) {
                case 1:
                    addParticipation(sc);
                    break;
                case 2:
                    viewParticipation();
                    break;
                case 3:
                    updateParticipation(sc);
                    break;
                case 4:
                    deleteParticipation(sc);
                    break;
                case 5:
                    System.out.println("Returning to main menu.");
                    break;
                default:
                    System.out.println("Invalid option. Please try again.");
                    break;
            }
        } while (participationChoice != 5);
    }
    
    static void addParticipation(Scanner sc) {
        int memberId = -1;
        System.out.print("Enter Member ID: ");
        try {
            memberId = sc.nextInt();
            sc.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid Member ID format.");
            sc.nextLine();
            return;
        }

        int eventId = -1;
        System.out.print("Enter Event ID: ");
        try {
            eventId = sc.nextInt();
            sc.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid Event ID format.");
            sc.nextLine();
            return;
        }

        System.out.print("Enter Role: ");
        String role = sc.nextLine();
        System.out.print("Enter Attendance Status: ");
        String status = sc.nextLine();

        db.addRecord("INSERT INTO Participation (member_id, event_id, role, attendance_status) VALUES (?, ?, ?, ?)",
                 memberId, eventId, role, status);
    }

    static void viewParticipation() {
        try (Connection conn = db.connectDB();
             PreparedStatement pstmt = conn.prepareStatement("SELECT participation_id, member_id, event_id, role, attendance_status FROM Participation");
             ResultSet rs = pstmt.executeQuery()) {

            if (conn == null) return;
            
            System.out.println("\n--------------------------- All Participation ---------------------------");
            if (!rs.isBeforeFirst()) {
                System.out.println("No participation records found.");
                return;
            }

           
            System.out.println("ID   || MEMBER ID  || EVENT ID   || ROLE         || ATTENDANCE STATUS");
            
            while (rs.next()) {
                System.out.printf("%-4s || %-10s || %-10s || %-15s || %s\n", 
                                rs.getString("participation_id"), 
                                rs.getString("member_id"), 
                                rs.getString("event_id"),
                                rs.getString("role"),
                                rs.getString("attendance_status"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    static void updateParticipation(Scanner sc) {
        int id = -1;
        System.out.print("Enter Participation ID to update: ");
        try {
            id = sc.nextInt();
            sc.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid ID format.");
            sc.nextLine();
            return;
        }

        System.out.print("Enter new Role (or press Enter to skip): ");
        String role = sc.nextLine();
        System.out.print("Enter new Attendance Status (or press Enter to skip): ");
        String status = sc.nextLine();

        boolean updated = false;
        if (!role.isEmpty()) {
            db.updateRecord("UPDATE Participation SET role = ? WHERE participation_id = ?", role, id);
            updated = true;
        }
        if (!status.isEmpty()) {
            db.updateRecord("UPDATE Participation SET attendance_status = ? WHERE participation_id = ?", status, id);
            updated = true;
        }
        
        if (!updated) {
            System.out.println("No changes were made.");
        }
    }

    static void deleteParticipation(Scanner sc) {
        int id = -1;
        System.out.print("Enter Participation ID to delete: ");
        try {
            id = sc.nextInt();
            sc.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid ID format.");
            sc.nextLine();
            return;
        }
        db.deleteRecord("DELETE FROM Participation WHERE participation_id = ?", id);
    }
}