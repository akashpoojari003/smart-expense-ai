INSERT INTO categories (name, icon, is_default)
SELECT 'Food', '🍔', true
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Food');

INSERT INTO categories (name, icon, is_default)
SELECT 'Transport', '🚗', true
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Transport');

INSERT INTO categories (name, icon, is_default)
SELECT 'Shopping', '🛍️', true
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Shopping');

INSERT INTO categories (name, icon, is_default)
SELECT 'Bills & Utilities', '🧾', true
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Bills & Utilities');

INSERT INTO categories (name, icon, is_default)
SELECT 'Entertainment', '🎬', true
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Entertainment');

INSERT INTO categories (name, icon, is_default)
SELECT 'Health', '💊', true
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Health');

INSERT INTO categories (name, icon, is_default)
SELECT 'Rent', '🏠', true
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Rent');

INSERT INTO categories (name, icon, is_default)
SELECT 'Other', '📦', true
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Other');
