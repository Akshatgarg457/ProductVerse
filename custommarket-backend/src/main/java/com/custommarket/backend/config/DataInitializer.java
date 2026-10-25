package com.custommarket.backend.config;

import com.custommarket.backend.model.Category;
import com.custommarket.backend.model.Product;
import com.custommarket.backend.model.ProductVariant;
import com.custommarket.backend.repository.CategoryRepository;
import com.custommarket.backend.repository.ProductRepository;
import com.custommarket.backend.repository.ProductVariantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Initializes the database with test products on application startup.
 * Only creates data if it doesn't already exist (idempotent and safe).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;

    @Override
    public void run(String... args) {
        try {
            // Only initialize if both categories and products are empty
            if (categoryRepository.count() == 0 && productRepository.count() == 0) {
                log.info("Initializing database with test products...");
                initializeCategories();
                initializeProducts();
                log.info("Database initialization complete.");
            } else {
                log.info("Database already contains data (categories: {}, products: {}). Skipping initialization.",
                        categoryRepository.count(), productRepository.count());
            }
        } catch (Exception e) {
            log.error("Error during data initialization", e);
            throw new RuntimeException("Failed to initialize database", e);
        }
    }

    private void initializeCategories() {
        List<Category> categories = List.of(
                createCategory("T-Shirts", "Classic and comfortable t-shirts"),
                createCategory("Hoodies", "Warm and cozy hoodies"),
                createCategory("Watches", "Stylish and functional watches")
        );
        categoryRepository.saveAll(categories);
        log.info("Created {} categories", categories.size());
    }

    private Category createCategory(String name, String description) {
        Category category = new Category();
        category.setName(name);
        category.setDescription(description);
        category.setActive(true);
        return category;
    }

    private void initializeProducts() {
        Category tshirtCategory = categoryRepository.findByNameIgnoreCase("T-Shirts")
                .orElseThrow(() -> new IllegalStateException("Category T-Shirts not found"));
        Category hoodieCategory = categoryRepository.findByNameIgnoreCase("Hoodies")
                .orElseThrow(() -> new IllegalStateException("Category Hoodies not found"));
        Category watchCategory = categoryRepository.findByNameIgnoreCase("Watches")
                .orElseThrow(() -> new IllegalStateException("Category Watches not found"));

        // Create T-Shirts
        Product tee1 = createProduct(
                "Classic White Tee",
                "A timeless white t-shirt perfect for any design",
                new BigDecimal("19.99"),
                "https://via.placeholder.com/400x400?text=White+T-Shirt",
                tshirtCategory
        );

        Product tee2 = createProduct(
                "Premium Black Tee",
                "High-quality black t-shirt with excellent durability",
                new BigDecimal("24.99"),
                "https://via.placeholder.com/400x400?text=Black+T-Shirt",
                tshirtCategory
        );

        Product tee3 = createProduct(
                "Navy Blue Tee",
                "Deep navy blue t-shirt with a comfortable fit",
                new BigDecimal("21.99"),
                "https://via.placeholder.com/400x400?text=Navy+T-Shirt",
                tshirtCategory
        );

        // Create Hoodies
        Product hoodie1 = createProduct(
                "Classic Gray Hoodie",
                "Soft and warm gray hoodie for cozy designs",
                new BigDecimal("49.99"),
                "https://via.placeholder.com/400x400?text=Gray+Hoodie",
                hoodieCategory
        );

        Product hoodie2 = createProduct(
                "Black Zip Hoodie",
                "Premium black hoodie with full zip closure",
                new BigDecimal("59.99"),
                "https://via.placeholder.com/400x400?text=Black+Hoodie",
                hoodieCategory
        );

        Product hoodie3 = createProduct(
                "Forest Green Hoodie",
                "Rich green hoodie perfect for nature-inspired designs",
                new BigDecimal("54.99"),
                "https://via.placeholder.com/400x400?text=Green+Hoodie",
                hoodieCategory
        );

        // Create Watches
        Product watch1 = createProduct(
                "Silver Analog Watch",
                "Classic silver watch with customizable dial",
                new BigDecimal("89.99"),
                "https://via.placeholder.com/400x400?text=Silver+Watch",
                watchCategory
        );

        Product watch2 = createProduct(
                "Black Sport Watch",
                "Modern sports watch with digital display",
                new BigDecimal("99.99"),
                "https://via.placeholder.com/400x400?text=Sport+Watch",
                watchCategory
        );

        Product watch3 = createProduct(
                "Gold Dress Watch",
                "Elegant gold watch for formal occasions",
                new BigDecimal("129.99"),
                "https://via.placeholder.com/400x400?text=Gold+Watch",
                watchCategory
        );

        // Save all products
        List<Product> allProducts = List.of(tee1, tee2, tee3, hoodie1, hoodie2, hoodie3, watch1, watch2, watch3);
        productRepository.saveAll(allProducts);
        log.info("Created {} products", allProducts.size());

        // Create variants for T-Shirts
        createTeeVariants(tee1, "White");
        createTeeVariants(tee2, "Black");
        createTeeVariants(tee3, "Navy");

        // Create variants for Hoodies
        createHoodieVariants(hoodie1, "Gray");
        createHoodieVariants(hoodie2, "Black");
        createHoodieVariants(hoodie3, "Green");

        // Create variants for Watches (One Size, different colors)
        createWatchVariant(watch1, "Silver", 100);
        createWatchVariant(watch2, "Black", 95);
        createWatchVariant(watch3, "Gold", 80);

        log.info("Product variant initialization complete");
    }

    private Product createProduct(String name, String description, BigDecimal basePrice, String imageUrl, Category category) {
        Product product = new Product();
        product.setName(name);
        product.setDescription(description);
        product.setBasePrice(basePrice);
        product.setImageUrl(imageUrl);
        product.setCustomizable(true);
        product.setActive(true);
        product.setCategory(category);
        return product;
    }

    private void createTeeVariants(Product product, String color) {
        List<String> sizes = List.of("XS", "S", "M", "L", "XL", "2XL");
        List<Integer> stocks = List.of(50, 75, 100, 85, 60, 40);

        for (int i = 0; i < sizes.size(); i++) {
            ProductVariant variant = new ProductVariant();
            variant.setProduct(product);
            variant.setSize(sizes.get(i));
            variant.setColor(color);
            variant.setPrice(product.getBasePrice());
            variant.setStock(stocks.get(i));
            variantRepository.save(variant);
        }
    }

    private void createHoodieVariants(Product product, String color) {
        List<String> sizes = List.of("XS", "S", "M", "L", "XL", "2XL");
        List<Integer> stocks = List.of(30, 45, 60, 50, 40, 25);

        for (int i = 0; i < sizes.size(); i++) {
            ProductVariant variant = new ProductVariant();
            variant.setProduct(product);
            variant.setSize(sizes.get(i));
            variant.setColor(color);
            variant.setPrice(product.getBasePrice());
            variant.setStock(stocks.get(i));
            variantRepository.save(variant);
        }
    }

    private void createWatchVariant(Product product, String color, int stock) {
        ProductVariant variant = new ProductVariant();
        variant.setProduct(product);
        variant.setSize("One Size");
        variant.setColor(color);
        variant.setPrice(product.getBasePrice());
        variant.setStock(stock);
        variantRepository.save(variant);
    }
}
