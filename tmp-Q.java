import java.sql.*;
public class Q {
  public static void main(String[] a) throws Exception {
    Class.forName("com.mysql.cj.jdbc.Driver");
    try (Connection c = DriverManager.getConnection("jdbc:mysql://localhost:3306/somirk","root","root");
         Statement s = c.createStatement();
         ResultSet rs = s.executeQuery("SELECT id,name,icon,path FROM sys_navigation WHERE id IN ('nav-server-manager','nav-druid','nav-server','nav-api') OR name LIKE '%SQL%' OR name LIKE '%服务器%'")) {
      while (rs.next()) System.out.println(rs.getString(1)+"|"+rs.getString(2)+"|"+rs.getString(3)+"|"+rs.getString(4));
    }
  }
}
