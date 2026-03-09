import java.io.*;
import java.text.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Main class that handles the Library Management System operations
 */
public class Main {
    private static List<LibraryItem> items = new ArrayList<>();
    private static List<User> users = new ArrayList<>();
    private static final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy");

    /**
     * Entry point of the application
     * @param args Command line arguments: itemsFile, usersFile, commandsFile, outputFile
     */
    public static void main(String[] args) {
        if (args.length != 4) {
            System.out.println("Usage: java Main itemsFile usersFile commandsFile outputFile");
            return;
        }
        readItems(args[0]);
        readUsers(args[1]);
        processCommands(args[2], args[3]);
    }

    /**
     * Reads library items from the specified file
     * @param filename The path to the items file
     */
    private static void readItems(String filename) {
        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",");
                switch (parts[0].charAt(0)) {
                    case 'B': items.add(new Book(parts[1], parts[2], parts[4], parts[3], parts[5])); break;
                    case 'M': items.add(new Magazine(parts[1], parts[2], parts[4], parts[3], parts[5])); break;
                    case 'D': items.add(new DVD(parts[1], parts[2], parts[4], parts[3], parts[5], parts[6])); break;
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading items file: " + e.getMessage());
        }
    }

    /**
     * Reads users from the specified file
     * @param filename The path to the users file
     */
    private static void readUsers(String filename) {
        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",");
                switch (parts[0].charAt(0)) {
                    case 'S': users.add(new Student(parts[2], parts[1], parts[3], parts[4], parts[5], parts[6])); break;
                    case 'A': users.add(new AcademicMember(parts[2], parts[1], parts[3], parts[4], parts[5], parts[6])); break;
                    case 'G': users.add(new GuestUser(parts[2], parts[1], parts[3], parts[4])); break;
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading users file: " + e.getMessage());
        }
    }

    /**
     * Processes commands from the specified file and writes results to the output file
     * @param commandsFile The path to the commands file
     * @param outputFile The path to the output file
     */
    private static void processCommands(String commandsFile, String outputFile) {
        try (BufferedReader br = new BufferedReader(new FileReader(commandsFile));
             BufferedWriter bw = new BufferedWriter(new FileWriter(outputFile))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",");
                switch (parts[0]) {
                    case "borrow": processBorrow(parts[1], parts[2], parts[3], bw); break;
                    case "return": processReturn(parts[1], parts[2], bw); break;
                    case "pay": processPay(parts[1], bw); break;
                    case "displayUsers": displayUsers(bw); break;
                    case "displayItems": displayItems(bw); break;
                }
            }
        } catch (IOException e) {
            System.err.println("Error processing commands: " + e.getMessage());
        }
    }

    /**
     * Processes a borrow command
     * @param userId The ID of the user who wants to borrow
     * @param itemId The ID of the item to be borrowed
     * @param borrowDate The date of borrowing
     * @param writer Writer to output results
     */
    private static void processBorrow(String userId, String itemId, String borrowDate, BufferedWriter writer) throws IOException {
        User user = findUser(userId);
        LibraryItem item = findItem(itemId);
        
        if (user == null || item == null) return;
        
        if (user.getPenalty() >= 6) {
            writer.write(user.getName() + " cannot borrow " + item.getName() + ", you must first pay the penalty amount! " + user.getPenalty() + "$\n");
            return;
        }
        
        if (item.isBorrowed()) {
            writer.write(user.getName() + " cannot borrow " + item.getName() + ", it is not available!\n");
            return;
        }
        
        if (!user.canBorrow(item)) {
            String itemType = item.getType().equals("reference") ? "reference" : 
                             (item.getType().equals("rare") || item.getType().equals("limited")) ? item.getType() : "";
            writer.write(user.getName() + " cannot borrow " + itemType + " item!\n");
            return;
        }
        
        if (user.getBorrowedItems().size() >= user.getMaxItems()) {
            writer.write(user.getName() + " cannot borrow " + item.getName() + ", since the borrow limit has been reached!\n");
            return;
        }
        
        try {
            user.borrowItem(item, dateFormat.parse(borrowDate));
            writer.write(user.getName() + " successfully borrowed! " + item.getName() + "\n");
        } catch (ParseException e) {
            System.err.println("Error parsing date: " + e.getMessage());
        }
    }

    /**
     * Processes a return command
     * @param userId The ID of the user returning an item
     * @param itemId The ID of the item being returned
     * @param writer Writer to output results
     */
    private static void processReturn(String userId, String itemId, BufferedWriter writer) throws IOException {
        User user = findUser(userId);
        LibraryItem item = findItem(itemId);
        
        if (user == null || item == null) return;
        
        if (user.returnItem(item)) {
            writer.write(user.getName() + " successfully returned " + item.getName() + "\n");
        } else {
            writer.write(user.getName() + " did not borrow " + item.getName() + "!\n");
        }
    }

    /**
     * Processes a pay command to clear a user's penalty
     * @param userId The ID of the user paying their penalty
     * @param writer Writer to output results
     */
    private static void processPay(String userId, BufferedWriter writer) throws IOException {
        User user = findUser(userId);
        if (user == null) return;
        user.payPenalty();
        writer.write(user.getName() + " has paid penalty\n");
    }

    /**
     * Displays information about all users
     * @param writer Writer to output results
     */
    private static void displayUsers(BufferedWriter writer) throws IOException {
        writer.write("\n\n");
        Collections.sort(users, Comparator.comparing(User::getId));
        for (User user : users) {
            writer.write("------ User Information for " + user.getId() + " ------\n");
            writer.write(user.getInformation() + "\n\n");
        }
    }

    /**
     * Displays information about all library items
     * @param writer Writer to output results
     */
    private static void displayItems(BufferedWriter writer) throws IOException {
        writer.write("\n\n");
        Collections.sort(items, Comparator.comparing(LibraryItem::getId));
        for (LibraryItem item : items) {
            writer.write("------ Item Information for " + item.getId() + " ------\n");
            writer.write(item.getInformation() + "\n\n");
        }
    }

    /**
     * Finds a user by their ID
     * @param userId The ID of the user to find
     * @return The found user or null if not found
     */
    private static User findUser(String userId) {
        for (User user : users) {
            if (user.getId().equals(userId)) return user;
        }
        return null;
    }

    /**
     * Finds a library item by its ID
     * @param itemId The ID of the item to find
     * @return The found item or null if not found
     */
    private static LibraryItem findItem(String itemId) {
        for (LibraryItem item : items) {
            if (item.getId().equals(itemId)) return item;
        }
        return null;
    }
}

