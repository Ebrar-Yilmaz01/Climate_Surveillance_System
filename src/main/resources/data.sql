-- =============================================================================
-- ClimateCanary - Comprehensive Seed Data
-- 4 Buildings | 20 Departments | ~60 Rooms | 3 Years Climate Data
-- All roles covered: SYSTEM_ADMIN, BUILDING_ADMIN, MANAGEMENT, DEPARTMENT_HEAD, EMPLOYEE
-- =============================================================================

-- Allow nullable CREATE_USER_ID for bootstrapping
ALTER TABLE IF EXISTS userx ALTER COLUMN create_user_id DROP NOT NULL;
-- =============================================================================
-- BUILDINGS
-- =============================================================================
INSERT INTO building (id, name, address) VALUES
                                             (1, 'Hauptgebäude Alpha',   'Technikerstraße 21, 6020 Innsbruck'),
                                             (2, 'Bürokomplex Beta',     'Wilhelm-Greil-Straße 9, 6020 Innsbruck'),
                                             (3, 'Forschungszentrum Gamma', 'Innrain 52, 6020 Innsbruck'),
                                             (4, 'Verwaltungsgebäude Delta', 'Kaiserjägerstraße 1, 6020 Innsbruck') ON CONFLICT (id) DO NOTHING;
-- =============================================================================
-- DEPARTMENTS  (building_id references above)
-- =============================================================================
INSERT INTO department (id, name, building_id) VALUES
-- Building 1 (5 departments)
(1,  'Softwareentwicklung',       1),
(2,  'Qualitätssicherung',        1),
(3,  'IT-Infrastruktur',          1),
(4,  'Projektmanagement',         1),
(5,  'Datenschutz & Compliance',  1),
-- Building 2 (4 departments)
(6,  'Marketing',                 2),
(7,  'Vertrieb',                  2),
(8,  'Human Resources',           2),
(9,  'Finanzen',                  2),
-- Building 3 (6 departments)
(10, 'Forschung & Entwicklung',   3),
(11, 'Datenanalyse',              3),
(12, 'KI-Labor',                  3),
(13, 'Embedded Systems',          3),
(14, 'Netzwerktechnik',           3),
(15, 'Cybersecurity',             3),
-- Building 4 (5 departments)
(16, 'Verwaltung',                4),
(17, 'Facility Management',       4),
(18, 'Rechtsabteilung',           4),
(19, 'Strategie & Innovation',    4),
(20, 'Buchhaltung',               4) ON CONFLICT (id) DO NOTHING;
-- =============================================================================
-- ROOMS
-- OFFICE rooms need min_occupancy >= 5 for privacy compliance
-- COMMON rooms: Konferenzräume, Aufenthaltsräume, etc.
-- =============================================================================
INSERT INTO room (id, name, room_type, department_id, floor, min_occupancy) VALUES
-- Building 1 / Dept 1 Softwareentwicklung
(101, 'Büro SW-1',          'OFFICE',  1, 1, 5),
(102, 'Büro SW-2',          'OFFICE',  1, 1, 5),
(103, 'Konferenzraum SW',   'COMMON',  1, 1, 0),
-- Building 1 / Dept 2 QS
(201, 'Büro QS-1',          'OFFICE',  2, 2, 5),
(202, 'Testlabor',          'COMMON',  2, 2, 0),
-- Building 1 / Dept 3 IT-Infrastruktur
(301, 'Büro IT-Infra',      'OFFICE',  3, 3, 5),
(302, 'Serverraum',         'COMMON',  3, 3, 0),
-- Building 1 / Dept 4 Projektmanagement
(401, 'Büro PM-1',          'OFFICE',  4, 4, 5),
(402, 'Besprechungsraum PM','COMMON',  4, 4, 0),
-- Building 1 / Dept 5 Datenschutz
(501, 'Büro DS',            'OFFICE',  5, 5, 5),
(502, 'Archivraum',         'COMMON',  5, 5, 0),
-- Building 2 / Dept 6 Marketing
(601, 'Büro MKT-1',         'OFFICE',  6, 1, 5),
(602, 'Kreativstudio',      'COMMON',  6, 1, 0),
(603, 'Besprechungsraum MKT','COMMON', 6, 2, 0),
-- Building 2 / Dept 7 Vertrieb
(701, 'Büro VTR-1',         'OFFICE',  7, 1, 5),
(702, 'Büro VTR-2',         'OFFICE',  7, 2, 5),
(703, 'Showroom',           'COMMON',  7, 1, 0),
-- Building 2 / Dept 8 HR
(801, 'Büro HR',            'OFFICE',  8, 3, 5),
(802, 'Schulungsraum',      'COMMON',  8, 3, 0),
-- Building 2 / Dept 9 Finanzen
(901, 'Büro FIN-1',         'OFFICE',  9, 4, 5),
(902, 'Besprechungsraum FIN','COMMON', 9, 4, 0),
-- Building 3 / Dept 10 F&E
(1001,'Büro FE-1',          'OFFICE',  10, 1, 5),
(1002,'Büro FE-2',          'OFFICE',  10, 1, 5),
(1003,'Laborbesprechung',   'COMMON',  10, 1, 0),
-- Building 3 / Dept 11 Datenanalyse
(1101,'Büro DA-1',          'OFFICE',  11, 2, 5),
(1102,'Daten-Lab',          'COMMON',  11, 2, 0),
-- Building 3 / Dept 12 KI-Labor
(1201,'Büro KI-1',          'OFFICE',  12, 2, 5),
(1202,'KI-Testumgebung',    'COMMON',  12, 2, 0),
-- Building 3 / Dept 13 Embedded
(1301,'Büro EMB',           'OFFICE',  13, 3, 5),
(1302,'Hardware-Lab',       'COMMON',  13, 3, 0),
-- Building 3 / Dept 14 Netzwerktechnik
(1401,'Büro NET',           'OFFICE',  14, 3, 5),
(1402,'NOC-Raum',           'COMMON',  14, 3, 0),
-- Building 3 / Dept 15 Cybersecurity
(1501,'Büro SEC',           'OFFICE',  15, 4, 5),
(1502,'Pentest-Lab',        'COMMON',  15, 4, 0),
-- Building 4 / Dept 16 Verwaltung
(1601,'Büro VW-1',          'OFFICE',  16, 1, 5),
(1602,'Empfangsbereich',    'COMMON',  16, 1, 0),
-- Building 4 / Dept 17 Facility
(1701,'Büro FAC',           'OFFICE',  17, 1, 5),
(1702,'Lagerraum',          'COMMON',  17, 0, 0),
-- Building 4 / Dept 18 Recht
(1801,'Büro RCH-1',         'OFFICE',  18, 2, 5),
(1802,'Aktenlager',         'COMMON',  18, 2, 0),
-- Building 4 / Dept 19 Strategie
(1901,'Büro STR',           'OFFICE',  19, 3, 5),
(1902,'Strategieraum',      'COMMON',  19, 3, 0),
-- Building 4 / Dept 20 Buchhaltung
(2001,'Büro BUC-1',         'OFFICE',  20, 4, 5),
(2002,'Pausenraum Delta',   'COMMON',  20, 4, 0) ON CONFLICT (id) DO NOTHING;
-- =============================================================================
-- USERS
-- Roles: SYSTEM_ADMIN, BUILDING_ADMIN, MANAGEMENT, DEPARTMENT_HEAD, EMPLOYEE
-- Password hash = 'password' bcrypt
-- =============================================================================
-- System Admins (2) - no room/dept, no climate data access
INSERT INTO USERX (id, enabled, first_name, last_name, password, username, create_user_id, create_date, department_id, room_id) VALUES
                                                                                                                                    (1, TRUE, 'Anna',    'Systemova',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'admin',        NULL, '2022-01-15 08:00:00', NULL, NULL),
                                                                                                                                    (2, TRUE, 'Tobias',  'Sysmann',    '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'tsysmann',     NULL, '2022-01-15 08:00:00', NULL, NULL),

-- Building Admins (1 per building = 4) - no user data access, full climate data
                                                                                                                                    (3, TRUE, 'Bernd',   'Gebäuder',   '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'badmin_alpha', NULL, '2022-01-15 08:00:00', NULL, NULL),
                                                                                                                                    (4, TRUE, 'Claudia', 'Hausmann',   '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'badmin_beta',  NULL, '2022-01-15 08:00:00', NULL, NULL),
                                                                                                                                    (5, TRUE, 'Dieter',  'Raumwart',   '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'badmin_gamma', NULL, '2022-01-15 08:00:00', NULL, NULL),
                                                                                                                                    (6, TRUE, 'Elena',   'Bauverwalt', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'badmin_delta', NULL, '2022-01-15 08:00:00', NULL, NULL),

-- Management (2) - company-wide dashboard, no individual room data
                                                                                                                                    (7, TRUE, 'Friedrich','Obermann',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'mgmt_ceo',    NULL, '2022-01-15 08:00:00', NULL, NULL),
                                                                                                                                    (8, TRUE, 'Greta',   'Leiterin',   '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'mgmt_coo',    NULL, '2022-01-15 08:00:00', NULL, NULL),

-- Department Heads (one per department = 20)
-- Dept 1 SW
                                                                                                                                    (10, TRUE, 'Hans',    'Coder',     '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'head_sw',     NULL, '2022-02-01 08:00:00', 1, 101),
-- Dept 2 QS
                                                                                                                                    (11, TRUE, 'Irene',   'Tester',    '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'head_qs',     NULL, '2022-02-01 08:00:00', 2, 201),
-- Dept 3 IT
                                                                                                                                    (12, TRUE, 'Jakob',   'Netzly',    '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'head_it',     NULL, '2022-02-01 08:00:00', 3, 301),
-- Dept 4 PM
                                                                                                                                    (13, TRUE, 'Karin',   'Projektin', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'head_pm',     NULL, '2022-02-01 08:00:00', 4, 401),
-- Dept 5 DS
                                                                                                                                    (14, TRUE, 'Leon',    'Datenwart', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'head_ds',     NULL, '2022-02-01 08:00:00', 5, 501),
-- Dept 6 MKT
                                                                                                                                    (15, TRUE, 'Mia',     'Kreativa',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'head_mkt',    NULL, '2022-02-01 08:00:00', 6, 601),
-- Dept 7 VTR
                                                                                                                                    (16, TRUE, 'Nico',    'Verkäufer', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'head_vtr',    NULL, '2022-02-01 08:00:00', 7, 701),
-- Dept 8 HR
                                                                                                                                    (17, TRUE, 'Olivia',  'Personaly', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'head_hr',     NULL, '2022-02-01 08:00:00', 8, 801),
-- Dept 9 FIN
                                                                                                                                    (18, TRUE, 'Peter',   'Buchhalter','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'head_fin',    NULL, '2022-02-01 08:00:00', 9, 901),
-- Dept 10 FE
                                                                                                                                    (19, TRUE, 'Quentin', 'Forscher',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'head_fe',     NULL, '2022-02-01 08:00:00', 10, 1001),
-- Dept 11 DA
                                                                                                                                    (20, TRUE, 'Rosa',    'Analytik',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'head_da',     NULL, '2022-02-01 08:00:00', 11, 1101),
-- Dept 12 KI
                                                                                                                                    (21, TRUE, 'Stefan',  'KIler',     '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'head_ki',     NULL, '2022-02-01 08:00:00', 12, 1201),
-- Dept 13 EMB
                                                                                                                                    (22, TRUE, 'Tina',    'Embedderin','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'head_emb',    NULL, '2022-02-01 08:00:00', 13, 1301),
-- Dept 14 NET
                                                                                                                                    (23, TRUE, 'Ulrich',  'Netzer',    '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'head_net',    NULL, '2022-02-01 08:00:00', 14, 1401),
-- Dept 15 SEC
                                                                                                                                    (24, TRUE, 'Vera',    'Hackerin',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'head_sec',    NULL, '2022-02-01 08:00:00', 15, 1501),
-- Dept 16 VW
                                                                                                                                    (25, TRUE, 'Walter',  'Verwalter', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'head_vw',     NULL, '2022-02-01 08:00:00', 16, 1601),
-- Dept 17 FAC
                                                                                                                                    (26, TRUE, 'Xenia',   'Facility',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'head_fac',    NULL, '2022-02-01 08:00:00', 17, 1701),
-- Dept 18 RCH
                                                                                                                                    (27, TRUE, 'Yannick', 'Jurist',    '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'head_rch',    NULL, '2022-02-01 08:00:00', 18, 1801),
-- Dept 19 STR
                                                                                                                                    (28, TRUE, 'Zara',    'Stratega',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'head_str',    NULL, '2022-02-01 08:00:00', 19, 1901),
-- Dept 20 BUC
                                                                                                                                    (29, TRUE, 'Aaron',   'Zahlenmann','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'head_buc',    NULL, '2022-02-01 08:00:00', 20, 2001),

-- EMPLOYEES - at least 5 per OFFICE room to meet min_occupancy privacy rule
-- Room 101 (SW-1, dept 1) - needs >=5 occupants, head_sw is 1
                                                                                                                                    (30, TRUE, 'Alma',    'Coderin',   '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_sw101_1', NULL, '2022-03-01 08:00:00', 1, 101),
                                                                                                                                    (31, TRUE, 'Bruno',   'Javaman',   '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_sw101_2', NULL, '2022-03-01 08:00:00', 1, 101),
                                                                                                                                    (32, TRUE, 'Carla',   'Springerin','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_sw101_3', NULL, '2022-03-01 08:00:00', 1, 101),
                                                                                                                                    (33, TRUE, 'David',   'Reaktiver', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_sw101_4', NULL, '2022-03-01 08:00:00', 1, 101),
                                                                                                                                    (34, TRUE, 'Eva',     'Pythonin',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_sw101_5', NULL, '2022-03-01 08:00:00', 1, 101),
-- Room 102 (SW-2, dept 1)
                                                                                                                                    (35, TRUE, 'Franz',   'Frontender','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_sw102_1', NULL, '2022-03-01 08:00:00', 1, 102),
                                                                                                                                    (36, TRUE, 'Gabi',    'Typescriptin','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS','emp_sw102_2', NULL, '2022-03-01 08:00:00', 1, 102),
                                                                                                                                    (37, TRUE, 'Hannes',  'CSSler',    '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_sw102_3', NULL, '2022-03-01 08:00:00', 1, 102),
                                                                                                                                    (38, TRUE, 'Ina',     'Designerin','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_sw102_4', NULL, '2022-03-01 08:00:00', 1, 102),
                                                                                                                                    (39, TRUE, 'Julius',  'Vueler',    '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_sw102_5', NULL, '2022-03-01 08:00:00', 1, 102),
-- Room 201 (QS-1, dept 2)
                                                                                                                                    (40, TRUE, 'Karl',    'Testerin',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_qs201_1', NULL, '2022-03-01 08:00:00', 2, 201),
                                                                                                                                    (41, TRUE, 'Lisa',    'Bugreport', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_qs201_2', NULL, '2022-03-01 08:00:00', 2, 201),
                                                                                                                                    (42, TRUE, 'Markus',  'Selenium',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_qs201_3', NULL, '2022-03-01 08:00:00', 2, 201),
                                                                                                                                    (43, TRUE, 'Nina',    'Juniterin', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_qs201_4', NULL, '2022-03-01 08:00:00', 2, 201),
                                                                                                                                    (44, TRUE, 'Oliver',  'Sonarqube', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_qs201_5', NULL, '2022-03-01 08:00:00', 2, 201),
-- Room 301 (IT-Infra, dept 3)
                                                                                                                                    (45, TRUE, 'Paul',    'Sysadmin',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_it301_1', NULL, '2022-03-01 08:00:00', 3, 301),
                                                                                                                                    (46, TRUE, 'Quelle',  'Dockerin',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_it301_2', NULL, '2022-03-01 08:00:00', 3, 301),
                                                                                                                                    (47, TRUE, 'Renate',  'Kubernett', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_it301_3', NULL, '2022-03-01 08:00:00', 3, 301),
                                                                                                                                    (48, TRUE, 'Simon',   'Linuxer',   '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_it301_4', NULL, '2022-03-01 08:00:00', 3, 301),
                                                                                                                                    (49, TRUE, 'Tanja',   'Backupin',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_it301_5', NULL, '2022-03-01 08:00:00', 3, 301),
-- Room 401 (PM-1, dept 4)
                                                                                                                                    (50, TRUE, 'Urs',     'Scrummer',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_pm401_1', NULL, '2022-03-01 08:00:00', 4, 401),
                                                                                                                                    (51, TRUE, 'Viki',    'Kanbaner',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_pm401_2', NULL, '2022-03-01 08:00:00', 4, 401),
                                                                                                                                    (52, TRUE, 'Werner',  'Jirauser',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_pm401_3', NULL, '2022-03-01 08:00:00', 4, 401),
                                                                                                                                    (53, TRUE, 'Xara',    'Planner',   '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_pm401_4', NULL, '2022-03-01 08:00:00', 4, 401),
                                                                                                                                    (54, TRUE, 'Yusuf',   'Agiler',    '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_pm401_5', NULL, '2022-03-01 08:00:00', 4, 401),
-- Room 501 (DS, dept 5)
                                                                                                                                    (55, TRUE, 'Zoe',     'DSGVO',     '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_ds501_1', NULL, '2022-03-01 08:00:00', 5, 501),
                                                                                                                                    (56, TRUE, 'Adam',    'Privacy',   '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_ds501_2', NULL, '2022-03-01 08:00:00', 5, 501),
                                                                                                                                    (57, TRUE, 'Berta',   'Complianz', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_ds501_3', NULL, '2022-03-01 08:00:00', 5, 501),
                                                                                                                                    (58, TRUE, 'Clemens', 'Auditler',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_ds501_4', NULL, '2022-03-01 08:00:00', 5, 501),
                                                                                                                                    (59, TRUE, 'Daria',   'Policyerin','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_ds501_5', NULL, '2022-03-01 08:00:00', 5, 501),
-- Room 601 (MKT-1, dept 6)
                                                                                                                                    (60, TRUE, 'Emil',    'Brandinger','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_mkt601_1',NULL, '2022-03-01 08:00:00', 6, 601),
                                                                                                                                    (61, TRUE, 'Fiona',   'Kampagnerin','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS','emp_mkt601_2',NULL, '2022-03-01 08:00:00', 6, 601),
                                                                                                                                    (62, TRUE, 'Georg',   'SEOer',     '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_mkt601_3',NULL, '2022-03-01 08:00:00', 6, 601),
                                                                                                                                    (63, TRUE, 'Hanna',   'Contentor', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_mkt601_4',NULL, '2022-03-01 08:00:00', 6, 601),
                                                                                                                                    (64, TRUE, 'Igor',    'Mediabuyer','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_mkt601_5',NULL, '2022-03-01 08:00:00', 6, 601),
-- Room 701 (VTR-1, dept 7)
                                                                                                                                    (65, TRUE, 'Jana',    'Verkäuferin','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS','emp_vtr701_1',NULL, '2022-03-01 08:00:00', 7, 701),
                                                                                                                                    (66, TRUE, 'Klaus',   'Abschlusser','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS','emp_vtr701_2',NULL, '2022-03-01 08:00:00', 7, 701),
                                                                                                                                    (67, TRUE, 'Laura',   'Kundenin',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_vtr701_3',NULL, '2022-03-01 08:00:00', 7, 701),
                                                                                                                                    (68, TRUE, 'Moritz',  'Quoter',    '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_vtr701_4',NULL, '2022-03-01 08:00:00', 7, 701),
                                                                                                                                    (69, TRUE, 'Nadine',  'CRMlerin',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_vtr701_5',NULL, '2022-03-01 08:00:00', 7, 701),
-- Room 702 (VTR-2, dept 7)
                                                                                                                                    (70, TRUE, 'Omar',    'Regionaler','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_vtr702_1',NULL, '2022-03-01 08:00:00', 7, 702),
                                                                                                                                    (71, TRUE, 'Petra',   'Exporterin','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_vtr702_2',NULL, '2022-03-01 08:00:00', 7, 702),
                                                                                                                                    (72, TRUE, 'Rainer',  'Angebotler','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_vtr702_3',NULL, '2022-03-01 08:00:00', 7, 702),
                                                                                                                                    (73, TRUE, 'Sandra',  'Partnerin', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_vtr702_4',NULL, '2022-03-01 08:00:00', 7, 702),
                                                                                                                                    (74, TRUE, 'Thomas',  'Kontakter', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_vtr702_5',NULL, '2022-03-01 08:00:00', 7, 702),
-- Room 801 (HR, dept 8)
                                                                                                                                    (75, TRUE, 'Ursula',  'Recruiterin','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS','emp_hr801_1', NULL, '2022-03-01 08:00:00', 8, 801),
                                                                                                                                    (76, TRUE, 'Valentin','Onboarder', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_hr801_2', NULL, '2022-03-01 08:00:00', 8, 801),
                                                                                                                                    (77, TRUE, 'Wanda',   'Entwicklerin','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS','emp_hr801_3', NULL, '2022-03-01 08:00:00', 8, 801),
                                                                                                                                    (78, TRUE, 'Xavier',  'Lohnbuchler','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS','emp_hr801_4', NULL, '2022-03-01 08:00:00', 8, 801),
                                                                                                                                    (79, TRUE, 'Yvonne',  'Cultur',    '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_hr801_5', NULL, '2022-03-01 08:00:00', 8, 801),
-- Room 901 (FIN, dept 9)
                                                                                                                                    (80, TRUE, 'Zachary', 'Bilanzer',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_fin901_1',NULL, '2022-03-01 08:00:00', 9, 901),
                                                                                                                                    (81, TRUE, 'Alma2',   'Steuerin',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_fin901_2',NULL, '2022-03-01 08:00:00', 9, 901),
                                                                                                                                    (82, TRUE, 'Boris',   'Kontoler',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_fin901_3',NULL, '2022-03-01 08:00:00', 9, 901),
                                                                                                                                    (83, TRUE, 'Celine',  'Bucher',    '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_fin901_4',NULL, '2022-03-01 08:00:00', 9, 901),
                                                                                                                                    (84, TRUE, 'Dennis',  'Cashflower','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_fin901_5',NULL, '2022-03-01 08:00:00', 9, 901),
-- Room 1001 (FE-1, dept 10)
                                                                                                                                    (85, TRUE, 'Elena2',  'Forscherin','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_fe1001_1',NULL, '2022-03-01 08:00:00', 10,1001),
                                                                                                                                    (86, TRUE, 'Felix',   'Laborer',   '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_fe1001_2',NULL, '2022-03-01 08:00:00', 10,1001),
                                                                                                                                    (87, TRUE, 'Greta2',  'Wissensch', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_fe1001_3',NULL, '2022-03-01 08:00:00', 10,1001),
                                                                                                                                    (88, TRUE, 'Heinrich','Protokoller','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS','emp_fe1001_4',NULL, '2022-03-01 08:00:00', 10,1001),
                                                                                                                                    (89, TRUE, 'Ingrid',  'Experim',   '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_fe1001_5',NULL, '2022-03-01 08:00:00', 10,1001),
-- Room 1002 (FE-2, dept 10)
                                                                                                                                    (90, TRUE, 'Julian2', 'Doktor',    '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_fe1002_1',NULL, '2022-03-01 08:00:00', 10,1002),
                                                                                                                                    (91, TRUE, 'Katrin',  'Physikerin','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_fe1002_2',NULL, '2022-03-01 08:00:00', 10,1002),
                                                                                                                                    (92, TRUE, 'Lars',    'Chemiker',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_fe1002_3',NULL, '2022-03-01 08:00:00', 10,1002),
                                                                                                                                    (93, TRUE, 'Marie',   'Biologin',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_fe1002_4',NULL, '2022-03-01 08:00:00', 10,1002),
                                                                                                                                    (94, TRUE, 'Norbert', 'Statist',   '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_fe1002_5',NULL, '2022-03-01 08:00:00', 10,1002),
-- Room 1101 (DA, dept 11)
                                                                                                                                    (95, TRUE, 'Olga',    'Datenana',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_da1101_1',NULL, '2022-03-01 08:00:00', 11,1101),
                                                                                                                                    (96, TRUE, 'Pascal',  'Pythoner',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_da1101_2',NULL, '2022-03-01 08:00:00', 11,1101),
                                                                                                                                    (97, TRUE, 'Quirina', 'SQLlerin',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_da1101_3',NULL, '2022-03-01 08:00:00', 11,1101),
                                                                                                                                    (98, TRUE, 'Robert',  'Sparker',   '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_da1101_4',NULL, '2022-03-01 08:00:00', 11,1101),
                                                                                                                                    (99, TRUE, 'Sabine2', 'Pandaserin','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_da1101_5',NULL, '2022-03-01 08:00:00', 11,1101),
-- Room 1201 (KI, dept 12)
                                                                                                                                    (100,TRUE, 'Theo',    'MLer',      '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_ki1201_1',NULL, '2022-03-01 08:00:00', 12,1201),
                                                                                                                                    (101,TRUE, 'Ulrike',  'Neuroner',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_ki1201_2',NULL, '2022-03-01 08:00:00', 12,1201),
                                                                                                                                    (102,TRUE, 'Viktor',  'DeepLerner','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_ki1201_3',NULL, '2022-03-01 08:00:00', 12,1201),
                                                                                                                                    (103,TRUE, 'Wilhelmine','LLMerin', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_ki1201_4',NULL, '2022-03-01 08:00:00', 12,1201),
                                                                                                                                    (104,TRUE, 'Xerxes',  'Prompter',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_ki1201_5',NULL, '2022-03-01 08:00:00', 12,1201),
-- Room 1301 (EMB, dept 13)
                                                                                                                                    (105,TRUE, 'Yara',    'Arduinerin','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_emb1301_1',NULL,'2022-03-01 08:00:00',13,1301),
                                                                                                                                    (106,TRUE, 'Zoey',    'Raspber',   '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_emb1301_2',NULL,'2022-03-01 08:00:00',13,1301),
                                                                                                                                    (107,TRUE, 'Arnold',  'Flasher',   '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_emb1301_3',NULL,'2022-03-01 08:00:00',13,1301),
                                                                                                                                    (108,TRUE, 'Bianca',  'Solдering', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_emb1301_4',NULL,'2022-03-01 08:00:00',13,1301),
                                                                                                                                    (109,TRUE, 'Carlo',   'BLEexperte','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_emb1301_5',NULL,'2022-03-01 08:00:00',13,1301),
-- Room 1401 (NET, dept 14)
                                                                                                                                    (110,TRUE, 'Doris',   'Routerin',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_net1401_1',NULL,'2022-03-01 08:00:00',14,1401),
                                                                                                                                    (111,TRUE, 'Eduard',  'Switcher',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_net1401_2',NULL,'2022-03-01 08:00:00',14,1401),
                                                                                                                                    (112,TRUE, 'Frieda',  'Firewaller','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_net1401_3',NULL,'2022-03-01 08:00:00',14,1401),
                                                                                                                                    (113,TRUE, 'Gustav',  'VPNler',    '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_net1401_4',NULL,'2022-03-01 08:00:00',14,1401),
                                                                                                                                    (114,TRUE, 'Helga',   'Wireshark', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_net1401_5',NULL,'2022-03-01 08:00:00',14,1401),
-- Room 1501 (SEC, dept 15)
                                                                                                                                    (115,TRUE, 'Ivan',    'Pentester', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_sec1501_1',NULL,'2022-03-01 08:00:00',15,1501),
                                                                                                                                    (116,TRUE, 'Julia2',  'SOClerin',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_sec1501_2',NULL,'2022-03-01 08:00:00',15,1501),
                                                                                                                                    (117,TRUE, 'Klemens', 'CTFler',    '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_sec1501_3',NULL,'2022-03-01 08:00:00',15,1501),
                                                                                                                                    (118,TRUE, 'Lorena',  'Malwarer',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_sec1501_4',NULL,'2022-03-01 08:00:00',15,1501),
                                                                                                                                    (119,TRUE, 'Marcel',  'Blueteam',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_sec1501_5',NULL,'2022-03-01 08:00:00',15,1501),
-- Room 1601 (VW, dept 16)
                                                                                                                                    (120,TRUE, 'Nele',    'Sachbearb', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_vw1601_1', NULL,'2022-03-01 08:00:00',16,1601),
                                                                                                                                    (121,TRUE, 'Oskar',   'Aktenverwalt','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS','emp_vw1601_2',NULL,'2022-03-01 08:00:00',16,1601),
                                                                                                                                    (122,TRUE, 'Patrizia','Formular',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_vw1601_3', NULL,'2022-03-01 08:00:00',16,1601),
                                                                                                                                    (123,TRUE, 'Quirin',  'Bescheid',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_vw1601_4', NULL,'2022-03-01 08:00:00',16,1601),
                                                                                                                                    (124,TRUE, 'Rebecca', 'Verwalterin','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS','emp_vw1601_5', NULL,'2022-03-01 08:00:00',16,1601),
-- Room 1701 (FAC, dept 17)
                                                                                                                                    (125,TRUE, 'Sebastian','Hausmeist','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_fac1701_1',NULL,'2022-03-01 08:00:00',17,1701),
                                                                                                                                    (126,TRUE, 'Tamara',  'Reinigung', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_fac1701_2',NULL,'2022-03-01 08:00:00',17,1701),
                                                                                                                                    (127,TRUE, 'Uwe',     'Techniker', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_fac1701_3',NULL,'2022-03-01 08:00:00',17,1701),
                                                                                                                                    (128,TRUE, 'Vanessa', 'Sicherheit','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_fac1701_4',NULL,'2022-03-01 08:00:00',17,1701),
                                                                                                                                    (129,TRUE, 'Wolfram', 'Elektriker','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_fac1701_5',NULL,'2022-03-01 08:00:00',17,1701),
-- Room 1801 (RCH, dept 18)
                                                                                                                                    (130,TRUE, 'Xander',  'Anwalt',    '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_rch1801_1',NULL,'2022-03-01 08:00:00',18,1801),
                                                                                                                                    (131,TRUE, 'Yvette',  'Juristin',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_rch1801_2',NULL,'2022-03-01 08:00:00',18,1801),
                                                                                                                                    (132,TRUE, 'Zeno',    'Vertragsman','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS','emp_rch1801_3',NULL,'2022-03-01 08:00:00',18,1801),
                                                                                                                                    (133,TRUE, 'Astrid',  'Rechtsberat','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS','emp_rch1801_4',NULL,'2022-03-01 08:00:00',18,1801),
                                                                                                                                    (134,TRUE, 'Benedikt','Paragraphist','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS','emp_rch1801_5',NULL,'2022-03-01 08:00:00',18,1801),
-- Room 1901 (STR, dept 19)
                                                                                                                                    (135,TRUE, 'Constanze','Strategin', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS','emp_str1901_1',NULL,'2022-03-01 08:00:00',19,1901),
                                                                                                                                    (136,TRUE, 'Dominik', 'Innovator', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_str1901_2',NULL,'2022-03-01 08:00:00',19,1901),
                                                                                                                                    (137,TRUE, 'Elvira',  'Changemaker','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS','emp_str1901_3',NULL,'2022-03-01 08:00:00',19,1901),
                                                                                                                                    (138,TRUE, 'Florian', 'Visionaer', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_str1901_4',NULL,'2022-03-01 08:00:00',19,1901),
                                                                                                                                    (139,TRUE, 'Gerda',   'Planerin',  '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_str1901_5',NULL,'2022-03-01 08:00:00',19,1901),
-- Room 2001 (BUC, dept 20)
                                                                                                                                    (140,TRUE, 'Horst',   'Revisor',   '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_buc2001_1',NULL,'2022-03-01 08:00:00',20,2001),
                                                                                                                                    (141,TRUE, 'Ingeborg','Kontenerin','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_buc2001_2',NULL,'2022-03-01 08:00:00',20,2001),
                                                                                                                                    (142,TRUE, 'Joachim', 'Finanzler', '{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_buc2001_3',NULL,'2022-03-01 08:00:00',20,2001),
                                                                                                                                    (143,TRUE, 'Katharina','Debitoren','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_buc2001_4',NULL,'2022-03-01 08:00:00',20,2001),
                                                                                                                                    (144,TRUE, 'Ludwig',  'Kreditoren','{bcrypt}$2b$12$gimw81jnsxtcHMBRe6LVe.NZCPf3G2ugUyKqcYwJRlJuN6ubTXkNS', 'emp_buc2001_5',NULL,'2022-03-01 08:00:00',20,2001) ON CONFLICT (id) DO NOTHING;
-- =============================================================================
-- ROLES
-- =============================================================================
-- System Admins
INSERT INTO USERX_USERX_ROLE (USERX_ID, ROLES)
SELECT v.USERX_ID, v.ROLES
FROM (VALUES
          ((SELECT ID FROM USERX WHERE USERNAME='admin'),   'SYSTEM_ADMIN'),
          ((SELECT ID FROM USERX WHERE USERNAME='tsysmann'),'SYSTEM_ADMIN')
     ) AS v(USERX_ID, ROLES)
WHERE NOT EXISTS (
    SELECT 1 FROM USERX_USERX_ROLE u
    WHERE u.USERX_ID = v.USERX_ID AND u.ROLES = v.ROLES
);
-- Building Admins
INSERT INTO USERX_USERX_ROLE (USERX_ID, ROLES)
SELECT v.USERX_ID, v.ROLES
FROM (VALUES
          ((SELECT ID FROM USERX WHERE USERNAME='badmin_alpha'),'BUILDING_ADMIN'),
          ((SELECT ID FROM USERX WHERE USERNAME='badmin_beta'), 'BUILDING_ADMIN'),
          ((SELECT ID FROM USERX WHERE USERNAME='badmin_gamma'),'BUILDING_ADMIN'),
          ((SELECT ID FROM USERX WHERE USERNAME='badmin_delta'),'BUILDING_ADMIN')
     ) AS v(USERX_ID, ROLES)
WHERE NOT EXISTS (
    SELECT 1 FROM USERX_USERX_ROLE u
    WHERE u.USERX_ID = v.USERX_ID AND u.ROLES = v.ROLES
);
-- Management
INSERT INTO USERX_USERX_ROLE (USERX_ID, ROLES)
SELECT v.USERX_ID, v.ROLES
FROM (VALUES
          ((SELECT ID FROM USERX WHERE USERNAME='mgmt_ceo'),'EMPLOYEE'),
          ((SELECT ID FROM USERX WHERE USERNAME='mgmt_ceo'),'MANAGEMENT'),
          ((SELECT ID FROM USERX WHERE USERNAME='mgmt_ceo'),'DEPARTMENT_HEAD'),
          ((SELECT ID FROM USERX WHERE USERNAME='mgmt_ceo'),'SYSTEM_ADMIN'),
          ((SELECT ID FROM USERX WHERE USERNAME='mgmt_ceo'),'BUILDING_ADMIN'),
          ((SELECT ID FROM USERX WHERE USERNAME='mgmt_coo'),'MANAGEMENT')
     ) AS v(USERX_ID, ROLES)
WHERE NOT EXISTS (
    SELECT 1 FROM USERX_USERX_ROLE u
    WHERE u.USERX_ID = v.USERX_ID AND u.ROLES = v.ROLES
);
-- Department Heads (also have EMPLOYEE role per spec)
INSERT INTO USERX_USERX_ROLE (USERX_ID, ROLES)
SELECT v.USERX_ID, v.ROLES
FROM (VALUES
          ((SELECT ID FROM USERX WHERE USERNAME='head_sw'), 'DEPARTMENT_HEAD'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_sw'), 'EMPLOYEE'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_qs'), 'DEPARTMENT_HEAD'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_qs'), 'EMPLOYEE'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_it'), 'DEPARTMENT_HEAD'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_it'), 'EMPLOYEE'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_pm'), 'DEPARTMENT_HEAD'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_pm'), 'EMPLOYEE'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_ds'), 'DEPARTMENT_HEAD'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_ds'), 'EMPLOYEE'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_mkt'),'DEPARTMENT_HEAD'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_mkt'),'EMPLOYEE'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_vtr'),'DEPARTMENT_HEAD'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_vtr'),'EMPLOYEE'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_hr'), 'DEPARTMENT_HEAD'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_hr'), 'EMPLOYEE'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_fin'),'DEPARTMENT_HEAD'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_fin'),'EMPLOYEE'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_fe'), 'DEPARTMENT_HEAD'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_fe'), 'EMPLOYEE'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_da'), 'DEPARTMENT_HEAD'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_da'), 'EMPLOYEE'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_ki'), 'DEPARTMENT_HEAD'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_ki'), 'EMPLOYEE'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_emb'),'DEPARTMENT_HEAD'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_emb'),'EMPLOYEE'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_net'),'DEPARTMENT_HEAD'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_net'),'EMPLOYEE'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_sec'),'DEPARTMENT_HEAD'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_sec'),'EMPLOYEE'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_vw'), 'DEPARTMENT_HEAD'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_vw'), 'EMPLOYEE'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_fac'),'DEPARTMENT_HEAD'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_fac'),'EMPLOYEE'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_rch'),'DEPARTMENT_HEAD'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_rch'),'EMPLOYEE'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_str'),'DEPARTMENT_HEAD'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_str'),'EMPLOYEE'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_buc'),'DEPARTMENT_HEAD'),
          ((SELECT ID FROM USERX WHERE USERNAME='head_buc'),'EMPLOYEE')
     ) AS v(USERX_ID, ROLES)
WHERE NOT EXISTS (
    SELECT 1 FROM USERX_USERX_ROLE u
    WHERE u.USERX_ID = v.USERX_ID AND u.ROLES = v.ROLES
);
-- Employees (all emp_ users)
INSERT INTO USERX_USERX_ROLE (USERX_ID, ROLES)
SELECT ID, 'EMPLOYEE'
FROM USERX
WHERE USERNAME LIKE 'emp_%'
  AND NOT EXISTS (
    SELECT 1 FROM USERX_USERX_ROLE u
    WHERE u.USERX_ID = USERX.ID AND u.ROLES = 'EMPLOYEE'
);
-- =============================================================================
-- UPDATE CREATE_USER references (admin created everyone)
-- =============================================================================
UPDATE USERX SET CREATE_USER_ID = (SELECT ID FROM USERX WHERE USERNAME='admin') WHERE CREATE_USER_ID IS NULL;
-- Restore NOT NULL
ALTER TABLE IF EXISTS userx ALTER COLUMN create_user_id SET NOT NULL;
-- =============================================================================
-- RASPBERRY PI DEVICES  (1 per room that has a sensor station)
-- device_id format: RPI-<building>-<dept>-<seq>  (short, BLE-friendly)
-- =============================================================================
INSERT INTO raspberry (id, device_id, name, room_id, notify_base_url, status, last_heartbeat, last_config_update) VALUES
                                                                                                                      (1,  'RPI-A-SW-01', 'Raspberry SW-1',  101, 'http://raspberrypi.local:8081',  'OFFLINE',  CURRENT_TIMESTAMP - INTERVAL '5 minutes',  CURRENT_TIMESTAMP - INTERVAL '1 day'),
                                                                                                                      (2,  'RPI-A-SW-02', 'Raspberry SW-2',  102, 'http://rpi-a-sw-02.local:8081',  'OFFLINE',  CURRENT_TIMESTAMP - INTERVAL '3 minutes',  CURRENT_TIMESTAMP - INTERVAL '2 days'),
                                                                                                                      (3,  'RPI-A-QS-01', 'Raspberry QS',    201, 'http://rpi-a-qs-01.local:8081',  'OFFLINE',  CURRENT_TIMESTAMP - INTERVAL '7 minutes',  CURRENT_TIMESTAMP - INTERVAL '1 day'),
                                                                                                                      (4,  'RPI-A-IT-01', 'Raspberry IT',    301, 'http://rpi-a-it-01.local:8081',  'OFFLINE',CURRENT_TIMESTAMP - INTERVAL '45 minutes', CURRENT_TIMESTAMP - INTERVAL '3 days'),
                                                                                                                      (5,  'RPI-A-PM-01', 'Raspberry PM',    401, 'http://rpi-a-pm-01.local:8081',  'OFFLINE',  CURRENT_TIMESTAMP - INTERVAL '2 minutes',  CURRENT_TIMESTAMP - INTERVAL '1 day'),
                                                                                                                      (6,  'RPI-A-DS-01', 'Raspberry DS',    501, 'http://rpi-a-ds-01.local:8081',  'OFFLINE',  CURRENT_TIMESTAMP - INTERVAL '10 minutes', CURRENT_TIMESTAMP - INTERVAL '1 day'),
                                                                                                                      (7,  'RPI-B-MK-01', 'Raspberry MKT',   601, 'http://rpi-b-mk-01.local:8081',  'OFFLINE',  CURRENT_TIMESTAMP - INTERVAL '4 minutes',  CURRENT_TIMESTAMP - INTERVAL '2 days'),
                                                                                                                      (8,  'RPI-B-VT-01', 'Raspberry VTR-1', 701, 'http://rpi-b-vt-01.local:8081',  'OFFLINE',  CURRENT_TIMESTAMP - INTERVAL '6 minutes',  CURRENT_TIMESTAMP - INTERVAL '1 day'),
                                                                                                                      (9,  'RPI-B-VT-02', 'Raspberry VTR-2', 702, 'http://rpi-b-vt-02.local:8081',  'OFFLINE', CURRENT_TIMESTAMP - INTERVAL '3 hours',    CURRENT_TIMESTAMP - INTERVAL '5 days'),
                                                                                                                      (10, 'RPI-B-HR-01', 'Raspberry HR',    801, 'http://rpi-b-hr-01.local:8081',  'OFFLINE',  CURRENT_TIMESTAMP - INTERVAL '8 minutes',  CURRENT_TIMESTAMP - INTERVAL '1 day'),
                                                                                                                      (11, 'RPI-B-FN-01', 'Raspberry FIN',   901, 'http://rpi-b-fn-01.local:8081',  'OFFLINE',  CURRENT_TIMESTAMP - INTERVAL '1 minute',  CURRENT_TIMESTAMP - INTERVAL '1 day'),
                                                                                                                      (12, 'RPI-G-FE-01', 'Raspberry FE-1', 1001, 'http://rpi-g-fe-01.local:8081',  'OFFLINE',  CURRENT_TIMESTAMP - INTERVAL '5 minutes',  CURRENT_TIMESTAMP - INTERVAL '1 day'),
                                                                                                                      (13, 'RPI-G-FE-02', 'Raspberry FE-2', 1002, 'http://rpi-g-fe-02.local:8081',  'OFFLINE',  CURRENT_TIMESTAMP - INTERVAL '9 minutes',  CURRENT_TIMESTAMP - INTERVAL '2 days'),
                                                                                                                      (14, 'RPI-G-DA-01', 'Raspberry DA',   1101, 'http://rpi-g-da-01.local:8081',  'OFFLINE',  CURRENT_TIMESTAMP - INTERVAL '3 minutes',  CURRENT_TIMESTAMP - INTERVAL '1 day'),
                                                                                                                      (15, 'RPI-G-KI-01', 'Raspberry KI',   1201, 'http://rpi-g-ki-01.local:8081',  'OFFLINE',  CURRENT_TIMESTAMP - INTERVAL '2 minutes',  CURRENT_TIMESTAMP - INTERVAL '1 day'),
                                                                                                                      (16, 'RPI-G-EM-01', 'Raspberry EMB',  1301, 'http://rpi-g-em-01.local:8081',  'OFFLINE',CURRENT_TIMESTAMP - INTERVAL '30 minutes', CURRENT_TIMESTAMP - INTERVAL '4 days'),
                                                                                                                      (17, 'RPI-G-NT-01', 'Raspberry NET',  1401, 'http://rpi-g-nt-01.local:8081',  'OFFLINE',  CURRENT_TIMESTAMP - INTERVAL '5 minutes',  CURRENT_TIMESTAMP - INTERVAL '1 day'),
                                                                                                                      (18, 'RPI-G-SC-01', 'Raspberry SEC',  1501, 'http://rpi-g-sc-01.local:8081',  'OFFLINE',  CURRENT_TIMESTAMP - INTERVAL '7 minutes',  CURRENT_TIMESTAMP - INTERVAL '1 day'),
                                                                                                                      (19, 'RPI-D-VW-01', 'Raspberry VW',   1601, 'http://rpi-d-vw-01.local:8081',  'OFFLINE',  CURRENT_TIMESTAMP - INTERVAL '4 minutes',  CURRENT_TIMESTAMP - INTERVAL '2 days'),
                                                                                                                      (20, 'RPI-D-FC-01', 'Raspberry FAC',  1701, 'http://rpi-d-fc-01.local:8081',  'OFFLINE',  CURRENT_TIMESTAMP - INTERVAL '6 minutes',  CURRENT_TIMESTAMP - INTERVAL '1 day'),
                                                                                                                      (21, 'RPI-D-RC-01', 'Raspberry RCH',  1801, 'http://rpi-d-rc-01.local:8081',  'OFFLINE',  CURRENT_TIMESTAMP - INTERVAL '3 minutes',  CURRENT_TIMESTAMP - INTERVAL '1 day'),
                                                                                                                      (22, 'RPI-D-ST-01', 'Raspberry STR',  1901, 'http://rpi-d-st-01.local:8081',  'OFFLINE',  CURRENT_TIMESTAMP - INTERVAL '11 minutes', CURRENT_TIMESTAMP - INTERVAL '3 days'),
                                                                                                                      (23, 'RPI-D-BU-01', 'Raspberry BUC',  2001, 'http://rpi-d-bu-01.local:8081',  'OFFLINE',  CURRENT_TIMESTAMP - INTERVAL '2 minutes',  CURRENT_TIMESTAMP - INTERVAL '1 day'),
-- Common rooms also get Raspis (no privacy restriction)
                                                                                                                      (24, 'RPI-A-SW-KR', 'Raspberry SW-Konf', 103, 'http://rpi-a-sw-kr.local:8081','OFFLINE',  CURRENT_TIMESTAMP - INTERVAL '5 minutes',  CURRENT_TIMESTAMP - INTERVAL '1 day'),
                                                                                                                      (25, 'RPI-B-MK-KR', 'Raspberry MKT-Konf',603, 'http://rpi-b-mk-kr.local:8081','OFFLINE',  CURRENT_TIMESTAMP - INTERVAL '4 minutes',  CURRENT_TIMESTAMP - INTERVAL '1 day') ON CONFLICT (id) DO NOTHING;
-- =============================================================================
-- SENSOR STATIONS (1 per room - one station per Raspberry per room)
-- device_id format: SEN-<building>-<dept>-<seq>
-- =============================================================================
INSERT INTO sensor_station (id, device_id, name, room_id, raspberry_id, status) VALUES
                                                                                    (1,  'SEN-A-SW-01', 'Sensor SW-1',   101, 1,  'OFFLINE'),
                                                                                    (2,  'SEN-A-SW-02', 'Sensor SW-2',   102, 2,  'OFFLINE'),
                                                                                    (3,  'SEN-A-QS-01', 'Sensor QS',     201, 3,  'OFFLINE'),
                                                                                    (4,  'SEN-A-IT-01', 'Sensor IT',     301, 4,  'OFFLINE'),
                                                                                    (5,  'SEN-A-PM-01', 'Sensor PM',     401, 5,  'OFFLINE'),
                                                                                    (6,  'SEN-A-DS-01', 'Sensor DS',     501, 6,  'OFFLINE'),
                                                                                    (7,  'SEN-B-MK-01', 'Sensor MKT',    601, 7,  'OFFLINE'),
                                                                                    (8,  'SEN-B-VT-01', 'Sensor VTR-1',  701, 8,  'OFFLINE'),
                                                                                    (9,  'SEN-B-VT-02', 'Sensor VTR-2',  702, 9,  'OFFLINE'),
                                                                                    (10, 'SEN-B-HR-01', 'Sensor HR',     801, 10, 'OFFLINE'),
                                                                                    (11, 'SEN-B-FN-01', 'Sensor FIN',    901, 11, 'OFFLINE'),
                                                                                    (12, 'SEN-G-FE-01', 'Sensor FE-1',  1001, 12, 'OFFLINE'),
                                                                                    (13, 'SEN-G-FE-02', 'Sensor FE-2',  1002, 13, 'OFFLINE'),
                                                                                    (14, 'SEN-G-DA-01', 'Sensor DA',    1101, 14, 'OFFLINE'),
                                                                                    (15, 'SEN-G-KI-01', 'Sensor KI',    1201, 15, 'OFFLINE'),
                                                                                    (16, 'SEN-G-EM-01', 'Sensor EMB',   1301, 16, 'OFFLINE'),
                                                                                    (17, 'SEN-G-NT-01', 'Sensor NET',   1401, 17, 'OFFLINE'),
                                                                                    (18, 'SEN-G-SC-01', 'Sensor SEC',   1501, 18, 'OFFLINE'),
                                                                                    (19, 'SEN-D-VW-01', 'Sensor VW',    1601, 19, 'OFFLINE'),
                                                                                    (21, 'SEN-D-RC-01', 'Sensor RCH',   1801, 21, 'OFFLINE'),
                                                                                    (22, 'SEN-D-ST-01', 'Sensor STR',   1901, 22, 'OFFLINE'),
                                                                                    (23, 'SEN-D-BU-01', 'Sensor BUC',   2001, 23, 'OFFLINE'),
                                                                                    (24, 'SEN-A-SW-KR', 'Sensor SW-Konf', 103, 24, 'OFFLINE'),
                                                                                    (25, 'SEN-B-MK-KR', 'Sensor MKT-Konf',603, 25, 'OFFLINE') ON CONFLICT (id) DO NOTHING;
-- =============================================================================
-- THRESHOLD CONFIGURATIONS (all monitored rooms)
-- Upper thresholds required;
-- lower optional but included for realism
-- =============================================================================
INSERT INTO threshold_config (id, room_id, temperature_max, temperature_min, humidity_max, humidity_min, air_quality_min) VALUES
                                                                                                                              (1,  101,  26.0, 18.0, 60.0, 30.0, 400),
                                                                                                                              (2,  102,  26.0, 18.0, 60.0, 30.0, 400),
                                                                                                                              (3,  201,  26.0, 18.0, 65.0, 25.0, 400),
                                                                                                                              (4,  301,  24.0, 16.0, 70.0, 20.0, 300),  -- IT rooms run hotter
                                                                                                                              (5,  401,  26.0, 18.0, 60.0, 30.0, 400),
                                                                                                                              (6,  501,  26.0, 18.0, 60.0, 30.0, 400),
                                                                                                                              (7,  601,  25.0, 18.0, 58.0, 30.0, 380),
                                                                                                                              (8,  701,  26.0, 18.0, 60.0, 30.0, 400),
                                                                                                                              (9,  702,  26.0, 18.0, 60.0, 30.0, 400),
                                                                                                                              (10, 801,  26.0, 19.0, 60.0, 30.0, 400),
                                                                                                                              (11, 901,  25.0, 18.0, 60.0, 30.0, 400),
                                                                                                                              (12,1001,  23.0, 17.0, 55.0, 35.0, 450),  -- Lab: tight control
                                                                                                                              (13,1002,  23.0, 17.0, 55.0, 35.0, 450),
                                                                                                                              (14,1101,  26.0, 18.0, 60.0, 30.0, 400),
                                                                                                                              (15,1201,  24.0, 17.0, 60.0, 28.0, 400),
                                                                                                                              (16,1301,  25.0, 17.0, 65.0, 25.0, 350),
                                                                                                                              (17,1401,  24.0, 16.0, 65.0, 25.0, 350),
                                                                                                                              (18,1501,  25.0, 17.0, 60.0, 30.0, 400),
                                                                                                                              (19,1601,  26.0, 18.0, 60.0, 30.0, 400),
                                                                                                                              (20,1701,  28.0, 15.0, 70.0, 20.0, 300),  -- Facility: wider range
                                                                                                                              (21,1801,  26.0, 18.0, 60.0, 30.0, 400),
                                                                                                                              (22,1901,  26.0, 18.0, 60.0, 30.0, 400),
                                                                                                                              (23,2001,  26.0, 18.0, 60.0, 30.0, 400),
                                                                                                                              (24, 103,  26.0, 16.0, 65.0, 25.0, 350),  -- Conference rooms
                                                                                                                              (25, 603,  26.0, 16.0, 65.0, 25.0, 350) ON CONFLICT (id) DO NOTHING;
-- =============================================================================
-- TIPS (created by building admins, referenced by alerts)
-- =============================================================================
INSERT INTO tip (id, measurement_type, condition_text, message) VALUES
                                                                    (1,  'TEMPERATURE', 'TOO_HIGH', 'Temperatur zu hoch: Fenster öffnen oder Klimaanlage einschalten. Stoßlüften für 5-10 Minuten empfohlen.'),
                                                                    (2,  'TEMPERATURE', 'TOO_LOW',  'Temperatur zu niedrig: Heizung höher drehen oder warme Kleidung anziehen. Zugluft vermeiden.'),
                                                                    (3,  'HUMIDITY',    'TOO_HIGH', 'Luftfeuchtigkeit zu hoch: Für Belüftung sorgen. Fenster öffnen und Räumlichkeit auslüften.'),
                                                                    (4,  'HUMIDITY',    'TOO_LOW',  'Luftfeuchtigkeit zu niedrig: Luftbefeuchter verwenden oder eine Schüssel mit Wasser aufstellen.'),
                                                                    (5,  'AIR_QUALITY', 'TOO_LOW',  'Luftqualität untypisch niedrig: Sensor überprüfen. Kein Handlungsbedarf bei Menschen.'),
                                                                    (6,  'TEMPERATURE', 'TOO_HIGH', 'Serverraum überhitzt: IT-Administration sofort verständigen. Keine Geräte bis zur Kühlung hinzufügen.'),
                                                                    (7,  'HUMIDITY',    'TOO_HIGH', 'Hohe Luftfeuchtigkeit im Labor: Klimaanlage aktivieren, empfindliche Geräte schützen.'),
                                                                    (8, 'TEMPERATURE', 'TOO_HIGH', 'Büro überhitzt: Jalousien schließen und Kühlung aktivieren. Hitzeschutzmaßnahmen beachten.') ON CONFLICT (id) DO NOTHING;
-- =============================================================================
-- ABSENCES (realistic entries over the past 3 years)
-- =============================================================================
INSERT INTO absence (id, user_id, start_date, end_date, type) VALUES
-- Vacation absences
(1,  (SELECT id FROM userx WHERE username='emp_sw101_1'), '2022-07-01 00:00:00', '2022-07-15 23:59:59', 'VACATION'),
(2,  (SELECT id FROM userx WHERE username='emp_sw101_2'), '2022-08-05 00:00:00', '2022-08-19 23:59:59', 'VACATION'),
(3,  (SELECT id FROM userx WHERE username='emp_qs201_1'), '2022-12-24 00:00:00', '2023-01-06 23:59:59', 'VACATION'),
(4,  (SELECT id FROM userx WHERE username='emp_ki1201_1'),'2023-02-10 00:00:00', '2023-02-24 23:59:59', 'VACATION'),
(5,  (SELECT id FROM userx WHERE username='emp_fe1001_1'),'2023-06-15 00:00:00', '2023-06-30 23:59:59', 'VACATION'),
(6,  (SELECT id FROM userx WHERE username='emp_sw102_1'), '2023-07-10 00:00:00', '2023-07-24 23:59:59', 'VACATION'),
(7,  (SELECT id FROM userx WHERE username='emp_pm401_1'), '2023-08-01 00:00:00', '2023-08-21 23:59:59', 'VACATION'),
(8,  (SELECT id FROM userx WHERE username='emp_vtr701_1'),'2023-12-22 00:00:00', '2024-01-05 23:59:59', 'VACATION'),
(9,  (SELECT id FROM userx WHERE username='emp_da1101_1'),'2024-03-25 00:00:00', '2024-04-05 23:59:59', 'VACATION'),
(10, (SELECT id FROM userx WHERE username='emp_fin901_1'),'2024-07-15 00:00:00', '2024-07-29 23:59:59', 'VACATION'),
(11, (SELECT id FROM userx WHERE username='emp_sw101_3'), '2024-08-12 00:00:00', '2024-08-26 23:59:59', 'VACATION'),
(12, (SELECT id FROM userx WHERE username='emp_it301_1'), '2024-12-23 00:00:00', '2025-01-03 23:59:59', 'VACATION'),
(13, (SELECT id FROM userx WHERE username='emp_sec1501_1'),'2025-02-03 00:00:00','2025-02-17 23:59:59', 'VACATION'),
(14, (SELECT id FROM userx WHERE username='emp_mkt601_1'),'2025-07-01 00:00:00', '2025-07-14 23:59:59', 'VACATION'),
-- Sick leave
(15, (SELECT id FROM userx WHERE username='emp_sw101_4'), '2022-11-07 08:00:00', '2022-11-11 17:00:00', 'SICK_LEAVE'),
(16, (SELECT id FROM userx WHERE username='emp_qs201_3'), '2023-01-16 08:00:00', '2023-01-20 17:00:00', 'SICK_LEAVE'),
(17, (SELECT id FROM userx WHERE username='emp_fe1002_2'),'2023-04-03 08:00:00', '2023-04-07 17:00:00', 'SICK_LEAVE'),
(18, (SELECT id FROM userx WHERE username='emp_vw1601_1'),'2023-10-09 08:00:00', '2023-10-13 17:00:00', 'SICK_LEAVE'),
(19, (SELECT id FROM userx WHERE username='emp_ki1201_3'),'2024-02-19 08:00:00', '2024-02-23 17:00:00', 'SICK_LEAVE'),
(20, (SELECT id FROM userx WHERE username='emp_net1401_2'),'2024-09-02 08:00:00','2024-09-06 17:00:00', 'SICK_LEAVE'),
(21, (SELECT id FROM userx WHERE username='emp_sw101_2'), '2025-01-13 08:00:00', '2025-01-17 17:00:00', 'SICK_LEAVE'),
(22, (SELECT id FROM userx WHERE username='emp_rch1801_1'),'2025-03-24 08:00:00','2025-03-28 17:00:00', 'SICK_LEAVE'),
-- Parental leave (longer)
(23, (SELECT id FROM userx WHERE username='emp_hr801_2'), '2022-09-01 00:00:00', '2023-03-01 23:59:59', 'PARENTAL_LEAVE'),
(24, (SELECT id FROM userx WHERE username='emp_fe1001_3'),'2023-09-01 00:00:00', '2024-03-01 23:59:59', 'PARENTAL_LEAVE'),
(25, (SELECT id FROM userx WHERE username='emp_da1101_4'),'2024-06-01 00:00:00', '2024-12-01 23:59:59', 'PARENTAL_LEAVE') ON CONFLICT (id) DO NOTHING;
-- =============================================================================
-- CLIMATE DATA POINTS
-- 3 years, 4x daily per room for key office rooms
-- We use generate_series for efficient bulk inserts (PostgreSQL)
-- Rooms covered: 101,102,201,301,401,501,601,701,801,901,1001,1101,1201,1301,1501,1601,1901,2001
-- Common rooms: 103, 603
-- =============================================================================
INSERT INTO climate_data_point (room_id, measured_at, temperature, humidity, air_quality, privacy_mode)
SELECT
    101,
    ts,
    ROUND((
              21.5 + 4.0 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0 - 0.2))
                  + 1.5 * SIN(2 * PI() * EXTRACT(HOUR FROM ts) / 24.0)
                  + (RANDOM() - 0.5) * 1.2
              )::numeric, 2),
    ROUND((
              45.0 + 10.0 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0 + 0.3))
                  + (RANDOM() - 0.5) * 5.0
              )::numeric, 2),
    580 + CAST(RANDOM() * 350 AS INT),
    FALSE
FROM (
         SELECT n, TIMESTAMP '2022-05-01 06:00:00' + (n * INTERVAL '6 hours') AS ts
         FROM generate_series(0, 4470) AS seq(n)
     ) seq
WHERE NOT EXISTS (
    SELECT 1 FROM climate_data_point existing
    WHERE existing.room_id = 101 AND existing.measured_at = ts
);
INSERT INTO climate_data_point (room_id, measured_at, temperature, humidity, air_quality, privacy_mode)
SELECT
    102,
    ts,
    ROUND((
              20.8 + 3.8 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0 - 0.2))
                  + (RANDOM() - 0.5) * 1.5
              )::numeric, 2),
    ROUND((
              47.0 + 8.0 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0))
                  + (RANDOM() - 0.5) * 4.0
              )::numeric, 2),
    550 + CAST(RANDOM() * 400 AS INT),
    FALSE
FROM (
         SELECT n, TIMESTAMP '2022-05-01 06:00:00' + (n * INTERVAL '6 hours') AS ts
         FROM generate_series(0, 4470) AS seq(n)
     ) seq
WHERE NOT EXISTS (
    SELECT 1 FROM climate_data_point existing
    WHERE existing.room_id = 102 AND existing.measured_at = ts
);
INSERT INTO climate_data_point (room_id, measured_at, temperature, humidity, air_quality, privacy_mode)
SELECT
    103,
    ts,
    ROUND((
              19.5 + 5.5 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0 - 0.2))
                  + 2.0 * SIN(2 * PI() * EXTRACT(HOUR FROM ts) / 24.0)
                  + (RANDOM() - 0.5) * 2.0
              )::numeric, 2),
    ROUND((
              50.0 + 12.0 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0))
                  + (RANDOM() - 0.5) * 8.0
              )::numeric, 2),
    500 + CAST(RANDOM() * 550 AS INT),
    FALSE
FROM (
         SELECT n, TIMESTAMP '2022-05-01 06:00:00' + (n * INTERVAL '4 hours') AS ts
         FROM generate_series(0, 6705) AS seq(n)
     ) seq
WHERE NOT EXISTS (
    SELECT 1 FROM climate_data_point existing
    WHERE existing.room_id = 103 AND existing.measured_at = ts
);
INSERT INTO climate_data_point (room_id, measured_at, temperature, humidity, air_quality, privacy_mode)
SELECT
    201,
    ts,
    ROUND((
              21.0 + 4.2 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0 - 0.2))
                  + (RANDOM() - 0.5) * 1.3
              )::numeric, 2),
    ROUND((
              44.0 + 9.0 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0))
                  + (RANDOM() - 0.5) * 5.0
              )::numeric, 2),
    560 + CAST(RANDOM() * 380 AS INT),
    FALSE
FROM (
         SELECT n, TIMESTAMP '2022-05-01 06:00:00' + (n * INTERVAL '6 hours') AS ts
         FROM generate_series(0, 4470) AS seq(n)
     ) seq
WHERE NOT EXISTS (
    SELECT 1 FROM climate_data_point existing
    WHERE existing.room_id = 201 AND existing.measured_at = ts
);
INSERT INTO climate_data_point (room_id, measured_at, temperature, humidity, air_quality, privacy_mode)
SELECT
    301,
    ts,
    ROUND((
              22.5 + 3.0 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0 - 0.1))
                  + (RANDOM() - 0.5) * 2.5
              )::numeric, 2),
    ROUND((
              38.0 + 6.0 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0))
                  + (RANDOM() - 0.5) * 4.0
              )::numeric, 2),
    400 + CAST(RANDOM() * 450 AS INT),
    FALSE
FROM (
         SELECT n, TIMESTAMP '2022-05-01 06:00:00' + (n * INTERVAL '6 hours') AS ts
         FROM generate_series(0, 4470) AS seq(n)
     ) seq
WHERE NOT ts BETWEEN TIMESTAMP '2024-08-15 00:00:00' AND TIMESTAMP '2024-09-01 00:00:00'
  AND NOT EXISTS (
    SELECT 1 FROM climate_data_point existing
    WHERE existing.room_id = 301 AND existing.measured_at = ts
);
INSERT INTO climate_data_point (room_id, measured_at, temperature, humidity, air_quality, privacy_mode)
SELECT
    401,
    ts,
    ROUND((
              21.2 + 4.0 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0 - 0.2))
                  + (RANDOM() - 0.5) * 1.2
              )::numeric, 2),
    ROUND((
              46.0 + 9.5 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0))
                  + (RANDOM() - 0.5) * 4.5
              )::numeric, 2),
    570 + CAST(RANDOM() * 360 AS INT),
    FALSE
FROM (
         SELECT n, TIMESTAMP '2022-05-01 06:00:00' + (n * INTERVAL '6 hours') AS ts
         FROM generate_series(0, 4470) AS seq(n)
     ) seq
WHERE NOT EXISTS (
    SELECT 1 FROM climate_data_point existing
    WHERE existing.room_id = 401 AND existing.measured_at = ts
);
INSERT INTO climate_data_point (room_id, measured_at, temperature, humidity, air_quality, privacy_mode)
SELECT
    501,
    ts,
    ROUND((
              20.9 + 3.9 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0 - 0.2))
                  + (RANDOM() - 0.5) * 1.1
              )::numeric, 2),
    ROUND((
              45.5 + 8.5 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0))
                  + (RANDOM() - 0.5) * 4.0
              )::numeric, 2),
    545 + CAST(RANDOM() * 370 AS INT),
    FALSE
FROM (
         SELECT n, TIMESTAMP '2022-05-01 06:00:00' + (n * INTERVAL '6 hours') AS ts
         FROM generate_series(0, 4470) AS seq(n)
     ) seq
WHERE NOT EXISTS (
    SELECT 1 FROM climate_data_point existing
    WHERE existing.room_id = 501 AND existing.measured_at = ts
);
INSERT INTO climate_data_point (room_id, measured_at, temperature, humidity, air_quality, privacy_mode)
SELECT
    601,
    ts,
    ROUND((
              21.5 + 4.5 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0 - 0.2))
                  + (RANDOM() - 0.5) * 1.4
              )::numeric, 2),
    ROUND((
              46.5 + 10.0 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0))
                  + (RANDOM() - 0.5) * 5.0
              )::numeric, 2),
    560 + CAST(RANDOM() * 370 AS INT),
    (EXTRACT(MONTH FROM ts) IN (7, 8) AND RANDOM() < 0.5)
FROM (
         SELECT n, TIMESTAMP '2022-05-01 06:00:00' + (n * INTERVAL '6 hours') AS ts
         FROM generate_series(0, 4470) AS seq(n)
     ) seq
WHERE NOT EXISTS (
    SELECT 1 FROM climate_data_point existing
    WHERE existing.room_id = 601 AND existing.measured_at = ts
);
INSERT INTO climate_data_point (room_id, measured_at, temperature, humidity, air_quality, privacy_mode)
SELECT
    603,
    ts,
    ROUND((
              20.0 + 5.0 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0 - 0.15))
                  + 2.5 * SIN(2 * PI() * EXTRACT(HOUR FROM ts) / 24.0)
                  + (RANDOM() - 0.5) * 2.0
              )::numeric, 2),
    ROUND((
              48.0 + 11.0 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0))
                  + (RANDOM() - 0.5) * 7.0
              )::numeric, 2),
    500 + CAST(RANDOM() * 560 AS INT),
    FALSE
FROM (
         SELECT n, TIMESTAMP '2022-05-01 06:00:00' + (n * INTERVAL '4 hours') AS ts
         FROM generate_series(0, 6705) AS seq(n)
     ) seq
WHERE NOT EXISTS (
    SELECT 1 FROM climate_data_point existing
    WHERE existing.room_id = 603 AND existing.measured_at = ts
);
INSERT INTO climate_data_point (room_id, measured_at, temperature, humidity, air_quality, privacy_mode)
SELECT
    701,
    ts,
    ROUND((
              21.8 + 4.1 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0 - 0.2))
                  + (RANDOM() - 0.5) * 1.5
              )::numeric, 2),
    ROUND((
              44.5 + 9.2 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0))
                  + (RANDOM() - 0.5) * 4.5
              )::numeric, 2),
    575 + CAST(RANDOM() * 355 AS INT),
    FALSE
FROM (
         SELECT n, TIMESTAMP '2022-05-01 06:00:00' + (n * INTERVAL '6 hours') AS ts
         FROM generate_series(0, 4470) AS seq(n)
     ) seq
WHERE NOT EXISTS (
    SELECT 1 FROM climate_data_point existing
    WHERE existing.room_id = 701 AND existing.measured_at = ts
);
INSERT INTO climate_data_point (room_id, measured_at, temperature, humidity, air_quality, privacy_mode)
SELECT
    801,
    ts,
    ROUND((
              21.4 + 3.9 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0 - 0.2))
                  + (RANDOM() - 0.5) * 1.3
              )::numeric, 2),
    ROUND((
              45.0 + 8.8 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0))
                  + (RANDOM() - 0.5) * 4.2
              )::numeric, 2),
    555 + CAST(RANDOM() * 360 AS INT),
    FALSE
FROM (
         SELECT n, TIMESTAMP '2022-05-01 06:00:00' + (n * INTERVAL '6 hours') AS ts
         FROM generate_series(0, 4470) AS seq(n)
     ) seq
WHERE NOT EXISTS (
    SELECT 1 FROM climate_data_point existing
    WHERE existing.room_id = 801 AND existing.measured_at = ts
);
INSERT INTO climate_data_point (room_id, measured_at, temperature, humidity, air_quality, privacy_mode)
SELECT
    901,
    ts,
    ROUND((
              21.3 + 3.7 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0 - 0.2))
                  + (RANDOM() - 0.5) * 1.2
              )::numeric, 2),
    ROUND((
              45.0 + 9.0 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0))
                  + (RANDOM() - 0.5) * 4.0
              )::numeric, 2),
    565 + CAST(RANDOM() * 365 AS INT),
    FALSE
