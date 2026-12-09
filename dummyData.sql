INSERT INTO Plan
VALUES (1, 'PlanOne', 100, 50, 12, 15);

INSERT INTO Plan
VALUES (2, 'PlanTwo', 50, 0, 15, 20);

INSERT INTO Driver
VALUES ('ruby@email.com', 'Ruby', 'G', '970-111-2222', TO_DATE('2026-10-06', 'YYYY-MM-DD'), 2, 1);

INSERT INTO Driver
VALUES ('june@email.com', 'June', 'G', '970-222-3333', TO_DATE('2026-11-01', 'YYYY-MM-DD'), 0, 2);

INSERT INTO Vehicle
VALUES (1, 'Kia', 'EV6', 2025, 'ABCD12', 150, 'CCS', 'ruby@email.com');

INSERT INTO Vehicle
VALUES (2, 'Tesla', 'Model Y', 2024, '123ABC', 130, 'NACS', 'ruby@email.com');

INSERT INTO Vehicle VALUES (3, 'Ford', 'Mach-E', 2025, 'XYZ999', 140, 'NACS', 'june@email.com');

INSERT INTO Station
VALUES (1, 'Tucson Downtown', '123 Fake St.', 'Tucson');

INSERT INTO Charger
VALUES (1, 'NACS', 'Level 2', 200, 'Charger 1', TO_DATE('2026-01-01', 'YYYY-MM-DD'), 1);

INSERT INTO Charger
VALUES (2, 'NACS', 'Level 2', 300, 'Charger 2', TO_DATE('2026-01-01', 'YYYY-MM-DD'), 1);

INSERT INTO Technician
VALUES (1, 'Bob', 'B', '111-222-3333', 'Tucson');

INSERT INTO MaintenanceTicket
VALUES (2, 1, 'Cable Issue', TO_DATE('2026-12-01', 'YYYY-MM-DD'), NULL, NULL, 1);

INSERT INTO Reservation
VALUES ('ruby@email.com', TO_DATE('2026-12-09 11:30', 'YYYY-MM-DD HH24:MI'), TO_DATE('2026-12-09 14:30', 'YYYY-MM-DD HH24:MI'), 1, 2);

INSERT INTO Reservation
VALUES ('ruby@email.com', TO_DATE('2026-12-16 10:00', 'YYYY-MM-DD HH24:MI'), TO_DATE('2026-12-16 12:00', 'YYYY-MM-DD HH24:MI'), 1, 2);

INSERT INTO Reservation
VALUES ('ruby@email.com', TO_DATE('2026-12-11 09:00', 'YYYY-MM-DD HH24:MI'), TO_DATE('2026-12-11 11:00', 'YYYY-MM-DD HH24:MI'), 1, 2);

INSERT INTO ChargingSession
VALUES (1, TO_DATE('2026-12-11 09:00', 'YYYY-MM-DD HH24:MI'), NULL, NULL, 12, 1, 2, NULL);

COMMIT;