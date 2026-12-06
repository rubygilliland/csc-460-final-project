-- plan
CREATE TABLE Plan (
	planID NUMBER,
	monthlyFee NUMBER(6, 2) NOT NULL CHECK (monthlyFee >= 0),
	reservationLimit NUMBER(4) NOT NULL CHECK (reservationLimit >= 0),
	pricePerkWhLvl2 NUMBER(6, 2) NOT NULL CHECK (pricePerkWh >= 0),
	pricePerkWhDC NUMBER(6, 2) NOT NULL CHECK (pricePerkWhDC >= 0),
	PRIMARY KEY(planID)
);