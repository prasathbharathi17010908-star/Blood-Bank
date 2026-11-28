package com.lifeflow.bloodbank.service;

import com.lifeflow.bloodbank.dto.Dtos.StockUpdate;
import com.lifeflow.bloodbank.dto.Dtos.StockView;
import com.lifeflow.bloodbank.model.BloodStock;
import com.lifeflow.bloodbank.repo.BloodStockRepository;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;

@Service
public class StockService {
    public static final List<String> GROUPS = List.of("A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-");
    public static final int LOW = 20, LIMITED = 50;

    private final BloodStockRepository repo;
    private final MongoTemplate mongo;

    public StockService(BloodStockRepository repo, MongoTemplate mongo) {
        this.repo = repo;
        this.mongo = mongo;
    }

    public static String status(int units) {
        return units < LOW ? "LOW" : units < LIMITED ? "LIMITED" : "AVAILABLE";
    }

    private static StockView view(BloodStock s) {
        return new StockView(s.getBloodGroup(), s.getUnits(), status(s.getUnits()), s.getNearestExpiry());
    }

    public List<StockView> all() {
        return repo.findAll().stream()
                .sorted(Comparator.comparingInt(s -> GROUPS.indexOf(s.getBloodGroup())))
                .map(StockService::view)
                .toList();
    }

    public int totalUnits() {
        return repo.findAll().stream().mapToInt(BloodStock::getUnits).sum();
    }

    public int available(String group) {
        return repo.findById(group).map(BloodStock::getUnits).orElse(0);
    }

    /** Atomically subtracts units; returns false (and changes nothing) if there is not enough stock. */
    public boolean take(String group, int units) {
        var result = mongo.updateFirst(
                Query.query(Criteria.where("_id").is(group).and("units").gte(units)),
                new Update().inc("units", -units),
                BloodStock.class);
        return result.getModifiedCount() == 1;
    }

    public StockView set(String group, StockUpdate u) {
        if (!GROUPS.contains(group)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown blood group: " + group);
        }
        return view(repo.save(new BloodStock(group, u.units(), u.nearestExpiry())));
    }
}
