
-- Fictional development data. Do not use as production seed data.
-- Intended for an empty database with the current schema.
-- Loan dates and alert states reflect the time this seed runs.

DO $$
DECLARE
    -- Offices
    aalborg_id INTEGER;
    aarhus_id INTEGER;

    -- IT staff
    anna_id INTEGER;
    peter_id INTEGER;
    sofie_id INTEGER;

    -- Descriptors
    cable_id INTEGER;
    toner_id INTEGER;
    battery_id INTEGER;
    laptop_id INTEGER;
    aarhus_cable_id INTEGER;

    -- Loanables
    available_laptop_id INTEGER;
    borrowed_laptop_id INTEGER;
    overdue_laptop_id INTEGER;

    -- Loan agreements
    current_loan_id INTEGER;
    overdue_loan_id INTEGER;

    seed_time CONSTANT TIMESTAMPTZ := CURRENT_TIMESTAMP;
    demo_office RECORD;
    scenario RECORD;
    consumable_id INTEGER;
    equipment_id INTEGER;
    unit_id INTEGER;
    borrowed_unit_id INTEGER;
    consumable_alert_id INTEGER;
    equipment_alert_id INTEGER;
    demo_loan_id INTEGER;
    demo_loan_alert_id INTEGER;
    consumable_quantity INTEGER;
    equipment_units INTEGER;
    loan_is_overdue BOOLEAN;
    inventory_changed_at TIMESTAMPTZ;
    restocked_at TIMESTAMPTZ;
    loan_started_at TIMESTAMPTZ;
    loan_due_at TIMESTAMPTZ;
    previous_returned_at TIMESTAMPTZ;
    previous_due_at TIMESTAMPTZ;
    borrower_name TEXT;
    past_loan INTEGER;
    past_lent_at TIMESTAMPTZ;
    -- Borrowers for the generated loans, in the same format as staff usernames:
    -- the first two letters of the first name and of the last name.
    borrower_names TEXT[] := ARRAY[
        'joma', -- Jonas Madsen
        'idkr', -- Ida Kristensen
        'maol', -- Mads Olsen
        'frje', -- Freja Jensen
        'olth', -- Oliver Thomsen
        'clpo', -- Clara Poulsen
        'lura', -- Lukas Rasmussen
        'emla'  -- Emma Larsen
    ];

