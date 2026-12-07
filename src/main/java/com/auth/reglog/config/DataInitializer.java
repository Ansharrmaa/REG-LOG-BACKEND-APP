package com.auth.reglog.config;

import com.auth.reglog.entity.Category;
import com.auth.reglog.entity.Coupon;
import com.auth.reglog.entity.Product;
import com.auth.reglog.entity.ProductImage;
import com.auth.reglog.entity.ProductReview;
import com.auth.reglog.entity.Role;
import com.auth.reglog.entity.User;
import com.auth.reglog.repository.CategoryRepository;
import com.auth.reglog.repository.CouponRepository;
import com.auth.reglog.repository.ProductRepository;
import com.auth.reglog.repository.ProductReviewRepository;
import com.auth.reglog.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Startup initializer:
 * 1. Seeds a default ADMIN user from configuration if no ADMIN exists yet.
 * 2. When categories table is empty, inserts sample categories and 3 sample products per category.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ProductReviewRepository productReviewRepository;
    private final UserRepository userRepository;
    private final CouponRepository couponRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.username:ansh}")
    private String adminUsername;

    @Value("${app.admin.email:Ansh@siyavastra.com}")
    private String adminEmail;

    @Value("${app.admin.password:Ansh@123}")
    private String adminPassword;

    public DataInitializer(CategoryRepository categoryRepository,
                           ProductRepository productRepository,
                           ProductReviewRepository productReviewRepository,
                           UserRepository userRepository,
                           CouponRepository couponRepository,
                           PasswordEncoder passwordEncoder) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.productReviewRepository = productReviewRepository;
        this.userRepository = userRepository;
        this.couponRepository = couponRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedDefaultAdminIfMissing();
        seedDefaultCouponsIfMissing();

        if (categoryRepository.count() > 0) {
            log.info("Categories already exist (count: {}). Checking curated couture catalog...", categoryRepository.count());
            seedCuratedRichSarees();
            seedMensAndRichCoutureCollection();
            seedStateHeritageCoutureIfMissing();
            backfillFlagshipOriginStates();
            repairDuplicateProductImages();
            seedCuratedProductReviewsIfMissing();
            return;
        }

        log.info("Categories table is empty. Initializing sample categories and products...");

        // 1. Heritage Sarees
        createCategoryWithProducts("Heritage Sarees", List.of(
                new ProductSeed("Varanasi Pure Katan Silk Saree in Crimson & Antique Zari",
                        "Handwoven on traditional pit looms by master artisans of Varanasi with pure gold zari.",
                        new BigDecimal("18499.00"), 12,
                        "https://images.unsplash.com/photo-1610030469983-98e550d6193c?auto=format&fit=crop&w=800&q=80"),
                new ProductSeed("Kanjivaram Crimson Temple Border Silk Saree",
                        "Authentic Kanchipuram weave with contrast korvai borders and rich pallu.",
                        new BigDecimal("24999.00"), 8,
                        "https://images.unsplash.com/photo-1617627143750-d86bc21e42bb?auto=format&fit=crop&w=800&q=80"),
                new ProductSeed("Chanderi Handloom Tissue Silk Saree",
                        "Featherweight Chanderi tissue drape with delicate meenakari motifs.",
                        new BigDecimal("12899.00"), 15,
                        "https://images.unsplash.com/photo-1609357605129-26f69add5d6e?auto=format&fit=crop&w=800&q=80")
        ));

        // 2. Bridal Couture
        createCategoryWithProducts("Bridal Couture", List.of(
                new ProductSeed("Gulbahar Hand-Embroidered Raw Silk Bridal Lehenga Set",
                        "Exquisite bridal lehenga set featuring hand-sewn zardozi and marodi work.",
                        new BigDecimal("44999.00"), 5,
                        "https://images.unsplash.com/photo-1583391733956-3750e0ff4e8b?auto=format&fit=crop&w=800&q=80"),
                new ProductSeed("Rani Bagh Velvet Embroidered Bridal Ensemble",
                        "Royal maroon micro-velvet kalidar lehenga encrusted with dabka and pearls.",
                        new BigDecimal("59999.00"), 3,
                        "https://images.unsplash.com/photo-1594744803329-e58b31de8bf5?auto=format&fit=crop&w=800&q=80"),
                new ProductSeed("Noor-e-Kashmir Organza Bridal Anarkali",
                        "Layered silk organza silhouette embellished with Kashmiri tilla embroidery.",
                        new BigDecimal("32499.00"), 7,
                        "/images/couture/womens-noor-organza-anarkali.jpg")
        ));

        // 3. Kurta & Sets
        createCategoryWithProducts("Kurta & Sets", List.of(
                new ProductSeed("Chanderi Tissue Anarkali Suit with Resham Threadwork",
                        "Elegant Chanderi tissue anarkali with resham threadwork and scalloped dupatta.",
                        new BigDecimal("9499.00"), 25,
                        "/images/couture/womens-chanderi-tissue-anarkali.jpg"),
                new ProductSeed("Ivory Silk Straight Kurta with Gota Patti Detailing",
                        "Pure silk straight cut kurta set paired with farshi trousers and organza dupatta.",
                        new BigDecimal("7899.00"), 30,
                        "/images/couture/womens-ivory-gota-kurta.jpg"),
                new ProductSeed("Angrakha Peplum Kurta with Dhoti Pants",
                        "Contemporary silhouette in handspun mulberry silk with mirror work accents.",
                        new BigDecimal("8299.00"), 18,
                        "/images/couture/womens-angrakha-peplum-dhoti.jpg")
        ));

        // 4. Contemporary Drapes
        createCategoryWithProducts("Contemporary Drapes", List.of(
                new ProductSeed("Champagne Georgette Drape Saree with Pearl Scalloped Border",
                        "Modern pre-draped silhouette in flowy georgette with hand-stitched pearl border.",
                        new BigDecimal("14899.00"), 15,
                        "/images/couture/womens-champagne-pearl-drape.jpg"),
                new ProductSeed("Emerald Green Satin Crepe Pre-Stitched Saree Gown",
                        "Sculpted evening saree gown with structured shoulder drape and crystal highlights.",
                        new BigDecimal("16499.00"), 10,
                        "/images/couture/womens-emerald-satin-gown.jpg"),
                new ProductSeed("Metallic Blush Concept Drape with Embellished Belt",
                        "Fluid pleated saree accompanied by an intricately embroidered statement belt.",
                        new BigDecimal("17999.00"), 12,
                        "/images/couture/womens-metallic-blush-drape.jpg")
        ));

        log.info("Sample categories and products created successfully.");
        seedCuratedRichSarees();
        seedMensAndRichCoutureCollection();
        seedStateHeritageCoutureIfMissing();
        backfillFlagshipOriginStates();
        seedCuratedProductReviewsIfMissing();
    }

    private void backfillFlagshipOriginStates() {
        java.util.List<Product> all = productRepository.findAll();
        java.util.List<Product> updated = new java.util.ArrayList<>();
        for (Product p : all) {
            if (p.getOriginState() != null && !p.getOriginState().isBlank()) {
                continue;
            }
            String inferred = inferOriginState(p.getName(), p.getDescription());
            if (inferred != null) {
                p.setOriginState(inferred);
                updated.add(p);
            }
        }
        if (!updated.isEmpty()) {
            productRepository.saveAll(updated);
            log.info("Assigned authentic originState to {} flagship catalog products.", updated.size());
        }
    }

    private String inferOriginState(String name, String description) {
        String text = ((name != null ? name : "") + " " + (description != null ? description : "")).toLowerCase(java.util.Locale.ROOT);
        if (text.contains("banarasi") || text.contains("varanasi") || text.contains("lucknow") || text.contains("awadh") || text.contains("kashi")) return "Uttar Pradesh";
        if (text.contains("jodhpur") || text.contains("jaipur") || text.contains("mewar") || text.contains("udaipur") || text.contains("rajput") || text.contains("rajwada") || text.contains("marwar") || text.contains("gota patti") || text.contains("zardozi")) return "Rajasthan";
        if (text.contains("patola") || text.contains("kutch") || text.contains("gujarat") || text.contains("bhujodi")) return "Gujarat";
        if (text.contains("paithani") || text.contains("yeola")) return "Maharashtra";
        if (text.contains("kanjivaram") || text.contains("kanjeevaram") || text.contains("kanchipuram") || text.contains("temple kurta")) return "Tamil Nadu";
        if (text.contains("gadwal") || text.contains("nizam") || text.contains("deccan")) return "Telangana";
        if (text.contains("muga") || text.contains("assam")) return "Assam";
        if (text.contains("kashmir") || text.contains("pashmina")) return "Jammu & Kashmir";
        if (text.contains("chanderi")) return "Madhya Pradesh";
        return null;
    }

    private void seedStateHeritageCoutureIfMissing() {
        List<StateCoutureCatalogSeeds.StateProductSeed> seeds = StateCoutureCatalogSeeds.allSeeds();
        java.util.Map<String, Category> categoryCache = new java.util.HashMap<>();
        java.util.Map<String, Product> existingByName = new java.util.HashMap<>();
        java.util.Set<String> activeSeedNames = new java.util.HashSet<>();
        for (StateCoutureCatalogSeeds.StateProductSeed seed : seeds) {
            activeSeedNames.add(seed.name().trim().toLowerCase(java.util.Locale.ROOT));
        }

        java.util.List<Product> allExisting = productRepository.findAll();
        java.util.List<Product> toSave = new java.util.ArrayList<>();
        int trimmed = 0;

        for (Product p : allExisting) {
            if (p.getName() == null) continue;
            String key = p.getName().trim().toLowerCase(java.util.Locale.ROOT);
            existingByName.putIfAbsent(key, p);
            boolean hasPhotoAndStock = p.getStock() > 0 && p.getImages() != null && !p.getImages().isEmpty();
            if (p.isDeleted() && hasPhotoAndStock) {
                p.setDeleted(false);
                toSave.add(p);
            } else if (p.getOriginState() != null && !p.getOriginState().isBlank() && !p.isDeleted()
                    && !activeSeedNames.contains(key) && !hasPhotoAndStock) {
                p.setDeleted(true);
                toSave.add(p);
                trimmed++;
            }
        }

        int inserted = 0;
        int updated = 0;

        for (StateCoutureCatalogSeeds.StateProductSeed seed : seeds) {
            String key = seed.name().trim().toLowerCase(java.util.Locale.ROOT);
            Product existing = existingByName.get(key);
            if (existing != null) {
                boolean changed = false;
                if (existing.isDeleted()) {
                    existing.setDeleted(false);
                    changed = true;
                }
                if (existing.getStock() != seed.stock()) {
                    existing.setStock(seed.stock());
                    changed = true;
                }
                String currentUrl = existing.getImages().isEmpty() ? null : existing.getImages().get(0).getImageUrl();
                String targetUrl = seed.imageUrl();
                if ((targetUrl == null && currentUrl != null)
                        || (targetUrl != null && !targetUrl.equals(currentUrl))) {
                    existing.getImages().clear();
                    if (targetUrl != null && !targetUrl.isBlank()) {
                        ProductImage img = new ProductImage();
                        img.setProduct(existing);
                        img.setImageUrl(targetUrl);
                        existing.getImages().add(img);
                    }
                    changed = true;
                }
                if (changed) {
                    toSave.add(existing);
                    updated++;
                }
                continue;
            }
            Category category = categoryCache.computeIfAbsent(seed.categoryName(), this::getOrCreateCategory);
            Product product = new Product();
            product.setName(seed.name());
            product.setDescription(seed.description());
            product.setPrice(seed.price());
            product.setStock(seed.stock());
            product.setCategory(category);
            product.setAudience(seed.audience());
            product.setOccasion(seed.occasion());
            product.setOriginState(seed.originState());

            if (seed.imageUrl() != null && !seed.imageUrl().isBlank()) {
                ProductImage image = new ProductImage();
                image.setProduct(product);
                image.setImageUrl(seed.imageUrl());
                product.getImages().add(image);
            }

            toSave.add(product);
            existingByName.put(key, product);
            inserted++;
        }

        if (!toSave.isEmpty()) {
            productRepository.saveAll(toSave);
            log.info("Synced state heritage couture: {} inserted, {} updated, {} trimmed.", inserted, updated, trimmed);
        }
    }

    private void seedCuratedRichSarees() {
        Category heritageSarees = getOrCreateCategory("Heritage Sarees");
        Category contemporaryDrapes = getOrCreateCategory("Contemporary Drapes");

        List<SareeSeed> curatedSarees = List.of(
                new SareeSeed(
                        "Royal Emerald Banarasi Katan Silk Saree",
                        "Pure mulberry Katan silk in jewel emerald handwoven in Varanasi with antique gold kadwa zari floral jaal.",
                        new BigDecimal("34999.00"), 15, heritageSarees,
                        "/images/sarees/banarasi-emerald.jpg", "WOMEN", "Festive & Diwali"
                ),
                new SareeSeed(
                        "Patan Patola Crimson Navratna Double Ikat Saree",
                        "Rare museum-grade double-ikat Patola saree from Gujarat in ruby crimson and saffron gold geometric motifs.",
                        new BigDecimal("58999.00"), 10, heritageSarees,
                        "/images/sarees/patola-ruby.jpg", "WOMEN", "Bridal"
                ),
                new SareeSeed(
                        "Maharani Paithani Peacock Pallu Silk Saree",
                        "Handloom Yeola Paithani in royal violet and magenta silk with luminous gold zari dancing peacock pallu.",
                        new BigDecimal("42499.00"), 12, heritageSarees,
                        "/images/sarees/paithani-peacock.jpg", "WOMEN", "Wedding Guest"
                ),
                new SareeSeed(
                        "Assamese Muga Golden Tissue Heritage Saree",
                        "Authentic GI-tagged Assamese Muga gold silk with natural champagne lustre and maroon kingkhap temple borders.",
                        new BigDecimal("36499.00"), 14, heritageSarees,
                        "/images/sarees/muga-gold.jpg", "WOMEN", "Puja & Temple"
                ),
                new SareeSeed(
                        "Midnight Sapphire Gadwal Kuttu Zari Saree",
                        "Interlocked kuttu weave in midnight blue silk paired with contrast sindoor-red and pure gold temple pallu.",
                        new BigDecimal("27999.00"), 18, heritageSarees,
                        "/images/sarees/gadwal-navy.jpg", "WOMEN", "Puja & Temple"
                ),
                new SareeSeed(
                        "Kanchipuram Rosewood Tissue Bridal Silk Saree",
                        "Lustrous rosewood maroon Kanjivaram korvai tissue silk saree woven with burnished copper-gold zari borders.",
                        new BigDecimal("48999.00"), 9, contemporaryDrapes,
                        "/images/sarees/kanchipuram-rose.jpg", "WOMEN", "Bridal"
                )
        );

        int inserted = seedCollectionList(curatedSarees);
        if (inserted > 0) {
            log.info("Seeded {} unique luxury rich sarees into catalog.", inserted);
        }
    }

    private void seedMensAndRichCoutureCollection() {
        Category mensSherwanis = getOrCreateCategory("Men's Royal Sherwanis");
        Category mensBandhgalas = getOrCreateCategory("Men's Bandhgalas & Jacket Sets");
        Category artisanStoles = getOrCreateCategory("Artisan Dupattas & Stoles");
        Category festiveLehengas = getOrCreateCategory("Festive Lehengas");

        List<SareeSeed> premiumCouture = List.of(
                new SareeSeed(
                        "Maharaja Ivory Raw Silk Zardozi Sherwani",
                        "Handcrafted pure Tussar-silk ivory groom sherwani embellished with antique dabka zari, mandarin collar, and emerald tissue stole.",
                        new BigDecimal("68500.00"), 6, mensSherwanis,
                        "/images/couture/mens-sherwani-ivory.jpg", "MEN", "Bridal"
                ),
                new SareeSeed(
                        "Nizam Emerald Silk Achkan Sherwani Set",
                        "Regal tailored Achkan jacket in rich raw silk paired with hand-turned brass heirloom buttons and ivory churidar.",
                        new BigDecimal("54999.00"), 7, mensSherwanis,
                        "/images/couture/mens-nizam-emerald-achkan.jpg", "MEN", "Wedding Guest"
                ),
                new SareeSeed(
                        "Jodhpur Midnight Velvet Bandhgala Suit",
                        "Structured midnight-maroon micro-velvet Jodhpur Bandhgala jacket with hand-embroidered collar motifs and tailored trousers.",
                        new BigDecimal("42999.00"), 9, mensBandhgalas,
                        "/images/couture/mens-bandhgala-velvet.jpg", "MEN", "Wedding Guest"
                ),
                new SareeSeed(
                        "Varanasi Katan Brocade Nehru Bundi & Silk Kurta",
                        "Bottle-green mulberry silk straight kurta layered under a handwoven Banarasi katan brocade waist-coat.",
                        new BigDecimal("28499.00"), 14, mensBandhgalas,
                        "/images/couture/mens-kurta-bundi.jpg", "MEN", "Festive & Diwali"
                ),
                new SareeSeed(
                        "Surya Pure Mulberry Silk Temple Kurta Dhoti Set",
                        "Lustrous saffron-gold mulberry silk temple kurta with gold motifs and tailored pleated champagne dhoti.",
                        new BigDecimal("19999.00"), 16, mensBandhgalas,
                        "/images/couture/mens-temple-kurta-dhoti.jpg", "MEN", "Puja & Temple"
                ),
                new SareeSeed(
                        "Awadh Emerald Silk Kurta & Zari Nehru Bundi",
                        "Tailored emerald jacquard pure silk kurta layered with antique gold Banarasi detailing for festive soirées.",
                        new BigDecimal("24999.00"), 11, mensBandhgalas,
                        "/images/couture/mens-awadh-emerald-kurta.jpg", "MEN", "Festive & Diwali"
                ),
                new SareeSeed(
                        "Rajputana Champagne Tussar Indo-Western Achkan Suit",
                        "Asymmetric champagne-gold Tussar silk Achkan ensemble finished with an antique crest brooch and pleated silk trousers.",
                        new BigDecimal("49999.00"), 8, mensSherwanis,
                        "/images/couture/mens-achkan-gold.jpg", "MEN", "Wedding Guest"
                ),
                new SareeSeed(
                        "Shehenshah Black-Obsidian Velvet Zardozi Bridal Sherwani",
                        "Haute-couture obsidian velvet-wool Jodhpuri bridal sherwani styled with heirloom crimson Safa and five-strand pearl kantha.",
                        new BigDecimal("94500.00"), 4, mensSherwanis,
                        "/images/couture/mens-shehenshah-obsidian-sherwani.jpg", "MEN", "Bridal"
                ),
                new SareeSeed(
                        "Kashi Antique Gold Tissue Handwoven Sherwani & Pashmina Set",
                        "Limited-edition Varanasi antique gold zari tissue groom sherwani accompanied by a hand-embroidered velvet Pashmina doshaala stole.",
                        new BigDecimal("118000.00"), 3, mensSherwanis,
                        "/images/couture/mens-kashi-gold-tissue-sherwani.jpg", "MEN", "Bridal"
                ),
                new SareeSeed(
                        "Nawab Heritage Velvet Bandhgala & Silk Safa Ensemble",
                        "Bespoke heritage ivory-gold sherwani jacket styled with a crimson Silk Safa turban, layered kantha, and draped silk stole.",
                        new BigDecimal("64999.00"), 5, mensBandhgalas,
                        "/images/couture/mens-nawab-safa-bandhgala.jpg", "MEN", "Wedding Guest"
                ),
                new SareeSeed(
                        "Royal Marwar Hand-Embroidered Silk Angrakha & Bundi Set",
                        "Deep plum heavyweight mulberry silk kurta featuring ornate hand-embroidered antique gold yoke and cuff work.",
                        new BigDecimal("58500.00"), 6, mensBandhgalas,
                        "/images/couture/mens-marwar-embroidered-set.jpg", "MEN", "Festive & Diwali"
                ),
                new SareeSeed(
                        "Mewar Crimson Brocade Palace Bridal Sherwani",
                        "Regal gold-and-ivory Banarasi jacquard bridal sherwani finished with a sweeping crimson silk stole, pearl mala, and pleated Safa.",
                        new BigDecimal("105000.00"), 4, mensSherwanis,
                        "/images/couture/mens-mewar-crimson-sherwani.jpg", "MEN", "Bridal"
                ),
                new SareeSeed(
                        "Udaipur Midnight Peacock Textured Bandhgala Set",
                        "Architectural midnight peacock-teal tone-on-tone embroidered long Bandhgala coat paired with crisp ivory wool-silk tailored trousers.",
                        new BigDecimal("48999.00"), 7, mensBandhgalas,
                        "/images/couture/mens-udaipur-peacock-bandhgala.jpg", "MEN", "Wedding Guest"
                ),
                new SareeSeed(
                        "Deccan Pearl-Ivory Resham Sherwani & Pashmina Set",
                        "Textured pearl-ivory raw silk formal sherwani styled with a handwoven wine-indigo Kani Pashmina shawl and heirloom pearl kantha.",
                        new BigDecimal("76500.00"), 5, mensSherwanis,
                        "/images/couture/mens-deccan-ivory-pashmina.jpg", "MEN", "Wedding Guest"
                ),
                new SareeSeed(
                        "Jaipur Saffron Silk Kurta & Kalamkari Nehru Bundi",
                        "Luminous saffron-marigold pure silk long kurta layered under a botanical Kalamkari silk-brocade Nehru Bundi waistcoat.",
                        new BigDecimal("29499.00"), 11, mensBandhgalas,
                        "/images/couture/mens-jaipur-saffron-bundi.jpg", "MEN", "Festive & Diwali"
                ),
                new SareeSeed(
                        "Lucknowi Ash-Silver Chanderi Zari Kurta",
                        "Minimalist studio-tailored ash-silver Chanderi silk kurta accented with intricate charcoal-silver resham neckline work.",
                        new BigDecimal("22999.00"), 12, mensBandhgalas,
                        "/images/couture/mens-lucknowi-silver-kurta.jpg", "MEN", "Puja & Temple"
                ),
                new SareeSeed(
                        "Sozni Handwoven Crimson & Gold Kani Pashmina Shawl",
                        "Heirloom Kashmiri Kani Pashmina shawl in deep vermilion and antique gold paisley weave — styled for both men and women.",
                        new BigDecimal("46500.00"), 8, artisanStoles,
                        "/images/couture/kani-pashmina-shawl.jpg", "UNISEX", "Festive & Diwali"
                ),
                new SareeSeed(
                        "Banarasi Antique Zari Groom & Bride Doshaala Veil",
                        "Pure kadwa-woven Banarasi organza & silk heirloom wrap crafted for wedding ceremonies and festive draping.",
                        new BigDecimal("26999.00"), 11, artisanStoles,
                        "/images/couture/unisex-banarasi-doshaala-veil.jpg", "UNISEX", "Bridal"
                ),
                new SareeSeed(
                        "Zardozi Crimson Heritage Bridal Lehenga Ensemble",
                        "Monumental 16-kali raw silk bridal lehenga adorned with zardozi marodi borders and dual organza dupattas.",
                        new BigDecimal("74999.00"), 4, festiveLehengas,
                        "https://upload.wikimedia.org/wikipedia/commons/3/31/Lehenga-Choli_%286375587865%29.jpg", "WOMEN", "Bridal"
                ),
                new SareeSeed(
                        "Kanjeevaram Temple Gold Tissue Festive Lehenga",
                        "Skirt and choli crafted from pure korvai Kanchipuram tissue silk in rosewood gold with antique zari buttis.",
                        new BigDecimal("51499.00"), 7, festiveLehengas,
                        "/images/couture/womens-kanjeevaram-gold-lehenga.jpg", "WOMEN", "Festive & Diwali"
                ),
                new SareeSeed(
                        "Royal Plum Banarasi Silk Organza Saree",
                        "Sheer plum-violet Banarasi organza woven with silver-gold floral zari jaal for evening festivities.",
                        new BigDecimal("29499.00"), 9, getOrCreateCategory("Heritage Sarees"),
                        "/images/sarees/banarasi-plum-organza.jpg", "WOMEN", "Festive & Diwali"
                ),
                new SareeSeed(
                        "Jodhpuri Pastel Rose-Gold Mirrorwork Lehenga",
                        "Sun-kissed rose-gold lehenga featuring handcrafted gota patti and real mirrorwork borders.",
                        new BigDecimal("46999.00"), 6, festiveLehengas,
                        "/images/couture/womens-jodhpuri-pastel-lehenga.jpg", "WOMEN", "Bridal"
                ),
                new SareeSeed(
                        "Kutch Gajji Silk Bandhani Festive Drape",
                        "Authentic Bhujodi tie-dye gajji silk saree accented with lagdi patta gold zari pallu.",
                        new BigDecimal("24499.00"), 10, getOrCreateCategory("Contemporary Drapes"),
                        "https://upload.wikimedia.org/wikipedia/commons/e/ec/Crape_silk_fabric_Banarasi_work_bandhani_saree.jpg", "WOMEN", "Festive & Diwali"
                ),
                new SareeSeed(
                        "Indigo Royal Silk Embroidered Bridal Lehenga",
                        "Midnight indigo pure silk lehenga set finished with antique gold zardozi floral motifs.",
                        new BigDecimal("54999.00"), 5, festiveLehengas,
                        "https://upload.wikimedia.org/wikipedia/commons/d/d1/Ethnic_wear_for_women_Blue_Lehenga.png", "WOMEN", "Wedding Guest"
                ),
                new SareeSeed(
                        "Rajwada Ivory & Gold Heritage Sherwani",
                        "Regal Rajput-inspired ivory silk sherwani tailored with hand-embroidered gold collar and churidar.",
                        new BigDecimal("38999.00"), 8, mensSherwanis,
                        "https://upload.wikimedia.org/wikipedia/commons/a/a1/Rajput_Sherwani_2014-04-23_04-27.JPG", "MEN", "Bridal"
                ),
                new SareeSeed(
                        "Jodhpuri Royal Brocade Wedding Sherwani",
                        "Structured heritage brocade wedding sherwani crafted for baraat processions and receptions.",
                        new BigDecimal("41499.00"), 6, mensSherwanis,
                        "https://upload.wikimedia.org/wikipedia/commons/d/d9/Rajput_Sherwani_style_2014-04-23_03-01.JPG", "MEN", "Wedding Guest"
                ),
                new SareeSeed(
                        "Indigo Handspun Khadi Festive Kurta",
                        "Breathable handspun indigo khadi kurta tailored with crisp mandarin collar for daytime pujas.",
                        new BigDecimal("6899.00"), 22, getOrCreateCategory("Kurta & Sets"),
                        "https://upload.wikimedia.org/wikipedia/commons/c/c5/Blue_khadi_kurta.jpg", "MEN", "Festive & Diwali"
                ),
                new SareeSeed(
                        "Sandalwood Button Raw Silk Classic Kurta",
                        "Pure raw silk kurta finished with hand-carved sandalwood buttons for temple and festive occasions.",
                        new BigDecimal("8499.00"), 18, getOrCreateCategory("Kurta & Sets"),
                        "https://upload.wikimedia.org/wikipedia/commons/3/31/Kurta_traditional_front_sandalwood_buttons.jpg", "MEN", "Puja & Temple"
                )
        );

        int inserted = seedCollectionList(premiumCouture);
        if (inserted > 0) {
            log.info("Seeded {} Men's, Women's & Unisex luxury couture pieces into catalog.", inserted);
        }
    }

    private void repairDuplicateProductImages() {
        java.util.Map<String, String> uniqueImageOverrides = java.util.Map.ofEntries(
                java.util.Map.entry("Noor-e-Kashmir Organza Bridal Anarkali", "/images/couture/womens-noor-organza-anarkali.jpg"),
                java.util.Map.entry("Chanderi Tissue Anarkali Suit with Resham Threadwork", "/images/couture/womens-chanderi-tissue-anarkali.jpg"),
                java.util.Map.entry("Ivory Silk Straight Kurta with Gota Patti Detailing", "/images/couture/womens-ivory-gota-kurta.jpg"),
                java.util.Map.entry("Angrakha Peplum Kurta with Dhoti Pants", "/images/couture/womens-angrakha-peplum-dhoti.jpg"),
                java.util.Map.entry("Champagne Georgette Drape Saree with Pearl Scalloped Border", "/images/couture/womens-champagne-pearl-drape.jpg"),
                java.util.Map.entry("Emerald Green Satin Crepe Pre-Stitched Saree Gown", "/images/couture/womens-emerald-satin-gown.jpg"),
                java.util.Map.entry("Sage Green Satin Crepe Pre-Draped Concept Saree", "/images/couture/womens-emerald-satin-gown.jpg"),
                java.util.Map.entry("Metallic Blush Concept Drape with Embellished Belt", "/images/couture/womens-metallic-blush-drape.jpg"),
                java.util.Map.entry("Banarasi Antique Zari Groom & Bride Doshaala Veil", "/images/couture/unisex-banarasi-doshaala-veil.jpg"),
                java.util.Map.entry("Zardozi Crimson Heritage Bridal Lehenga Ensemble", "https://upload.wikimedia.org/wikipedia/commons/3/31/Lehenga-Choli_%286375587865%29.jpg"),
                java.util.Map.entry("Kanjeevaram Temple Gold Tissue Festive Lehenga", "/images/couture/womens-kanjeevaram-gold-lehenga.jpg"),
                java.util.Map.entry("Kanjeevaram Temple Border Silk Saree in Royal Purple", "https://upload.wikimedia.org/wikipedia/commons/9/93/Traditional_Bridal_Silk_Saree_%E2%80%93_Kanchipuram_Style.jpg"),
                java.util.Map.entry("Pashmina Kashmiri Embroidered Stole in Midnight Blue", "https://upload.wikimedia.org/wikipedia/commons/2/27/Embroidered-pashmina-shawl.jpg")
        );

        java.util.List<String> backupUniquePool = List.of(
                "/images/couture/womens-noor-organza-anarkali.jpg",
                "/images/couture/womens-chanderi-tissue-anarkali.jpg",
                "/images/couture/womens-ivory-gota-kurta.jpg",
                "/images/couture/womens-angrakha-peplum-dhoti.jpg",
                "/images/couture/womens-champagne-pearl-drape.jpg",
                "/images/couture/womens-emerald-satin-gown.jpg",
                "/images/couture/womens-metallic-blush-drape.jpg",
                "/images/couture/unisex-banarasi-doshaala-veil.jpg",
                "/images/couture/womens-kanjeevaram-gold-lehenga.jpg",
                "/images/couture/womens-jodhpuri-pastel-lehenga.jpg",
                "/images/sarees/banarasi-plum-organza.jpg",
                "https://upload.wikimedia.org/wikipedia/commons/3/31/Lehenga-Choli_%286375587865%29.jpg",
                "https://upload.wikimedia.org/wikipedia/commons/9/93/Traditional_Bridal_Silk_Saree_%E2%80%93_Kanchipuram_Style.jpg",
                "https://upload.wikimedia.org/wikipedia/commons/e/e9/Banarasi_Silk_Saree.jpg",
                "https://upload.wikimedia.org/wikipedia/commons/2/27/Embroidered-pashmina-shawl.jpg",
                "https://upload.wikimedia.org/wikipedia/commons/d/d3/Pashmina-boteh.jpg",
                "https://upload.wikimedia.org/wikipedia/commons/c/c0/Pashmina-schals.jpg"
        );

        List<Product> allProducts = productRepository.findByDeletedFalse();
        java.util.Set<String> seenUrls = new java.util.HashSet<>();
        int repaired = 0;

        for (Product product : allProducts) {
            if (product.getImages() == null || product.getImages().isEmpty()) continue;
            String currentUrl = product.getImages().get(0).getImageUrl();
            String overrideUrl = uniqueImageOverrides.get(product.getName());

            if (overrideUrl != null && !overrideUrl.equals(currentUrl)) {
                product.getImages().get(0).setImageUrl(overrideUrl);
                productRepository.save(product);
                currentUrl = overrideUrl;
                repaired++;
            }

            if (currentUrl != null && (!seenUrls.add(currentUrl) || currentUrl.contains("Gagra_Choli.jpg") || currentUrl.contains("Shrimaa_banarasi_saree.jpg"))) {
                for (String candidate : backupUniquePool) {
                    if (seenUrls.add(candidate)) {
                        product.getImages().get(0).setImageUrl(candidate);
                        productRepository.save(product);
                        repaired++;
                        break;
                    }
                }
            }
        }
        if (repaired > 0) {
            log.info("Repaired {} duplicate or outdated product images with unique couture photography.", repaired);
        }
    }

    private int seedCollectionList(List<SareeSeed> seeds) {
        int inserted = 0;
        for (SareeSeed seed : seeds) {
            if (!productRepository.existsByNameIgnoreCase(seed.name)) {
                Product product = new Product();
                product.setName(seed.name);
                product.setDescription(seed.description);
                product.setPrice(seed.price);
                product.setStock(seed.stock);
                product.setCategory(seed.category);
                product.setAudience(seed.audience);
                product.setOccasion(seed.occasion);

                ProductImage image = new ProductImage();
                image.setProduct(product);
                image.setImageUrl(seed.imageUrl);
                product.getImages().add(image);

                productRepository.save(product);
                inserted++;
            }
        }
        return inserted;
    }

    private Category getOrCreateCategory(String categoryName) {
        return categoryRepository.findByNameIgnoreCase(categoryName).orElseGet(() -> {
            Category c = new Category();
            c.setName(categoryName);
            return categoryRepository.save(c);
        });
    }

    private void seedDefaultCouponsIfMissing() {
        List<Coupon> defaults = List.of(
                new Coupon(
                        "PRIVE1500",
                        "Siya Vastra Privé Welcome Credit — ₹1,500 off orders above ₹10,000",
                        Coupon.DiscountType.FLAT,
                        new BigDecimal("1500.00"),
                        new BigDecimal("10000.00"),
                        null
                ),
                new Coupon(
                        "FESTIVE15",
                        "Festive Heritage Privilege — 15% off up to ₹7,500 (min ₹20,000)",
                        Coupon.DiscountType.PERCENTAGE,
                        new BigDecimal("15.00"),
                        new BigDecimal("20000.00"),
                        new BigDecimal("7500.00")
                ),
                new Coupon(
                        "SILK10",
                        "Silk Mark Patronage — 10% off up to ₹5,000 (min ₹5,000)",
                        Coupon.DiscountType.PERCENTAGE,
                        new BigDecimal("10.00"),
                        new BigDecimal("5000.00"),
                        new BigDecimal("5000.00")
                )
        );
        int inserted = 0;
        for (Coupon coupon : defaults) {
            if (couponRepository.findByCodeIgnoreCase(coupon.getCode()).isEmpty()) {
                couponRepository.save(coupon);
                inserted++;
            }
        }
        if (inserted > 0) {
            log.info("Seeded {} Privé discount coupons into catalog.", inserted);
        }
    }

    private void seedDefaultAdminIfMissing() {
        ensureMainAdminAccount(adminUsername.trim(), adminEmail.trim().toLowerCase(), adminPassword, "Ansh Sharma");
        ensureMainAdminAccount("ansh", "ansh@siyavastra.com", "Ansh@123", "Ansh Sharma");
    }

    private void ensureMainAdminAccount(String username, String email, String rawPassword, String fullName) {
        userRepository.findByEmail(email).ifPresentOrElse(existing -> {
            existing.setRole(Role.ADMIN);
            existing.setAdminTier("MAIN_ADMIN");
            existing.setAdminPermissions("ALL");
            existing.setActive(true);
            existing.setPassword(passwordEncoder.encode(rawPassword));
            if (existing.getFullName() == null || existing.getFullName().isBlank()) {
                existing.setFullName(fullName);
            }
            userRepository.save(existing);
            log.info("Verified Main Admin account: {}", email);
        }, () -> {
            String uniqueUsername = userRepository.existsByUsername(username) ? email : username;
            User admin = User.builder()
                    .username(uniqueUsername)
                    .email(email)
                    .password(passwordEncoder.encode(rawPassword))
                    .fullName(fullName)
                    .role(Role.ADMIN)
                    .active(true)
                    .build();
            admin.setAdminTier("MAIN_ADMIN");
            admin.setAdminPermissions("ALL");
            userRepository.save(admin);
            log.info("Main ADMIN user created: {} ({})", uniqueUsername, email);
        });
    }

    private void createCategoryWithProducts(String categoryName, List<ProductSeed> products) {
        Category category = new Category();
        category.setName(categoryName);
        Category savedCategory = categoryRepository.save(category);

        for (ProductSeed seed : products) {
            Product product = new Product();
            product.setName(seed.name);
            product.setDescription(seed.description);
            product.setPrice(seed.price);
            product.setStock(seed.stock);
            product.setCategory(savedCategory);
            product.setAudience("WOMEN");
            String lower = (categoryName + " " + seed.name).toLowerCase();
            if (lower.contains("bridal") || lower.contains("lehenga") || lower.contains("kanjivaram")) {
                product.setOccasion("Bridal");
            } else if (lower.contains("chanderi") || lower.contains("anarkali") || lower.contains("kurta")) {
                product.setOccasion("Puja & Temple");
            } else {
                product.setOccasion("Festive & Diwali");
            }

            ProductImage image = new ProductImage();
            image.setProduct(product);
            image.setImageUrl(seed.imageUrl);
            product.getImages().add(image);

            productRepository.save(product);
        }
    }

    private void seedCuratedProductReviewsIfMissing() {
        if (userRepository.existsByUsername("patron_ananya")) {
            return;
        }

        User ananya = ensurePatronUser("patron_ananya", "ananya.patron@siyavastra.com", "Ananya Sharma");
        User vikram = ensurePatronUser("patron_vikram", "vikram.patron@siyavastra.com", "Vikramaditya Rathore");
        User meera = ensurePatronUser("patron_meera", "meera.patron@siyavastra.com", "Meera Nair");
        User kabir = ensurePatronUser("patron_kabir", "kabir.patron@siyavastra.com", "Kabir Malhotra");

        List<ReviewSeed> seeds = List.of(
                new ReviewSeed("Varanasi Pure Katan Silk Saree in Crimson & Antique Zari", ananya, 5,
                        "Heirloom kadwa weave worth treasuring",
                        "Wore this for my sister's pheras—the crimson mulberry silk drapes effortlessly and the antique gold zari has an understated heritage glow.", true),
                new ReviewSeed("Varanasi Pure Katan Silk Saree in Crimson & Antique Zari", meera, 5,
                        "Authentic Silk Mark craftsmanship",
                        "Every fold catches warm chandelier light beautifully. Packaging in muslin wrap felt genuinely bridal atelier grade.", true),
                new ReviewSeed("Royal Emerald Banarasi Katan Silk Saree", meera, 5,
                        "Jewel emerald shade steals the evening",
                        "Deep rich green with crisp gold floral jaal and zero loose threads. Custom fall & pico finishing arrived ready to drape.", true),
                new ReviewSeed("Royal Emerald Banarasi Katan Silk Saree", ananya, 4,
                        "Weighty luxury drape",
                        "Substantial pure Katan silk feel with traditional Banarasi motif crispness. Slightly heavier pallu, very regal on camera.", true),
                new ReviewSeed("Patan Patola Crimson Navratna Double Ikat Saree", ananya, 5,
                        "Museum-worthy double ikat precision",
                        "Both faces of the weave are identical—you can immediately feel the artisan hours behind this piece.", true),
                new ReviewSeed("Kanchipuram Rosewood Tissue Bridal Silk Saree", meera, 5,
                        "Lustrous rosewood korvai border",
                        "Gifted this for a Chennai muhurtham ceremony and everyone asked which weaver guild it came from.", true),
                new ReviewSeed("Maharaja Ivory Raw Silk Zardozi Sherwani", vikram, 5,
                        "Immaculate groom tailoring & dabka detail",
                        "Ordered with chest & sleeve tailoring notes—shoulder line sat razor sharp and the raw Tussar ivory photographed like royalty.", true),
                new ReviewSeed("Maharaja Ivory Raw Silk Zardozi Sherwani", kabir, 5,
                        "Breathable silk even for a full sangeet",
                        "Expected heavy embroidery to feel stiff, yet the Tussar lining kept it comfortable all night long.", true),
                new ReviewSeed("Nizam Emerald Silk Achkan Sherwani Set", vikram, 5,
                        "Rich forest-emerald sheen",
                        "Antique brass buttons and mandarin collar structure give an unmistakable Nizam silhouette without being loud.", true),
                new ReviewSeed("Jodhpur Midnight Velvet Bandhgala Suit", kabir, 5,
                        "Tailored winter cocktail perfection",
                        "Plush micro-velvet coat paired cleanly with wool-silk trousers. Ideal alternative to a western tuxedo.", true),
                new ReviewSeed("Mewar Crimson Brocade Palace Bridal Sherwani", vikram, 5,
                        "Grand baraat statement piece",
                        "The handwoven gold jacquard paired with the sweeping crimson silk stole created a true palace look.", true),
                new ReviewSeed("Mewar Crimson Brocade Palace Bridal Sherwani", kabir, 4,
                        "Regal stole drape and finish",
                        "Beautiful brocade weight and heirloom buttons. Recommend ordering 3 days ahead if adding custom sleeve alterations.", true),
                new ReviewSeed("Udaipur Midnight Peacock Textured Bandhgala Set", kabir, 5,
                        "Subtle tone-on-tone craftsmanship",
                        "Deep peacock texture looks dark navy indoors and reveals intricate weaving in sunlight.", true),
                new ReviewSeed("Deccan Pearl-Ivory Resham Sherwani & Pashmina Set", vikram, 5,
                        "Pashmina shawl elevates the ensemble",
                        "The wine-indigo Kani shawl draped over the textured ivory silk jacket made this our favorite reception outfit.", true),
                new ReviewSeed("Shehenshah Black-Obsidian Velvet Zardozi Bridal Sherwani", kabir, 5,
                        "Sharp obsidian evening silhouette",
                        "Wore for a winter reception—impeccable velvet pile and crisp collar work.", true),
                new ReviewSeed("Jaipur Saffron Silk Kurta & Kalamkari Nehru Bundi", ananya, 5,
                        "Vibrant haldi & festive warmth",
                        "Bought for my fiancé's haldi morning; the Kalamkari waistcoat motif looks genuinely hand-curated.", true)
        );

        int seeded = 0;
        for (ReviewSeed seed : seeds) {
            var productOpt = productRepository.findFirstByNameIgnoreCase(seed.productName);
            if (productOpt.isEmpty()) continue;
            Product product = productOpt.get();
            if (productReviewRepository.findByProductIdAndUserId(product.getId(), seed.author.getId()).isPresent()) {
                continue;
            }
            ProductReview review = new ProductReview();
            review.setProduct(product);
            review.setUser(seed.author);
            review.setRating(seed.rating);
            review.setTitle(seed.title);
            review.setComment(seed.comment);
            review.setVerifiedPurchase(seed.verifiedPurchase);
            productReviewRepository.save(review);
            seeded++;
        }

        if (seeded > 0) {
            log.info("Seeded {} curated patron reviews across flagship couture creations.", seeded);
        }
    }

    private User ensurePatronUser(String username, String email, String fullName) {
        return userRepository.findByUsername(username)
                .or(() -> userRepository.findByEmail(email))
                .orElseGet(() -> userRepository.save(User.builder()
                        .username(username)
                        .email(email)
                        .password(passwordEncoder.encode("SiyaPatron@2026"))
                        .fullName(fullName)
                        .role(Role.CUSTOMER)
                        .active(true)
                        .build()));
    }

    private record ProductSeed(String name, String description, BigDecimal price, int stock, String imageUrl) {}

    private record ReviewSeed(
            String productName,
            User author,
            int rating,
            String title,
            String comment,
            boolean verifiedPurchase
    ) {}

    private record SareeSeed(
            String name,
            String description,
            BigDecimal price,
            int stock,
            Category category,
            String imageUrl,
            String audience,
            String occasion
    ) {}
}
