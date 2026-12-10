package simple.dataaccess.dao;

import java.util.ArrayList;
import java.util.Optional;
import simple.domain.employee.ITStaff;
import simple.domain.employee.ITStaffRegistration;

public interface ITStaffDAO {

    public ITStaff create(ITStaffRegistration itStaffRegistration, int officeId);

    public Optional<ITStaff> findByUsername(String username, int officeId);

    // returns the deleted staff member
    public ITStaff softDelete(int id, int officeId);

    public ArrayList<ITStaff> findAll(int officeId);
}
