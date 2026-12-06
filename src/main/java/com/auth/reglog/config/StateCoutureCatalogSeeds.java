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
                s("Rajasthan", "Rajputi Bridal Gotapatti Poshaak", "Peacock & Keri Gota Appliqué on Pure Satin-Silk & Organza Odhni.", "68500.00", 6, "Bridal Couture", "WOMEN", "Bridal", "/images/couture/womens-jodhpuri-pastel-lehenga.jpg"),
                s("Rajasthan", "Jaipuri Shikari Bandhani Ghagra Choli", "Ek-Dali & Shikari Tie-Dye Dots on Gajji Silk & Georgette Dupatta.", "44900.00", 9, "Festive Lehengas", "WOMEN", "Festive & Diwali", "/images/couture/womens-angrakha-peplum-dhoti.jpg"),
                s("Rajasthan", "Kota Doria Zari Check Heritage Saree", "Khat Square Checks & Gold Pallu on Handwoven Silk-Cotton Kota Doria.", "18500.00", 14, "Heritage Sarees", "WOMEN", "Puja & Temple", "/images/couture/womens-champagne-pearl-drape.jpg"),
                s("Rajasthan", "Panchrangi Leheriya Festive Saree", "Five-Colour Diagonal Wave Resist on Pure Chinon & Chiffon.", "22900.00", 12, "Contemporary Drapes", "WOMEN", "Festive & Diwali", "/images/couture/womens-metallic-blush-drape.jpg"),
                s("Rajasthan", "Sanganeri Dabu Block-Print Anarkali", "Natural Indigo & Madder Floral Buti on Handspun Mulmul & Chanderi.", "16400.00", 16, "Kurta & Sets", "WOMEN", "Puja & Temple", "/images/couture/womens-ivory-gota-kurta.jpg"),
                s("Rajasthan", "Jodhpuri Velvet Zardozi Bandhgala", "Dabka & Marodi Collar Embroidery on Silk Velvet & Jodhpuri Breeches.", "62000.00", 5, "Men's Royal Sherwanis", "MEN", "Bridal", "/images/couture/mens-bandhgala-velvet.jpg"),
                s("Rajasthan", "Mewar Royal Crimson Groom Sherwani", "Regal Paisley & Brass Crest Buttons on Handwoven Raw Tussar Silk.", "74500.00", 4, "Men's Royal Sherwanis", "MEN", "Bridal", "/images/couture/mens-mewar-crimson-sherwani.jpg"),
                s("Rajasthan", "Udaipur Peacock Jacquard Bandhgala", "Woven Mayur Medallions on Mulberry Silk Jacquard.", "54000.00", 7, "Men's Royal Sherwanis", "MEN", "Wedding Guest", "/images/couture/mens-udaipur-peacock-bandhgala.jpg"),
                s("Rajasthan", "Jaipur Saffron Angrakha & Dhoti Set", "Asymmetric Tie-Fastened Pleats on Silk-Linen Blend with Gota Trim.", "26900.00", 11, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-jaipur-saffron-bundi.jpg"),
                s("Rajasthan", "Marwar Hand-Embroidered Kurta & Safa", "Resham Threadwork & Leheriya Turban on Chanderi Silk & Cotton Dhoti.", "29500.00", 10, "Kurta & Sets", "MEN", "Wedding Guest", "/images/couture/mens-marwar-embroidered-set.jpg"),

                // 2. UTTAR PRADESH (5 Women + 5 Men)
                s("Uttar Pradesh", "Varanasi Kadwa Katan Silk Bridal Saree", "Jangla Floral & Gold Zari Border on Pure 2-Ply Katan Mulberry Silk.", "58900.00", 7, "Heritage Sarees", "WOMEN", "Bridal", "/images/sarees/banarasi-emerald.jpg"),
                s("Uttar Pradesh", "Banarasi Kora Organza Plum Saree", "Meenakari Rangkat & Silver Zari on Handwoven Silk Organza.", "36500.00", 10, "Heritage Sarees", "WOMEN", "Festive & Diwali", "/images/sarees/banarasi-plum-organza.jpg"),
                s("Uttar Pradesh", "Awadhi Noor Chikankari Floor Anarkali", "Bakhiya Shadow & Mukaish Dots on Sheer Silk Georgette.", "32900.00", 12, "Bridal Couture", "WOMEN", "Festive & Diwali", "/images/couture/womens-noor-organza-anarkali.jpg"),
                s("Uttar Pradesh", "Tanchoi Jamdani Brocade Lehenga Set", "Self-Woven Satin Paisley Jaal on Pure Banarasi Tanchoi Silk.", "64000.00", 5, "Bridal Couture", "WOMEN", "Bridal", "/images/couture/womens-kanjeevaram-gold-lehenga.jpg"),
                s("Uttar Pradesh", "Lucknowi Gharara with Zardozi Kurti", "Phanda & Keel Kangan Embroidery on Pure Crepe & Tissue Dupatta.", "28500.00", 11, "Kurta & Sets", "WOMEN", "Festive & Diwali", "/images/couture/womens-ivory-gota-kurta.jpg"),
                s("Uttar Pradesh", "Kashi Gold Tissue Bridal Sherwani", "All-Over Brocade & Pearl Buttons on Handwoven Banarasi Tissue Silk.", "69000.00", 5, "Men's Royal Sherwanis", "MEN", "Bridal", "/images/couture/mens-kashi-gold-tissue-sherwani.jpg"),
                s("Uttar Pradesh", "Lucknowi Silver-Zari Chikankari Kurta", "Hand-Worked Tepchi & Badla Dots on Fine Mulmul & Silk Churidar.", "18900.00", 15, "Kurta & Sets", "MEN", "Puja & Temple", "/images/couture/mens-lucknowi-silver-kurta.jpg"),
                s("Uttar Pradesh", "Awadhi Emerald Velvet Kurta & Bundi", "Nawabi Resham & Antique Gold Trim on Silk Velvet & Raw Silk.", "34500.00", 9, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-awadh-emerald-kurta.jpg"),
                s("Uttar Pradesh", "Banarasi Jamdani Groom Doshaala Set", "Shikargah & Floral Zari Stole on Katan Silk & Organza Veil.", "24500.00", 12, "Artisan Dupattas & Stoles", "MEN", "Bridal", "/images/couture/unisex-banarasi-doshaala-veil.jpg"),
                s("Uttar Pradesh", "Nawab Safa & Tanchoi Achkan Ensemble", "Woven Kimkhab Florals on Pure Tanchoi Silk.", "52000.00", 6, "Men's Royal Sherwanis", "MEN", "Wedding Guest", "/images/couture/mens-nawab-safa-bandhgala.jpg"),

                // 3. GUJARAT (5 Women + 5 Men)
                s("Gujarat", "Patan Navratna Double-Ikat Patola Saree", "9-Jewel Geometric Double Ikat on Pure Mulberry Patola Silk.", "89000.00", 4, "Heritage Sarees", "WOMEN", "Bridal", "/images/sarees/patola-ruby.jpg"),
                s("Gujarat", "Bridal Ivory & Sindoor Gajji Panetar Saree", "Bandhani Pallu & Gold Lagdi Border on Pure Gajji Silk.", "46500.00", 8, "Bridal Couture", "WOMEN", "Bridal", "/images/sarees/kanchipuram-rose.jpg"),
                s("Gujarat", "Gharchola Red-Gold Grid Bridal Odhni", "12-Square Zari Checks & Bandhani on Pure Silk-Cotton Mashru.", "38000.00", 9, "Artisan Dupattas & Stoles", "WOMEN", "Bridal", "/images/couture/unisex-banarasi-doshaala-veil.jpg"),
                s("Gujarat", "Kutchi Aabhla Mirror Chaniya Choli", "Ahir Floral & Hand-Cut Shisha on Handspun Mashru & Cotton.", "29500.00", 12, "Festive Lehengas", "WOMEN", "Festive & Diwali", "/images/couture/womens-jodhpuri-pastel-lehenga.jpg"),
                s("Gujarat", "Tangaliya Dotted Woollen Festive Drape", "Raised Dana Bead-Dot Weave on Kala Cotton & Silk.", "19800.00", 14, "Contemporary Drapes", "WOMEN", "Festive & Diwali", "/images/couture/womens-metallic-blush-drape.jpg"),
                s("Gujarat", "Kutchi Rabari Embroidered Kediyu & Chorno", "Flared Pleats & Mirror-Work Yoke on Handloom Kala Cotton.", "17500.00", 15, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-marwar-embroidered-set.jpg"),
                s("Gujarat", "Patola-Bordered Silk Bandhgala", "Double-Ikat Lapel & Pocket Accent on Raw Silk & Patola Trim.", "48000.00", 7, "Men's Royal Sherwanis", "MEN", "Wedding Guest", "/images/couture/mens-bandhgala-velvet.jpg"),
                s("Gujarat", "Jamnagari Bandhani Silk Kurta & Dhoti", "Micro-Dot Bandhej & Zari Edge on Gajji Silk & Mulmul.", "22400.00", 13, "Kurta & Sets", "MEN", "Puja & Temple", "/images/couture/mens-jaipur-saffron-bundi.jpg"),
                s("Gujarat", "Bhujodi Dhabla Woven Woollen Shawl Set", "Extra-Weft Geometric Triangles on Handspun Desi Wool & Silk.", "15900.00", 16, "Artisan Dupattas & Stoles", "MEN", "Festive & Diwali", "/images/couture/kani-pashmina-shawl.jpg"),
                s("Gujarat", "Saurashtra Mashru Striped Nehru Bundi", "Satin-Finish Silk-Cotton Stripes in Pure Mashru Weave.", "21000.00", 11, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-kurta-bundi.jpg"),

                // 4. MAHARASHTRA (5 Women + 5 Men)
                s("Maharashtra", "Yeola Royal Purple Bangadi-Mor Paithani", "Peacock-in-Bangle Gold Pallu on Pure Mulberry Silk & Real Zari.", "64500.00", 6, "Heritage Sarees", "WOMEN", "Bridal", "/images/sarees/paithani-peacock.jpg"),
                s("Maharashtra", "Kashta 9-Yard Nauvari Paithani Saree", "Akruti Narali Coconut Border on Handloom Yeola Silk.", "52000.00", 7, "Heritage Sarees", "WOMEN", "Bridal", "/images/sarees/banarasi-plum-organza.jpg"),
                s("Maharashtra", "Peshwai Crimson Brocade Bridal Shalu", "Asavali Floral Creeper & Zari on Heavy Katan-Paithani Silk.", "48900.00", 8, "Bridal Couture", "WOMEN", "Bridal", "/images/sarees/patola-ruby.jpg"),
                s("Maharashtra", "Vidarbha Karvat Kathi Temple Tussar Saree", "Saw-Tooth Temple Border on Wild Kosa Tussar Silk.", "21500.00", 13, "Heritage Sarees", "WOMEN", "Puja & Temple", "/images/sarees/muga-gold.jpg"),
                s("Maharashtra", "Solapur Irkal Cotton-Silk Festive Saree", "Tope Teni Geometric Pallu on Mercerized Cotton-Silk.", "12900.00", 18, "Heritage Sarees", "WOMEN", "Festive & Diwali", "/images/sarees/banarasi-emerald.jpg"),
                s("Maharashtra", "Groom Silk Dhoti, Kurta & Paithani Uparne", "Muniya Parrot Zari Border Stole on Pure Mulberry & Raw Silk.", "28500.00", 11, "Kurta & Sets", "MEN", "Bridal", "/images/couture/mens-temple-kurta-dhoti.jpg"),
                s("Maharashtra", "Peshwai Angarkha with Puneri Pagadi", "Side-Tied Heritage Tunic & Gold Turban on Brocade Silk & Satin.", "42000.00", 7, "Men's Royal Sherwanis", "MEN", "Bridal", "/images/couture/mens-mewar-crimson-sherwani.jpg"),
                s("Maharashtra", "Yeola Paithani Collar Bandi Jacket Set", "Lotus Zari Woven Lapel on Handloom Tussar & Silk.", "24900.00", 12, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-udaipur-peacock-bandhgala.jpg"),
                s("Maharashtra", "Kolhapuri Pheta & Ivory Silk Kurta Set", "Pleated Saffron Turban & Zari Hem on Pure Cotton-Silk.", "16500.00", 15, "Kurta & Sets", "MEN", "Puja & Temple", "/images/couture/mens-kurta-bundi.jpg"),
                s("Maharashtra", "Karvat Kathi Tussar Ceremonial Kurta", "Saw-Tooth Handloom Border on Wild Kosa Tussar.", "14800.00", 14, "Kurta & Sets", "MEN", "Puja & Temple", "/images/couture/mens-achkan-gold.jpg"),

                // 5. TAMIL NADU (5 Women + 5 Men)
                s("Tamil Nadu", "Kanchipuram Rose-Gold Korvai Silk Saree", "Temple Spire & Yali Zari Pallu on 3-Ply Pure Mulberry Silk.", "54000.00", 8, "Heritage Sarees", "WOMEN", "Bridal", "/images/sarees/kanchipuram-rose.jpg"),
                s("Tamil Nadu", "Kanjeevaram Gold Bridal Lehenga Ensemble", "Grand Rudraksham & Lotus Brocade on Pure Kanchipuram Zari Silk.", "68000.00", 5, "Bridal Couture", "WOMEN", "Bridal", "/images/couture/womens-kanjeevaram-gold-lehenga.jpg"),
                s("Tamil Nadu", "Madisar 9-Yard Iyer Heritage Silk Saree", "Muthu Seer Pearl Checks on Lightweight Kanchipuram Silk.", "39500.00", 9, "Heritage Sarees", "WOMEN", "Puja & Temple", "/images/sarees/paithani-peacock.jpg"),
                s("Tamil Nadu", "Madurai Sungudi Tie-Dye Cotton Saree", "Micro-Dot Putti & Contrast Zari on Fine Combed Madurai Cotton.", "11200.00", 20, "Heritage Sarees", "WOMEN", "Festive & Diwali", "/images/sarees/patola-ruby.jpg"),
                s("Tamil Nadu", "Karaikudi Chettinad Kandangi Saree", "Bold Jewel Stripes & Temple Checks on Heavy Handloom Cotton.", "13500.00", 16, "Heritage Sarees", "WOMEN", "Puja & Temple", "/images/sarees/gadwal-navy.jpg"),
                s("Tamil Nadu", "Kanchipuram Zari Silk Veshti & Angavastram", "Mayilkan Peacock-Eye Gold Border on Pure 3-Ply Mulberry Silk.", "18500.00", 15, "Kurta & Sets", "MEN", "Bridal", "/images/couture/mens-temple-kurta-dhoti.jpg"),
                s("Tamil Nadu", "Temple-Border Silk Shirt & Panchakacham", "Double-Zari Kara Edge on Pure Kanchipuram Silk.", "22900.00", 12, "Kurta & Sets", "MEN", "Bridal", "/images/couture/mens-kashi-gold-tissue-sherwani.jpg"),
                s("Tamil Nadu", "Arni Silk Jibba & Woven Dhoti Set", "Subtle Temple Rudraksham Trim on Handwoven Arni Silk.", "16400.00", 14, "Kurta & Sets", "MEN", "Puja & Temple", "/images/couture/mens-lucknowi-silver-kurta.jpg"),
                s("Tamil Nadu", "Coimbatore Kora Cotton Kurta & Veshti", "Minimalist Tissue Gold Strip on Breathable Kora Silk-Cotton.", "12500.00", 18, "Kurta & Sets", "MEN", "Puja & Temple", "/images/couture/mens-deccan-ivory-pashmina.jpg"),
                s("Tamil Nadu", "Chettinad Handloom Bundi & Veshti Set", "Architectural Madras Checks on Handspun Chettinad Cotton.", "14900.00", 15, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-awadh-emerald-kurta.jpg"),

                // 6. KERALA (5 Women + 5 Men)
                s("Kerala", "Balaramapuram Pure Gold Kasavu Set Mundu", "Hand-Loomed Real Zari Kara Border on Unbleached 100s Combed Cotton.", "14500.00", 18, "Heritage Sarees", "WOMEN", "Puja & Temple", "/images/couture/womens-champagne-pearl-drape.jpg"),
                s("Kerala", "Kuthampully Burnished Gold Tissue Saree", "Full Zari Tissue & Temple Edge on Silk-Cotton Gold Tissue.", "24900.00", 12, "Heritage Sarees", "WOMEN", "Bridal", "/images/sarees/muga-gold.jpg"),
                s("Kerala", "Guruvayur Mural-Painted Kasavu Saree", "Hand-Painted Krishna & Lotus Pallu on Handloom Cotton-Silk.", "18900.00", 14, "Contemporary Drapes", "WOMEN", "Festive & Diwali", "/images/couture/womens-ivory-gota-kurta.jpg"),
                s("Kerala", "Chendamangalam Puliyilakara Dotted Saree", "Tamarind-Leaf Micro Border on Breathable Handloom Cotton.", "11800.00", 20, "Heritage Sarees", "WOMEN", "Puja & Temple", "/images/couture/womens-metallic-blush-drape.jpg"),
                s("Kerala", "Namboodiri Bridal Kasavu Pavadai & Blouse", "Broad Antique Zari Bands on Silk-Cotton Tissue.", "21500.00", 10, "Bridal Couture", "WOMEN", "Bridal", "/images/couture/womens-kanjeevaram-gold-lehenga.jpg"),
                s("Kerala", "Balaramapuram Double-Kara Kasavu Mundu", "Broad Twin Gold Zari Border on Unbleached Handloom Cotton.", "8900.00", 25, "Kurta & Sets", "MEN", "Puja & Temple", "/images/couture/mens-temple-kurta-dhoti.jpg"),
                s("Kerala", "Ivory Kasavu Melmundu Shoulder Cloth Set", "Matching Zari Border Stole & Mundu on Silk-Cotton Blend.", "12400.00", 18, "Kurta & Sets", "MEN", "Bridal", "/images/couture/mens-deccan-ivory-pashmina.jpg"),
                s("Kerala", "Malabar Crisp Linen Jubba & Mundu", "Minimalist Mandarin Collar & Gold Hem on Pure Kerala Handloom Linen.", "11200.00", 20, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-lucknowi-silver-kurta.jpg"),
                s("Kerala", "Kuthampully Silk-Zari Kara Veshti & Kurta", "Lustrous Gold Border & Ivory Body on Mulberry Silk & Cotton.", "16800.00", 14, "Kurta & Sets", "MEN", "Wedding Guest", "/images/couture/mens-kashi-gold-tissue-sherwani.jpg"),
                s("Kerala", "Travancore Emerald-Edged Mundu & Shirt", "Jewel Green & Gold Selvedge on Combed Handloom Cotton.", "9600.00", 22, "Kurta & Sets", "MEN", "Puja & Temple", "/images/couture/mens-awadh-emerald-kurta.jpg"),

                // 7. KARNATAKA (5 Women + 5 Men)
                s("Karnataka", "Wadiyar Heritage Mysore Crepe Silk Saree", "Minimalist Pure Gold Zari & Mango Butti on Pure Mysore Mulberry Crepe.", "34900.00", 10, "Heritage Sarees", "WOMEN", "Festive & Diwali", "/images/couture/womens-emerald-satin-gown.jpg"),
                s("Karnataka", "Ilkal Tope-Teni Crimson Silk-Cotton Saree", "Interlocked Red-White Temple Pallu on Cotton Body & Pure Silk Pallu.", "14500.00", 16, "Heritage Sarees", "WOMEN", "Puja & Temple", "/images/sarees/patola-ruby.jpg"),
                s("Karnataka", "Dharwad Kasuti Hand-Embroidered Saree", "Gopura, Chariot & Lotus Counted Stitch on Ilkal Silk-Cotton.", "19800.00", 12, "Heritage Sarees", "WOMEN", "Festive & Diwali", "/images/sarees/banarasi-emerald.jpg"),
                s("Karnataka", "Molakalmuru Zari-Bordered Bridal Saree", "Rudraksha & Peacock Temple Weave on Pure Mulberry Silk.", "38500.00", 8, "Bridal Couture", "WOMEN", "Bridal", "/images/sarees/kanchipuram-rose.jpg"),
                s("Karnataka", "Kodagu Pleated Silk Saree Ensemble", "Back-Pleated Drape & Gold Brocade Blouse in Mysore Satin-Silk.", "31000.00", 9, "Contemporary Drapes", "WOMEN", "Wedding Guest", "/images/sarees/gadwal-navy.jpg"),
                s("Karnataka", "Mysore Silk Panche, Kurta & Zari Peta", "Gilded Wadiyar Turban & Gold Border on Pure Mysore Mulberry Silk.", "29500.00", 10, "Men's Royal Sherwanis", "MEN", "Bridal", "/images/couture/mens-achkan-gold.jpg"),
                s("Karnataka", "Kodava Kuppia Coat & Crimson Sash Set", "Wrap Coat, Chele Waistband & Peeche Kathi in Heavy Wool-Silk.", "44000.00", 6, "Men's Royal Sherwanis", "MEN", "Bridal", "/images/couture/mens-shehenshah-obsidian-sherwani.jpg"),
                s("Karnataka", "Ilkal Bordered Raw Silk Nehru Jacket", "Tope-Teni Geometric Pocket & Collar on Handloom Raw Silk.", "18900.00", 13, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-nawab-safa-bandhgala.jpg"),
                s("Karnataka", "Molakalmuru Zari Angavastram & Dhoti", "Double-Line Temple Zari on Pure Mulberry Silk.", "15400.00", 15, "Kurta & Sets", "MEN", "Puja & Temple", "/images/couture/mens-temple-kurta-dhoti.jpg"),
                s("Karnataka", "Dharwad Kasuti Collar Cotton-Silk Kurta", "Hand-Worked Geometric Placket on Handloom Cotton-Silk.", "13800.00", 16, "Kurta & Sets", "MEN", "Puja & Temple", "/images/couture/mens-awadh-emerald-kurta.jpg"),

                // 8. TELANGANA (5 Women + 5 Men)
                s("Telangana", "Gadwal Navy Kuttu-Joined Silk Saree", "Interlocked Gold Zari Temple Border on Featherweight Cotton-Silk & Silk Pallu.", "32900.00", 10, "Heritage Sarees", "WOMEN", "Bridal", "/images/sarees/gadwal-navy.jpg"),
                s("Telangana", "Pochampally Double-Ikat Geometric Saree", "Feathered Diamond & Chevron Resist on Pure Mulberry Ikat Silk.", "24500.00", 12, "Heritage Sarees", "WOMEN", "Festive & Diwali", "/images/sarees/patola-ruby.jpg"),
                s("Telangana", "Telia Rumal Crimson-Black Heritage Saree", "Oil-Treated Traditional Grid Motifs on Handspun Chirala Cotton.", "18500.00", 14, "Heritage Sarees", "WOMEN", "Festive & Diwali", "/images/sarees/banarasi-plum-organza.jpg"),
                s("Telangana", "Hyderabadi Bridal Khada Dupatta Ensemble", "6-Yard Gold Gota & Zardozi Veil on Pure Tissue & Silk Brocade.", "72000.00", 4, "Bridal Couture", "WOMEN", "Bridal", "/images/couture/womens-kanjeevaram-gold-lehenga.jpg"),
                s("Telangana", "Narayanpet Maroon Checked Temple Saree", "Chawki Checks & Contrast Zari Patti on Mercerized Handloom Cotton-Silk.", "11900.00", 18, "Heritage Sarees", "WOMEN", "Puja & Temple", "/images/sarees/kanchipuram-rose.jpg"),
                s("Telangana", "Nizam Emerald Silk Bridal Achkan", "Hyderabadi Zardozi & Pearl Collar on Pure Mulberry Silk & Velvet.", "64000.00", 5, "Men's Royal Sherwanis", "MEN", "Bridal", "/images/couture/mens-nizam-emerald-achkan.jpg"),
                s("Telangana", "Deccan Ivory Pashmina & Bandhgala Set", "Subtle Tonal Embroidery & Stole in Pashmina Blend & Raw Silk.", "49500.00", 7, "Men's Royal Sherwanis", "MEN", "Wedding Guest", "/images/couture/mens-deccan-ivory-pashmina.jpg"),
                s("Telangana", "Pochampally Ikat Bandhgala Jacket", "Diamond Double-Ikat Tailoring in Handwoven Pochampally Silk.", "24900.00", 11, "Men's Royal Sherwanis", "MEN", "Festive & Diwali", "/images/couture/mens-udaipur-peacock-bandhgala.jpg"),
                s("Telangana", "Siddipet Gollabhama Cotton-Silk Kurta", "Inlaid Geometric Gollabhama Border on Fine Handloom Cotton-Silk.", "13500.00", 15, "Kurta & Sets", "MEN", "Puja & Temple", "/images/couture/mens-kurta-bundi.jpg"),
                s("Telangana", "Gadwal Zari-Edged Pancha & Kurta Set", "Traditional Temple Border on Pure Silk & Cotton.", "16200.00", 14, "Kurta & Sets", "MEN", "Puja & Temple", "/images/couture/mens-temple-kurta-dhoti.jpg"),

                // 9. WEST BENGAL (5 Women + 5 Men)
                s("West Bengal", "Bishnupur Swarnachari Gold-Woven Saree", "Mahabharata & Ramayana Pallu Panels on Pure Bishnupur Mulberry Silk.", "42500.00", 8, "Heritage Sarees", "WOMEN", "Bridal", "/images/sarees/banarasi-plum-organza.jpg"),
                s("West Bengal", "Dhakai-Style Panna Hajar Jamdani Saree", "Floating Lotus & Diamond Muslin Buti on 120-Count Handspun Muslin.", "34900.00", 9, "Heritage Sarees", "WOMEN", "Festive & Diwali", "/images/couture/womens-noor-organza-anarkali.jpg"),
                s("West Bengal", "Murshidabad Lal-Paar Garad Silk Saree", "Undyed Ivory Body & Sindoor Border on Pure Undyed Garad Silk.", "22900.00", 13, "Heritage Sarees", "WOMEN", "Puja & Temple", "/images/couture/womens-champagne-pearl-drape.jpg"),
                s("West Bengal", "Bolpur Santiniketan Nakshi Kantha Saree", "Hand-Stitched Running-Stitch Tree of Life on Bishnupur Tussar Silk.", "28500.00", 10, "Contemporary Drapes", "WOMEN", "Festive & Diwali", "/images/sarees/muga-gold.jpg"),
                s("West Bengal", "Shantipur Nilambari Handloom Tant Saree", "Midnight-Blue & Zari Bhomra Border on Fine Shantipur Cotton.", "9800.00", 22, "Heritage Sarees", "WOMEN", "Puja & Temple", "/images/sarees/gadwal-navy.jpg"),
                s("West Bengal", "Murshidabad Garad Silk Panjabi & Dhoti", "Crimson Temple-Edged Silk Dhoti in Pure Undyed Garad Silk.", "19500.00", 13, "Kurta & Sets", "MEN", "Bridal", "/images/couture/mens-temple-kurta-dhoti.jpg"),
                s("West Bengal", "Tussar Silk Panjabi with Kantha Placket", "Hand-Stitched Nakshi Geometric Collar on Wild Bishnupur Tussar.", "15800.00", 15, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-achkan-gold.jpg"),
                s("West Bengal", "Jamdani-Woven Muslin Panjabi & Dhoti", "Subtle Self-Woven Jamdani Buti on Fine Shantipur Muslin.", "13900.00", 16, "Kurta & Sets", "MEN", "Puja & Temple", "/images/couture/mens-lucknowi-silver-kurta.jpg"),
                s("West Bengal", "Baluchari Brocade Nehru Bundi & Panjabi", "Heritage Mythological Border Trim on Bishnupur Mulberry Silk.", "24500.00", 11, "Kurta & Sets", "MEN", "Wedding Guest", "/images/couture/mens-mewar-crimson-sherwani.jpg"),
                s("West Bengal", "Topor-Paired Silk Jor & Angavastram", "Gold Zari Ceremonial Wrap on Pure Tussar & Silk.", "21000.00", 12, "Kurta & Sets", "MEN", "Bridal", "/images/couture/mens-sherwani-ivory.jpg"),

                // 10. ODISHA (5 Women + 5 Men)
                s("Odisha", "Sambalpuri Pasapalli Chessboard Silk Saree", "Black-Ivory Dice Check & Conch Border on Pure Mulberry Bandha Silk.", "28900.00", 10, "Heritage Sarees", "WOMEN", "Festive & Diwali", "/images/sarees/gadwal-navy.jpg"),
                s("Odisha", "Ganjam Bomkai Crimson Temple Silk Saree", "Kumbha Spire & Rudraksha Extra-Weft on Pure Tussar-Mulberry Silk.", "32500.00", 9, "Heritage Sarees", "WOMEN", "Bridal", "/images/sarees/patola-ruby.jpg"),
                s("Odisha", "Nuapatna Khandua Geet-Govinda Saree", "Sacred Calligraphy & Floral Ikat on Pure Khandua Silk.", "26400.00", 11, "Heritage Sarees", "WOMEN", "Puja & Temple", "/images/sarees/muga-gold.jpg"),
                s("Odisha", "Sonepuri Bichitrapuri Festive Silk Saree", "Checkerboard Pasapalli & Temple Pallu on Handloom Mulberry Silk.", "24500.00", 12, "Heritage Sarees", "WOMEN", "Festive & Diwali", "/images/sarees/paithani-peacock.jpg"),
                s("Odisha", "Gopalpur Ghicha-Tussar Handloom Saree", "Natural Slub Texture & Tribal Border on Wild Gopalpur Tussar.", "17900.00", 15, "Heritage Sarees", "WOMEN", "Puja & Temple", "/images/couture/womens-champagne-pearl-drape.jpg"),
                s("Odisha", "Sambalpuri Pasapalli Ikat Kurta & Dhoti", "Chessboard Placket & Temple Hem on Pure Sambalpuri Cotton-Silk.", "14900.00", 16, "Kurta & Sets", "MEN", "Puja & Temple", "/images/couture/mens-shehenshah-obsidian-sherwani.jpg"),
                s("Odisha", "Gopalpur Natural Tussar Bandhgala", "Raw Slub Weave & Brass Buttons on Handspun Gopalpur Tussar.", "26500.00", 10, "Men's Royal Sherwanis", "MEN", "Wedding Guest", "/images/couture/mens-achkan-gold.jpg"),
                s("Odisha", "Bomkai Temple-Bordered Silk Uttariya Set", "Kumbha Extra-Weft Stole & Kurta on Mulberry Silk.", "18500.00", 12, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-mewar-crimson-sherwani.jpg"),
                s("Odisha", "Nuapatna Double-Ikat Nehru Bundi", "Shankha-Chakra Geometric Weave on Handwoven Ikat Silk.", "16200.00", 14, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-jaipur-saffron-bundi.jpg"),
                s("Odisha", "Khandua Saffron Silk Dhoti & Angavastram", "Sacred Crimson Temple Edge on Pure Khandua Silk.", "15400.00", 15, "Kurta & Sets", "MEN", "Puja & Temple", "/images/couture/mens-temple-kurta-dhoti.jpg"),

                // 11. BIHAR (5 Women + 5 Men)
                s("Bihar", "Mithila Hand-Painted Madhubani Tussar Saree", "Kohbar Lotus, Fish & Peacock Art on Pure Bhagalpuri Kosa Tussar.", "26500.00", 11, "Heritage Sarees", "WOMEN", "Festive & Diwali", "/images/sarees/muga-gold.jpg"),
                s("Bihar", "Nalanda Bawanbuti 52-Motif Cotton Saree", "Extra-Weft Buddhist & Lotus Butis on Handwoven Tussar-Cotton.", "16900.00", 15, "Heritage Sarees", "WOMEN", "Puja & Temple", "/images/couture/womens-ivory-gota-kurta.jpg"),
                s("Bihar", "Muzaffarpur Sujani Kantha-Stitched Saree", "Fine Running-Stitch Narrative Borders on Matka & Tussar Silk.", "22400.00", 12, "Heritage Sarees", "WOMEN", "Festive & Diwali", "/images/sarees/patola-ruby.jpg"),
                s("Bihar", "Bhagalpuri Ghicha Natural Gold Silk Saree", "Textured Raw Slub & Temple Zari on 100% Wild Ghicha Silk.", "18500.00", 14, "Heritage Sarees", "WOMEN", "Puja & Temple", "/images/couture/womens-champagne-pearl-drape.jpg"),
                s("Bihar", "Katia-Tussar Maroon Zari Bordered Saree", "Hand-Spun Spun-Silk Sheen on Pure Katia Tussar.", "19900.00", 13, "Heritage Sarees", "WOMEN", "Festive & Diwali", "/images/sarees/kanchipuram-rose.jpg"),
                s("Bihar", "Bhagalpuri Raw Tussar Nehru Bundi & Kurta", "Natural Golden-Beige Slub Texture in Handspun Tussar & Linen.", "16500.00", 15, "Kurta & Sets", "MEN", "Puja & Temple", "/images/couture/mens-kurta-bundi.jpg"),
                s("Bihar", "Madhubani Bordered Tussar Ceremonial Stole", "Hand-Painted Mithila Sun & Fish on Pure Bhagalpuri Tussar.", "9500.00", 20, "Artisan Dupattas & Stoles", "MEN", "Festive & Diwali", "/images/couture/unisex-banarasi-doshaala-veil.jpg"),
                s("Bihar", "Matka Silk Bandhgala Tailored Jacket", "Minimalist Slate Weave & Horn Buttons in Heavy Bhagalpuri Matka Silk.", "28900.00", 9, "Men's Royal Sherwanis", "MEN", "Wedding Guest", "/images/couture/mens-nawab-safa-bandhgala.jpg"),
                s("Bihar", "Sujani-Embroidered Ivory Silk Kurta Set", "Tonal Geometric Threadwork on Tussar-Cotton Blend.", "12800.00", 16, "Kurta & Sets", "MEN", "Puja & Temple", "/images/couture/mens-lucknowi-silver-kurta.jpg"),
                s("Bihar", "Bawanbuti Woven Pocket Kurta & Pajama", "Inlaid 52-Motif Heritage Trim on Handloom Cotton-Silk.", "11500.00", 18, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-jaipur-saffron-bundi.jpg"),

                // 12. ASSAM (5 Women + 5 Men)
                s("Assam", "Sualkuchi Golden Muga Silk Mekhela Chador", "Kinkhwab Lion & Kaziranga Flora on 100% Wild Golden Muga Silk.", "58000.00", 6, "Heritage Sarees", "WOMEN", "Bridal", "/images/sarees/muga-gold.jpg"),
                s("Assam", "Ivory Pat Silk Bridal Mekhela Chador", "Guna Gold Thread & Crimson Phulam on Pure Assamese Mulberry Pat Silk.", "42500.00", 8, "Bridal Couture", "WOMEN", "Bridal", "/images/couture/womens-champagne-pearl-drape.jpg"),
                s("Assam", "Nuni-Eri Peace Silk Winter Mekhela", "Miri Diamond Extra-Weft Border on Handspun Ahimsa Eri Silk.", "24900.00", 11, "Heritage Sarees", "WOMEN", "Festive & Diwali", "/images/sarees/kanchipuram-rose.jpg"),
                s("Assam", "Bodo Dokhona Emerald Festive Wrap", "Agor Geometric Diamond Bands on Handloom Eri & Cotton.", "18500.00", 14, "Contemporary Drapes", "WOMEN", "Festive & Diwali", "/images/sarees/banarasi-emerald.jpg"),
                s("Assam", "Muga-Pat Blended Heritage Saree", "Natural Gold Sheen & Maroon Paar in Muga-Pat Silk Blend.", "36499.00", 10, "Heritage Sarees", "WOMEN", "Wedding Guest", "/images/couture/womens-kanjeevaram-gold-lehenga.jpg"),
                s("Assam", "Golden Muga Silk Kurta, Suriya & Gamosa", "Woven Red Phulam Gamosa & Gold Kurta in 100% Golden Muga Silk.", "34500.00", 9, "Kurta & Sets", "MEN", "Bridal", "/images/couture/mens-kashi-gold-tissue-sherwani.jpg"),
                s("Assam", "Ahimsa Eri Peace Silk Bandhgala", "Natural Cream Texture & Horn Buttons in Handspun Eri Silk.", "28900.00", 10, "Men's Royal Sherwanis", "MEN", "Wedding Guest", "/images/couture/mens-sherwani-ivory.jpg"),
                s("Assam", "Sualkuchi Pat Silk Kurta with Miri Vest", "Tribal Diamond Motif Waistcoat in Pat Mulberry Silk.", "21500.00", 12, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-mewar-crimson-sherwani.jpg"),
                s("Assam", "Bodo Aronai Scarf & Ivory Eri Kurta", "Traditional Aronai Geometric Stole in Handwoven Cotton & Eri.", "15800.00", 15, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-awadh-emerald-kurta.jpg"),
                s("Assam", "Majuli Monastery Silk Dhoti & Cheleng", "Minimalist Crimson Temple Selvedge on Pure Pat Silk.", "19200.00", 13, "Kurta & Sets", "MEN", "Puja & Temple", "/images/couture/mens-temple-kurta-dhoti.jpg"),

                // 13. MANIPUR (5 Women + 5 Men)
                s("Manipur", "Moirang Phee Temple-Bordered Silk Phanek", "Yarong Step-Triangle Handwoven Edge on Pure Mulberry & Cotton.", "22500.00", 11, "Contemporary Drapes", "WOMEN", "Festive & Diwali", "/images/sarees/kanchipuram-rose.jpg"),
                s("Manipur", "Wangkhei Phee Translucent Muslin Innaphi", "Sheer White & Gold-Floral Extra-Weft on Fine Handspun Cotton.", "18900.00", 14, "Artisan Dupattas & Stoles", "WOMEN", "Puja & Temple", "/images/couture/womens-noor-organza-anarkali.jpg"),
                s("Manipur", "Meitei Bridal Potloi & Rasleela Ensemble", "Mirror-Studded Cylindrical Skirt & Veil in Silk Velvet & Zari Tissue.", "65000.00", 4, "Bridal Couture", "WOMEN", "Bridal", "/images/couture/womens-kanjeevaram-gold-lehenga.jpg"),
                s("Manipur", "Mayek Naibi Striped Heritage Phanek", "Horizontal Rainbow & Khoi Border on Handwoven Silk-Cotton.", "15800.00", 15, "Contemporary Drapes", "WOMEN", "Festive & Diwali", "/images/sarees/gadwal-navy.jpg"),
                s("Manipur", "Rani Phee Rose-Gold Mulberry Wrap", "Delicate Diamond Buti Across Body on Pure Manipuri Mulberry Silk.", "29500.00", 10, "Heritage Sarees", "WOMEN", "Wedding Guest", "/images/couture/womens-metallic-blush-drape.jpg"),
                s("Manipur", "Pheijom Silk Dhoti, Kurta & Kokyet Turban", "Crisp Ivory Fold & Gold Border in Handloom Mulberry Silk.", "26500.00", 10, "Kurta & Sets", "MEN", "Bridal", "/images/couture/mens-sherwani-ivory.jpg"),
                s("Manipur", "Shaphee Lanphee Royal Ceremonial Shawl", "Mythological Pakhangba & Spearhead Motifs in Heavy Cotton-Silk.", "24900.00", 11, "Artisan Dupattas & Stoles", "MEN", "Festive & Diwali", "/images/couture/unisex-banarasi-doshaala-veil.jpg"),
                s("Manipur", "Lengyan Temple-Bordered Stole & Bundi", "Moirang Phee Geometric Edge in Cotton-Silk Handloom.", "16400.00", 14, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-udaipur-peacock-bandhgala.jpg"),
                s("Manipur", "Imphal Raw Silk Mandarin Kurta Set", "Khoi Mayek Woven Cuffs on Pure Mulberry Silk.", "18500.00", 13, "Kurta & Sets", "MEN", "Wedding Guest", "/images/couture/mens-achkan-gold.jpg"),
                s("Manipur", "Tangkhul Naga Striped Ceremonial Waistcoat", "Bold Crimson & Black Loom Stripes in Backstrap-Loomed Cotton.", "14200.00", 15, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-mewar-crimson-sherwani.jpg"),

                // 14. NAGALAND (5 Women + 5 Men)
                s("Nagaland", "Angami Crimson-Stripe Mechala Wrap Set", "Bold Horizontal Bands & Diamond Edge in Backstrap-Loomed Cotton.", "16900.00", 14, "Contemporary Drapes", "WOMEN", "Festive & Diwali", "/images/sarees/patola-ruby.jpg"),
                s("Nagaland", "Chakhesang GI Heritage Woven Shawl", "Tribal Spearhead & Floral Borders in Heavy Handspun Cotton-Wool.", "19500.00", 12, "Artisan Dupattas & Stoles", "WOMEN", "Festive & Diwali", "/images/couture/kani-pashmina-shawl.jpg"),
                s("Nagaland", "Ao Naga Obsidian & Ivory Wrap Skirt", "Traditional Moatsü Geometric Stripes on Handwoven Cotton.", "14800.00", 15, "Contemporary Drapes", "WOMEN", "Festive & Diwali", "/images/couture/womens-ivory-gota-kurta.jpg"),
                s("Nagaland", "Lotha Sapphire-Trimmed Festive Ensemble", "Sky-Blue & Crimson Loom Inlay in Fine Handloom Cotton-Silk.", "18200.00", 13, "Contemporary Drapes", "WOMEN", "Festive & Diwali", "/images/sarees/gadwal-navy.jpg"),
                s("Nagaland", "Sumi Cowrie-Motif Ceremonial Cape", "Symbolic Cowrie & Sunburst Bands in Wool-Cotton Blend.", "22400.00", 10, "Artisan Dupattas & Stoles", "WOMEN", "Wedding Guest", "/images/couture/womens-angrakha-peplum-dhoti.jpg"),
                s("Nagaland", "Ao Tsungkotepsu Warrior Shawl & Waistcoat", "Central Ivory Band & Symbolic Motifs in Heavy Handwoven Cotton.", "21500.00", 11, "Artisan Dupattas & Stoles", "MEN", "Festive & Diwali", "/images/couture/mens-shehenshah-obsidian-sherwani.jpg"),
                s("Nagaland", "Angami Lohe Crimson-Edged Wrap & Vest", "Tri-Colour Banded Backstrap Weave in Handspun Cotton & Wool.", "18900.00", 13, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-mewar-crimson-sherwani.jpg"),
                s("Nagaland", "Chakhesang Tailored Heritage Bandhgala", "Handloom Strip Lapels & Horn Buttons in Naga Cotton-Wool.", "29500.00", 9, "Men's Royal Sherwanis", "MEN", "Wedding Guest", "/images/couture/mens-nawab-safa-bandhgala.jpg"),
                s("Nagaland", "Konyak Ceremonial Sleeveless Tunic Set", "Bold Red-Black Warrior Borders in Heavy Loom Cotton.", "15600.00", 14, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-bandhgala-velvet.jpg"),
                s("Nagaland", "Rengma Ivory-Stripe Woven Kurta Jacket", "Clean Vertical Heritage Stripes in Handloom Cotton-Silk.", "16800.00", 15, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-deccan-ivory-pashmina.jpg"),

                // 15. PUNJAB (5 Women + 5 Men)
                s("Punjab", "Amritsari Bagh Phulkari Bridal Odhni & Suit", "Dense Geometric Pat-Silk Darning on Pure Raw Silk & Khaddar Dupatta.", "34500.00", 10, "Kurta & Sets", "WOMEN", "Bridal", "/images/couture/womens-jodhpuri-pastel-lehenga.jpg"),
                s("Punjab", "Patiala Shahi Pleated Salwar & Brocade Kurti", "Tilla Gold Hem & Full-Flare Pleats in Pure Crepe-Silk.", "26900.00", 12, "Kurta & Sets", "WOMEN", "Festive & Diwali", "/images/couture/womens-angrakha-peplum-dhoti.jpg"),
                s("Punjab", "Chope Crimson Double-Sided Bridal Veil", "Symmetric Holbein-Stitch Triangles on Handspun Red Khaddar.", "22500.00", 13, "Artisan Dupattas & Stoles", "WOMEN", "Bridal", "/images/couture/unisex-banarasi-doshaala-veil.jpg"),
                s("Punjab", "Emerald Sharara with Gota-Patti Phulkari", "Thirma White-Ground Floral Floss on Georgette & Mulberry Silk.", "29800.00", 10, "Festive Lehengas", "WOMEN", "Festive & Diwali", "/images/couture/womens-emerald-satin-gown.jpg"),
                s("Punjab", "Nabha Sainchi Narrative Phulkari Dupatta", "Folk Village & Peacock Motifs on Handspun Cotton & Silk Kurta.", "18900.00", 15, "Artisan Dupattas & Stoles", "WOMEN", "Festive & Diwali", "/images/couture/womens-chanderi-tissue-anarkali.jpg"),
                s("Punjab", "Patiala Shahi Achkan & Pleated Pagri Set", "Royal Tilla Collar & Kalgi Turban in Brocade Raw Silk.", "58000.00", 6, "Men's Royal Sherwanis", "MEN", "Bridal", "/images/couture/mens-achkan-gold.jpg"),
                s("Punjab", "Phulkari-Embroidered Nehru Jacket & Kurta", "Geometric Bagh Silk-Floss Placket on Handloom Silk & Cotton.", "22400.00", 12, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-jaipur-saffron-bundi.jpg"),
                s("Punjab", "Punjabi Kurta-Tehmat Festive Ensemble", "Checked Silk Tehmat & Crisp Kurta in Mercerized Silk-Cotton.", "15900.00", 16, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-awadh-emerald-kurta.jpg"),
                s("Punjab", "Obsidian Shehenshah Sherwani with Turban", "Metallic Zardozi & Velvet Cuffs in Silk Velvet & Raw Silk.", "68500.00", 5, "Men's Royal Sherwanis", "MEN", "Bridal", "/images/couture/mens-shehenshah-obsidian-sherwani.jpg"),
                s("Punjab", "Ivory Raw Silk Kurta & Saffron Bundi", "Clean Tailoring & Pocket Square in Pure Raw Silk.", "19500.00", 14, "Kurta & Sets", "MEN", "Wedding Guest", "/images/couture/mens-kurta-bundi.jpg"),

                // 16. JAMMU & KASHMIR (5 Women + 5 Men)
                s("Jammu & Kashmir", "Kanihama Kani Jamawar Bridal Pashmina Shawl", "Wooden-Bobbin Woven Paisley Tapestry in 100% Handspun Changthangi Pashmina.", "84000.00", 4, "Artisan Dupattas & Stoles", "WOMEN", "Bridal", "/images/couture/kani-pashmina-shawl.jpg"),
                s("Jammu & Kashmir", "Midnight Sozni Needle-Embroidered Stole", "Micro-Stitch Chinar & Iris Borders in Pure Fine Pashmina.", "28900.00", 10, "Artisan Dupattas & Stoles", "WOMEN", "Wedding Guest", "/images/couture/unisex-banarasi-doshaala-veil.jpg"),
                s("Jammu & Kashmir", "Tilla-Worked Royal Maroon Velvet Pheran", "Metallic Gold Couching on Neck & Cuffs of Pure Silk Velvet.", "36500.00", 8, "Kurta & Sets", "WOMEN", "Bridal", "/images/couture/womens-noor-organza-anarkali.jpg"),
                s("Jammu & Kashmir", "Aari Crewel-Embroidered Kashmiri Kurta Set", "Chain-Stitch Alpine Floral Vines on Fine Merino Wool-Silk.", "21500.00", 12, "Kurta & Sets", "WOMEN", "Festive & Diwali", "/images/couture/womens-ivory-gota-kurta.jpg"),
                s("Jammu & Kashmir", "Papier-Mache Gold-Thread Salwar Suit", "Saffron & Jewel Tilla Borders on Pure Kashmiri Silk.", "32000.00", 9, "Kurta & Sets", "WOMEN", "Festive & Diwali", "/images/couture/womens-chanderi-tissue-anarkali.jpg"),
                s("Jammu & Kashmir", "Kani Jamawar Groom Doshala & Sherwani", "All-Over Woven Floral Jamawar on Pure Pashmina & Raw Silk.", "72000.00", 5, "Men's Royal Sherwanis", "MEN", "Bridal", "/images/couture/mens-sherwani-ivory.jpg"),
                s("Jammu & Kashmir", "Sozni-Bordered Merino Wool Bandhgala", "Tonal Chinar Collar Embroidery in Fine Cashmere-Merino Blend.", "44500.00", 7, "Men's Royal Sherwanis", "MEN", "Wedding Guest", "/images/couture/mens-udaipur-peacock-bandhgala.jpg"),
                s("Jammu & Kashmir", "Traditional Embroidered Kashmiri Pheran", "Subtle Tilla Placket & Slit Pockets in Pure Raffal Wool.", "19800.00", 13, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-bandhgala-velvet.jpg"),
                s("Jammu & Kashmir", "Karakul Cap & Pashmina Bundi Set", "Hand-Loomed Twill Weave in Ladakhi Pashmina & Wool.", "26500.00", 10, "Kurta & Sets", "MEN", "Wedding Guest", "/images/couture/mens-nawab-safa-bandhgala.jpg"),
                s("Jammu & Kashmir", "Pampore Saffron-Trimmed Silk Kurta", "Minimalist Aari Neckline in Silk-Wool Blend.", "17400.00", 14, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-deccan-ivory-pashmina.jpg"),

                // 17. HIMACHAL PRADESH (5 Women + 5 Men)
                s("Himachal Pradesh", "Kulluvi Pattu Woollen Drape & Dhatu Scarf", "Vibrant Geometric Border Bands in Pure Himalayan Merino Wool.", "22900.00", 11, "Artisan Dupattas & Stoles", "WOMEN", "Festive & Diwali", "/images/couture/kani-pashmina-shawl.jpg"),
                s("Himachal Pradesh", "Kinnauri Handwoven Ceremonial Shawl", "Intricate 5-Colour Religious Symbols in Handspun Sheep & Yak Wool.", "28500.00", 9, "Artisan Dupattas & Stoles", "WOMEN", "Bridal", "/images/couture/unisex-banarasi-doshaala-veil.jpg"),
                s("Himachal Pradesh", "Chamba Rumal Miniature-Embroidered Dupatta", "Double-Sided Dorukha Rasleela Stitch on Unbleached Muslin & Silk Floss.", "24500.00", 10, "Artisan Dupattas & Stoles", "WOMEN", "Puja & Temple", "/images/couture/womens-ivory-gota-kurta.jpg"),
                s("Himachal Pradesh", "Chambiali Choli-Ghagra Winter Ensemble", "Velvet Bodice & Gota-Bordered Pleats in Silk Velvet & Wool-Silk.", "31000.00", 8, "Festive Lehengas", "WOMEN", "Festive & Diwali", "/images/couture/womens-emerald-satin-gown.jpg"),
                s("Himachal Pradesh", "Kangra Miniature-Inspired Silk Anarkali", "Pahari Floral & Botanical Borders on Pure Mulberry & Wool-Silk.", "27400.00", 10, "Kurta & Sets", "WOMEN", "Wedding Guest", "/images/couture/womens-noor-organza-anarkali.jpg"),
                s("Himachal Pradesh", "Himachali Bushehri Topi & Tweed Achkan", "Velvet Geometric Cap & Tailored Coat in Handwoven Himalayan Tweed.", "32500.00", 8, "Men's Royal Sherwanis", "MEN", "Bridal", "/images/couture/mens-awadh-emerald-kurta.jpg"),
                s("Himachal Pradesh", "Kullu Patterned Stole & Woollen Kurta", "Traditional Diamond-Border Muffler in Merino-Angora Blend.", "14900.00", 15, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-mewar-crimson-sherwani.jpg"),
                s("Himachal Pradesh", "Kinnauri Chuba Long Coat & Sash Set", "Gilded Waistband & Geometric Trim in Heavy Handspun Wool.", "26800.00", 10, "Men's Royal Sherwanis", "MEN", "Festive & Diwali", "/images/couture/mens-jaipur-saffron-bundi.jpg"),
                s("Himachal Pradesh", "Chamba Dorukha Silk Pocket Square & Bundi", "Hand-Worked Pahari Floral Motif in Tweed & Silk.", "17500.00", 13, "Kurta & Sets", "MEN", "Wedding Guest", "/images/couture/mens-kurta-bundi.jpg"),
                s("Himachal Pradesh", "Shimla Heritage Charcoal Wool Bandhgala", "Clean Highland Tailoring in Pure Merino Wool.", "34000.00", 9, "Men's Royal Sherwanis", "MEN", "Wedding Guest", "/images/couture/mens-shehenshah-obsidian-sherwani.jpg"),

                // 18. MADHYA PRADESH (5 Women + 5 Men)
                s("Madhya Pradesh", "Chanderi Tissue Blush Resham Anarkali", "Ashrafi Gold Coin & Floral Zari on Pure Chanderi Silk Tissue.", "24999.00", 12, "Kurta & Sets", "WOMEN", "Festive & Diwali", "/images/couture/womens-chanderi-tissue-anarkali.jpg"),
                s("Madhya Pradesh", "Maheshwari Narmada-Wave Reversible Saree", "Leher & Fort-Wall Bugdi Zari Border on Mercerized Maheshwari Silk-Cotton.", "14500.00", 16, "Heritage Sarees", "WOMEN", "Puja & Temple", "/images/sarees/kanchipuram-rose.jpg"),
                s("Madhya Pradesh", "Katan-by-Katan Chanderi Bridal Saree", "Dandidar Stripes & Meenakari Buti on Pure Silk-by-Silk Chanderi.", "38900.00", 8, "Heritage Sarees", "WOMEN", "Bridal", "/images/couture/womens-champagne-pearl-drape.jpg"),
                s("Madhya Pradesh", "Dhar Bagh Natural-Dye Block-Print Suit", "Madder Red & Iron-Black Chameli Florals on Handspun Mulmul & Chanderi.", "11800.00", 18, "Kurta & Sets", "WOMEN", "Puja & Temple", "/images/couture/womens-angrakha-peplum-dhoti.jpg"),
                s("Madhya Pradesh", "Nandana Indigo Mud-Resist Heritage Saree", "Tarabhat Star & Mirchi Pepper Motifs on Handloom Cotton-Silk.", "13200.00", 16, "Heritage Sarees", "WOMEN", "Festive & Diwali", "/images/sarees/gadwal-navy.jpg"),
                s("Madhya Pradesh", "Chanderi Ashrafi-Buti Zari Kurta & Churidar", "Woven Gold Coin Butis & Zari Collar on Pure Chanderi Silk-Cotton.", "16500.00", 15, "Kurta & Sets", "MEN", "Puja & Temple", "/images/couture/mens-kashi-gold-tissue-sherwani.jpg"),
                s("Madhya Pradesh", "Maheshwari Reversible-Border Nehru Bundi", "Bugdi Fort-Wall Zari Trim in Maheshwari Mulberry-Cotton.", "14200.00", 16, "Kurta & Sets", "MEN", "Festive & Diwali", "/images/couture/mens-bandhgala-velvet.jpg"),
                s("Madhya Pradesh", "Bagh Hand-Block Printed Linen Jacket Set", "Natural Madder Geometric Trellis on Handloom Linen & Cotton.", "15800.00", 14, "Kurta & Sets", "MEN", "Puja & Temple", "/images/couture/mens-marwar-embroidered-set.jpg"),
                s("Madhya Pradesh", "Gwalior Scindia Royal Silk Bandhgala", "Regal Minimalist Gold-Piped Lapel in Chanderi Katan Silk.", "42000.00", 7, "Men's Royal Sherwanis", "MEN", "Wedding Guest", "/images/couture/mens-nizam-emerald-achkan.jpg"),
                s("Madhya Pradesh", "Ujjain Bherogarh Batik Cotton-Silk Kurta", "Wax-Resist Temple Motifs on Breathable Cotton-Silk.", "11900.00", 18, "Kurta & Sets", "MEN", "Puja & Temple", "/images/couture/mens-lucknowi-silver-kurta.jpg")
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
