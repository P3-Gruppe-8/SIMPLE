package simple.service;

import java.util.ArrayList;
import simple.domain.dao.ITStaffDAO;
import simple.domain.employee.ITStaff;
import simple.domain.employee.ITStaffRegistration;
import simple.domain.employee.Usernames;

public class ITStaffService {
    private final ITStaffDAO itStaffDAO;

    public ITStaffService(ITStaffDAO itStaffDAO) {
        this.itStaffDAO = itStaffDAO;
    }

    public boolean existsByUsername(String username, int officeId) {
        return itStaffDAO
                .findByUsername(Usernames.normalize(username), officeId)
                .isPresent();
    }

    public void create(ITStaffRegistration itStaffRegistration) {
        ITStaffRegistration normalized = new ITStaffRegistration(
                Usernames.normalize(itStaffRegistration.username()),
                itStaffRegistration.firstName(),
                itStaffRegistration.lastName(),
                itStaffRegistration.officeId());
        itStaffDAO.create(normalized);
    }

    public void delete(int id, int officeId) {
        itStaffDAO.softDelete(id, officeId);
    }

    public ArrayList<ITStaff> getAll(int officeId) {
        return itStaffDAO.findAll(officeId);
    }
}
