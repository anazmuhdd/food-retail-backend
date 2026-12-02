package com.foodretail.config;

import com.foodretail.entity.FoodItem;
import com.foodretail.entity.Role;
import com.foodretail.entity.User;
import com.foodretail.repository.FoodItemRepository;
import com.foodretail.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final FoodItemRepository foodItemRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserRepository userRepository,
                      FoodItemRepository foodItemRepository,
                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.foodItemRepository = foodItemRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (!userRepository.existsByEmail("admin@foodretail.com")) {
            User admin = new User(
                    "Campus Admin",
                    "admin@foodretail.com",
                    passwordEncoder.encode("admin123"),
                    Role.ADMIN
            );
            userRepository.save(admin);
        }

        if (foodItemRepository.count() == 0) {
            List<FoodItem> items = List.of(
                    item("Paneer Tikka Roll", "Char-grilled paneer wrapped in flaky paratha with mint chutney", "Snacks", "120.00", 25, 10, "https://images.unsplash.com/photo-1626700051175-6818013e1d4f?w=600"),
                    item("Classic Veg Biryani", "Aromatic basmati rice cooked with spiced vegetables and raita", "Meals", "180.00", 18, 15, "https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?w=600"),
                    item("Butter Chicken Bowl", "Creamy tomato gravy with tender chicken served over jeera rice", "Meals", "240.00", 12, 18, "https://images.unsplash.com/photo-1603894584373-5ac82b2ae398?w=600"),
                    item("Crispy Samosa (2 pcs)", "Golden fried pastry stuffed with spiced potatoes and peas", "Snacks", "40.00", 40, 5, "https://images.unsplash.com/photo-1601050690597-df0568f70950?w=600"),
                    item("Cold Coffee", "Chilled espresso blended with milk, ice cream, and cocoa", "Beverages", "90.00", 30, 5, "https://images.unsplash.com/photo-1461023058943-07fcbe16d735?w=600"),
                    item("Masala Chai", "Freshly brewed Indian spiced tea with ginger and cardamom", "Beverages", "30.00", 5, 4, "https://images.unsplash.com/photo-1571934811356-5cc061b6821f?w=600")
            );
            foodItemRepository.saveAll(items);
        }
    }

    private FoodItem item(String name, String desc, String category, String price, int stock, int prep, String img) {
        FoodItem f = new FoodItem();
        f.setName(name);
        f.setDescription(desc);
        f.setCategory(category);
        f.setPrice(new BigDecimal(price));
        f.setStockQuantity(stock);
        f.setPrepTimeMinutes(prep);
        f.setImageUrl(img);
        f.setActive(true);
        return f;
    }
}
