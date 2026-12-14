-- Default data: what an empty database needs so someone can log in and set up the rest.

-- The first office, so the login page has an office to choose.
INSERT INTO offices (office_address, office_name)
VALUES ('Aalborg', 'Aalborg');

-- The default IT staff has no office, so they work in every office,
-- also ones created later.
INSERT INTO it_staffs (username, first_name, last_name)
VALUES ('default', 'Default', 'Admin');
