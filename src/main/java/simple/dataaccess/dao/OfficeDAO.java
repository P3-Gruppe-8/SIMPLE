package simple.dataaccess.dao;

import java.util.List;
import simple.domain.itemmanagement.Office;
import simple.domain.itemmanagement.OfficeRegistration;

public interface OfficeDAO {
    // public Optional<Office> findById(int id);

    // public Optional<Office> findByName(String name);

    public List<Office> findAll();

    public Office create(OfficeRegistration officeRegistration);

    // public void update(Office office);

    // public void delete(int id);
}
