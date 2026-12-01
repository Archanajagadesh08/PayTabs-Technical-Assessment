package com.paytabs.backend;

import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final TransactionRepository transactionRepository;

    public AdminController(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    @GetMapping("/transactions")
    public List<TransactionView> allTransactions() {
        return transactionRepository.findAllByOrderByCreatedAtDesc()
                .stream().map(TransactionView::from).toList();
    }
}
