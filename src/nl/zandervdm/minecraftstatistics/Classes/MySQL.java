package nl.zandervdm.minecraftstatistics.Classes;

import nl.zandervdm.minecraftstatistics.Main;
import org.bukkit.Bukkit;

import java.sql.*;

public class MySQL {

    public Connection connection;

    protected static String host;
    protected static Integer port;
    protected static String database;
    protected static String username;
    protected static String password;
    public static String servername;
    public static String table;
    protected static String sslmode;
    protected static Boolean allowPublicKeyRetrieval;

    public boolean openConnection()
    {

        host        = Main.config.getString("mysql.host");
        port        = Main.config.getInt("mysql.port");
        database    = Main.config.getString("mysql.database");
        username    = Main.config.getString("mysql.username");
        password    = Main.config.getString("mysql.password");
        servername  = Main.config.getString("servername");
        table       = Main.config.getString("mysql.table");
        sslmode     = Main.config.getString("mysql.sslmode", "REQUIRED");
        allowPublicKeyRetrieval = Main.config.getBoolean("mysql.allowPublicKeyRetrieval", false);
        if(table == null){
            table = "stats";
        }
        if(sslmode == null || sslmode.trim().isEmpty()){
            sslmode = "REQUIRED";
        }else{
            sslmode = sslmode.trim().toUpperCase();
        }

        try{
            this.connection = connect();
            return this.connection != null && !this.connection.isClosed();
        }catch (Exception e){
            Bukkit.getLogger().severe("[MinecraftStatistics] Could not connect to the MySQL database: " + e.getMessage());
            e.printStackTrace();
            this.connection = null;
            return false;
        }
    }

    public void validateDatabase(){
        try {
            if(connection == null || connection.isClosed() || connection.isReadOnly() || !connection.isValid(5)){
                this.openConnection();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void update(String query)
    {
        try {
            PreparedStatement statement = connection.prepareStatement(query);
            statement.execute();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void update(String query, boolean silence)
    {
        try {
            PreparedStatement statement = connection.prepareStatement(query);
            statement.execute();
        } catch (SQLException e) {
            if(silence){
                //Ignore
            }else{
                e.printStackTrace();
            }
        }
    }

    public void updateAsync(final String query){
        Bukkit.getScheduler().runTaskAsynchronously(Main.plugin, new Runnable() {
            @Override
            public void run() {
                if(!openConnection()){
                    return;
                }
                update(query);
                closeConnection();
            }
        });
    }

    public ResultSet get(String query)
    {
        try {
            validateDatabase();
            if(connection == null){
                return null;
            }
            PreparedStatement statement = connection.prepareStatement(query);
            return statement.executeQuery();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    private Connection connect() throws ClassNotFoundException, SQLException
    {
        try {
            // Connector/J 8.x
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            // Fallback for legacy Connector/J 5.x
            Class.forName("com.mysql.jdbc.Driver");
        }
        // Enforce an encrypted (TLS) connection. Over TLS the caching_sha2_password plugin
        // no longer needs RSA "Public Key Retrieval" (blocked by default), which is the root
        // cause of "Public Key Retrieval is not allowed". TLS also protects credentials in
        // transit, unlike merely enabling allowPublicKeyRetrieval on a plaintext connection.
        String url = "jdbc:mysql://" + host + ":" + port + "/" + database
                + "?sslMode=" + sslmode
                + "&allowPublicKeyRetrieval=" + allowPublicKeyRetrieval
                + "&autoReconnect=true&serverTimezone=UTC&characterEncoding=UTF-8";
        connection = DriverManager.getConnection(url, username, password);
        return connection;
    }

    public void closeConnection()
    {
        try {
            this.connection.close();
        } catch (SQLException e) {
            // Most likely no connection
        }
    }

}
