-- 1. Stations
INSERT INTO Station VALUES (10, 'Tucson Foothills Hub', '4500 N Campbell Ave', 'Tucson');
INSERT INTO Station VALUES (20, 'Scottsdale Quarter Hub', '15059 N Scottsdale Rd', 'Scottsdale');

-- 2. Chargers (3 at Station 10, 1 at Station 20)
INSERT INTO Charger VALUES (101, 'NACS', 'Level 2', 200, 'Charger A', TO_DATE('2026-01-15', 'YYYY-MM-DD'), 10);
INSERT INTO Charger VALUES (102, 'CCS', 'DC Fast', 350, 'Charger B', TO_DATE('2026-01-15', 'YYYY-MM-DD'), 10);
INSERT INTO Charger VALUES (103, 'NACS', 'Level 2', 200, 'Charger C', TO_DATE('2026-01-15', 'YYYY-MM-DD'), 10);
INSERT INTO Charger VALUES (201, 'NACS', 'DC Fast', 350, 'Charger D', TO_DATE('2026-01-15', 'YYYY-MM-DD'), 20);

-- 3. Charging Sessions (reuses your existing VINs 1 and 2 from dummy data)
-- Charger 101: Two completed sessions completely within Dec 1 - Dec 2 (1.5 hrs + 1.5 hrs = 3.0 hrs, 30 kWh)
INSERT INTO ChargingSession
VALUES (101, TO_DATE('2026-12-01 08:00', 'YYYY-MM-DD HH24:MI'), TO_DATE('2026-12-01 09:30', 'YYYY-MM-DD HH24:MI'), 12.0, 12, 2, NULL, NULL);

INSERT INTO ChargingSession
VALUES (101, TO_DATE('2026-12-02 14:00', 'YYYY-MM-DD HH24:MI'), TO_DATE('2026-12-02 15:30', 'YYYY-MM-DD HH24:MI'), 18.0, 12, 2, NULL, NULL);

-- Charger 102: One valid session inside range (1 hr 12 min = 1.2 hrs, 18 kWh)
INSERT INTO ChargingSession
VALUES (102, TO_DATE('2026-12-01 10:00', 'YYYY-MM-DD HH24:MI'), TO_DATE('2026-12-01 11:12', 'YYYY-MM-DD HH24:MI'), 18.0, 15, 1, NULL, NULL);

-- Charger 102: Straddles start boundary (started Nov 30, ended Dec 1 -> SHOULD BE EXCLUDED)
INSERT INTO ChargingSession
VALUES (102, TO_DATE('2026-11-30 23:00', 'YYYY-MM-DD HH24:MI'), TO_DATE('2026-12-01 01:00', 'YYYY-MM-DD HH24:MI'), 25.0, 15, 1, NULL, NULL);

-- Charger 102: Active/incomplete session (endTime IS NULL -> SHOULD BE EXCLUDED)
INSERT INTO ChargingSession
VALUES (102, TO_DATE('2026-12-02 18:00', 'YYYY-MM-DD HH24:MI'), NULL, NULL, 15, 1, NULL, NULL);

-- Station 20 / Charger 201: Completed session inside range (wrong station -> SHOULD BE EXCLUDED)
INSERT INTO ChargingSession
VALUES (201, TO_DATE('2026-12-01 12:00', 'YYYY-MM-DD HH24:MI'), TO_DATE('2026-12-01 14:00', 'YYYY-MM-DD HH24:MI'), 40.0, 15, 2, NULL, NULL);

COMMIT;
