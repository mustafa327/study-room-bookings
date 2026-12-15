INSERT INTO rooms (id, name, location, capacity)
SELECT 1, 'Room A', 'Ground floor', 4
WHERE NOT EXISTS (SELECT 1 FROM rooms WHERE id = 1);

INSERT INTO rooms (id, name, location, capacity)
SELECT 2, 'Room B', 'First floor', 6
WHERE NOT EXISTS (SELECT 1 FROM rooms WHERE id = 2);

INSERT INTO rooms (id, name, location, capacity)
SELECT 3, 'Room C', 'First floor', 10
WHERE NOT EXISTS (SELECT 1 FROM rooms WHERE id = 3);
