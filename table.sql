CREATE TABLE Bill (
    chargerID NUMBER(8) NOT NULL,
    sessionStartTime DATE NOT NULL,
    amount NUMBER(8,2) NOT NULL CHECK (amount >= 0),
    issueDate DATE NOT NULL,
    paymentStatus VARCHAR2(6) NOT NULL CHECK (paymentStatus IN ('Paid', 'Unpaid')),
    driverEmail VARCHAR2(100) NOT NULL
);

CREATE TABLE Driver (
    email VARCHAR2(100) PRIMARY KEY,
    fName VARCHAR2(50) NOT NULL,
    sName VARCHAR2(50) NOT NULL,
    phone VARCHAR2(20) NOT NULL,
    registrationDate DATE NOT NULL,
    reservationCnt INT CHECK (reservationCnt >= 0)
);

CREATE TABLE Vehicle (
    vinNumber VARCHAR2(17) PRIMARY KEY,
    make VARCHAR2(50) NOT NULL,
    model VARCHAR2(50) NOT NULL,
    yr NUMBER(4) CHECK (yr BETWEEN 1990 AND 2026),
    licensePlate VARCHAR2(15) NOT NULL,
    batteryCapacity NUMBER(6,2) NOT NULL CHECK (batteryCapacity > 0)
    connectorType VARCHAR2(10)  NOT NULL CHECK (connectorType IN ('J1772','CCS','NACS','CHAdeMO'))
);

CREATE TABLE Session (
    chargerID NUMBER(8) NOT NULL,
    startTime DATE NOT NULL,
    endTime DATE,
    energyUsed NUMBER(8,3),
    costPerKWh NUMBER(6,4) NOT NULL CHECK (costPerKWh >= 0),
    vinNumber VARCHAR2(17) NOT NULL
);

CREATE TABLE Plan (
    email VARCHAR2(100) NOT NULL,
    planName VARCHAR2(30) NOT NULL,
    monthlyFee NUMBER(8,2) NOT NULL CHECK (monthlyFee > 0),
    reservationLimit NUMBER(5,2) NOT NULL CHECK (reservationLimit > 0),
    pricePerkWhLvl2 NUMBER(6,4) NOT NULL CHECK (pricePerkWhLvl2 >= 0),
    pricePerkWhDC NUMBER(6,4) NOT NULL CHECK (pricePerkWhDC >= 0)
);

CREATE TABLE Reservation (
    driverEmail VARCHAR2(100) NOT NULL,
    startTime DATE NOT NULL,
    endTime DATE NOT NULL,
    vinNumber VARCHAR2(17) NOT NULL,
    chargerID NUMBER(8) NOT NULL,
    stationID NUMBER(6) NOT NULL
);

CREATE TABLE Station (
    stationID NUMBER(6) NOT NULL,
    stationName VARCHAR2(80) NOT NULL,
    streetAddress VARCHAR2(120) NOT NULL,
    city VARCHAR2(50) NOT NULL
);

CREATE TABLE Charger (
    chargerID NUMBER(8) PRIMARY KEY,
    connectorType VARCHAR2(10)  NOT NULL CHECK (connectorType IN ('J1772','CCS','NACS','CHAdeMO')),
    chargingLvl VARCHAR2(10) NOT NULL CHECK (chargingLvl IN ('DC Fast', 'Level 2')),
    maxPower NUMBER(6,2) NOT NULL CHECK (maxPower > 0),
    modelName,
    installationDate,
    stationID
);

CREATE TABLE MaintenanceTicket (

);

CREATE TABLE Technician (

);