FROM (
         SELECT n, TIMESTAMP '2022-05-01 06:00:00' + (n * INTERVAL '6 hours') AS ts
         FROM generate_series(0, 4470) AS seq(n)
     ) seq
WHERE NOT EXISTS (
    SELECT 1 FROM climate_data_point existing
    WHERE existing.room_id = 901 AND existing.measured_at = ts
);
INSERT INTO climate_data_point (room_id, measured_at, temperature, humidity, air_quality, privacy_mode)
SELECT
    1001,
    ts,
    ROUND((
              20.5 + 2.0 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0 - 0.2))
                  + (RANDOM() - 0.5) * 0.8
              )::numeric, 2),
    ROUND((
              42.0 + 7.0 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0))
                  + (RANDOM() - 0.5) * 3.5
              )::numeric, 2),
    480 + CAST(RANDOM() * 350 AS INT),
    FALSE
FROM (
         SELECT n, TIMESTAMP '2022-05-01 06:00:00' + (n * INTERVAL '6 hours') AS ts
         FROM generate_series(0, 4470) AS seq(n)
     ) seq
WHERE NOT EXISTS (
    SELECT 1 FROM climate_data_point existing
    WHERE existing.room_id = 1001 AND existing.measured_at = ts
);
INSERT INTO climate_data_point (room_id, measured_at, temperature, humidity, air_quality, privacy_mode)
SELECT
    1101,
    ts,
    ROUND((
              21.6 + 4.0 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0 - 0.2))
                  + (RANDOM() - 0.5) * 1.3
              )::numeric, 2),
    ROUND((
              46.0 + 9.5 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0))
                  + (RANDOM() - 0.5) * 4.5
              )::numeric, 2),
    570 + CAST(RANDOM() * 360 AS INT),
    FALSE
