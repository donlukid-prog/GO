
package com.hungrynest;

import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.*;
import java.util.*;

@RestController
@RequestMapping("/api")
public class ApiController {

    private final CustomerRepository repo;

    public ApiController(CustomerRepository repo) {
        this.repo = repo;
    }

    private void checkAdmin(String password) {
        String expected =
            System.getenv().getOrDefault("ADMIN_PASSWORD", "");

        if (expected.isBlank() || password == null ||
            !java.security.MessageDigest.isEqual(
                expected.getBytes(),
                password.getBytes())) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid admin password"
            );
        }
    }

    @PostMapping("/customers")
    public Map<String, Object> register(
            @RequestBody Map<String, String> body) {

        String name = body.getOrDefault("name", "").trim();
        String phone = body.getOrDefault("phone", "")
                .replaceAll("[^0-9+]", "");

        if (name.length() < 2 ||
            phone.replaceAll("\\D", "").length() < 10) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Enter valid name and phone number"
            );
        }

        if (repo.findByPhone(phone).isPresent()) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Phone number already registered"
            );
        }

        Customer customer =
            repo.save(new Customer(name, phone));

        return view(customer);
    }

    @GetMapping("/customers/{token}")
    public Map<String, Object> getCustomer(
            @PathVariable String token) {

        Customer c = repo.findByQrToken(token)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Customer not found"
                )
            );

        return view(c);
    }

    @PostMapping("/admin/login")
    public Map<String, String> login(
            @RequestBody Map<String, String> body) {

        checkAdmin(body.get("password"));

        return Map.of("message", "Login successful");
    }

    @GetMapping("/admin/stats")
    public Map<String, Object> stats(
            @RequestHeader(
                value = "X-Admin-Password",
                required = false
            ) String password) {

        checkAdmin(password);

        List<Customer> customers = repo.findAll();

        return Map.of(
            "customers", customers.size(),
            "stamps", customers.stream()
                .mapToInt(c -> c.stamps).sum(),
            "rewardsPending", customers.stream()
                .filter(c -> c.stamps >= 5).count(),
            "records", customers.stream()
                .map(this::view).toList()
        );
    }

    @PostMapping("/admin/stamp/{token}")
    public Map<String, Object> addStamp(
            @PathVariable String token,
            @RequestHeader(
                value = "X-Admin-Password",
                required = false
            ) String password) {

        checkAdmin(password);

        Customer c = repo.findByQrToken(token)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Invalid QR code"
                )
            );

        if (c.lastStampAt != null &&
            c.lastStampAt.plus(Duration.ofMinutes(150))
                .isAfter(Instant.now())) {

            throw new ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS,
                "Stamp already added recently"
            );
        }

        if (c.stamps >= 10) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Maximum 10 stamps reached"
            );
        }

        c.stamps++;
        c.lastStampAt = Instant.now();

        repo.save(c);

        return view(c);
    }

    private Map<String, Object> view(Customer c) {
        return Map.of(
            "id", c.id,
            "name", c.name,
            "phone", c.phone,
            "qrToken", c.qrToken,
            "stamps", c.stamps,
            "rewardOne", c.stamps >= 5,
            "rewardTwo", c.stamps >= 10
        );
    }
}
