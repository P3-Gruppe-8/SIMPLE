package simple.dataaccess.jdbc;

import java.sql.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Optional;
import simple.dataaccess.config.DatabaseConnection;
import simple.dataaccess.dao.ITStaffDAO;
import simple.dataaccess.jdbc.rowMapping.ITStaffMap;
import simple.domain.employee.ITStaff;
import simple.domain.employee.ITStaffRegistration;
import simple.domain.exception.AffectedRowsException;
import simple.domain.exception.AlreadyExistsException;
import simple.domain.exception.DataAccessException;

public class JdbcITStaffDAO implements ITStaffDAO {

    @Override
    public Optional<ITStaff> findByUsername(String username, int officeId) {
        final String SQL = """
                SELECT *
                FROM it_staffs
                WHERE username = ?
                  AND (office_id = ? OR office_id IS NULL)
                  AND it_staff_deleted is NULL
                """;

        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection();
                PreparedStatement statement = connection.prepareStatement(SQL)) {

            statement.setString(1, username);
            statement.setInt(2, officeId);

            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(ITStaffMap.mapRow(result)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find IT staff by username and office", e);
        }
    }

    public ITStaff create(ITStaffRegistration itStaffRegistration, int officeId) {

        final String SQL = """
                INSERT INTO it_staffs
                (username, first_name, last_name, office_id)
                VALUES (?, ?, ?, ?)
                RETURNING *
                """;

        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection();
                PreparedStatement statement = connection.prepareStatement(SQL)) {

            statement.setString(1, itStaffRegistration.username());
            statement.setString(2, itStaffRegistration.firstName());
            statement.setString(3, itStaffRegistration.lastName());
            statement.setInt(4, officeId);

            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return ITStaffMap.mapRow(result);
            }

        } catch (SQLException e) {
            // 23505 code for unique constraint broken
            if ("23505".equals(e.getSQLState())) {
                throw new AlreadyExistsException("Username needs to be unique", e);
            }
            throw new DataAccessException("Failed to create ITStaff", e);
        }
    }

    // returns the deleted staff member
    // the default IT staff has no office, so it never matches and can't be deleted
    public ITStaff softDelete(int itStaffId, int officeId) {
        final String SQL = """
                UPDATE it_staffs
                SET it_staff_deleted = ?
                WHERE it_staff_id = ?
                AND office_id = ?
                AND it_staff_deleted IS NULL
                RETURNING *
                """;

        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(SQL)) {
                statement.setObject(1, OffsetDateTime.now());
                statement.setInt(2, itStaffId);
                statement.setInt(3, officeId);

                ITStaff deleted;
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) {
                        throw new AffectedRowsException("Expected 1 row affected, but was 0");
                    }
                    deleted = ITStaffMap.mapRow(result);
                }

                connection.commit();
                return deleted;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete ITStaff", e);
        }
    }

    public ArrayList<ITStaff> findAll(int officeId) {

        final String SQL = """
                SELECT *
                FROM it_staffs
                WHERE it_staff_deleted IS NULL
                AND (office_id = ? OR office_id IS NULL)
                """;

        ArrayList<ITStaff> itStaffs = new ArrayList<>();

        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection();
                PreparedStatement statement = connection.prepareStatement(SQL)) {
            statement.setInt(1, officeId);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    itStaffs.add(ITStaffMap.mapRow(result));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load ITStaffs for office " + officeId, e);
        }

        return itStaffs;
    }
}
