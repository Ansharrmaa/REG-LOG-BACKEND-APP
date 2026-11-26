-- Seed categories
INSERT INTO categories (name) VALUES
  ('Heritage Sarees'),
  ('Bridal Couture'),
  ('Kurta & Sets'),
  ('Contemporary Drapes'),
  ('Artisan Dupattas & Stoles'),
  ('Festive Lehengas');

-- Seed products
INSERT INTO products (name, description, price, stock, category_id) VALUES
  ('Varanasi Pure Katan Silk Saree in Crimson & Antique Zari',
   'Handwoven on traditional pit looms by master artisans of Varanasi. Features intricate antique zari work with a rich crimson base.',
   18499.00, 12, 1),

  ('Kanjeevaram Temple Border Silk Saree in Royal Purple',
   'Authentic Kanjeevaram silk with traditional temple border motifs. Pure mulberry silk with real gold zari.',
   22999.00, 8, 1),

  ('Gulbahar Hand-Embroidered Raw Silk Bridal Lehenga Set',
   'Exquisite bridal lehenga set featuring hand-sewn zardozi and marodi work on premium raw silk. Includes lehenga, choli, and dupatta.',
   44999.00, 5, 2),

  ('Rose Garden Velvet Bridal Lehenga with Sequin Trail',
   'Luxurious velvet bridal ensemble with delicate sequin trail embroidery and scalloped hemline.',
   38999.00, 7, 2),

  ('Chanderi Tissue Anarkali Suit with Resham Threadwork',
   'Elegant Chanderi tissue anarkali with resham threadwork, perfect for festive celebrations and soirées.',
   9499.00, 25, 3),

  ('Lucknowi Chikankari Cotton Kurta Set in Ivory',
   'Hand-embroidered Lucknowi chikankari on fine cotton. Set includes kurta, palazzo pants, and matching dupatta.',
   6999.00, 30, 3),

  ('Champagne Georgette Drape Saree with Pearl Scalloped Border',
   'Modern drape saree in champagne georgette with hand-stitched pearl scalloped border. Pre-stitched for effortless styling.',
   14899.00, 15, 4),

  ('Sage Green Satin Crepe Pre-Draped Concept Saree',
   'Contemporary pre-draped saree in sage green satin crepe with structured pleats and minimalist brooch.',
   11499.00, 18, 4),

  ('Pashmina Kashmiri Embroidered Stole in Midnight Blue',
   'Genuine pashmina stole with traditional Kashmiri sozni embroidery. Lightweight yet warm, perfect for all seasons.',
   8999.00, 20, 5),

  ('Bandhani Silk Dupatta in Sunset Orange',
   'Traditional bandhani tie-dye dupatta crafted on pure silk with over 1,500 hand-tied dots.',
   4999.00, 35, 5),

  ('Emerald Tissue Lehenga with Mirror Work for Sangeet',
   'Festive tissue lehenga in emerald green with traditional mirror work and gota patti borders.',
   28999.00, 10, 6),

  ('Blush Pink Organza Lehenga with 3D Floral Appliqué',
   'Dreamy organza lehenga in blush pink with hand-crafted 3D floral appliqué and crystal detailing.',
   32999.00, 6, 6);

-- Seed product images
INSERT INTO product_images (product_id, image_url) VALUES
  (1, 'https://images.unsplash.com/photo-1610030469983-98e550d6193c?auto=format&fit=crop&w=800&q=80'),
  (2, 'https://images.unsplash.com/photo-1583391733956-3750e0ff4e8b?auto=format&fit=crop&w=800&q=80'),
  (3, 'https://images.unsplash.com/photo-1583391733956-3750e0ff4e8b?auto=format&fit=crop&w=800&q=80'),
  (4, 'https://images.unsplash.com/photo-1617627143750-d86bc21e42bb?auto=format&fit=crop&w=800&q=80'),
  (5, 'https://images.unsplash.com/photo-1617627143750-d86bc21e42bb?auto=format&fit=crop&w=800&q=80'),
  (6, 'https://images.unsplash.com/photo-1609357605129-26f69add5d6e?auto=format&fit=crop&w=800&q=80'),
  (7, 'https://images.unsplash.com/photo-1609357605129-26f69add5d6e?auto=format&fit=crop&w=800&q=80'),
  (8, 'https://images.unsplash.com/photo-1610030469983-98e550d6193c?auto=format&fit=crop&w=800&q=80'),
  (9, 'https://images.unsplash.com/photo-1583391733956-3750e0ff4e8b?auto=format&fit=crop&w=800&q=80'),
  (10, 'https://images.unsplash.com/photo-1617627143750-d86bc21e42bb?auto=format&fit=crop&w=800&q=80'),
  (11, 'https://images.unsplash.com/photo-1609357605129-26f69add5d6e?auto=format&fit=crop&w=800&q=80'),
  (12, 'https://images.unsplash.com/photo-1610030469983-98e550d6193c?auto=format&fit=crop&w=800&q=80');
