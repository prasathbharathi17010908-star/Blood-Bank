package com.lifeflow.bloodbank.config;

import com.lifeflow.bloodbank.model.BloodStock;
import com.lifeflow.bloodbank.repo.BloodStockRepository;
import com.lifeflow.bloodbank.service.StockService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/** Makes sure all 8 blood groups exist so the stock page is never empty. Runs only on an empty collection. */
@Component
public class DataSeeder implements CommandLineRunner {
    private static final int[] DEMO_UNITS = {62, 14, 71, 22, 88, 18, 35, 9};
    private static final int[] DEMO_EXPIRY_DAYS = {14, 8, 17, 10, 19, 6, 12, 9};

    private final BloodStockRepository repo;
    private final boolean demo;

    public DataSeeder(BloodStockRepository repo, @Value("${app.seed-demo-data}") boolean demo) {
        this.repo = repo;
        this.demo = demo;
    }

    @Override
    public void run(String... args) {
        if (repo.count() > 0) return;
        List<String> groups = StockService.GROUPS;
        for (int i = 0; i < groups.size(); i++) {
            repo.save(demo
                    ? new BloodStock(groups.get(i), DEMO_UNITS[i], LocalDate.now().plusDays(DEMO_EXPIRY_DAYS[i]))
                    : new BloodStock(groups.get(i), 0, null));
        }
    }
}
