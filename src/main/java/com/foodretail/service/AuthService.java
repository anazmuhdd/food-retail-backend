package com.foodretail.service;

import com.foodretail.dto.AuthDtos.*;
import com.foodretail.entity.*;
import com.foodretail.exception.ApiException;
import com.foodretail.repository.UserRepository;
import com.foodretail.repository.WalletRepository;
import com.foodretail.repository.WalletTransactionRepository;
import com.foodretail.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final WalletTransactionRepository transactionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final BigDecimal initialBalance;

    public AuthService(UserRepository userRepository,
                       WalletRepository walletRepository,
                       WalletTransactionRepository transactionRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       @Value("${app.wallet.initial-balance:500.00}") BigDecimal initialBalance) {
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.initialBalance = initialBalance;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
        }

        User user = new User(
                req.name().trim(),
                email,
                passwordEncoder.encode(req.password()),
                Role.CUSTOMER
        );
        user = userRepository.save(user);
        log.info("[Register] Created customer userId={} email={}", user.getId(), email);

        Wallet wallet = new Wallet(user, initialBalance);
        wallet = walletRepository.save(wallet);
        log.info("[Register] Initialized walletId={} with seed balance={}", wallet.getId(), initialBalance);

        WalletTransaction seedTx = new WalletTransaction(
                wallet,
                TransactionType.CREDIT,
                TransactionReason.INITIAL_SEED,
                initialBalance,
                null,
                "Welcome bonus wallet seed"
        );
        transactionRepository.save(seedTx);

        String token = jwtService.generateToken(user.getId(), user.getEmail(), user.getRole());
        return new AuthResponse(token, new UserSummary(user.getId(), user.getName(), user.getEmail(), user.getRole(), wallet.getBalance()));
    }

    public AuthResponse login(LoginRequest req) {
        String email = req.email().trim().toLowerCase();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        BigDecimal balance = walletRepository.findByUserId(user.getId())
                .map(Wallet::getBalance)
                .orElse(BigDecimal.ZERO);

        String token = jwtService.generateToken(user.getId(), user.getEmail(), user.getRole());
        log.info("[Login] Issued JWT for userId={} email={} role={}", user.getId(), user.getEmail(), user.getRole());
        return new AuthResponse(token, new UserSummary(user.getId(), user.getName(), user.getEmail(), user.getRole(), balance));
    }

    public UserSummary getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        BigDecimal balance = walletRepository.findByUserId(user.getId())
                .map(Wallet::getBalance)
                .orElse(BigDecimal.ZERO);
        return new UserSummary(user.getId(), user.getName(), user.getEmail(), user.getRole(), balance);
    }

    public List<UserSummary> listCustomers() {
        return userRepository.findByRoleOrderByNameAsc(Role.CUSTOMER).stream()
                .map(u -> {
                    BigDecimal bal = walletRepository.findByUserId(u.getId())
                            .map(Wallet::getBalance)
                            .orElse(BigDecimal.ZERO);
                    return new UserSummary(u.getId(), u.getName(), u.getEmail(), u.getRole(), bal);
                })
                .toList();
    }
}
