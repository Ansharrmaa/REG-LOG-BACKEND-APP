-- V13: Ensure every existing Menswear couture item has its own dedicated photography asset
UPDATE product_images pi
JOIN products p ON pi.product_id = p.id
SET pi.image_url = '/images/couture/mens-nizam-emerald-achkan.jpg'
WHERE p.name = 'Nizam Emerald Silk Achkan Sherwani Set';

UPDATE product_images pi
JOIN products p ON pi.product_id = p.id
SET pi.image_url = '/images/couture/mens-temple-kurta-dhoti.jpg'
WHERE p.name = 'Surya Pure Mulberry Silk Temple Kurta Dhoti Set';

UPDATE product_images pi
JOIN products p ON pi.product_id = p.id
SET pi.image_url = '/images/couture/mens-awadh-emerald-kurta.jpg'
WHERE p.name = 'Awadh Emerald Silk Kurta & Zari Nehru Bundi';

UPDATE product_images pi
JOIN products p ON pi.product_id = p.id
SET pi.image_url = '/images/couture/mens-shehenshah-obsidian-sherwani.jpg'
WHERE p.name = 'Shehenshah Black-Obsidian Velvet Zardozi Bridal Sherwani';

UPDATE product_images pi
JOIN products p ON pi.product_id = p.id
SET pi.image_url = '/images/couture/mens-kashi-gold-tissue-sherwani.jpg'
WHERE p.name = 'Kashi Antique Gold Tissue Handwoven Sherwani & Pashmina Set';

UPDATE product_images pi
JOIN products p ON pi.product_id = p.id
SET pi.image_url = '/images/couture/mens-nawab-safa-bandhgala.jpg'
WHERE p.name = 'Nawab Heritage Velvet Bandhgala & Silk Safa Ensemble';

UPDATE product_images pi
JOIN products p ON pi.product_id = p.id
SET pi.image_url = '/images/couture/mens-marwar-embroidered-set.jpg'
WHERE p.name = 'Royal Marwar Hand-Embroidered Silk Angrakha & Bundi Set';
