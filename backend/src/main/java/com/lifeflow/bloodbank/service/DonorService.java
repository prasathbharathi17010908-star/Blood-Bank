package com.lifeflow.bloodbank.service;

import com.lifeflow.bloodbank.dto.Dtos.DonorForm;
import com.lifeflow.bloodbank.dto.Dtos.DonorView;
import com.lifeflow.bloodbank.dto.Dtos.PendingDonorView;
import com.lifeflow.bloodbank.model.Donor;
import com.lifeflow.bloodbank.repo.DonorRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class DonorService {
    private final DonorRepository repo;

    public DonorService(DonorRepository repo) {
        this.repo = repo;
    }

    public static String code(String id) {
        return "D" + id.substring(id.length() - 5).toUpperCase();
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    public Donor register(DonorForm f) {
        int age = Period.between(f.dob(), LocalDate.now()).getYears();
        if (age < 18 || age > 65) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Donors must be between 18 and 65 years old.");
        }
        if (f.donatedRecently() && f.lastDonated() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter the date of your last donation.");
        }
        if (repo.existsByPhone(f.phone())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This phone number is already registered.");
        }
        Donor d = new Donor();
        d.setName(f.name().trim());
        d.setDob(f.dob());
        d.setGender(f.gender());
        d.setBloodGroup(f.bloodGroup());
        d.setWeight(f.weight());
        d.setPhone(f.phone());
        d.setEmail(blankToNull(f.email()));
        d.setCity(f.city().trim());
        d.setAddress(blankToNull(f.address()));
        d.setLastDonated(f.donatedRecently() ? f.lastDonated() : null);
        d.setScreened(false);
        d.setCreatedAt(Instant.now());
        try {
            return repo.save(d);
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This phone number is already registered.");
        }
    }

    /** Men: 3 months between donations, everyone else 4 (the stricter rule). */
    public DonorView view(Donor d) {
        LocalDate today = LocalDate.now();
        boolean eligible = true;
        long wait = 0;
        if (d.getLastDonated() != null) {
            LocalDate next = d.getLastDonated().plusMonths("male".equals(d.getGender()) ? 3 : 4);
            if (next.isAfter(today)) {
                eligible = false;
                wait = ChronoUnit.DAYS.between(today, next);
            }
        }
        return new DonorView(code(d.getId()), d.getName(), d.getBloodGroup(), d.getCity(),
                d.getLastDonated(), eligible, wait);
    }

    public List<DonorView> screened() {
        return repo.findByScreenedTrueOrderByCreatedAtDesc().stream().map(this::view).toList();
    }

    public List<PendingDonorView> pending() {
        return repo.findByScreenedFalseOrderByCreatedAtAsc().stream()
                .map(d -> new PendingDonorView(d.getId(), code(d.getId()), d.getName(),
                        d.getBloodGroup(), d.getCity(), d.getPhone()))
                .toList();
    }

    public void markScreened(String id) {
        Donor d = repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Donor not found."));
        d.setScreened(true);
        repo.save(d);
    }
}
