package simple.dataaccess.fake;

import java.util.ArrayList;
import java.util.Optional;
import simple.dataaccess.dao.ITStaffDAO;
import simple.domain.employee.ITStaff;
import simple.domain.employee.ITStaffRegistration;
import simple.domain.employee.Usernames;
import simple.domain.exception.AffectedRowsException;

public class FakeITStaffDAO implements ITStaffDAO {
    private final ArrayList<ITStaff> staff = new ArrayList<>();
    private int nextId = 1;

    // these are just used when setting up the tests
    public ITStaff seedITStaff(String username, int officeId) {
        ITStaff itStaff = new ITStaff(nextId++, Usernames.normalize(username), "Test", "Staff", officeId);
        staff.add(itStaff);
        return itStaff;
    }

    @Override
    public ITStaff create(ITStaffRegistration registration, int officeId) {
        ITStaff itStaff = new ITStaff(
                nextId++, registration.username(), registration.firstName(), registration.lastName(), officeId);
        staff.add(itStaff);
        return itStaff;
    }

    @Override
    public Optional<ITStaff> findByUsername(String username, int officeId) {
        for (ITStaff itStaff : staff) {
            if (itStaff.userName().equals(username) && itStaff.worksIn(officeId)) {
                return Optional.of(itStaff);
            }
        }
        return Optional.empty();
    }

    @Override
    public ITStaff softDelete(int id, int officeId) {
        for (int i = 0; i < staff.size(); i++) {
            if (staff.get(i).id() == id
                    && !staff.get(i).isDefault()
                    && staff.get(i).officeId() == officeId) {
                return staff.remove(i);
            }
        }
        throw new AffectedRowsException("Expected 1 row affected, but was 0");
    }

    @Override
    public ArrayList<ITStaff> findAll(int officeId) {
        ArrayList<ITStaff> result = new ArrayList<>();
        for (ITStaff itStaff : staff) {
            if (itStaff.worksIn(officeId)) {
                result.add(itStaff);
            }
        }
        return result;
    }
}
