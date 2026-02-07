package com.familylink.managers;

import com.familylink.FamilyLink;
import com.familylink.models.Family;
import com.familylink.models.FamilyMember;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.io.File;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Manages database operations for FamilyLink
 * Supports SQLite (default) and MySQL
 */
public class DatabaseManager {

    private final FamilyLink plugin;
    private Connection connection;
    private final String dbType;

    public DatabaseManager(FamilyLink plugin) {
        this.plugin = plugin;
        this.dbType = plugin.getConfig().getString("database.type", "sqlite").toLowerCase();
    }

    public boolean initialize() {
        try {
            if (dbType.equals("mysql")) {
                initializeMySQL();
            } else {
                initializeSQLite();
            }
            createTables();
            return true;
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to initialize database: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    private void initializeSQLite() throws SQLException {
        File dataFolder = plugin.getDataFolder();
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }

        File dbFile = new File(dataFolder, "familylink.db");
        String url = "jdbc:sqlite:" + dbFile.getAbsolutePath();

        connection = DriverManager.getConnection(url);
        plugin.getLogger().info("Connected to SQLite database.");
    }

    private void initializeMySQL() throws SQLException {
        String host = plugin.getConfig().getString("database.mysql.host", "localhost");
        int port = plugin.getConfig().getInt("database.mysql.port", 3306);
        String database = plugin.getConfig().getString("database.mysql.database", "familylink");
        String username = plugin.getConfig().getString("database.mysql.username", "root");
        String password = plugin.getConfig().getString("database.mysql.password", "");

        String url = "jdbc:mysql://" + host + ":" + port + "/" + database + "?useSSL=false&autoReconnect=true";

        connection = DriverManager.getConnection(url, username, password);
        plugin.getLogger().info("Connected to MySQL database.");
    }

    private void createTables() throws SQLException {
        String autoIncrement = dbType.equals("mysql") ? "AUTO_INCREMENT" : "AUTOINCREMENT";

        // Families table
        String createFamilies = """
            CREATE TABLE IF NOT EXISTS families (
                id INTEGER PRIMARY KEY %s,
                parent_uuid VARCHAR(36) NOT NULL UNIQUE,
                parent_name VARCHAR(16) NOT NULL,
                home_world VARCHAR(64),
                home_x DOUBLE,
                home_y DOUBLE,
                home_z DOUBLE,
                home_yaw FLOAT,
                home_pitch FLOAT,
                created_at BIGINT NOT NULL
            )
            """.formatted(autoIncrement);

        // Family members table
        String createMembers = """
            CREATE TABLE IF NOT EXISTS family_members (
                id INTEGER PRIMARY KEY %s,
                family_id INTEGER NOT NULL,
                child_uuid VARCHAR(36) NOT NULL UNIQUE,
                child_name VARCHAR(16) NOT NULL,
                death_respawn_enabled BOOLEAN DEFAULT FALSE,
                death_respawn_radius INTEGER DEFAULT 10,
                proximity_alert_enabled BOOLEAN DEFAULT FALSE,
                proximity_alert_distance INTEGER DEFAULT 1000,
                joined_at BIGINT NOT NULL,
                FOREIGN KEY (family_id) REFERENCES families(id) ON DELETE CASCADE
            )
            """.formatted(autoIncrement);

        try (Statement stmt = connection.createStatement()) {
            stmt.execute(createFamilies);
            stmt.execute(createMembers);
        }

        plugin.getLogger().info("Database tables created/verified.");
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                plugin.getLogger().info("Database connection closed.");
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("Error closing database: " + e.getMessage());
        }
    }