/**
 * Abstract class representing a Library Item
 */
abstract class LibraryItem {
    private String id, name, type;
    private boolean borrowed;
    private Date borrowDate;
    private User borrowedBy;

    /**
     * Constructor for the LibraryItem class
     * @param id The unique ID of the item
     * @param name The name of the item
     * @param type The type of the item (normal, reference, rare, limited)
     */
    public LibraryItem(String id, String name, String type) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.borrowed = false;
        this.borrowDate = null;
        this.borrowedBy = null;
    }

    /**
     * Gets the ID of the item
     * @return The item's ID
     */
    public String getId() { return id; }
    
    /**
     * Gets the name of the item
     * @return The item's name
     */
    public String getName() { return name; }
    
    /**
     * Gets the type of the item
     * @return The item's type
     */
    public String getType() { return type; }
    
    /**
     * Checks if the item is currently borrowed
     * @return True if borrowed, false otherwise
     */
    public boolean isBorrowed() { return borrowed; }
    
    /**
     * Gets the date when the item was borrowed
     * @return The borrow date
     */
    public Date getBorrowDate() { return borrowDate; }
    
    /**
     * Gets the user who borrowed the item
     * @return The user who borrowed the item
     */
    public User getBorrowedBy() { return borrowedBy; }

    /**
     * Sets the item as borrowed
     * @param user The user who is borrowing the item
     * @param date The date of borrowing
     */
    public void setBorrowed(User user, Date date) {
        this.borrowed = true;
        this.borrowedBy = user;
        this.borrowDate = date;
    }

    /**
     * Sets the item as returned
     */
    public void setReturned() {
        this.borrowed = false;
        this.borrowedBy = null;
        this.borrowDate = null;
    }

    /**
     * Gets formatted information about the item
     * @return A string containing item information
     */
    public String getInformation() {
        StringBuilder sb = new StringBuilder();
        sb.append("ID: ").append(id).append(" Name: ").append(name).append(" Status: ");
        
        if (borrowed) {
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy");
            sb.append("Borrowed Borrowed Date: ").append(dateFormat.format(borrowDate))
              .append(" Borrowed by: ").append(borrowedBy.getName());
        } else {
            sb.append("Available");
        }
        
        return sb.toString();
    }

    /**
     * Gets additional information specific to the item type
     * @return Additional item information
     */
    public abstract String getAdditionalInformation();
}