FROM (
         SELECT n, TIMESTAMP '2022-05-01 06:00:00' + (n * INTERVAL '6 hours') AS ts
         FROM generate_series(0, 4470) AS seq(n)
     ) seq
WHERE NOT EXISTS (
    SELECT 1 FROM climate_data_point existing
    WHERE existing.room_id = 1101 AND existing.measured_at = ts
);
INSERT INTO climate_data_point (room_id, measured_at, temperature, humidity, air_quality, privacy_mode)
SELECT
    1201,
    ts,
    ROUND((
              22.0 + 2.5 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0 - 0.1))
                  + (RANDOM() - 0.5) * 1.5
              )::numeric, 2),
    ROUND((
              43.0 + 8.0 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0))
                  + (RANDOM() - 0.5) * 4.0
              )::numeric, 2),
    550 + CAST(RANDOM() * 420 AS INT),
    FALSE
FROM (
         SELECT n, TIMESTAMP '2022-05-01 06:00:00' + (n * INTERVAL '6 hours') AS ts
         FROM generate_series(0, 4470) AS seq(n)
     ) seq
WHERE NOT EXISTS (
    SELECT 1 FROM climate_data_point existing
    WHERE existing.room_id = 1201 AND existing.measured_at = ts
);
INSERT INTO climate_data_point (room_id, measured_at, temperature, humidity, air_quality, privacy_mode)
SELECT
    1301,
    ts,
    ROUND((
              22.2 + 3.2 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0 - 0.1))
                  + (RANDOM() - 0.5) * 1.8
              )::numeric, 2),
    ROUND((
              44.0 + 8.7 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0))
                  + (RANDOM() - 0.5) * 4.5
              )::numeric, 2),
    540 + CAST(RANDOM() * 430 AS INT),
    FALSE
