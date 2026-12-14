package simple.service;

import java.util.List;
import simple.dataaccess.dao.LogEntryDAO;
import simple.dataaccess.dao.OfficeDAO;
import simple.domain.itemmanagement.Office;
import simple.domain.itemmanagement.OfficeRegistration;
import simple.domain.logging.LogEntry;
import simple.domain.logging.LogEntryType;

public class OfficeService {
    private final OfficeDAO officeDAO;
    private final ITStaffService itStaffService;
    private final LogEntryDAO logEntryDAO;

    public OfficeService(OfficeDAO officeDAO, ITStaffService itStaffService, LogEntryDAO logEntryDAO) {
        this.officeDAO = officeDAO;
        this.itStaffService = itStaffService;
        this.logEntryDAO = logEntryDAO;
    }

    public List<Office> getAll() {
        return officeDAO.findAll();
    }

    // officeId is the office the staff member created it from, and the log entry goes there
    public Office create(OfficeRegistration officeRegistration, int officeId, String itStaffUsername) {
        int itStaffId = itStaffService.requireId(itStaffUsername, officeId);
        Office office = officeDAO.create(officeRegistration);

        logEntryDAO.insert(new LogEntry(LogEntryType.OFFICE_CREATED, officeId)
                .itStaff(itStaffId)
                .info(office.name()));
        return office;
    }
}
