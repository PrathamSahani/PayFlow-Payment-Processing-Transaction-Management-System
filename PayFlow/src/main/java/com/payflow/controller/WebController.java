package com.payflow.controller;

import com.payflow.dto.AuthResponse;
import com.payflow.dto.LoginRequest;
import com.payflow.dto.PaymentRequest;
import com.payflow.dto.RegisterRequest;
import com.payflow.entity.Transaction;
import com.payflow.entity.User;
import com.payflow.entity.Wallet;
import com.payflow.repository.TransactionRepository;
import com.payflow.repository.UserRepository;
import com.payflow.repository.WalletRepository;
import com.payflow.security.JwtUtil;
import com.payflow.service.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Slf4j
@Controller
@RequiredArgsConstructor
public class WebController {
    
    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthService authService;
    
    @GetMapping("/")
    public String home() {
        return "redirect:/login";
    }
    
    @GetMapping("/login")
    public String loginPage(Model model) {
        return "login";
    }
    
    @PostMapping("/login")
    public String login(@RequestParam String username, 
                       @RequestParam String password,
                       HttpServletResponse response,
                       RedirectAttributes redirectAttributes) {
        try {
            LoginRequest loginRequest = new LoginRequest();
            loginRequest.setUsername(username);
            loginRequest.setPassword(password);
            
            AuthResponse authResponse = authService.login(loginRequest);
            
            Cookie cookie = new Cookie("JWT", authResponse.getToken());
            cookie.setHttpOnly(true);
            cookie.setPath("/");
            cookie.setMaxAge(86400); // 24 hours
            response.addCookie(cookie);
            
            return "redirect:/dashboard";
        } catch (Exception e) {
            log.error("Login error", e);
            redirectAttributes.addFlashAttribute("error", "Login failed: " + e.getMessage());
            return "redirect:/login";
        }
    }
    
    @GetMapping("/register")
    public String registerPage(Model model) {
        return "register";
    }
    
    @PostMapping("/register")
    public String register(@ModelAttribute RegisterRequest request, RedirectAttributes redirectAttributes) {
        try {
            if (userRepository.existsByUsername(request.getUsername())) {
                redirectAttributes.addFlashAttribute("error", "Username already exists");
                return "redirect:/register";
            }
            
            if (userRepository.existsByEmail(request.getEmail())) {
                redirectAttributes.addFlashAttribute("error", "Email already exists");
                return "redirect:/register";
            }
            
            User user = new User();
            user.setUsername(request.getUsername());
            user.setPassword(passwordEncoder.encode(request.getPassword()));
            user.setEmail(request.getEmail());
            user.setFullName(request.getFullName());
            user.setRole(User.UserRole.USER);
            user.setEnabled(true);
            
            user = userRepository.save(user);
            
            Wallet wallet = new Wallet();
            wallet.setWalletNumber("WAL" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            wallet.setBalance(BigDecimal.valueOf(10000.00));
            wallet.setCurrency("INR");
            wallet.setActive(true);
            wallet.setUser(user);
            
            walletRepository.save(wallet);
            
            redirectAttributes.addFlashAttribute("success", "Registration successful! Please login.");
            return "redirect:/login";
        } catch (Exception e) {
            log.error("Registration error", e);
            redirectAttributes.addFlashAttribute("error", "Registration failed: " + e.getMessage());
            return "redirect:/register";
        }
    }
    
    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication, Model model) {
        try {
            String username = authentication.getName();
            User user = userRepository.findByUsername(username)
                    .orElseThrow(() -> new RuntimeException("User not found"));
            
            Wallet wallet = walletRepository.findByUserId(user.getId())
                    .orElseThrow(() -> new RuntimeException("Wallet not found"));
            
            List<Transaction> transactions = transactionRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
            
            long successfulTransactions = transactions.stream()
                    .filter(t -> t.getStatus() == Transaction.TransactionStatus.SUCCESS)
                    .count();
            
            model.addAttribute("username", username);
            model.addAttribute("walletBalance", wallet.getBalance());
            model.addAttribute("walletNumber", wallet.getWalletNumber());
            model.addAttribute("transactions", transactions);
            model.addAttribute("totalTransactions", transactions.size());
            model.addAttribute("successfulTransactions", successfulTransactions);
            
            return "dashboard";
        } catch (Exception e) {
            log.error("Dashboard error", e);
            return "redirect:/login";
        }
    }
    
    @GetMapping("/payment")
    public String paymentPage(Authentication authentication, Model model) {
        try {
            String username = authentication.getName();
            User user = userRepository.findByUsername(username)
                    .orElseThrow(() -> new RuntimeException("User not found"));
            
            Wallet wallet = walletRepository.findByUserId(user.getId())
                    .orElseThrow(() -> new RuntimeException("Wallet not found"));
            
            List<Transaction> transactions = transactionRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
            Transaction lastTransaction = transactions.isEmpty() ? null : transactions.get(0);
            
            model.addAttribute("username", username);
            model.addAttribute("walletBalance", wallet.getBalance());
            model.addAttribute("walletNumber", wallet.getWalletNumber());
            model.addAttribute("lastTransaction", lastTransaction);
            
            return "payment";
        } catch (Exception e) {
            log.error("Payment page error", e);
            return "redirect:/login";
        }
    }
    
    @PostMapping("/payment")
    public String processPayment(@ModelAttribute PaymentRequest request, 
                                 Authentication authentication,
                                 RedirectAttributes redirectAttributes) {
        try {
            String username = authentication.getName();
            User user = userRepository.findByUsername(username)
                    .orElseThrow(() -> new RuntimeException("User not found"));
            
            Wallet wallet = walletRepository.findByUserId(user.getId())
                    .orElseThrow(() -> new RuntimeException("Wallet not found"));
            
            String idempotencyKey = UUID.randomUUID().toString();
            String transactionId = "TXN" + UUID.randomUUID().toString().substring(0, 10).toUpperCase();
            
            if (wallet.getBalance().compareTo(request.getAmount()) < 0) {
                redirectAttributes.addFlashAttribute("error", "Insufficient wallet balance");
                return "redirect:/payment";
            }
            
            Transaction transaction = new Transaction();
            transaction.setTransactionId(transactionId);
            transaction.setIdempotencyKey(idempotencyKey);
            transaction.setAmount(request.getAmount());
            transaction.setCurrency(request.getCurrency());
            transaction.setDescription(request.getDescription());
            transaction.setStatus(Transaction.TransactionStatus.PENDING);
            transaction.setMerchantId(request.getMerchantId());
            transaction.setUser(user);
            transaction.setWallet(wallet);
            
            wallet.debit(request.getAmount());
            
            transactionRepository.save(transaction);
            walletRepository.save(wallet);
            
            redirectAttributes.addFlashAttribute("success", 
                    "Payment initiated successfully! Transaction ID: " + transactionId);
            return "redirect:/payment";
        } catch (Exception e) {
            log.error("Payment processing error", e);
            redirectAttributes.addFlashAttribute("error", "Payment failed: " + e.getMessage());
            return "redirect:/payment";
        }
    }
    
    @GetMapping("/logout")
    public String logout(HttpServletResponse response) {
        Cookie cookie = new Cookie("JWT", "");
        cookie.setMaxAge(0);
        cookie.setPath("/");
        response.addCookie(cookie);
        return "redirect:/login";
    }
}
