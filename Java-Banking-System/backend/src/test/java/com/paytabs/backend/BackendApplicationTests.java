package com.paytabs.backend;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "CARD_ENCRYPTION_KEY=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "CARD_LOOKUP_KEY=BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB="
})
@AutoConfigureMockMvc
class BackendApplicationTests {
    private static final String CUSTOMER_CARD = "4123456789012345";
    private static final String SECOND_CARD = "4123456789012346";

    @Autowired private MockMvc mockMvc;
    @Autowired private CardRepository cardRepository;
    @Autowired private TransactionRepository transactionRepository;
    @Autowired private CardNumberCrypto cardNumberCrypto;

    @BeforeEach
    void resetDemoData() {
        transactionRepository.deleteAll();
        cardRepository.deleteAll();
        seedCard(CUSTOMER_CARD, "Olivia Carter", "1234", "1000.00");
        seedCard(SECOND_CARD, "Ethan Davis", "5678", "850.00");
    }

    @Test
    void approvesWithdrawalAndTopUpAndReturnsMaskedCardNumber() throws Exception {
        mockMvc.perform(post("/transaction").with(httpBasic("admin", "Admin@12345"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transaction(CUSTOMER_CARD, "1234", 200, "withdraw")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.responseCode").value("00"))
                .andExpect(jsonPath("$.balance").value(800.00))
                .andExpect(jsonPath("$.cardNumber").value("**** **** **** 2345"));

        mockMvc.perform(post("/transaction").with(httpBasic("admin", "Admin@12345"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transaction(CUSTOMER_CARD, "1234", 100, "topup")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.responseCode").value("00"))
                .andExpect(jsonPath("$.balance").value(900.00));
    }

    @Test
    void declinesUnknownCardWithCode05() throws Exception {
        mockMvc.perform(post("/transaction").with(httpBasic("admin", "Admin@12345"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transaction("4000000000000002", "1234", 10, "withdraw")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.responseCode").value("05"))
                .andExpect(jsonPath("$.status").value("DECLINED"));
    }

    @Test
    void declinesIncorrectPinWithCode06() throws Exception {
        mockMvc.perform(post("/transaction").with(httpBasic("admin", "Admin@12345"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transaction(CUSTOMER_CARD, "9999", 10, "withdraw")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseCode").value("06"))
                .andExpect(jsonPath("$.status").value("DECLINED"));
    }

    @Test
    void declinesWithdrawalAboveBalanceWithCode51() throws Exception {
        mockMvc.perform(post("/transaction").with(httpBasic("admin", "Admin@12345"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transaction(CUSTOMER_CARD, "1234", 2000, "withdraw")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseCode").value("51"))
                .andExpect(jsonPath("$.balance").value(1000.00))
                .andExpect(jsonPath("$.status").value("DECLINED"));
    }

    @Test
    void declinesUnsupportedCardRangeBeforeCoreBanking() throws Exception {
        mockMvc.perform(post("/transaction").with(httpBasic("admin", "Admin@12345"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transaction("5123456789012345", "1234", 10, "withdraw")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseCode").value("62"))
                .andExpect(jsonPath("$.message").value("Card range not supported"));
    }

    @Test
    void gatewayRejectsUnsupportedTransactionTypeAtRequestBoundary() throws Exception {
        mockMvc.perform(post("/transaction").with(httpBasic("admin", "Admin@12345"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transaction(CUSTOMER_CARD, "1234", 10, "purchase")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsNonPositiveAmountAtGatewayBoundary() throws Exception {
        mockMvc.perform(post("/transaction").with(httpBasic("admin", "Admin@12345"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transaction(CUSTOMER_CARD, "1234", 0, "withdraw")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void exposesCoreBankingProcessEndpointToAdmin() throws Exception {
        mockMvc.perform(post("/process").with(httpBasic("admin", "Admin@12345"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transaction(CUSTOMER_CARD, "1234", 50, "topup")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseCode").value("00"))
                .andExpect(jsonPath("$.balance").value(1050.00));
    }

    @Test
    void customerCanOnlySeeOwnCardAndCannotAccessAdminLedger() throws Exception {
        // Create one ledger entry for each card using the admin role.
        mockMvc.perform(post("/transaction").with(httpBasic("admin", "Admin@12345"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transaction(CUSTOMER_CARD, "1234", 10, "topup")))
                .andExpect(status().isOk());
        mockMvc.perform(post("/transaction").with(httpBasic("admin", "Admin@12345"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transaction(SECOND_CARD, "5678", 25, "topup")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/customer/dashboard").with(httpBasic("customer", "Customer@12345")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cardNumber").value("**** **** **** 2345"))
                .andExpect(jsonPath("$.transactions").value(org.hamcrest.Matchers.hasSize(1)))
                .andExpect(jsonPath("$.transactions[0].cardNumber").value("**** **** **** 2345"));

        mockMvc.perform(get("/api/admin/transactions").with(httpBasic("customer", "Customer@12345")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/transaction").with(httpBasic("customer", "Customer@12345"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transaction(SECOND_CARD, "5678", 10, "topup")))
                .andExpect(status().isForbidden());
    }

    @Test
    void superAdminCanSeeTransactionsForAllCardsWithoutFullCardNumbers() throws Exception {
        mockMvc.perform(post("/transaction").with(httpBasic("admin", "Admin@12345"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transaction(CUSTOMER_CARD, "1234", 10, "topup")))
                .andExpect(status().isOk());
        mockMvc.perform(post("/transaction").with(httpBasic("admin", "Admin@12345"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transaction(SECOND_CARD, "5678", 10, "topup")))
                .andExpect(status().isOk());

        String ledger = mockMvc.perform(get("/api/admin/transactions")
                        .with(httpBasic("admin", "Admin@12345")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(org.hamcrest.Matchers.hasSize(2)))
                .andReturn().getResponse().getContentAsString();

        org.junit.jupiter.api.Assertions.assertFalse(ledger.contains(CUSTOMER_CARD));
        org.junit.jupiter.api.Assertions.assertFalse(ledger.contains(SECOND_CARD));
        org.junit.jupiter.api.Assertions.assertTrue(ledger.contains("**** **** **** 2345"));
        org.junit.jupiter.api.Assertions.assertTrue(ledger.contains("**** **** **** 2346"));
    }

    @Test
    void cardNumberIsStoredAsCiphertextAndIndexedByFingerprint() {
        String fingerprint = cardNumberCrypto.fingerprint(CUSTOMER_CARD);
        Card storedCard = cardRepository.findById(fingerprint).orElseThrow();

        org.junit.jupiter.api.Assertions.assertNotEquals(CUSTOMER_CARD, storedCard.getEncryptedCardNumber());
        org.junit.jupiter.api.Assertions.assertNotEquals(CUSTOMER_CARD, storedCard.getCardFingerprint());
        org.junit.jupiter.api.Assertions.assertEquals(CUSTOMER_CARD,
                cardNumberCrypto.decrypt(storedCard.getEncryptedCardNumber()));
    }

    @Test
    void customerCanTopUpItsLinkedCard() throws Exception {
        mockMvc.perform(post("/api/customer/topup").with(httpBasic("customer", "Customer@12345"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":75,\"pin\":\"1234\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseCode").value("00"))
                .andExpect(jsonPath("$.balance").value(1075.00));
    }

    private void seedCard(String cardNumber, String holder, String pin, String balance) {
        String fingerprint = cardNumberCrypto.fingerprint(cardNumber);
        cardRepository.save(new Card(fingerprint, cardNumberCrypto.encrypt(cardNumber), holder,
                PinHasher.sha256(pin), new java.math.BigDecimal(balance), "ACTIVE"));
    }

    private String transaction(String cardNumber, String pin, int amount, String type) {
        return "{\"card_number\":\"" + cardNumber + "\",\"pin\":\"" + pin
                + "\",\"amount\":" + amount + ",\"type\":\"" + type + "\"}";
    }
}
