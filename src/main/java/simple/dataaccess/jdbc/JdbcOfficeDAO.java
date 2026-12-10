package simple.dataaccess.jdbc;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import simple.dataaccess.config.DatabaseConnection;
import simple.dataaccess.dao.OfficeDAO;
import simple.domain.exception.AlreadyExistsException;
import simple.domain.exception.DataAccessException;
import simple.domain.itemmanagement.Office;
import simple.domain.itemmanagement.OfficeRegistration;

public class JdbcOfficeDAO implements OfficeDAO {

    @Override
    public List<Office> findAll() {
        final String SQL = """
                SELECT office_id, office_name
                FROM offices
                WHERE office_deleted IS NULL
                ORDER BY office_name
                """;

        List<Office> offices = new ArrayList<>();

        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection();
                PreparedStatement statement = connection.prepareStatement(SQL);
                ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                offices.add(new Office(result.getInt("office_id"), result.getString("office_name")));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error: Failed to load offices", e);
        }
        return offices;
    }

    @Override
    public Office create(OfficeRegistration officeRegistration) {
        final String SQL = """
                INSERT INTO offices
                (office_name, office_address)
                VALUES (?, ?)
                RETURNING office_id, office_name
                """;

        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection();
                PreparedStatement statement = connection.prepareStatement(SQL)) {

            statement.setString(1, officeRegistration.name());
            statement.setString(2, officeRegistration.address());

            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return new Office(result.getInt("office_id"), result.getString("office_name"));
            }
        } catch (SQLException e) {
            // 23505 code for unique constraint broken
            if ("23505".equals(e.getSQLState())) {
                throw new AlreadyExistsException("An office with that name already exists", e);
            }
            throw new DataAccessException("Failed to create office", e);
        }
    }
}
