-- V11: Expand Siya Vastra to Women + Men + Unisex luxury categories with Occasion tags
ALTER TABLE products
    ADD COLUMN audience VARCHAR(20) NOT NULL DEFAULT 'WOMEN',
    ADD COLUMN occasion VARCHAR(60) NULL;

CREATE INDEX idx_products_audience ON products (audience);
CREATE INDEX idx_products_occasion ON products (occasion);

-- Tag existing catalog records accurately into Occasion Stores & Audience segments
UPDATE products
SET audience = 'WOMEN', occasion = 'Bridal'
WHERE LOWER(name) LIKE '%bridal%' OR LOWER(name) LIKE '%lehenga%' OR LOWER(name) LIKE '%kanjeevaram%' OR LOWER(name) LIKE '%kanchipuram%';

UPDATE products
SET audience = 'WOMEN', occasion = 'Festive & Diwali'
WHERE occasion IS NULL AND (LOWER(name) LIKE '%patola%' OR LOWER(name) LIKE '%paithani%' OR LOWER(name) LIKE '%banarasi%' OR LOWER(name) LIKE '%drape%');

UPDATE products
SET audience = 'WOMEN', occasion = 'Puja & Temple'
WHERE occasion IS NULL AND (LOWER(name) LIKE '%muga%' OR LOWER(name) LIKE '%gadwal%' OR LOWER(name) LIKE '%chanderi%');

UPDATE products
SET audience = 'WOMEN', occasion = 'Wedding Guest'
WHERE occasion IS NULL;
