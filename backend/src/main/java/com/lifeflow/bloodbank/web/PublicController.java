package com.lifeflow.bloodbank.web;

import com.lifeflow.bloodbank.dto.Dtos.*;
import com.lifeflow.bloodbank.model.BloodRequest;
import com.lifeflow.bloodbank.model.Donor;
import com.lifeflow.bloodbank.repo.DonorRepository;
import com.lifeflow.bloodbank.service.DonorService;
import com.lifeflow.bloodbank.service.RequestService;
import com.lifeflow.bloodbank.service.StockService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Endpoints anyone can call. Donor contact details are never returned here. */
@RestController
@RequestMapping("/api")
public class PublicController {
    private final DonorService donors;
    private final RequestService requests;
    private final StockService stock;
    private final DonorRepository donorRepo;

    public PublicController(DonorService donors, RequestService requests, StockService stock, DonorRepository donorRepo) {
        this.donors = donors;
        this.requests = requests;
        this.stock = stock;
        this.donorRepo = donorRepo;
    }

    @GetMapping("/stats")
    public Stats stats() {
        return new Stats(donorRepo.count(), stock.totalUnits(), requests.fulfilledThisMonth(), requests.hospitalsServed());
    }

    @GetMapping("/stock")
    public List<StockView> stock() {
        return stock.all();
    }

    @GetMapping("/donors")
    public List<DonorView> donors() {
        return donors.screened();
    }

    @PostMapping("/donors")
    @ResponseStatus(HttpStatus.CREATED)
    public Created registerDonor(@Valid @RequestBody DonorForm form) {
        Donor d = donors.register(form);
        return new Created(DonorService.code(d.getId()));
    }

    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    public Created requestBlood(@Valid @RequestBody RequestForm form) {
        BloodRequest r = requests.submit(form);
        return new Created(RequestService.code(r.getId()));
    }
}