/**
 * Class representing a Book
 */
class Book extends LibraryItem {
    private String author, genre;

    /**
     * Constructor for the Book class
     * @param id The unique ID of the book
     * @param name The title of the book
     * @param genre The genre of the book
     * @param author The author of the book
     * @param type The type of the book
     */
    public Book(String id, String name, String genre, String author, String type) {
        super(id, name, type);
        this.author = author;
        this.genre = genre;
    }

    /**
     * Gets additional information about the book
     * @return A string containing author and genre information
     */
    @Override
    public String getAdditionalInformation() {
        return "Author: " + author + " Genre: " + genre;
    }

    /**
     * Gets complete information about the book
     * @return A string containing all book information
     */
    @Override
    public String getInformation() {
        return super.getInformation() + "\n" + getAdditionalInformation();
    }
}

/**
 * Class representing a Magazine
 */
class Magazine extends LibraryItem {
    private String publisher, category;

    /**
     * Constructor for the Magazine class
     * @param id The unique ID of the magazine
     * @param name The title of the magazine
     * @param category The category of the magazine
     * @param publisher The publisher of the magazine
     * @param type The type of the magazine
     */
    public Magazine(String id, String name, String category, String publisher, String type) {
        super(id, name, type);
        this.publisher = publisher;
        this.category = category;
    }

    /**
     * Gets additional information about the magazine
     * @return A string containing publisher and category information
     */
    @Override
    public String getAdditionalInformation() {
        return "Publisher: " + publisher + " Category: " + category;
    }

    /**
     * Gets complete information about the magazine
     * @return A string containing all magazine information
     */
    @Override
    public String getInformation() {
        return super.getInformation() + "\n" + getAdditionalInformation();
    }
}

/**
 * Class representing a DVD
 */
class DVD extends LibraryItem {
    private String director, category, runtime;

    /**
     * Constructor for the DVD class
     * @param id The unique ID of the DVD
     * @param name The title of the DVD
     * @param category The category of the DVD
     * @param director The director of the DVD
     * @param runtime The runtime of the DVD in minutes
     * @param type The type of the DVD
     */
    public DVD(String id, String name, String category, String director, String runtime, String type) {
        super(id, name, type);
        this.director = director;
        this.category = category;
        this.runtime = runtime;
    }

    /**
     * Gets additional information about the DVD
     * @return A string containing director, category, and runtime information
     */
    @Override
    public String getAdditionalInformation() {
        return "Director: " + director + " Category: " + category + " Runtime: " + runtime;
    }

    /**
     * Gets complete information about the DVD
     * @return A string containing all DVD information
     */
    @Override
    public String getInformation() {
        return super.getInformation() + "\n" + getAdditionalInformation();
    }
}

/**
 * Abstract class representing a User
 */
abstract class User {
    private String id, name, phoneNumber;
    private List<LibraryItem> borrowedItems;
    private double penalty;

