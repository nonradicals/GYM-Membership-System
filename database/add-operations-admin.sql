-- Optional upgrade for demo databases seeded before the second admin was added.
INSERT INTO admins (id, name, email, contact)
VALUES ('A002', 'Operations Admin', 'ops@gym.local', '0917-000-0002')
ON CONFLICT (id) DO NOTHING;