FROM (
         SELECT n, TIMESTAMP '2022-05-01 06:00:00' + (n * INTERVAL '6 hours') AS ts
         FROM generate_series(0, 4470) AS seq(n)
     ) seq
WHERE NOT EXISTS (
    SELECT 1 FROM climate_data_point existing
    WHERE existing.room_id = 1301 AND existing.measured_at = ts
);
INSERT INTO climate_data_point (room_id, measured_at, temperature, humidity, air_quality, privacy_mode)
SELECT
    1501,
    ts,
    ROUND((
              21.4 + 3.6 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0 - 0.2))
                  + (RANDOM() - 0.5) * 1.3
              )::numeric, 2),
    ROUND((
              44.0 + 8.5 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0))
                  + (RANDOM() - 0.5) * 4.5
              )::numeric, 2),
    558 + CAST(RANDOM() * 375 AS INT),
    FALSE
FROM (
         SELECT n, TIMESTAMP '2022-05-01 06:00:00' + (n * INTERVAL '6 hours') AS ts
         FROM generate_series(0, 4470) AS seq(n)
     ) seq
WHERE NOT EXISTS (
    SELECT 1 FROM climate_data_point existing
    WHERE existing.room_id = 1501 AND existing.measured_at = ts
);
INSERT INTO climate_data_point (room_id, measured_at, temperature, humidity, air_quality, privacy_mode)
SELECT
    1601,
    ts,
    ROUND((
              21.1 + 4.0 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0 - 0.2))
                  + (RANDOM() - 0.5) * 1.2
              )::numeric, 2),
    ROUND((
              45.5 + 9.0 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0))
                  + (RANDOM() - 0.5) * 4.0
              )::numeric, 2),
    560 + CAST(RANDOM() * 370 AS INT),
    FALSE
