INSERT INTO Plan VALUES (1, 'Monthly Subscription', 9.99, 10, 0.2500, 0.4500);
INSERT INTO Plan VALUES (2, 'Standard Subscription', 0, 0, 0.35, 0.55);

INSERT INTO Station VALUES (1, 'Congress Station', '676 E Congress St.', 'Tucson');
INSERT INTO Station VALUES (2, 'Camelback Station', '116 E Camelback Rd.', 'Phoenix');

INSERT INTO Charger VALUES (1, 'CCS', 'DC Fast', 100, 'DC100', TO_DATE('2026-03-15','YYYY-MM-DD'), 1);
INSERT INTO Charger VALUES (2, 'J1772', 'Level 2', 20.0, 'Level 220', TO_DATE('2026-01-11','YYYY-MM-DD'), 1);
INSERT INTO Charger VALUES (3, 'CHAdeMO', 'DC Fast', 200, 'DC200', TO_DATE('2026-12-05','YYYY-MM-DD'), 2);

INSERT INTO Technician VALUES (1, 'Kevin', 'McCorkle', '(602)-555-3434', 'Phoenix');
INSERT INTO Technician VALUES (2, 'Dan', 'Smith', '(520)-631-9742', 'Tucson');
INSERT INTO Technician VALUES (3, 'June', 'Honey', '(970)-631-4468', 'Tucson');

COMMIT;