BEGIN
    -- =========================================
    -- Offices
    -- =========================================

    -- Aalborg is the default office from V2__defaults.sql.
    SELECT office_id INTO aalborg_id
    FROM offices
    WHERE office_name = 'Aalborg';

    INSERT INTO offices (office_address, office_name)
    VALUES ('Test address 2, Aarhus', 'Aarhus')
    RETURNING office_id INTO aarhus_id;


    -- =========================================
    -- IT staff
    -- =========================================

    INSERT INTO it_staffs
        (username, first_name, last_name, office_id)
    VALUES
        ('anni', 'Anna', 'Nielsen', aalborg_id)
    RETURNING it_staff_id INTO anna_id;

    INSERT INTO it_staffs
        (username, first_name, last_name, office_id)
    VALUES
        ('peha', 'Peter', 'Hansen', aalborg_id)
    RETURNING it_staff_id INTO peter_id;

    INSERT INTO it_staffs
        (username, first_name, last_name, office_id)
    VALUES
        ('sola', 'Sofie', 'Larsen', aarhus_id)
    RETURNING it_staff_id INTO sofie_id;


    -- =========================================
    -- Descriptors
    -- =========================================

    INSERT INTO descriptors
        (descriptor_name, is_loanable, quantity,
         descriptor_info_field, office_id)
    VALUES
        ('USB-C cable', FALSE, 24,
         'USB-C to USB-C, 1 metre', aalborg_id)
    RETURNING descriptor_id INTO cable_id;

    INSERT INTO descriptors
        (descriptor_name, is_loanable, quantity,
         descriptor_info_field, office_id)
    VALUES
        ('Black toner', FALSE, 2,
         'Black toner cartridge', aalborg_id)
    RETURNING descriptor_id INTO toner_id;

    INSERT INTO descriptors
        (descriptor_name, is_loanable, quantity,
         descriptor_info_field, office_id)
    VALUES
        ('AA batteries', FALSE, 0,
         'Pack of 4 AA batteries', aalborg_id)
    RETURNING descriptor_id INTO battery_id;

    -- Loanable quantities are derived from
    -- individual units instead of being stored.

    INSERT INTO descriptors
        (descriptor_name, is_loanable, quantity,
         descriptor_info_field, info_template, office_id)
    VALUES
        ('Loan laptop', TRUE, NULL,
         '14-inch laptop with charger',
         'Serial number;Brand', aalborg_id)
    RETURNING descriptor_id INTO laptop_id;

    -- The same product is independently tracked
    -- at another office.

    INSERT INTO descriptors
        (descriptor_name, is_loanable, quantity,
         descriptor_info_field, office_id)
    VALUES
        ('USB-C cable', FALSE, 12,
         'USB-C to USB-C, 1 metre', aarhus_id)
    RETURNING descriptor_id INTO aarhus_cable_id;


    -- =========================================
    -- Descriptor barcodes
    -- =========================================

    -- Synthetic barcode values for scanner testing.
    -- The same product barcode may exist at
    -- different offices.

    INSERT INTO descriptor_barcodes
        (barcode_key, descriptor_id, office_id)
    VALUES
        ('2001000000012', cable_id, aalborg_id),
        ('2001000000029', toner_id, aalborg_id),
        ('2001000000036', battery_id, aalborg_id),
        ('2001000000012', aarhus_cable_id, aarhus_id);


    -- =========================================
    -- Loanables
    -- =========================================

    -- Available laptop.

    INSERT INTO loanables
        (loanable_barcode, unit_number, loanable_info_field, descriptor_id)
    VALUES
        ('04a3f21a6b5c80', 1,
         'Serial number: PF4KX2L01',
         laptop_id)
    RETURNING loanable_id INTO available_laptop_id;

    -- Borrowed laptops.

    INSERT INTO loanables
        (loanable_barcode, unit_number, loanable_info_field, descriptor_id)
    VALUES
        ('04b71e9a2c4d80', 2,
         'Serial number: PF4KX2L02',
         laptop_id)
    RETURNING loanable_id INTO borrowed_laptop_id;

    INSERT INTO loanables
        (loanable_barcode, unit_number, loanable_info_field, descriptor_id)
    VALUES
        ('04c58b3e7f1a80', 3,
         'Serial number: PF4KX2L03',
         laptop_id)
    RETURNING loanable_id INTO overdue_laptop_id;


    -- =========================================
    -- Loan agreements
    -- =========================================

    -- Current loan: borrowed two days ago,
    -- expected to return in five days.

    INSERT INTO loan_agreements
        (loan_time, agreed_return_date,
         borrower, note, loanable_id, lender_id)
    VALUES
        (CURRENT_TIMESTAMP - INTERVAL '2 days',
         CURRENT_TIMESTAMP + INTERVAL '5 days',
         'maan',
         'Temporary replacement laptop.',
         borrowed_laptop_id, anna_id)
    RETURNING loan_id INTO current_loan_id;

    -- Overdue loan: borrowed ten days ago,
    -- expected to return three days ago.

    INSERT INTO loan_agreements
        (loan_time, agreed_return_date,
         borrower, note, loanable_id, lender_id)
    VALUES
        (CURRENT_TIMESTAMP - INTERVAL '10 days',
         CURRENT_TIMESTAMP - INTERVAL '3 days',
         'lijo',
         'Laptop for a business trip.',
         overdue_laptop_id, peter_id)
    RETURNING loan_id INTO overdue_loan_id;


    -- =========================================
    -- Stock alerts
    -- =========================================

    -- Alert states correspond to seeded quantities.
    -- One laptop is available and two are on loan, so the laptop alert is raised.

    INSERT INTO stock_alerts
        (urgency, raised, muted,
         min_quantity, descriptor_id)
    VALUES
        ('WARNING', NULL, FALSE, 10, cable_id),
        ('WARNING', CURRENT_TIMESTAMP, FALSE, 5, toner_id),
        ('WARNING', NULL, FALSE, 5, aarhus_cable_id),
        ('WARNING', CURRENT_TIMESTAMP, FALSE, 2, laptop_id);


    -- =========================================
    -- Loan alerts
    -- =========================================

    -- Current loan is not overdue.
    -- Overdue loan has a raised warning.

    INSERT INTO loan_alerts
        (urgency, raised, muted, loan_id)
    VALUES
        ('WARNING', NULL, FALSE, current_loan_id),
        ('WARNING', CURRENT_TIMESTAMP - INTERVAL '3 days', FALSE, overdue_loan_id);


    -- =========================================
    -- Log entries
    -- =========================================

    -- Log entries now reference actual database
    -- entities through foreign keys.

    INSERT INTO log_entries
        (entry_type, entry_time,
         office_id, it_staff_id,
         descriptor_id, loanable_id, loan_id,
         borrower, info)
    VALUES
        (
            'LOAN_CREATED',
            CURRENT_TIMESTAMP - INTERVAL '2 days',
            aalborg_id,
            anna_id,
            laptop_id,
            borrowed_laptop_id,
            current_loan_id,
            'maan',
            -- the due date when lent, in ISO 8601 like the dates the app logs
            to_char((CURRENT_TIMESTAMP + INTERVAL '5 days') AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS"Z"')
        ),
        (
            'LOAN_CREATED',
            CURRENT_TIMESTAMP - INTERVAL '10 days',
            aalborg_id,
            peter_id,
            laptop_id,
            overdue_laptop_id,
            overdue_loan_id,
            'lijo',
            to_char((CURRENT_TIMESTAMP - INTERVAL '3 days') AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS"Z"')
        );

    -- Peter set up Aalborg's first items.
    INSERT INTO log_entries (entry_type, entry_time, office_id, it_staff_id, descriptor_id, loanable_id, info)
    VALUES
        ('CONSUMABLE_DESCRIPTOR_CREATED', seed_time - INTERVAL '75 days', aalborg_id, peter_id, cable_id, NULL, NULL),
        ('BARCODE_ADDED', seed_time - INTERVAL '75 days' + INTERVAL '1 minute', aalborg_id, peter_id,
         cable_id, NULL, '2001000000012'),
        ('CONSUMABLE_DESCRIPTOR_CREATED', seed_time - INTERVAL '75 days' + INTERVAL '5 minutes', aalborg_id,
         peter_id, toner_id, NULL, NULL),
        ('BARCODE_ADDED', seed_time - INTERVAL '75 days' + INTERVAL '6 minutes', aalborg_id, peter_id,
         toner_id, NULL, '2001000000029'),
        ('CONSUMABLE_DESCRIPTOR_CREATED', seed_time - INTERVAL '75 days' + INTERVAL '10 minutes', aalborg_id,
         peter_id, battery_id, NULL, NULL),
        ('BARCODE_ADDED', seed_time - INTERVAL '75 days' + INTERVAL '11 minutes', aalborg_id, peter_id,
         battery_id, NULL, '2001000000036'),
        ('LOANABLE_DESCRIPTOR_CREATED', seed_time - INTERVAL '74 days', aalborg_id, peter_id, laptop_id, NULL, NULL),
        ('LOANABLE_CREATED', seed_time - INTERVAL '74 days' + INTERVAL '2 minutes', aalborg_id, peter_id,
         laptop_id, available_laptop_id, NULL),
        ('LOANABLE_CREATED', seed_time - INTERVAL '74 days' + INTERVAL '4 minutes', aalborg_id, peter_id,
         laptop_id, borrowed_laptop_id, NULL),
        ('LOANABLE_CREATED', seed_time - INTERVAL '74 days' + INTERVAL '6 minutes', aalborg_id, peter_id,
         laptop_id, overdue_laptop_id, NULL);

    -- Peter has lent out the available laptop many times; each came back on time.
    FOR past_loan IN 1..8 LOOP
        past_lent_at := seed_time - (past_loan * 8 + 1) * INTERVAL '1 day' + past_loan * INTERVAL '37 minutes';
        borrower_name := borrower_names[past_loan];

        INSERT INTO loan_agreements
            (loan_time, agreed_return_date, actual_return_date, borrower, note, loanable_id, lender_id)
        VALUES (past_lent_at, past_lent_at + INTERVAL '7 days', past_lent_at + INTERVAL '6 days',
                borrower_name, 'Loan laptop while their own is repaired.', available_laptop_id, peter_id)
        RETURNING loan_id INTO demo_loan_id;

        INSERT INTO loan_alerts (urgency, raised, muted, loan_id, loan_alert_deleted)
        VALUES ('WARNING', NULL, FALSE, demo_loan_id, past_lent_at + INTERVAL '6 days');

        INSERT INTO log_entries
            (entry_type, entry_time, office_id, it_staff_id, descriptor_id, loanable_id, loan_id, borrower, info)
        VALUES ('LOAN_CREATED', past_lent_at, aalborg_id, peter_id, laptop_id, available_laptop_id,
                demo_loan_id, borrower_name,
                to_char((past_lent_at + INTERVAL '7 days') AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS"Z"')),
               ('LOAN_RETURNED', past_lent_at + INTERVAL '6 days', aalborg_id, peter_id, laptop_id,
                available_laptop_id, demo_loan_id, borrower_name,
                to_char((past_lent_at + INTERVAL '7 days') AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS"Z"'));
    END LOOP;

    -- Add two raised and two unraised WARNING examples at each office.
    FOR demo_office IN
        SELECT office_id, it_staff_id, office_number
        FROM (VALUES (aalborg_id, anna_id, 0), (aarhus_id, sofie_id, 1))
            AS staff(office_id, it_staff_id, office_number)
    LOOP
        FOR scenario IN
            -- Each variant is its own item type, so each has its own alert state.
            -- Names are picked by variant: [1] for the first, [2] for the second.
            SELECT examples.*, variant
            FROM (VALUES
                (5, TRUE,
                 ARRAY['Ethernet cable', 'DisplayPort cable'],
                 ARRAY['Video conference kit', 'Document camera'], 6),
                (7, FALSE,
                 ARRAY['AAA batteries', 'Whiteboard markers'],
                 ARRAY['Noise-canceling headset', 'Wireless presenter'], 8)
            ) AS examples (number, stock_is_low, consumable_names, equipment_names, min_quantity)
            CROSS JOIN generate_series(1, 2) AS variants(variant)
        LOOP
            loan_started_at := seed_time - INTERVAL '14 days'
                - (scenario.number * 2 + scenario.variant) * INTERVAL '1 hour';
            inventory_changed_at := loan_started_at + INTERVAL '8 days';
            restocked_at := inventory_changed_at + INTERVAL '1 day';
            -- A different borrower for each office, scenario and variant.
            borrower_name := borrower_names[
                demo_office.office_number * 4
                + CASE WHEN scenario.number = 5 THEN 0 ELSE 2 END
                + scenario.variant];

            -- The write-off takes stock just below the threshold.
            -- The non-raised examples have since been restocked.
            consumable_quantity := scenario.min_quantity - 1;
            IF NOT scenario.stock_is_low THEN
                consumable_quantity := consumable_quantity + scenario.variant;
            END IF;

            INSERT INTO descriptors (descriptor_name, is_loanable, quantity, office_id)
            VALUES (scenario.consumable_names[scenario.variant],
                    FALSE, consumable_quantity, demo_office.office_id)
            RETURNING descriptor_id INTO consumable_id;

            INSERT INTO descriptor_barcodes (barcode_key, descriptor_id, office_id)
            VALUES ('20020000' || lpad(scenario.number::TEXT, 3, '0') || scenario.variant || '0',
                    consumable_id, demo_office.office_id);

            INSERT INTO stock_alerts (urgency, raised, muted, min_quantity, descriptor_id)
            VALUES ('WARNING', CASE WHEN scenario.stock_is_low THEN inventory_changed_at END,
                    FALSE, scenario.min_quantity, consumable_id)
            RETURNING stock_alert_id INTO consumable_alert_id;

            INSERT INTO log_entries (entry_type, entry_time, office_id, it_staff_id, descriptor_id)
            VALUES ('CONSUMABLE_DESCRIPTOR_CREATED', loan_started_at - INTERVAL '30 days',
                    demo_office.office_id, demo_office.it_staff_id, consumable_id);

            INSERT INTO log_entries
                (entry_type, entry_time, office_id, descriptor_id, quantity_delta, stock_alert_id, info)
            VALUES ('RESTOCK', inventory_changed_at - INTERVAL '2 days', demo_office.office_id,
                    consumable_id, scenario.min_quantity + 2, NULL, NULL),
                   ('WRITEOFF', inventory_changed_at, demo_office.office_id, consumable_id, -3, NULL, NULL),
                   ('RAISED_STOCK_ALERT', inventory_changed_at, demo_office.office_id,
                    consumable_id, NULL, consumable_alert_id, scenario.min_quantity::TEXT);

            IF NOT scenario.stock_is_low THEN
                INSERT INTO log_entries
                    (entry_type, entry_time, office_id, descriptor_id, quantity_delta, stock_alert_id, info)
                VALUES ('RESTOCK', restocked_at, demo_office.office_id, consumable_id, scenario.variant, NULL, NULL),
                       ('CLEARED_STOCK_ALERT', restocked_at, demo_office.office_id,
                        consumable_id, NULL, consumable_alert_id, scenario.min_quantity::TEXT);
            END IF;

            -- One unit is on loan, so two total units leave stock below the minimum of two.
            equipment_units := CASE WHEN scenario.stock_is_low THEN 2 ELSE 3 END;

            INSERT INTO descriptors (descriptor_name, is_loanable, info_template, office_id)
            VALUES (scenario.equipment_names[scenario.variant],
                    TRUE, 'Serial number:', demo_office.office_id)
            RETURNING descriptor_id INTO equipment_id;

            INSERT INTO stock_alerts (urgency, raised, muted, min_quantity, descriptor_id)
            VALUES ('WARNING', CASE WHEN scenario.stock_is_low THEN loan_started_at END,
                    FALSE, 2, equipment_id)
            RETURNING stock_alert_id INTO equipment_alert_id;

            INSERT INTO log_entries (entry_type, entry_time, office_id, it_staff_id, descriptor_id)
            VALUES ('LOANABLE_DESCRIPTOR_CREATED', loan_started_at - INTERVAL '30 days',
                    demo_office.office_id, demo_office.it_staff_id, equipment_id);

            FOR unit_number IN 1..equipment_units LOOP
                INSERT INTO loanables (loanable_barcode, unit_number, loanable_info_field, descriptor_id)
                VALUES ('04de' || lpad(to_hex(demo_office.office_id), 4, '0')
                        || lpad(to_hex(scenario.number), 4, '0') || scenario.variant || unit_number,
                        unit_number, 'Serial number: ' || upper(substr(md5(equipment_id || '-' || unit_number), 1, 10)),
                        equipment_id)
                RETURNING loanable_id INTO unit_id;

                INSERT INTO log_entries (entry_type, entry_time, office_id, it_staff_id, descriptor_id, loanable_id)
                VALUES ('LOANABLE_CREATED',
                        loan_started_at - CASE WHEN unit_number = 3 THEN INTERVAL '1 day' ELSE INTERVAL '29 days' END,
                        demo_office.office_id, demo_office.it_staff_id, equipment_id, unit_id);

                IF unit_number = 1 THEN
                    borrowed_unit_id := unit_id;
                END IF;
            END LOOP;

            -- The same unit was previously borrowed and returned. Each office has on-time and late returns.
            previous_returned_at := loan_started_at - INTERVAL '10 days';
            previous_due_at := previous_returned_at
                + CASE WHEN scenario.variant = 1 THEN INTERVAL '1 day' ELSE INTERVAL '-2 days' END;

            INSERT INTO loan_agreements
                (loan_time, agreed_return_date, actual_return_date, borrower, note, loanable_id, lender_id)
            VALUES (previous_returned_at - INTERVAL '7 days', previous_due_at, previous_returned_at,
                    borrower_name, 'Equipment for a previous assignment.', borrowed_unit_id, demo_office.it_staff_id)
            RETURNING loan_id INTO demo_loan_id;

            INSERT INTO loan_alerts (urgency, raised, muted, loan_id, loan_alert_deleted)
            VALUES ('WARNING', CASE WHEN previous_due_at < previous_returned_at THEN previous_due_at END,
                    FALSE, demo_loan_id, previous_returned_at)
            RETURNING loan_alert_id INTO demo_loan_alert_id;

            INSERT INTO log_entries
                (entry_type, entry_time, office_id, it_staff_id, descriptor_id, loanable_id, loan_id, borrower, info)
            VALUES ('LOAN_CREATED', previous_returned_at - INTERVAL '7 days', demo_office.office_id,
                    demo_office.it_staff_id, equipment_id, borrowed_unit_id, demo_loan_id, borrower_name,
                    to_char(previous_due_at AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS"Z"')),
                   ('LOAN_RETURNED', previous_returned_at, demo_office.office_id,
                    demo_office.it_staff_id, equipment_id, borrowed_unit_id, demo_loan_id, borrower_name,
                    to_char(previous_due_at AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS"Z"'));

            IF previous_due_at < previous_returned_at THEN
                INSERT INTO log_entries
                    (entry_type, entry_time, office_id, descriptor_id, loanable_id, loan_id, borrower, loan_alert_id)
                VALUES ('RAISED_LOAN_ALERT', previous_due_at, demo_office.office_id,
                        equipment_id, borrowed_unit_id, demo_loan_id, borrower_name, demo_loan_alert_id);
            END IF;

            INSERT INTO log_entries (entry_type, entry_time, office_id, descriptor_id, stock_alert_id, info)
            VALUES ('RAISED_STOCK_ALERT', previous_returned_at - INTERVAL '7 days',
                    demo_office.office_id, equipment_id, equipment_alert_id, '2'),
                   ('CLEARED_STOCK_ALERT', previous_returned_at,
                    demo_office.office_id, equipment_id, equipment_alert_id, '2');

            -- Vary loan status independently of stock so a low-stock item can have a current or overdue loan.
            loan_is_overdue := scenario.stock_is_low = (scenario.variant = 1);
            loan_due_at := CASE WHEN loan_is_overdue
                               THEN seed_time - INTERVAL '3 days' - scenario.variant * INTERVAL '1 hour'
                               ELSE seed_time + (3 + scenario.variant) * INTERVAL '1 day'
                          END;

            INSERT INTO loan_agreements (loan_time, agreed_return_date, borrower, note, loanable_id, lender_id)
            VALUES (loan_started_at, loan_due_at, borrower_name, 'Temporary equipment loan.',
                    borrowed_unit_id, demo_office.it_staff_id)
            RETURNING loan_id INTO demo_loan_id;

            INSERT INTO loan_alerts (urgency, raised, muted, loan_id)
            VALUES ('WARNING', CASE WHEN loan_is_overdue THEN loan_due_at END, FALSE, demo_loan_id)
            RETURNING loan_alert_id INTO demo_loan_alert_id;

            INSERT INTO log_entries
                (entry_type, entry_time, office_id, it_staff_id, descriptor_id, loanable_id, loan_id, borrower, info)
            VALUES ('LOAN_CREATED', loan_started_at, demo_office.office_id,
                    demo_office.it_staff_id, equipment_id, borrowed_unit_id, demo_loan_id, borrower_name,
                    -- an extended loan was first due when its alert was raised, see below
                    to_char(CASE WHEN loan_is_overdue THEN loan_due_at ELSE loan_started_at + INTERVAL '9 days' END
                            AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS"Z"'));

            IF scenario.stock_is_low THEN
                INSERT INTO log_entries (entry_type, entry_time, office_id, descriptor_id, stock_alert_id, info)
                VALUES ('RAISED_STOCK_ALERT', loan_started_at, demo_office.office_id,
                        equipment_id, equipment_alert_id, '2');
            END IF;

            IF loan_is_overdue THEN
                INSERT INTO log_entries
                    (entry_type, entry_time, office_id, descriptor_id, loanable_id, loan_id, borrower, loan_alert_id)
                VALUES ('RAISED_LOAN_ALERT', loan_due_at, demo_office.office_id,
                        equipment_id, borrowed_unit_id, demo_loan_id, borrower_name, demo_loan_alert_id);
            ELSE
                -- The loan went overdue, then was extended to loan_due_at, which cleared its alert.
                INSERT INTO log_entries
                    (entry_type, entry_time, office_id, it_staff_id, descriptor_id, loanable_id, loan_id,
                     borrower, loan_alert_id, info)
                VALUES ('RAISED_LOAN_ALERT', loan_started_at + INTERVAL '9 days', demo_office.office_id,
                        NULL, equipment_id, borrowed_unit_id, demo_loan_id, borrower_name, demo_loan_alert_id, NULL),
                       ('LOAN_EXTENDED', loan_started_at + INTERVAL '10 days', demo_office.office_id,
                        demo_office.it_staff_id, equipment_id, borrowed_unit_id, demo_loan_id, borrower_name, NULL,
                        to_char(loan_due_at AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS"Z"')),
                       ('CLEARED_LOAN_ALERT', loan_started_at + INTERVAL '10 days', demo_office.office_id,
                        NULL, equipment_id, borrowed_unit_id, demo_loan_id, borrower_name, demo_loan_alert_id, NULL);
            END IF;
        END LOOP;

        -- Historical registrations and removals retain the entities linked from the log.
        DECLARE
            retired RECORD;
            retired_consumable_id INTEGER;
            retired_descriptor_id INTEGER;
            retired_loanable_id INTEGER;
            retired_at TIMESTAMPTZ;
        BEGIN
            FOR retired IN
                SELECT *
                FROM (VALUES
                    (0, 1, 'USB Mini-B cable', 'VGA projector', 'maho', 'Maja', 'Holm', '2001500000017', 32),
                    (0, 2, 'DVD-R spindle', 'USB 2.0 dock', 'emlu', 'Emil', 'Lund', '2001500000024', 18),
                    (1, 1, 'USB Mini-B cable', 'VGA projector', 'nobe', 'Noah', 'Bech', '2001500000017', 32),
                    (1, 2, 'DVD-R spindle', 'USB 2.0 dock', 'alda', 'Alma', 'Dahl', '2001500000024', 18)
                ) AS examples (office_number, number, consumable_name, loanable_name,
                               username, first_name, last_name, old_barcode, days_since_retirement)
                WHERE examples.office_number = demo_office.office_number
            LOOP
                retired_at := seed_time - retired.days_since_retirement * INTERVAL '1 day';

                INSERT INTO it_staffs (username, first_name, last_name, office_id, it_staff_deleted)
                VALUES (retired.username,
                        retired.first_name, retired.last_name, demo_office.office_id, retired_at);

                INSERT INTO descriptors (descriptor_name, is_loanable, quantity, office_id, descriptor_deleted)
                VALUES (retired.consumable_name, FALSE, 0, demo_office.office_id, retired_at)
                RETURNING descriptor_id INTO retired_consumable_id;

                INSERT INTO descriptors (descriptor_name, is_loanable, info_template, office_id, descriptor_deleted)
                VALUES (retired.loanable_name, TRUE, 'Serial number:', demo_office.office_id, retired_at)
                RETURNING descriptor_id INTO retired_descriptor_id;

                INSERT INTO loanables
                    (loanable_barcode, unit_number, loanable_info_field, descriptor_id, loanable_deleted)
                VALUES (format('04ad%s%s', lpad(to_hex(demo_office.office_id), 8, '0'),
                               lpad(to_hex(retired.number), 2, '0')),
                        1, 'Serial number: ' || upper(substr(md5(retired_descriptor_id::TEXT), 1, 10)),
                        retired_descriptor_id, retired_at)
                RETURNING loanable_id INTO retired_loanable_id;

                INSERT INTO stock_alerts (urgency, muted, min_quantity, descriptor_id, stock_alert_deleted)
                VALUES ('WARNING', FALSE, 0, retired_consumable_id, retired_at),
                       ('WARNING', FALSE, 0, retired_descriptor_id, retired_at);

                INSERT INTO log_entries
                    (entry_type, entry_time, office_id, it_staff_id, descriptor_id, loanable_id, info)
                VALUES
                    ('IT_STAFF_ADDED', retired_at - INTERVAL '35 days', demo_office.office_id,
                     demo_office.it_staff_id, NULL, NULL, retired.username),
                    ('IT_STAFF_DELETED', retired_at, demo_office.office_id,
                     demo_office.it_staff_id, NULL, NULL, retired.username),
                    ('CONSUMABLE_DESCRIPTOR_CREATED', retired_at - INTERVAL '28 days', demo_office.office_id,
                     demo_office.it_staff_id, retired_consumable_id, NULL, NULL),
                    ('CONSUMABLE_DESCRIPTOR_DELETED', retired_at, demo_office.office_id,
                     demo_office.it_staff_id, retired_consumable_id, NULL, NULL),
                    ('BARCODE_ADDED', retired_at - INTERVAL '21 days', demo_office.office_id,
                     demo_office.it_staff_id, retired_consumable_id, NULL, retired.old_barcode),
                    ('BARCODE_DELETED', retired_at - INTERVAL '7 days', demo_office.office_id,
                     demo_office.it_staff_id, retired_consumable_id, NULL, retired.old_barcode),
                    ('LOANABLE_DESCRIPTOR_CREATED', retired_at - INTERVAL '28 days', demo_office.office_id,
                     demo_office.it_staff_id, retired_descriptor_id, NULL, NULL),
                    ('LOANABLE_DESCRIPTOR_DELETED', retired_at, demo_office.office_id,
                     demo_office.it_staff_id, retired_descriptor_id, NULL, NULL),
                    ('LOANABLE_CREATED', retired_at - INTERVAL '27 days', demo_office.office_id,
                     demo_office.it_staff_id, retired_descriptor_id, retired_loanable_id, NULL),
                    ('LOANABLE_DELETED', retired_at, demo_office.office_id,
                     demo_office.it_staff_id, retired_descriptor_id, retired_loanable_id, NULL);
            END LOOP;
        END;
    END LOOP;

    -- Weeks of everyday supply-mode use, so the log has several pages.
    -- Each week restocks 5 and writes off 5, so quantities and alerts are unchanged.
    INSERT INTO log_entries (entry_type, entry_time, office_id, descriptor_id, quantity_delta)
    SELECT 'RESTOCK',
           seed_time - (week * 7 + 3) * INTERVAL '1 day' + (descriptor_id % 5) * INTERVAL '1 hour',
           office_id, descriptor_id, 5
    FROM descriptors
    CROSS JOIN generate_series(1, 5) AS weeks(week)
    WHERE NOT is_loanable AND descriptor_deleted IS NULL;

    INSERT INTO log_entries (entry_type, entry_time, office_id, descriptor_id, quantity_delta)
    SELECT 'WRITEOFF',
           seed_time - (week * 7 + 3 - day) * INTERVAL '1 day'
               + ((descriptor_id * 7 + day * 3) % 9) * INTERVAL '1 hour'
               + ((descriptor_id * 13 + day * 17) % 60) * INTERVAL '1 minute',
           office_id, descriptor_id, -1
    FROM descriptors
    CROSS JOIN generate_series(1, 5) AS weeks(week)
    CROSS JOIN generate_series(1, 5) AS days(day)
    WHERE NOT is_loanable AND descriptor_deleted IS NULL;
END;
$$;