    /**
     * Constructor for the User class
     * @param id The unique ID of the user
     * @param name The name of the user
     * @param phoneNumber The phone number of the user
     */
    public User(String id, String name, String phoneNumber) {
        this.id = id;
        this.name = name;
        this.phoneNumber = phoneNumber;
        this.borrowedItems = new ArrayList<>();
        this.penalty = 0.0;
    }

    /**
     * Gets the ID of the user
     * @return The user's ID
     */
    public String getId() { return id; }
    
    /**
     * Gets the name of the user
     * @return The user's name
     */
    public String getName() { return name; }
    
    /**
     * Gets the phone number of the user
     * @return The user's phone number
     */
    public String getPhoneNumber() { return phoneNumber; }
    
    /**
     * Gets the list of items borrowed by the user
     * @return List of borrowed items
     */
    public List<LibraryItem> getBorrowedItems() { return borrowedItems; }
    
    /**
     * Gets the penalty amount for the user
     * @return The penalty amount
     */
    public double getPenalty() { return penalty; }
    
    /**
     * Pays the penalty amount
     */
    public void payPenalty() { this.penalty = 0.0; }
    
    /**
     * Adds penalty amount to the user
     * @param amount The amount to add
     */
    public void addPenalty(double amount) { this.penalty += amount; }

    /**
     * Gets the maximum number of items this user can borrow
     * @return Maximum items
     */
    public abstract int getMaxItems();
    
    /**
     * Gets the maximum days this user can borrow items
     * @return Maximum days
     */
    public abstract int getMaxDays();
    
    /**
     * Checks if this user can borrow the specified item
     * @param item The item to check
     * @return True if the user can borrow the item, false otherwise
     */
    public abstract boolean canBorrow(LibraryItem item);

    /**
     * Borrows an item
     * @param item The item to borrow
     * @param date The date of borrowing
     */
    public void borrowItem(LibraryItem item, Date date) {
        item.setBorrowed(this, date);
        borrowedItems.add(item);
        checkOverdueItems();
    }

    /**
     * Returns an item
     * @param item The item to return
     * @return True if the return was successful, false otherwise
     */
    public boolean returnItem(LibraryItem item) {
        if (borrowedItems.contains(item)) {
            borrowedItems.remove(item);
            item.setReturned();
            return true;
        }
        return false;
    }

    /**
     * Checks for overdue items and applies penalties
     */
    public void checkOverdueItems() {
        Date currentDate = new Date();
        List<LibraryItem> itemsToReturn = new ArrayList<>();
        
        for (LibraryItem item : borrowedItems) {
            long diffInDays = TimeUnit.DAYS.convert(
                currentDate.getTime() - item.getBorrowDate().getTime(), TimeUnit.MILLISECONDS);
            
            if (diffInDays > getMaxDays()) {
                addPenalty(2.0);
                itemsToReturn.add(item);
            }
        }
        
        for (LibraryItem item : itemsToReturn) {
            returnItem(item);
        }
    }

    /**
     * Gets basic information about the user
     * @return A string containing basic user information
     */
    public String getBasicInformation() {
        return "Name: " + name + " Phone: " + phoneNumber;
    }

    /**
     * Gets complete information about the user
     * @return A string containing all user information
     */
    public abstract String getInformation();
}

/**
 * Class representing a Student
 */
class Student extends User {
    private String department, faculty, grade;
    private static final int MAX_ITEMS = 5;
    private static final int MAX_DAYS = 30;

    /**
     * Constructor for the Student class
     * @param id The unique ID of the student
     * @param name The name of the student
     * @param phoneNumber The phone number of the student
     * @param department The department of the student
     * @param faculty The faculty of the student
     * @param grade The grade of the student
     */
    public Student(String id, String name, String phoneNumber, String department, String faculty, String grade) {
        super(id, name, phoneNumber);
        this.department = department;
        this.faculty = faculty;
        this.grade = grade;
    }

