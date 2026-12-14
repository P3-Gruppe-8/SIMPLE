package simple.service;

import java.util.ArrayList;
import java.util.Optional;
import simple.dataaccess.dao.ITStaffDAO;
import simple.dataaccess.dao.LogEntryDAO;
import simple.domain.employee.ITStaff;
import simple.domain.employee.ITStaffRegistration;
import simple.domain.employee.Usernames;
import simple.domain.exception.SelfDeletionException;
import simple.domain.exception.UnknownStaffException;
import simple.domain.logging.LogEntry;
import simple.domain.logging.LogEntryType;

public class ITStaffService {
    private final ITStaffDAO itStaffDAO;
    private final LogEntryDAO logEntryDAO;

    public ITStaffService(ITStaffDAO itStaffDAO, LogEntryDAO logEntryDAO) {
        this.itStaffDAO = itStaffDAO;
        this.logEntryDAO = logEntryDAO;
    }

    public boolean existsByUsername(String username, int officeId) {
        return itStaffDAO
                .findByUsername(Usernames.normalize(username), officeId)
                .isPresent();
    }

    public void create(ITStaffRegistration itStaffRegistration, int officeId, String itStaffUsername) {
        int itStaffId = requireId(itStaffUsername, officeId);
        ITStaff itStaff = itStaffDAO.create(itStaffRegistration, officeId);

        // the log names who added them, and keeps the new username in info
        logEntryDAO.insert(new LogEntry(LogEntryType.IT_STAFF_ADDED, officeId)
                .itStaff(itStaffId)
                .info(itStaff.userName()));
    }

    public void delete(int id, int officeId, String itStaffUsername) {
        int itStaffId = requireId(itStaffUsername, officeId);
        if (itStaffId == id) {
            throw new SelfDeletionException("You can't delete yourself");
        }
        ITStaff deleted = itStaffDAO.softDelete(id, officeId);

        // the log names who deleted them, and keeps the deleted username in info
        logEntryDAO.insert(new LogEntry(LogEntryType.IT_STAFF_DELETED, officeId)
                .itStaff(itStaffId)
                .info(deleted.userName()));
    }

    public ArrayList<ITStaff> getAll(int officeId) {
        return itStaffDAO.findAll(officeId);
    }

    public Optional<ITStaff> findByUsername(String username, int officeId) {
        return itStaffDAO.findByUsername(Usernames.normalize(username), officeId);
    }

    // for actions that must name who did them in the log
    public int requireId(String username, int officeId) {
        Optional<ITStaff> itStaff = findByUsername(username, officeId);
        if (itStaff.isEmpty()) {
            throw new UnknownStaffException(username);
        }
        return itStaff.get().id();
    }
}
