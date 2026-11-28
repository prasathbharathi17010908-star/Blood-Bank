package com.lifeflow.bloodbank.web;

import com.lifeflow.bloodbank.dto.Dtos.*;
import com.lifeflow.bloodbank.repo.DonorRepository;
import com.lifeflow.bloodbank.service.DonorService;
import com.lifeflow.bloodbank.service.RequestService;
import com.lifeflow.bloodbank.service.StockService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Everything under /api/admin needs a valid token (see AdminInterceptor). */
@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final DonorService donors;
    private final RequestService requests;
    private final StockService stock;
    private final DonorRepository donorRepo;

    public AdminController(DonorService donors, RequestService requests, StockService stock, DonorRepository donorRepo) {
        this.donors = donors;
        this.requests = requests;
        this.stock = stock;
        this.donorRepo = donorRepo;
    }

    @GetMapping("/summary")
    public AdminSummary summary() {
        long low = stock.all().stream().filter(s -> "LOW".equals(s.status())).count();
        return new AdminSummary(donorRepo.count(), stock.totalUnits(), requests.pendingCount(), low,
                donorRepo.countByScreened(false));
    }

    @GetMapping("/requests")
    public List<RequestView> pendingRequests() {
        return requests.pending();
    }

    @PatchMapping("/requests/{id}/approve")
    public RequestView approve(@PathVariable String id) {
        return requests.approve(id);
    }

    @PatchMapping("/requests/{id}/reject")
    public RequestView reject(@PathVariable String id) {
        return requests.reject(id);
    }

    @GetMapping("/donors/pending")
    public List<PendingDonorView> pendingDonors() {
        return donors.pending();
    }

    @PatchMapping("/donors/{id}/screen")
    public void screen(@PathVariable String id) {
        donors.markScreened(id);
    }

    @PutMapping("/stock/{group}")
    public StockView updateStock(@PathVariable String group, @Valid @RequestBody StockUpdate update) {
        return stock.set(group, update);
    }
}
