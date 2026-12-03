-- V12: Refresh existing Bundi menswear photography URL cleanly
UPDATE product_images pi
JOIN products p ON pi.product_id = p.id
SET pi.image_url = '/images/couture/mens-kurta-bundi.jpg'
WHERE p.name = 'Varanasi Katan Brocade Nehru Bundi & Silk Kurta';