    /**
     * Gets the maximum number of items a student can borrow
     * @return Maximum items
     */
    @Override
    public int getMaxItems() { return MAX_ITEMS; }
    
    /**
     * Gets the maximum days a student can borrow items
     * @return Maximum days
     */
    @Override
    public int getMaxDays() { return MAX_DAYS; }

    /**
     * Checks if a student can borrow the specified item
     * @param item The item to check
     * @return True if the student can borrow the item, false otherwise
     */
    @Override
    public boolean canBorrow(LibraryItem item) {
        return !item.getType().equals("reference");
    }

    /**
     * Gets complete information about the student
     * @return A string containing all student information
     */
    @Override
    public String getInformation() {
        return getBasicInformation() + "\nFaculty: " + faculty + " Department: " + department + " Grade: " + grade + "th";
    }
}

/**
 * Class representing an Academic Member
 */
class AcademicMember extends User {
    private String department, faculty, title;
    private static final int MAX_ITEMS = 3;
    private static final int MAX_DAYS = 15;

    /**
     * Constructor for the AcademicMember class
     * @param id The unique ID of the academic member
     * @param name The name of the academic member
     * @param phoneNumber The phone number of the academic member
     * @param department The department of the academic member
     * @param faculty The faculty of the academic member
     * @param title The title of the academic member
     */
    public AcademicMember(String id, String name, String phoneNumber, String department, String faculty, String title) {
        super(id, name, phoneNumber);
        this.department = department;
        this.faculty = faculty;
        this.title = title;
    }

    /**
     * Gets the maximum number of items an academic member can borrow
     * @return Maximum items
     */
    @Override
    public int getMaxItems() { return MAX_ITEMS; }
    
    /**
     * Gets the maximum days an academic member can borrow items
     * @return Maximum days
     */
    @Override
    public int getMaxDays() { return MAX_DAYS; }
    
    /**
     * Checks if an academic member can borrow the specified item
     * @param item The item to check
     * @return True if the academic member can borrow the item
     */
    @Override
    public boolean canBorrow(LibraryItem item) { return true; }

    /**
     * Gets the full name with title for the academic member
     * @return The academic member's name with title
     */
    @Override
    public String getName() {
        return title + " " + super.getName();
    }

    /**
     * Gets complete information about the academic member
     * @return A string containing all academic member information
     */
    @Override
    public String getInformation() {
        return "Name: " + title + " " + super.getName() + " Phone: " + getPhoneNumber() +
               "\nFaculty: " + faculty + " Department: " + department;
    }
}

/**
 * Class representing a Guest User
 */
class GuestUser extends User {
    private String occupation;
    private static final int MAX_ITEMS = 1;
    private static final int MAX_DAYS = 7;

    /**
     * Constructor for the GuestUser class
     * @param id The unique ID of the guest user
     * @param name The name of the guest user
     * @param phoneNumber The phone number of the guest user
     * @param occupation The occupation of the guest user
     */
    public GuestUser(String id, String name, String phoneNumber, String occupation) {
        super(id, name, phoneNumber);
        this.occupation = occupation;
    }

    /**
     * Gets the maximum number of items a guest user can borrow
     * @return Maximum items
     */
    @Override
    public int getMaxItems() { return MAX_ITEMS; }
    
    /**
     * Gets the maximum days a guest user can borrow items
     * @return Maximum days
     */
    @Override
    public int getMaxDays() { return MAX_DAYS; }

    /**
     * Checks if a guest user can borrow the specified item
     * @param item The item to check
     * @return True if the guest can borrow the item, false otherwise
     */
    @Override
    public boolean canBorrow(LibraryItem item) {
        return !item.getType().equals("rare") && !item.getType().equals("limited");
    }

    /**
     * Gets complete information about the guest user
     * @return A string containing all guest user information
     */
    @Override
    public String getInformation() {
        return getBasicInformation() + "\nOccupation: " + occupation;
    }
}