FROM (
         SELECT n, TIMESTAMP '2022-05-01 06:00:00' + (n * INTERVAL '6 hours') AS ts
         FROM generate_series(0, 4470) AS seq(n)
     ) seq
WHERE NOT EXISTS (
    SELECT 1 FROM climate_data_point existing
    WHERE existing.room_id = 1601 AND existing.measured_at = ts
);
INSERT INTO climate_data_point (room_id, measured_at, temperature, humidity, air_quality, privacy_mode)
SELECT
    1901,
    ts,
    ROUND((
              21.0 + 4.3 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0 - 0.2))
                  + (RANDOM() - 0.5) * 1.4
              )::numeric, 2),
    ROUND((
              46.0 + 9.0 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0))
                  + (RANDOM() - 0.5) * 4.2
              )::numeric, 2),
    565 + CAST(RANDOM() * 365 AS INT),
    FALSE
FROM (
         SELECT n, TIMESTAMP '2022-05-01 06:00:00' + (n * INTERVAL '6 hours') AS ts
         FROM generate_series(0, 4470) AS seq(n)
     ) seq
WHERE NOT EXISTS (
    SELECT 1 FROM climate_data_point existing
    WHERE existing.room_id = 1901 AND existing.measured_at = ts
);
INSERT INTO climate_data_point (room_id, measured_at, temperature, humidity, air_quality, privacy_mode)
SELECT
    2001,
    ts,
    ROUND((
              21.2 + 3.8 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0 - 0.2))
                  + (RANDOM() - 0.5) * 1.2
              )::numeric, 2),
    ROUND((
              45.0 + 8.8 * SIN(2 * PI() * (EXTRACT(DOY FROM ts) / 365.0))
                  + (RANDOM() - 0.5) * 4.2
              )::numeric, 2),
    560 + CAST(RANDOM() * 370 AS INT),
    FALSE
