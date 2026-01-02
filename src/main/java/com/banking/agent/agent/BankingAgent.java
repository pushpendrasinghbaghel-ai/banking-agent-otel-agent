package com.banking.agent.agent;

import com.banking.agent.domain.Account;
import com.banking.agent.domain.BankingRequest;
import com.banking.agent.domain.BankingResponse;
import com.banking.agent.domain.Transaction;
import com.banking.agent.service.AccountService;
import com.banking.agent.service.SimpleChatService;
import com.banking.agent.service.TransactionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Banking AI Agent - Handles customer queries and performs banking operations.
 * 
 * OTel Agent Version:
 * This version uses SimpleChatService with NO built-in tracing.
 * The OpenTelemetry Java Agent provides instrumentation at runtime.
 * 
 * What the OTel Agent captures:
 * - HTTP requests/responses (including calls to Ollama)
 * - Database queries (JDBC)
 * - Spring MVC controller invocations
 * 
 * What the OTel Agent does NOT capture:
 * - LLM prompts and completions
 * - Token usage metrics
 * - Model-specific attributes
 * - Spring AI semantic spans
 */
@Component
@Slf4j
public class BankingAgent {

    private final AccountService accountService;
    private final TransactionService transactionService;
    private final SimpleChatService chatService;

    public BankingAgent(AccountService accountService,
                       TransactionService transactionService,
                       SimpleChatService chatService) {
        this.accountService = accountService;
        this.transactionService = transactionService;
        this.chatService = chatService;
    }

    /**
     * Process a banking request using the specified LLM provider.
     */
    public BankingResponse processRequest(BankingRequest request, String llmProvider) {
        log.info("Processing banking request with provider: {}", llmProvider);
        
        try {
            String intent = determineIntent(request, llmProvider);
            log.debug("Determined intent: {}", intent);
            
            return executeAction(request, intent, llmProvider);
        } catch (Exception e) {
            log.error("Error processing banking request", e);
            return new BankingResponse(
                    "I apologize, but I encountered an error processing your request: " + e.getMessage(),
                    null,
                    BankingResponse.ResponseStatus.ERROR,
                    llmProvider
            );
        }
    }

    String determineIntent(BankingRequest request, String llmProvider) {
        String prompt = String.format("""
                Analyze the following customer query and determine their intent.
                Respond with ONLY ONE of these intents: CHECK_BALANCE, VIEW_TRANSACTIONS, DEPOSIT, WITHDRAWAL, TRANSFER, ACCOUNT_INFO, GENERAL_INQUIRY
                
                Customer Query: %s
                Account Number: %s
                Context: %s
                
                Intent:""",
                request.getQuery(),
                request.getAccountNumber() != null ? request.getAccountNumber() : "Not provided",
                request.getContext() != null ? request.getContext() : "None"
        );

        String response = chatService.chat(prompt, llmProvider);
        return response.trim().toUpperCase();
    }

    private BankingResponse executeAction(BankingRequest request, String intent, String llmProvider) {
        return switch (intent) {
            case "CHECK_BALANCE" -> handleCheckBalance(request, llmProvider);
            case "VIEW_TRANSACTIONS" -> handleViewTransactions(request, llmProvider);
            case "ACCOUNT_INFO" -> handleAccountInfo(request, llmProvider);
            case "GENERAL_INQUIRY" -> handleGeneralInquiry(request, llmProvider);
            default -> handleGeneralInquiry(request, llmProvider);
        };
    }

