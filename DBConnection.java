
import java.sql.Connection;
import java.sql.DriverManager;

public class DBConnection {

    private static final String URL =
        "jdbc:mysql://localhost:3306/railway_db";

    private static final String USER = "root";

    private static final String PASSWORD =
        "YOUR_MYSQL_PASSWORD";

    public static Connection getConnection() {

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");

            Connection con = DriverManager.getConnection(
                URL, USER, PASSWORD
            );

            return con;

        } catch (Exception e) {
            System.out.println("Database Connection Error!");
            e.printStackTrace();
            return null;
        }
    }
}