    private Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            if (dbType.equals("mysql")) {
                initializeMySQL();
            } else {
                initializeSQLite();
            }
        }
        return connection;
    }

    // ============ Family Operations ============

    public Family createFamily(UUID parentUuid, String parentName) {
        String sql = "INSERT INTO families (parent_uuid, parent_name, created_at) VALUES (?, ?, ?)";

        try (PreparedStatement stmt = getConnection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            long now = System.currentTimeMillis();
            stmt.setString(1, parentUuid.toString());
            stmt.setString(2, parentName);
            stmt.setLong(3, now);
            stmt.executeUpdate();

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    return new Family(id, parentUuid, parentName, null, now);
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to create family: " + e.getMessage());
        }
        return null;
    }

    public Family getFamilyByParent(UUID parentUuid) {
        String sql = "SELECT * FROM families WHERE parent_uuid = ?";

        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setString(1, parentUuid.toString());

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return familyFromResultSet(rs);
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to get family: " + e.getMessage());
        }
        return null;
    }

    public Family getFamilyById(int id) {
        String sql = "SELECT * FROM families WHERE id = ?";

        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setInt(1, id);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return familyFromResultSet(rs);
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to get family by id: " + e.getMessage());
        }
        return null;
    }

    public List<Family> getAllFamilies() {
        List<Family> families = new ArrayList<>();
        String sql = "SELECT * FROM families";

        try (Statement stmt = getConnection().createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                families.add(familyFromResultSet(rs));
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to get all families: " + e.getMessage());
        }
        return families;
    }

    public void updateFamilyHome(int familyId, Location home) {
        String sql = "UPDATE families SET home_world = ?, home_x = ?, home_y = ?, home_z = ?, home_yaw = ?, home_pitch = ? WHERE id = ?";

        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            if (home != null && home.getWorld() != null) {
                stmt.setString(1, home.getWorld().getName());
                stmt.setDouble(2, home.getX());
                stmt.setDouble(3, home.getY());
                stmt.setDouble(4, home.getZ());
                stmt.setFloat(5, home.getYaw());
                stmt.setFloat(6, home.getPitch());
            } else {
                stmt.setNull(1, Types.VARCHAR);
                stmt.setNull(2, Types.DOUBLE);
                stmt.setNull(3, Types.DOUBLE);
                stmt.setNull(4, Types.DOUBLE);
                stmt.setNull(5, Types.FLOAT);
                stmt.setNull(6, Types.FLOAT);
            }
            stmt.setInt(7, familyId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to update family home: " + e.getMessage());
        }
    }

    public void deleteFamily(int familyId) {
        String sql = "DELETE FROM families WHERE id = ?";

        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setInt(1, familyId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to delete family: " + e.getMessage());
        }
    }

    private Family familyFromResultSet(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        UUID parentUuid = UUID.fromString(rs.getString("parent_uuid"));
        String parentName = rs.getString("parent_name");
        long createdAt = rs.getLong("created_at");

        Location home = null;
        String worldName = rs.getString("home_world");
        if (worldName != null) {
            World world = Bukkit.getWorld(worldName);
            if (world != null) {
                double x = rs.getDouble("home_x");
                double y = rs.getDouble("home_y");
                double z = rs.getDouble("home_z");
                float yaw = rs.getFloat("home_yaw");
                float pitch = rs.getFloat("home_pitch");
                home = new Location(world, x, y, z, yaw, pitch);
            }
        }

        return new Family(id, parentUuid, parentName, home, createdAt);
    }

    // ============ Family Member Operations ============

    public FamilyMember addFamilyMember(int familyId, UUID childUuid, String childName) {
        String sql = "INSERT INTO family_members (family_id, child_uuid, child_name, joined_at) VALUES (?, ?, ?, ?)";

        try (PreparedStatement stmt = getConnection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            long now = System.currentTimeMillis();
            stmt.setInt(1, familyId);
            stmt.setString(2, childUuid.toString());
            stmt.setString(3, childName);
            stmt.setLong(4, now);
            stmt.executeUpdate();

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    return new FamilyMember(id, familyId, childUuid, childName);
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to add family member: " + e.getMessage());
        }
        return null;
    }

    public List<FamilyMember> getFamilyMembers(int familyId) {
        List<FamilyMember> members = new ArrayList<>();
        String sql = "SELECT * FROM family_members WHERE family_id = ?";

        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setInt(1, familyId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    members.add(memberFromResultSet(rs));
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to get family members: " + e.getMessage());
        }
        return members;
    }

    public FamilyMember getFamilyMemberByChild(UUID childUuid) {
        String sql = "SELECT * FROM family_members WHERE child_uuid = ?";

        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setString(1, childUuid.toString());

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return memberFromResultSet(rs);
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to get family member: " + e.getMessage());
        }
        return null;
    }

    public void updateFamilyMember(FamilyMember member) {
        String sql = """
            UPDATE family_members SET
                child_name = ?,
                death_respawn_enabled = ?,
                death_respawn_radius = ?,
                proximity_alert_enabled = ?,
                proximity_alert_distance = ?
            WHERE id = ?
            """;

        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setString(1, member.getChildName());
            stmt.setBoolean(2, member.isDeathRespawnEnabled());
            stmt.setInt(3, member.getDeathRespawnRadius());
            stmt.setBoolean(4, member.isProximityAlertEnabled());
            stmt.setInt(5, member.getProximityAlertDistance());
            stmt.setInt(6, member.getId());
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to update family member: " + e.getMessage());
        }
    }

    public void removeFamilyMember(UUID childUuid) {
        String sql = "DELETE FROM family_members WHERE child_uuid = ?";

        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setString(1, childUuid.toString());
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to remove family member: " + e.getMessage());
        }
    }

    private FamilyMember memberFromResultSet(ResultSet rs) throws SQLException {
        return new FamilyMember(
            rs.getInt("id"),
            rs.getInt("family_id"),
            UUID.fromString(rs.getString("child_uuid")),
            rs.getString("child_name"),
            rs.getBoolean("death_respawn_enabled"),
            rs.getInt("death_respawn_radius"),
            rs.getBoolean("proximity_alert_enabled"),
            rs.getInt("proximity_alert_distance"),
            rs.getLong("joined_at")
        );
    }
}
