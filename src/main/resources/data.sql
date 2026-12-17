INSERT INTO skills (name, category)
SELECT 'Java', 'Language' WHERE NOT EXISTS (SELECT 1 FROM skills WHERE name = 'Java');
INSERT INTO skills (name, category)
SELECT 'Spring Boot', 'Framework' WHERE NOT EXISTS (SELECT 1 FROM skills WHERE name = 'Spring Boot');
INSERT INTO skills (name, category)
SELECT 'PostgreSQL', 'Database' WHERE NOT EXISTS (SELECT 1 FROM skills WHERE name = 'PostgreSQL');
INSERT INTO skills (name, category)
SELECT 'React', 'Frontend' WHERE NOT EXISTS (SELECT 1 FROM skills WHERE name = 'React');
INSERT INTO skills (name, category)
SELECT 'Docker', 'DevOps' WHERE NOT EXISTS (SELECT 1 FROM skills WHERE name = 'Docker');
