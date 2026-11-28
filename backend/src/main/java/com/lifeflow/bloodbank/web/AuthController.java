package com.lifeflow.bloodbank.web;

import com.lifeflow.bloodbank.config.TokenStore;
import com.lifeflow.bloodbank.dto.Dtos.LoginForm;
import com.lifeflow.bloodbank.dto.Dtos.Token;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final TokenStore tokens;
    private final String adminUser;
    private final String adminPass;

    public AuthController(TokenStore tokens,
                          @Value("${app.admin.username}") String adminUser,
                          @Value("${app.admin.password}") String adminPass) {
        this.tokens = tokens;
        this.adminUser = adminUser;
        this.adminPass = adminPass;
    }

    private static boolean same(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    @PostMapping("/login")
    public Token login(@Valid @RequestBody LoginForm f) {
        boolean configured = !adminPass.isBlank();
        boolean ok = same(f.username(), adminUser) & same(f.password(), adminPass); // non-short-circuit on purpose
        if (!configured || !ok) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong username or password.");
        }
        return new Token(tokens.issue());
    }

    @PostMapping("/logout")
    public void logout(@RequestHeader(value = "Authorization", required = false) String header) {
        if (header != null && header.startsWith("Bearer ")) tokens.revoke(header.substring(7));
    }
}
