-- Sample data, inserted only when the members table is empty.

INSERT INTO admins (id, name, email, contact) VALUES
    ('A001', 'Front Desk Admin', 'admin@gym.local', '0917-000-0001'),
    ('A002', 'Operations Admin', 'ops@gym.local',   '0917-000-0002');

INSERT INTO trainers (id, name, email, contact) VALUES
    ('T001', 'Maria Santos', 'maria@gym.local', '0917-111-1111'),
    ('T002', 'Carlo Reyes',  'carlo@gym.local', '0917-222-2222');

INSERT INTO trainer_slots (trainer_id, slot) VALUES
    ('T001', 'Mon 6:00 AM'), ('T001', 'Wed 6:00 AM'), ('T001', 'Fri 6:00 AM'),
    ('T002', 'Tue 5:00 PM'), ('T002', 'Thu 5:00 PM'), ('T002', 'Sat 9:00 AM');

INSERT INTO members (id, name, email, contact, plan_type, start_date, end_date, status) VALUES
    ('M001', 'Juan Dela Cruz', 'juan@mail.com', '0918-123-4567', 'Quarterly',
        CURRENT_DATE - 20, (CURRENT_DATE - 20 + INTERVAL '3 months')::date, 'ACTIVE'),
    ('M002', 'Ana Lim', 'ana@mail.com', '0919-765-4321', 'Monthly',
        (CURRENT_DATE - INTERVAL '2 months')::date, (CURRENT_DATE - INTERVAL '1 month')::date, 'EXPIRED');

INSERT INTO attendance (id, member_id, checked_in_at) VALUES
    ('ATT001', 'M001', CURRENT_DATE - 3 + TIME '07:15'),
    ('ATT002', 'M001', CURRENT_DATE - 1 + TIME '18:40'),
    ('ATT003', 'M002', CURRENT_DATE - 40 + TIME '06:05');