FROM (
         SELECT n, TIMESTAMP '2022-05-01 06:00:00' + (n * INTERVAL '6 hours') AS ts
         FROM generate_series(0, 4470) AS seq(n)
     ) seq
WHERE NOT EXISTS (
    SELECT 1 FROM climate_data_point existing
    WHERE existing.room_id = 2001 AND existing.measured_at = ts
);
-- =============================================================================
-- ALERTS (threshold violations, spread over 3 years)
-- Based on tip IDs;
-- end_time NULL = still active
-- =============================================================================
INSERT INTO alert (id, room_id, measurement_type, threshold, actual_value, severity, start_time, end_time, tip_id) VALUES
-- Temperature too high events (summer)
(1,  101, 'TEMPERATURE', 26.0, 27.8, 'WARNING', '2022-07-15 13:00:00', '2022-07-15 15:30:00', 1),
(2,  101, 'TEMPERATURE', 26.0, 28.3, 'CRITICAL','2023-07-20 12:00:00', '2023-07-20 14:00:00', 10),
(3,  102, 'TEMPERATURE', 26.0, 27.1, 'WARNING', '2022-08-03 11:30:00', '2022-08-03 13:00:00', 1),
(4,  201, 'TEMPERATURE', 26.0, 27.5, 'WARNING', '2023-06-28 14:00:00', '2023-06-28 16:00:00', 1),
(5,  301, 'TEMPERATURE', 24.0, 26.9, 'CRITICAL','2022-09-05 15:00:00', '2022-09-05 16:30:00', 7),
(6,  301, 'TEMPERATURE', 24.0, 27.4, 'CRITICAL','2024-07-10 14:00:00', '2024-07-10 17:00:00', 7),
(7,  601, 'TEMPERATURE', 25.0, 26.8, 'WARNING', '2023-08-14 13:00:00', '2023-08-14 15:00:00', 1),
(8,  1001,'TEMPERATURE', 23.0, 24.1, 'WARNING', '2024-06-20 13:00:00', '2024-06-20 14:30:00', 1),
(9,  1201,'TEMPERATURE', 24.0, 25.6, 'WARNING', '2024-08-01 12:30:00', '2024-08-01 14:00:00', 1),
-- Air quality alerts (CO2, meeting rooms and dense offices)
(10, 103, 'AIR_QUALITY', 1000.0, 1124.0, 'WARNING', '2022-10-12 10:30:00', '2022-10-12 11:15:00', 9),
(11, 103, 'AIR_QUALITY', 1000.0, 1350.0, 'CRITICAL','2023-03-08 11:00:00', '2023-03-08 11:45:00', 5),
(12, 101, 'AIR_QUALITY', 1000.0, 1050.0, 'WARNING', '2022-11-22 15:00:00', '2022-11-22 15:45:00', 5),
(13, 401, 'AIR_QUALITY', 1000.0, 1080.0, 'WARNING', '2023-11-14 16:00:00', '2023-11-14 16:40:00', 5),
(14, 603, 'AIR_QUALITY', 1000.0, 1280.0, 'CRITICAL','2024-02-27 10:00:00', '2024-02-27 10:50:00', 9),
(15, 1101,'AIR_QUALITY', 1000.0, 1090.0, 'WARNING', '2024-04-09 15:30:00', '2024-04-09 16:10:00', 5),
-- Humidity too high
(16, 301, 'HUMIDITY',    70.0, 74.2, 'WARNING', '2022-12-01 08:00:00', '2022-12-01 10:00:00', 3),
(17, 1301,'HUMIDITY',    65.0, 69.8, 'WARNING', '2023-04-18 09:00:00', '2023-04-18 10:30:00', 8),
(18, 1001,'HUMIDITY',    55.0, 58.3, 'WARNING', '2023-10-05 08:30:00', '2023-10-05 09:45:00', 8),
-- Humidity too low (winter dry air)
(19, 101, 'HUMIDITY',    30.0, 26.1, 'WARNING', '2023-01-09 09:00:00', '2023-01-09 12:00:00', 4),
(20, 501, 'HUMIDITY',    30.0, 27.4, 'WARNING', '2024-02-05 09:30:00', '2024-02-05 11:30:00', 4) ON CONFLICT (id) DO NOTHING;
-- =============================================================================
-- FINAL: Repair self-referencing CREATE_USER_ID for admin
-- =============================================================================
UPDATE USERX SET CREATE_USER_ID = (SELECT ID FROM USERX WHERE USERNAME='admin')
WHERE CREATE_USER_ID IS NULL OR CREATE_USER_ID = ID;
ALTER TABLE IF EXISTS userx ALTER COLUMN create_user_id SET NOT NULL;
SELECT setval(pg_get_serial_sequence('building', 'id'), COALESCE(MAX(id), 1)) FROM building;
SELECT setval(pg_get_serial_sequence('department', 'id'), COALESCE(MAX(id), 1)) FROM department;
SELECT setval(pg_get_serial_sequence('room', 'id'), COALESCE(MAX(id), 1)) FROM room;
SELECT setval(pg_get_serial_sequence('tip', 'id'), COALESCE(MAX(id), 1)) FROM tip;
SELECT setval(pg_get_serial_sequence('raspberry', 'id'), COALESCE(MAX(id), 1)) FROM raspberry;
SELECT setval(pg_get_serial_sequence('sensor_station', 'id'), COALESCE(MAX(id), 1)) FROM sensor_station;
SELECT setval(pg_get_serial_sequence('threshold_config', 'id'), COALESCE(MAX(id), 1)) FROM threshold_config;
SELECT setval(pg_get_serial_sequence('absence', 'id'), COALESCE(MAX(id), 1)) FROM absence;
SELECT setval(pg_get_serial_sequence('alert', 'id'), COALESCE(MAX(id), 1)) FROM alert;
SELECT setval(pg_get_serial_sequence('userx', 'id'), COALESCE(MAX(id), 1)) FROM userx;
CREATE UNIQUE INDEX IF NOT EXISTS uq_alert_one_open_per_room_type
    ON alert (room_id, measurement_type)
    WHERE end_time IS NULL;
