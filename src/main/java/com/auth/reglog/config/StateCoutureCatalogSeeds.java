package com.auth.reglog.config;

import java.math.BigDecimal;
import java.util.List;

/**
 * Curated 18-state traditional couture catalog seeds (5 Women's + 5 Men's per state = 180 creations),
 * matching the Weaves of India Heritage Atlas on the storefront.
 */
public final class StateCoutureCatalogSeeds {

    private StateCoutureCatalogSeeds() {
    }

    public record StateProductSeed(
            String originState,
            String name,
            String description,
            BigDecimal price,
            int stock,
            String categoryName,
            String audience,
            String occasion,
            String imageUrl
    ) {}

    public static List<StateProductSeed> allSeeds() {
        return List.of(
                // 1. RAJASTHAN (5 Women + 5 Men)
                s("Rajasthan", "Rajputi Bridal Gotapatti Poshaak", "Peacock & Keri Gota Appliqué on Pure Satin-Silk & Organza Odhni.", "68500.00", 6, "Bridal Couture", "WOMEN", "Bridal", "/images/heritage/rj-poshaak-bridal.jpg"),
                s("Rajasthan", "Jaipuri Shikari Bandhani Ghagra Choli", "Ek-Dali & Shikari Tie-Dye Dots on Gajji Silk & Georgette Dupatta.", "44900.00", 9, "Festive Lehengas", "WOMEN", "Festive & Diwali", "/images/heritage/rj-bandhani-ghagra.jpg"),
                s("Rajasthan", "Kota Doria Zari Check Heritage Saree", "Khat Square Checks & Gold Pallu on Handwoven Silk-Cotton Kota Doria.", "18500.00", 14, "Heritage Sarees", "WOMEN", "Puja & Temple", "/images/heritage/rj-kota-doria-saree.jpg"),
                s("Rajasthan", "Panchrangi Leheriya Festive Saree", "Five-Colour Diagonal Wave Resist on Pure Chinon & Chiffon.", "22900.00", 12, "Contemporary Drapes", "WOMEN", "Festive & Diwali", "/images/heritage/rj-panchrangi-leheriya.jpg"),
                s("Rajasthan", "Sanganeri Dabu Block-Print Anarkali", "Natural Indigo & Madder Floral Buti on Handspun Mulmul & Chanderi.", "16400.00", 16, "Kurta & Sets", "WOMEN", "Puja & Temple", "/images/heritage/rj-sanganeri-anarkali.jpg"),
                s("Rajasthan", "Jodhpuri Velvet Zardozi Bandhgala", "Dabka & Marodi Collar Embroidery on Silk Velvet & Jodhpuri Breeches.", "62000.00", 5, "Men's Royal Sherwanis", "MEN", "Bridal", "/images/heritage/rj-jodhpuri-bandhgala.jpg"),
                s("Rajasthan", "Mewar Royal Crimson Groom Sherwani", "Regal Paisley & Brass Crest Buttons on Handwoven Raw Tussar Silk.", "74500.00", 4, "Men's Royal Sherwanis", "MEN", "Bridal", "/images/heritage/rj-mewar-sherwani.jpg"),
                s("Rajasthan", "Udaipur Peacock Jacquard Bandhgala", "Woven Mayur Medallions on Mulberry Silk Jacquard.", "54000.00", 7, "Men's Royal Sherwanis", "MEN", "Wedding Guest", "/images/heritage/rj-udaipur-bandhgala.jpg"),
                s("Rajasthan", "Jaipur Saffron Angrakha & Dhoti Set", "Asymmetric Tie-Fastened Pleats on Silk-Linen Blend with Gota Trim.", "26900.00", 11, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/heritage/rj-jaipur-angrakha.jpg"),
                s("Rajasthan", "Marwar Hand-Embroidered Kurta & Safa", "Resham Threadwork & Leheriya Turban on Chanderi Silk & Cotton Dhoti.", "29500.00", 10, "Kurta & Sets", "MEN", "Wedding Guest", "/images/heritage/rj-marwar-kurta-safa.jpg"),

                // 2. UTTAR PRADESH (5 Women + 5 Men)
                s("Uttar Pradesh", "Varanasi Kadwa Katan Silk Bridal Saree", "Jangla Floral & Gold Zari Border on Pure 2-Ply Katan Mulberry Silk.", "58900.00", 7, "Heritage Sarees", "WOMEN", "Bridal", "/images/heritage/up-varanasi-katan-saree.jpg"),
                s("Uttar Pradesh", "Banarasi Kora Organza Plum Saree", "Meenakari Rangkat & Silver Zari on Handwoven Silk Organza.", "36500.00", 10, "Heritage Sarees", "WOMEN", "Festive & Diwali", "/images/heritage/up-banarasi-plum-organza.jpg"),
                s("Uttar Pradesh", "Awadhi Noor Chikankari Floor Anarkali", "Bakhiya Shadow & Mukaish Dots on Sheer Silk Georgette.", "32900.00", 12, "Bridal Couture", "WOMEN", "Festive & Diwali", "/images/heritage/up-awadhi-chikankari-anarkali.jpg"),
                s("Uttar Pradesh", "Tanchoi Jamdani Brocade Lehenga Set", "Self-Woven Satin Paisley Jaal on Pure Banarasi Tanchoi Silk.", "64000.00", 5, "Bridal Couture", "WOMEN", "Bridal", "/images/heritage/up-tanchoi-lehenga.jpg"),
                s("Uttar Pradesh", "Lucknowi Gharara with Zardozi Kurti", "Phanda & Keel Kangan Embroidery on Pure Crepe & Tissue Dupatta.", "28500.00", 11, "Kurta & Sets", "WOMEN", "Festive & Diwali", "/images/heritage/up-lucknowi-gharara.jpg"),
                s("Uttar Pradesh", "Kashi Gold Tissue Bridal Sherwani", "All-Over Brocade & Pearl Buttons on Handwoven Banarasi Tissue Silk.", "69000.00", 5, "Men's Royal Sherwanis", "MEN", "Bridal", "/images/heritage/up-kashi-gold-sherwani.jpg"),
                s("Uttar Pradesh", "Lucknowi Silver-Zari Chikankari Kurta", "Hand-Worked Tepchi & Badla Dots on Fine Mulmul & Silk Churidar.", "18900.00", 15, "Kurta & Sets", "MEN", "Puja & Temple", "/images/heritage/up-lucknowi-silver-kurta.jpg"),
                s("Uttar Pradesh", "Awadhi Emerald Velvet Kurta & Bundi", "Nawabi Resham & Antique Gold Trim on Silk Velvet & Raw Silk.", "34500.00", 9, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/heritage/up-awadhi-emerald-bundi.jpg"),
                s("Uttar Pradesh", "Banarasi Jamdani Groom Doshaala Set", "Shikargah & Floral Zari Stole on Katan Silk & Organza Veil.", "24500.00", 12, "Artisan Dupattas & Stoles", "MEN", "Bridal", "/images/heritage/up-banarasi-doshaala.jpg"),
                s("Uttar Pradesh", "Nawab Safa & Tanchoi Achkan Ensemble", "Woven Kimkhab Florals on Pure Tanchoi Silk.", "52000.00", 6, "Men's Royal Sherwanis", "MEN", "Wedding Guest", "/images/heritage/up-nawab-tanchoi-achkan.jpg"),

                // 3. GUJARAT (5 Women + 5 Men)
                s("Gujarat", "Patan Navratna Double-Ikat Patola Saree", "9-Jewel Geometric Double Ikat on Pure Mulberry Patola Silk.", "89000.00", 4, "Heritage Sarees", "WOMEN", "Bridal", "/images/heritage/gj-patola-saree.jpg"),
                s("Gujarat", "Bridal Ivory & Sindoor Gajji Panetar Saree", "Bandhani Pallu & Gold Lagdi Border on Pure Gajji Silk.", "46500.00", 8, "Bridal Couture", "WOMEN", "Bridal", "/images/heritage/gj-panetar-saree.jpg"),
                s("Gujarat", "Gharchola Red-Gold Grid Bridal Odhni", "12-Square Zari Checks & Bandhani on Pure Silk-Cotton Mashru.", "38000.00", 9, "Artisan Dupattas & Stoles", "WOMEN", "Bridal", "/images/heritage/gj-gharchola-odhni.jpg"),
                s("Gujarat", "Kutchi Aabhla Mirror Chaniya Choli", "Ahir Floral & Hand-Cut Shisha on Handspun Mashru & Cotton.", "29500.00", 12, "Festive Lehengas", "WOMEN", "Festive & Diwali", "/images/heritage/gj-kutchi-chaniya.jpg"),
                s("Gujarat", "Tangaliya Dotted Woollen Festive Drape", "Raised Dana Bead-Dot Weave on Kala Cotton & Silk.", "19800.00", 14, "Contemporary Drapes", "WOMEN", "Festive & Diwali", "/images/heritage/gj-tangaliya-drape.jpg"),
                s("Gujarat", "Kutchi Rabari Embroidered Kediyu & Chorno", "Flared Pleats & Mirror-Work Yoke on Handloom Kala Cotton.", "17500.00", 15, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/heritage/gj-kutchi-kediyu.jpg"),
                s("Gujarat", "Patola-Bordered Silk Bandhgala", "Double-Ikat Lapel & Pocket Accent on Raw Silk & Patola Trim.", "48000.00", 7, "Men's Royal Sherwanis", "MEN", "Wedding Guest", "/images/heritage/gj-patola-bandhgala.jpg"),
                s("Gujarat", "Jamnagari Bandhani Silk Kurta & Dhoti", "Micro-Dot Bandhej & Zari Edge on Gajji Silk & Mulmul.", "22400.00", 13, "Kurta & Sets", "MEN", "Puja & Temple", "/images/heritage/gj-jamnagari-kurta.jpg"),
                s("Gujarat", "Bhujodi Dhabla Woven Woollen Shawl Set", "Extra-Weft Geometric Triangles on Handspun Desi Wool & Silk.", "15900.00", 16, "Artisan Dupattas & Stoles", "MEN", "Festive & Diwali", "/images/heritage/gj-bhujodi-dhabla.jpg"),
                s("Gujarat", "Saurashtra Mashru Striped Nehru Bundi", "Satin-Finish Silk-Cotton Stripes in Pure Mashru Weave.", "21000.00", 0, "Kurta & Sets", "MEN", "Festive & Diwali", null),

                // 4. MAHARASHTRA (5 Women + 5 Men)
                s("Maharashtra", "Yeola Royal Purple Bangadi-Mor Paithani", "Peacock-in-Bangle Gold Pallu on Pure Mulberry Silk & Real Zari.", "64500.00", 0, "Heritage Sarees", "WOMEN", "Bridal", null),
                s("Maharashtra", "Kashta 9-Yard Nauvari Paithani Saree", "Akruti Narali Coconut Border on Handloom Yeola Silk.", "52000.00", 0, "Heritage Sarees", "WOMEN", "Bridal", null),
                s("Maharashtra", "Peshwai Crimson Brocade Bridal Shalu", "Asavali Floral Creeper & Zari on Heavy Katan-Paithani Silk.", "48900.00", 0, "Bridal Couture", "WOMEN", "Bridal", null),
                s("Maharashtra", "Groom Silk Dhoti, Kurta & Paithani Uparne", "Muniya Parrot Zari Border Stole on Pure Mulberry & Raw Silk.", "28500.00", 0, "Kurta & Sets", "MEN", "Bridal", null),
                s("Maharashtra", "Peshwai Angarkha with Puneri Pagadi", "Side-Tied Heritage Tunic & Gold Turban on Brocade Silk & Satin.", "42000.00", 0, "Men's Royal Sherwanis", "MEN", "Bridal", null),

                // 5. TAMIL NADU (5 Women + 5 Men)
                s("Tamil Nadu", "Kanchipuram Rose-Gold Korvai Silk Saree", "Temple Spire & Yali Zari Pallu on 3-Ply Pure Mulberry Silk.", "54000.00", 0, "Heritage Sarees", "WOMEN", "Bridal", null),
                s("Tamil Nadu", "Kanjeevaram Gold Bridal Lehenga Ensemble", "Grand Rudraksham & Lotus Brocade on Pure Kanchipuram Zari Silk.", "68000.00", 0, "Bridal Couture", "WOMEN", "Bridal", null),
                s("Tamil Nadu", "Madisar 9-Yard Iyer Heritage Silk Saree", "Muthu Seer Pearl Checks on Lightweight Kanchipuram Silk.", "39500.00", 0, "Heritage Sarees", "WOMEN", "Puja & Temple", null),
                s("Tamil Nadu", "Kanchipuram Zari Silk Veshti & Angavastram", "Mayilkan Peacock-Eye Gold Border on Pure 3-Ply Mulberry Silk.", "18500.00", 0, "Kurta & Sets", "MEN", "Bridal", null),
                s("Tamil Nadu", "Temple-Border Silk Shirt & Panchakacham", "Double-Zari Kara Edge on Pure Kanchipuram Silk.", "22900.00", 0, "Kurta & Sets", "MEN", "Bridal", null),

                // 6. KERALA (5 Women + 5 Men)
                s("Kerala", "Balaramapuram Pure Gold Kasavu Set Mundu", "Hand-Loomed Real Zari Kara Border on Unbleached 100s Combed Cotton.", "14500.00", 8, "Heritage Sarees", "WOMEN", "Puja & Temple", "/images/heritage/kl-balaramapuram-kasavu.jpg"),
                s("Kerala", "Kuthampully Burnished Gold Tissue Saree", "Full Zari Tissue & Temple Edge on Silk-Cotton Gold Tissue.", "24900.00", 6, "Heritage Sarees", "WOMEN", "Bridal", "/images/heritage/kl-kuthampully-tissue.jpg"),
                s("Kerala", "Guruvayur Mural-Painted Kasavu Saree", "Hand-Painted Krishna & Lotus Pallu on Handloom Cotton-Silk.", "18900.00", 0, "Contemporary Drapes", "WOMEN", "Festive & Diwali", null),
                s("Kerala", "Balaramapuram Double-Kara Kasavu Mundu", "Broad Twin Gold Zari Border on Unbleached Handloom Cotton.", "8900.00", 10, "Kurta & Sets", "MEN", "Puja & Temple", "/images/heritage/kl-double-kara-mundu.jpg"),
                s("Kerala", "Ivory Kasavu Melmundu Shoulder Cloth Set", "Matching Zari Border Stole & Mundu on Silk-Cotton Blend.", "12400.00", 0, "Kurta & Sets", "MEN", "Bridal", null),

                // 7. KARNATAKA (5 Women + 5 Men)
                s("Karnataka", "Wadiyar Heritage Mysore Crepe Silk Saree", "Minimalist Pure Gold Zari & Mango Butti on Pure Mysore Mulberry Crepe.", "34900.00", 6, "Heritage Sarees", "WOMEN", "Festive & Diwali", "/images/heritage/ka-mysore-crepe-saree.jpg"),
                s("Karnataka", "Ilkal Tope-Teni Crimson Silk-Cotton Saree", "Interlocked Red-White Temple Pallu on Cotton Body & Pure Silk Pallu.", "14500.00", 9, "Heritage Sarees", "WOMEN", "Puja & Temple", "/images/heritage/ka-ilkal-tope-teni.jpg"),
                s("Karnataka", "Dharwad Kasuti Hand-Embroidered Saree", "Gopura, Chariot & Lotus Counted Stitch on Ilkal Silk-Cotton.", "19800.00", 0, "Heritage Sarees", "WOMEN", "Festive & Diwali", null),
                s("Karnataka", "Mysore Silk Panche, Kurta & Zari Peta", "Gilded Wadiyar Turban & Gold Border on Pure Mysore Mulberry Silk.", "29500.00", 7, "Men's Royal Sherwanis", "MEN", "Bridal", "/images/heritage/ka-mysore-peta-panche.jpg"),
                s("Karnataka", "Kodava Kuppia Coat & Crimson Sash Set", "Wrap Coat, Chele Waistband & Peeche Kathi in Heavy Wool-Silk.", "44000.00", 0, "Men's Royal Sherwanis", "MEN", "Bridal", null),

                // 8. TELANGANA (5 Women + 5 Men)
                s("Telangana", "Gadwal Navy Kuttu-Joined Silk Saree", "Interlocked Gold Zari Temple Border on Featherweight Cotton-Silk & Silk Pallu.", "32900.00", 0, "Heritage Sarees", "WOMEN", "Bridal", null),
                s("Telangana", "Pochampally Double-Ikat Geometric Saree", "Feathered Diamond & Chevron Resist on Pure Mulberry Ikat Silk.", "24500.00", 0, "Heritage Sarees", "WOMEN", "Festive & Diwali", null),
                s("Telangana", "Telia Rumal Crimson-Black Heritage Saree", "Oil-Treated Traditional Grid Motifs on Handspun Chirala Cotton.", "18500.00", 0, "Heritage Sarees", "WOMEN", "Festive & Diwali", null),
                s("Telangana", "Nizam Emerald Silk Bridal Achkan", "Hyderabadi Zardozi & Pearl Collar on Pure Mulberry Silk & Velvet.", "64000.00", 0, "Men's Royal Sherwanis", "MEN", "Bridal", null),
                s("Telangana", "Deccan Ivory Pashmina & Bandhgala Set", "Subtle Tonal Embroidery & Stole in Pashmina Blend & Raw Silk.", "49500.00", 0, "Men's Royal Sherwanis", "MEN", "Wedding Guest", null),

                // 9. WEST BENGAL (5 Women + 5 Men)
                s("West Bengal", "Bishnupur Swarnachari Gold-Woven Saree", "Mahabharata & Ramayana Pallu Panels on Pure Bishnupur Mulberry Silk.", "42500.00", 0, "Heritage Sarees", "WOMEN", "Bridal", null),
                s("West Bengal", "Dhakai-Style Panna Hajar Jamdani Saree", "Floating Lotus & Diamond Muslin Buti on 120-Count Handspun Muslin.", "34900.00", 0, "Heritage Sarees", "WOMEN", "Festive & Diwali", null),
                s("West Bengal", "Murshidabad Lal-Paar Garad Silk Saree", "Undyed Ivory Body & Sindoor Border on Pure Undyed Garad Silk.", "22900.00", 0, "Heritage Sarees", "WOMEN", "Puja & Temple", null),
                s("West Bengal", "Murshidabad Garad Silk Panjabi & Dhoti", "Crimson Temple-Edged Silk Dhoti in Pure Undyed Garad Silk.", "19500.00", 0, "Kurta & Sets", "MEN", "Bridal", null),
                s("West Bengal", "Tussar Silk Panjabi with Kantha Placket", "Hand-Stitched Nakshi Geometric Collar on Wild Bishnupur Tussar.", "15800.00", 0, "Kurta & Sets", "MEN", "Festive & Diwali", null),

                // 10. ODISHA (5 Women + 5 Men)
                s("Odisha", "Sambalpuri Pasapalli Chessboard Silk Saree", "Black-Ivory Dice Check & Conch Border on Pure Mulberry Bandha Silk.", "28900.00", 0, "Heritage Sarees", "WOMEN", "Festive & Diwali", null),
                s("Odisha", "Ganjam Bomkai Crimson Temple Silk Saree", "Kumbha Spire & Rudraksha Extra-Weft on Pure Tussar-Mulberry Silk.", "32500.00", 0, "Heritage Sarees", "WOMEN", "Bridal", null),
                s("Odisha", "Nuapatna Khandua Geet-Govinda Saree", "Sacred Calligraphy & Floral Ikat on Pure Khandua Silk.", "26400.00", 0, "Heritage Sarees", "WOMEN", "Puja & Temple", null),
                s("Odisha", "Sambalpuri Pasapalli Ikat Kurta & Dhoti", "Chessboard Placket & Temple Hem on Pure Sambalpuri Cotton-Silk.", "14900.00", 0, "Kurta & Sets", "MEN", "Puja & Temple", null),
                s("Odisha", "Gopalpur Natural Tussar Bandhgala", "Raw Slub Weave & Brass Buttons on Handspun Gopalpur Tussar.", "26500.00", 0, "Men's Royal Sherwanis", "MEN", "Wedding Guest", null),

                // 11. BIHAR (5 Women + 5 Men)
                s("Bihar", "Mithila Hand-Painted Madhubani Tussar Saree", "Kohbar Lotus, Fish & Peacock Art on Pure Bhagalpuri Kosa Tussar.", "26500.00", 0, "Heritage Sarees", "WOMEN", "Festive & Diwali", null),
                s("Bihar", "Nalanda Bawanbuti 52-Motif Cotton Saree", "Extra-Weft Buddhist & Lotus Butis on Handwoven Tussar-Cotton.", "16900.00", 0, "Heritage Sarees", "WOMEN", "Puja & Temple", null),
                s("Bihar", "Muzaffarpur Sujani Kantha-Stitched Saree", "Fine Running-Stitch Narrative Borders on Matka & Tussar Silk.", "22400.00", 0, "Heritage Sarees", "WOMEN", "Festive & Diwali", null),
                s("Bihar", "Bhagalpuri Raw Tussar Nehru Bundi & Kurta", "Natural Golden-Beige Slub Texture in Handspun Tussar & Linen.", "16500.00", 0, "Kurta & Sets", "MEN", "Puja & Temple", null),
                s("Bihar", "Madhubani Bordered Tussar Ceremonial Stole", "Hand-Painted Mithila Sun & Fish on Pure Bhagalpuri Tussar.", "9500.00", 0, "Artisan Dupattas & Stoles", "MEN", "Festive & Diwali", null),

                // 12. ASSAM (5 Women + 5 Men)
                s("Assam", "Sualkuchi Golden Muga Silk Mekhela Chador", "Kinkhwab Lion & Kaziranga Flora on 100% Wild Golden Muga Silk.", "58000.00", 0, "Heritage Sarees", "WOMEN", "Bridal", null),
                s("Assam", "Ivory Pat Silk Bridal Mekhela Chador", "Guna Gold Thread & Crimson Phulam on Pure Assamese Mulberry Pat Silk.", "42500.00", 0, "Bridal Couture", "WOMEN", "Bridal", null),
                s("Assam", "Nuni-Eri Peace Silk Winter Mekhela", "Miri Diamond Extra-Weft Border on Handspun Ahimsa Eri Silk.", "24900.00", 0, "Heritage Sarees", "WOMEN", "Festive & Diwali", null),
                s("Assam", "Golden Muga Silk Kurta, Suriya & Gamosa", "Woven Red Phulam Gamosa & Gold Kurta in 100% Golden Muga Silk.", "34500.00", 0, "Kurta & Sets", "MEN", "Bridal", null),
                s("Assam", "Ahimsa Eri Peace Silk Bandhgala", "Natural Cream Texture & Horn Buttons in Handspun Eri Silk.", "28900.00", 0, "Men's Royal Sherwanis", "MEN", "Wedding Guest", null),

                // 13. MANIPUR (5 Women + 5 Men)
                s("Manipur", "Moirang Phee Temple-Bordered Silk Phanek", "Yarong Step-Triangle Handwoven Edge on Pure Mulberry & Cotton.", "22500.00", 0, "Contemporary Drapes", "WOMEN", "Festive & Diwali", null),
                s("Manipur", "Wangkhei Phee Translucent Muslin Innaphi", "Sheer White & Gold-Floral Extra-Weft on Fine Handspun Cotton.", "18900.00", 0, "Artisan Dupattas & Stoles", "WOMEN", "Puja & Temple", null),
                s("Manipur", "Meitei Bridal Potloi & Rasleela Ensemble", "Mirror-Studded Cylindrical Skirt & Veil in Silk Velvet & Zari Tissue.", "65000.00", 0, "Bridal Couture", "WOMEN", "Bridal", null),
                s("Manipur", "Pheijom Silk Dhoti, Kurta & Kokyet Turban", "Crisp Ivory Fold & Gold Border in Handloom Mulberry Silk.", "26500.00", 0, "Kurta & Sets", "MEN", "Bridal", null),
                s("Manipur", "Shaphee Lanphee Royal Ceremonial Shawl", "Mythological Pakhangba & Spearhead Motifs in Heavy Cotton-Silk.", "24900.00", 0, "Artisan Dupattas & Stoles", "MEN", "Festive & Diwali", null),

                // 14. NAGALAND (5 Women + 5 Men)
                s("Nagaland", "Angami Crimson-Stripe Mechala Wrap Set", "Bold Horizontal Bands & Diamond Edge in Backstrap-Loomed Cotton.", "16900.00", 0, "Contemporary Drapes", "WOMEN", "Festive & Diwali", null),
                s("Nagaland", "Chakhesang GI Heritage Woven Shawl", "Tribal Spearhead & Floral Borders in Heavy Handspun Cotton-Wool.", "19500.00", 0, "Artisan Dupattas & Stoles", "WOMEN", "Festive & Diwali", null),
                s("Nagaland", "Ao Naga Obsidian & Ivory Wrap Skirt", "Traditional Moatsü Geometric Stripes on Handwoven Cotton.", "14800.00", 0, "Contemporary Drapes", "WOMEN", "Festive & Diwali", null),
                s("Nagaland", "Ao Tsungkotepsu Warrior Shawl & Waistcoat", "Central Ivory Band & Symbolic Motifs in Heavy Handwoven Cotton.", "21500.00", 0, "Artisan Dupattas & Stoles", "MEN", "Festive & Diwali", null),
                s("Nagaland", "Angami Lohe Crimson-Edged Wrap & Vest", "Tri-Colour Banded Backstrap Weave in Handspun Cotton & Wool.", "18900.00", 0, "Kurta & Sets", "MEN", "Festive & Diwali", null),

                // 15. PUNJAB (5 Women + 5 Men)
                s("Punjab", "Amritsari Bagh Phulkari Bridal Odhni & Suit", "Dense Geometric Pat-Silk Darning on Pure Raw Silk & Khaddar Dupatta.", "34500.00", 0, "Kurta & Sets", "WOMEN", "Bridal", null),
                s("Punjab", "Patiala Shahi Pleated Salwar & Brocade Kurti", "Tilla Gold Hem & Full-Flare Pleats in Pure Crepe-Silk.", "26900.00", 0, "Kurta & Sets", "WOMEN", "Festive & Diwali", null),
                s("Punjab", "Chope Crimson Double-Sided Bridal Veil", "Symmetric Holbein-Stitch Triangles on Handspun Red Khaddar.", "22500.00", 0, "Artisan Dupattas & Stoles", "WOMEN", "Bridal", null),
                s("Punjab", "Patiala Shahi Achkan & Pleated Pagri Set", "Royal Tilla Collar & Kalgi Turban in Brocade Raw Silk.", "58000.00", 0, "Men's Royal Sherwanis", "MEN", "Bridal", null),
                s("Punjab", "Phulkari-Embroidered Nehru Jacket & Kurta", "Geometric Bagh Silk-Floss Placket on Handloom Silk & Cotton.", "22400.00", 0, "Kurta & Sets", "MEN", "Festive & Diwali", null),

                // 16. JAMMU & KASHMIR (5 Women + 5 Men)
                s("Jammu & Kashmir", "Kanihama Kani Jamawar Bridal Pashmina Shawl", "Wooden-Bobbin Woven Paisley Tapestry in 100% Handspun Changthangi Pashmina.", "84000.00", 0, "Artisan Dupattas & Stoles", "WOMEN", "Bridal", null),
                s("Jammu & Kashmir", "Midnight Sozni Needle-Embroidered Stole", "Micro-Stitch Chinar & Iris Borders in Pure Fine Pashmina.", "28900.00", 0, "Artisan Dupattas & Stoles", "WOMEN", "Wedding Guest", null),
                s("Jammu & Kashmir", "Tilla-Worked Royal Maroon Velvet Pheran", "Metallic Gold Couching on Neck & Cuffs of Pure Silk Velvet.", "36500.00", 0, "Kurta & Sets", "WOMEN", "Bridal", null),
                s("Jammu & Kashmir", "Kani Jamawar Groom Doshala & Sherwani", "All-Over Woven Floral Jamawar on Pure Pashmina & Raw Silk.", "72000.00", 0, "Men's Royal Sherwanis", "MEN", "Bridal", null),
                s("Jammu & Kashmir", "Sozni-Bordered Merino Wool Bandhgala", "Tonal Chinar Collar Embroidery in Fine Cashmere-Merino Blend.", "44500.00", 0, "Men's Royal Sherwanis", "MEN", "Wedding Guest", null),

                // 17. HIMACHAL PRADESH (5 Women + 5 Men)
                s("Himachal Pradesh", "Kulluvi Pattu Woollen Drape & Dhatu Scarf", "Vibrant Geometric Border Bands in Pure Himalayan Merino Wool.", "22900.00", 0, "Artisan Dupattas & Stoles", "WOMEN", "Festive & Diwali", null),
                s("Himachal Pradesh", "Kinnauri Handwoven Ceremonial Shawl", "Intricate 5-Colour Religious Symbols in Handspun Sheep & Yak Wool.", "28500.00", 0, "Artisan Dupattas & Stoles", "WOMEN", "Bridal", null),
                s("Himachal Pradesh", "Chamba Rumal Miniature-Embroidered Dupatta", "Double-Sided Dorukha Rasleela Stitch on Unbleached Muslin & Silk Floss.", "24500.00", 0, "Artisan Dupattas & Stoles", "WOMEN", "Puja & Temple", null),
                s("Himachal Pradesh", "Himachali Bushehri Topi & Tweed Achkan", "Velvet Geometric Cap & Tailored Coat in Handwoven Himalayan Tweed.", "32500.00", 0, "Men's Royal Sherwanis", "MEN", "Bridal", null),
                s("Himachal Pradesh", "Kullu Patterned Stole & Woollen Kurta", "Traditional Diamond-Border Muffler in Merino-Angora Blend.", "14900.00", 0, "Kurta & Sets", "MEN", "Festive & Diwali", null),

                // 18. MADHYA PRADESH (5 Women + 5 Men)
                s("Madhya Pradesh", "Chanderi Tissue Blush Resham Anarkali", "Ashrafi Gold Coin & Floral Zari on Pure Chanderi Silk Tissue.", "24999.00", 0, "Kurta & Sets", "WOMEN", "Festive & Diwali", null),
                s("Madhya Pradesh", "Maheshwari Narmada-Wave Reversible Saree", "Leher & Fort-Wall Bugdi Zari Border on Mercerized Maheshwari Silk-Cotton.", "14500.00", 0, "Heritage Sarees", "WOMEN", "Puja & Temple", null),
                s("Madhya Pradesh", "Katan-by-Katan Chanderi Bridal Saree", "Dandidar Stripes & Meenakari Buti on Pure Silk-by-Silk Chanderi.", "38900.00", 0, "Heritage Sarees", "WOMEN", "Bridal", null),
                s("Madhya Pradesh", "Chanderi Ashrafi-Buti Zari Kurta & Churidar", "Woven Gold Coin Butis & Zari Collar on Pure Chanderi Silk-Cotton.", "16500.00", 0, "Kurta & Sets", "MEN", "Puja & Temple", null),
                s("Madhya Pradesh", "Maheshwari Reversible-Border Nehru Bundi", "Bugdi Fort-Wall Zari Trim in Maheshwari Mulberry-Cotton.", "14200.00", 0, "Kurta & Sets", "MEN", "Festive & Diwali", null)
        );
    }

    private static StateProductSeed s(
            String originState,
            String name,
            String description,
            String price,
            int stock,
            String categoryName,
            String audience,
            String occasion,
            String imageUrl
    ) {
        return new StateProductSeed(
                originState,
                name,
                description,
                new BigDecimal(price),
                stock,
                categoryName,
                audience,
                occasion,
                imageUrl
        );
    }
}
