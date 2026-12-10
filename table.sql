CREATE TABLE Plan (
    planID NUMBER(8) PRIMARY KEY,
    planName VARCHAR2(30) NOT NULL,
    monthlyFee NUMBER(8,2) NOT NULL CHECK (monthlyFee >= 0),
    reservationLimit NUMBER(5,2) NOT NULL CHECK (reservationLimit >= 0),
    pricePerKWhLvl2 NUMBER(6,4) NOT NULL CHECK (pricePerKWhLvl2 >= 0),
    pricePerKWhDC NUMBER(6,4) NOT NULL CHECK (pricePerKWhDC >= 0)
);

CREATE TABLE Station (
    stationID NUMBER(6) PRIMARY KEY,
    stationName VARCHAR2(80) NOT NULL,
    streetAddress VARCHAR2(120) NOT NULL,
    city VARCHAR2(50) NOT NULL
);

CREATE TABLE Technician (
    technicianID NUMBER(8) PRIMARY KEY,
    fName VARCHAR2(50) NOT NULL,
    sName VARCHAR2(50) NOT NULL,
    phone VARCHAR2(20) NOT NULL,
    city VARCHAR2(50) NOT NULL
);

CREATE TABLE Driver (
    email VARCHAR2(100) PRIMARY KEY,
    fName VARCHAR2(50) NOT NULL,
    sName VARCHAR2(50) NOT NULL,
    phone VARCHAR2(20) NOT NULL,
    registrationDate DATE NOT NULL,
    weeklyReservationHours NUMBER(5,2) DEFAULT 0 CHECK (weeklyReservationHours >= 0),
    planID NUMBER(8) NOT NULL,
    CONSTRAINT fk_plan_id FOREIGN KEY (planID) REFERENCES Plan(planID)
);

CREATE TABLE Vehicle (
    vinNumber VARCHAR2(17) PRIMARY KEY,
    make VARCHAR2(50) NOT NULL,
    model VARCHAR2(50) NOT NULL,
    yr NUMBER(4) CHECK (yr BETWEEN 1990 AND 2026),
    licensePlate VARCHAR2(15) NOT NULL,
    batteryCapacity NUMBER(6,2) NOT NULL CHECK (batteryCapacity > 0),
    connectorType VARCHAR2(10)  NOT NULL CHECK (connectorType IN ('J1772','CCS','NACS','CHAdeMO')),
    driverEmail VARCHAR2(100) NOT NULL,
    CONSTRAINT fk_vehicle_driver FOREIGN KEY (driverEmail) REFERENCES Driver(email)
);

CREATE TABLE Charger (
    chargerID NUMBER(8) PRIMARY KEY,
    connectorType VARCHAR2(10)  NOT NULL CHECK (connectorType IN ('J1772','CCS','NACS','CHAdeMO')),
    chargingLvl VARCHAR2(10) NOT NULL CHECK (chargingLvl IN ('DC Fast', 'Level 2')),
    maxPower NUMBER(6,2) NOT NULL CHECK (maxPower > 0),
    modelName VARCHAR2(50) NOT NULL,
    installationDate DATE NOT NULL,
    stationID NUMBER(6) NOT NULL,
    CONSTRAINT fk_stationID_ticket FOREIGN KEY (stationID) REFERENCES Station(stationID)
);




CREATE TABLE Reservation (
    driverEmail VARCHAR2(100) NOT NULL,
    startTime DATE NOT NULL,
    endTime DATE NOT NULL,
    chargerID NUMBER(8) NOT NULL,
    vinNumber VARCHAR2(17) NOT NULL,
    PRIMARY KEY (driverEmail, startTime),
    CONSTRAINT fk_chargeID_charge FOREIGN KEY (chargerID) REFERENCES Charger(chargerID),
    CONSTRAINT fk_vin_vehicle FOREIGN KEY (vinNumber) REFERENCES Vehicle(vinNumber),
    CONSTRAINT fk_email_driver FOREIGN KEY (driverEmail) REFERENCES Driver(email)
);


CREATE TABLE ChargingSession (
    chargerID NUMBER(8) NOT NULL,
    startTime DATE NOT NULL,
    endTime DATE,
    energyUsed NUMBER(8,3),
    costPerKWh NUMBER(6,4) NOT NULL CHECK (costPerKWh >= 0),
    vinNumber VARCHAR2(17) NOT NULL,
    resDriverEmail VARCHAR2(100),
    resStartTime DATE,
    PRIMARY KEY (chargerID, startTime),
    CONSTRAINT fk_session_charger FOREIGN KEY (chargerID) REFERENCES Charger(chargerID),
    CONSTRAINT fk_session_vehicle FOREIGN KEY (vinNumber) REFERENCES Vehicle(vinNumber),
    CONSTRAINT fk_session_res FOREIGN KEY (resDriverEmail, resStartTime) REFERENCES Reservation(driverEmail, startTime),
    CONSTRAINT ck_session_times CHECK (endTime IS NULL OR endTime > startTime)
);




CREATE TABLE Bill (
    chargerID NUMBER(8) NOT NULL,
    sessionStartTime DATE NOT NULL,
    amount NUMBER(8,2) NOT NULL CHECK (amount >= 0),
    issueDate DATE NOT NULL,
    paymentStatus VARCHAR2(6) NOT NULL CHECK (paymentStatus IN ('Paid', 'Unpaid')),
    paymentDate DATE,
    driverEmail VARCHAR2(100) NOT NULL,
    PRIMARY KEY (chargerID, sessionStartTime),
    CONSTRAINT fk_bill_driver FOREIGN KEY (driverEmail) REFERENCES Driver(email)
);




CREATE TABLE MaintenanceTicket (
    chargerID NUMBER(8) NOT NULL,
    ticketID NUMBER(8) NOT NULL,
    issueCategory VARCHAR2(30) NOT NULL,
    openDate DATE,
    resolutionDate DATE,
    repairNotes VARCHAR2(400),
    technicianID NUMBER(8) NOT NULL,
    PRIMARY KEY (chargerID, ticketID),
    CONSTRAINT fk_ticket_charger FOREIGN KEY (chargerID) REFERENCES Charger(chargerID),
    CONSTRAINT fk_techID_tech FOREIGN KEY (technicianID) REFERENCES Technician(technicianID)
);

GRANT SELECT, INSERT, DELETE ON Plan TO PUBLIC;
GRANT SELECT, INSERT, DELETE ON Station TO PUBLIC;
GRANT SELECT, INSERT, DELETE ON Technician TO PUBLIC;
GRANT SELECT, INSERT, DELETE ON Driver TO PUBLIC;
GRANT SELECT, INSERT, DELETE ON Vehicle TO PUBLIC;
GRANT SELECT, INSERT, DELETE ON Charger TO PUBLIC;
GRANT SELECT, INSERT, DELETE ON Reservation TO PUBLIC;
GRANT SELECT, INSERT, DELETE ON ChargingSession TO PUBLIC;
GRANT SELECT, INSERT, DELETE ON Bill TO PUBLIC;
GRANT SELECT, INSERT, DELETE ON MaintenanceTicket TO PUBLIC;


-- Additional DML privileges for functionalities 1, 2, and 7-10
GRANT UPDATE ON Bill TO PUBLIC;
GRANT UPDATE ON Plan TO PUBLIC;
GRANT UPDATE ON MaintenanceTicket TO PUBLIC;

-- Additional DML privileges for functionalities 3-6
GRANT UPDATE ON Driver TO PUBLIC;
GRANT UPDATE ON ChargingSession TO PUBLIC;

COMMIT;