    private BankingResponse handleCheckBalance(BankingRequest request, String llmProvider) {
        if (request.getAccountNumber() == null) {
            return new BankingResponse(
                    "To check your balance, please provide your account number.",
                    null,
                    BankingResponse.ResponseStatus.ERROR,
                    llmProvider
            );
        }

        Account account = accountService.findByAccountNumber(request.getAccountNumber())
                .orElse(null);

        if (account == null) {
            return new BankingResponse(
                    "Account not found. Please verify your account number.",
                    null,
                    BankingResponse.ResponseStatus.ERROR,
                    llmProvider
            );
        }

        String prompt = String.format("""
                Generate a friendly, natural response for a customer balance inquiry.
                
                Account Number: %s
                Account Type: %s
                Current Balance: %s %s
                Account Status: %s
                
                Provide a helpful response that includes the balance information in a conversational way.
                """,
                account.getAccountNumber(),
                account.getAccountType(),
                account.getBalance(),
                account.getCurrency(),
                account.getStatus()
        );

        String message = chatService.chat(prompt, llmProvider);
        return new BankingResponse(message, account, BankingResponse.ResponseStatus.SUCCESS, llmProvider);
    }

    private BankingResponse handleViewTransactions(BankingRequest request, String llmProvider) {
        if (request.getAccountNumber() == null) {
            return new BankingResponse(
                    "To view transactions, please provide your account number.",
                    null,
                    BankingResponse.ResponseStatus.ERROR,
                    llmProvider
            );
        }

        List<Transaction> transactions = transactionService.getTransactionHistory(request.getAccountNumber());

        if (transactions.isEmpty()) {
            return new BankingResponse(
                    "No transactions found for this account.",
                    transactions,
                    BankingResponse.ResponseStatus.SUCCESS,
                    llmProvider
            );
        }

        StringBuilder transactionSummary = new StringBuilder();
        transactions.stream().limit(10).forEach(t ->
            transactionSummary.append(String.format("- %s: %s %s %s on %s\n",
                    t.getType(),
                    t.getAmount(),
                    t.getCurrency(),
                    t.getDescription() != null ? "(" + t.getDescription() + ")" : "",
                    t.getTransactionDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
            ))
        );

        String prompt = String.format("""
                Generate a friendly summary of the customer's recent transactions.
                
                Account Number: %s
                Total Transactions: %d
                Recent Transactions (last 10):
                %s
                
                Provide a helpful summary in a conversational way.
                """,
                request.getAccountNumber(),
                transactions.size(),
                transactionSummary.toString()
        );

        String message = chatService.chat(prompt, llmProvider);
        return new BankingResponse(message, transactions, BankingResponse.ResponseStatus.SUCCESS, llmProvider);
    }

    private BankingResponse handleAccountInfo(BankingRequest request, String llmProvider) {
        if (request.getAccountNumber() == null) {
            return new BankingResponse(
                    "To view account information, please provide your account number.",
                    null,
                    BankingResponse.ResponseStatus.ERROR,
                    llmProvider
            );
        }

        Account account = accountService.findByAccountNumber(request.getAccountNumber())
                .orElse(null);

        if (account == null) {
            return new BankingResponse(
                    "Account not found. Please verify your account number.",
                    null,
                    BankingResponse.ResponseStatus.ERROR,
                    llmProvider
            );
        }

        String prompt = String.format("""
                Generate a comprehensive summary of the customer's account information.
                
                Account Number: %s
                Customer Name: %s
                Account Type: %s
                Balance: %s %s
                Status: %s
                Created: %s
                
                Provide a helpful summary in a conversational, professional manner.
                """,
                account.getAccountNumber(),
                account.getCustomerName(),
                account.getAccountType(),
                account.getBalance(),
                account.getCurrency(),
                account.getStatus(),
                account.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
        );

        String message = chatService.chat(prompt, llmProvider);
        return new BankingResponse(message, account, BankingResponse.ResponseStatus.SUCCESS, llmProvider);
    }

    private BankingResponse handleGeneralInquiry(BankingRequest request, String llmProvider) {
        String prompt = String.format("""
                You are a helpful banking assistant. Answer the following customer question:
                
                Question: %s
                Context: %s
                
                Provide a helpful, accurate, and professional response about banking services, policies, or general information.
                If the question requires account-specific information, politely ask for the account number.
                """,
                request.getQuery(),
                request.getContext() != null ? request.getContext() : "General banking inquiry"
        );

        String message = chatService.chat(prompt, llmProvider);
        return new BankingResponse(message, null, BankingResponse.ResponseStatus.SUCCESS, llmProvider);
    }
}
