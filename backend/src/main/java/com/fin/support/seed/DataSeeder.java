package com.fin.support.seed;

import com.fin.support.entity.SupportTicket;
import com.fin.support.entity.SupportTicket.TicketCategory;
import com.fin.support.entity.SupportTicket.TicketPriority;
import com.fin.support.entity.SupportTicket.TicketStatus;
import com.fin.support.entity.TicketNote;
import com.fin.support.entity.Transaction;
import com.fin.support.entity.Transaction.TransactionStatus;
import com.fin.support.entity.Transaction.TransactionType;
import com.fin.support.entity.User;
import com.fin.support.repository.SupportTicketRepository;
import com.fin.support.repository.TicketNoteRepository;
import com.fin.support.repository.TransactionRepository;
import com.fin.support.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final SupportTicketRepository ticketRepository;
    private final TicketNoteRepository noteRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${seed.password:Fin@seed2026!}")
    private String seedPassword;

    @Value("${seed.enabled:true}")
    private boolean seedEnabled;

    @Override
    public void run(String... args) {
        if (!seedEnabled) {
            log.info("Seeding disabled — skipping");
            return;
        }
        log.info("=== Starting database seed ===");
        seedUsers();
        seedTransactions();
        seedTickets();
        seedNotes();
        log.info("=== Seed complete ===");
        log.info("Demo accounts (password: {}):", seedPassword);
        log.info("  customer : alice@fin.io");
        log.info("  agent    : bob.agent@fin.io");
        log.info("  manager  : carol.mgr@fin.io");
        log.info("  admin    : admin@fin.io");
        log.info("  guest    : eve.guest@fin.io");
        log.info("  chat-a   : chat-a@fin.io");
        log.info("  chat-b   : chat-b@fin.io");
    }

    private void seedUsers() {
        String hash = passwordEncoder.encode(seedPassword);

        upsertUser("fin-usr-001", "Alice Chen",      "alice@fin.io",        User.Role.customer, "https://i.pravatar.cc/150?u=fin-usr-001", hash);
        upsertUser("fin-usr-002", "Bob Kapoor",      "bob.agent@fin.io",    User.Role.agent,    "https://i.pravatar.cc/150?u=fin-usr-002", hash);
        upsertUser("fin-usr-003", "Carol Martinez",  "carol.mgr@fin.io",    User.Role.manager,  "https://i.pravatar.cc/150?u=fin-usr-003", hash);
        upsertUser("fin-usr-004", "David Osei",      "admin@fin.io",        User.Role.admin,    "https://i.pravatar.cc/150?u=fin-usr-004", hash);
        upsertUser("fin-usr-005", "Eve Tanaka",      "eve.guest@fin.io",    User.Role.guest,    "https://i.pravatar.cc/150?u=fin-usr-005", hash);
        upsertUser("fin-cha-001", "Chat Alpha",      "chat-a@fin.io",       User.Role.customer, "https://i.pravatar.cc/150?u=fin-cha-001", hash);
        upsertUser("fin-chb-001", "Chat Beta",       "chat-b@fin.io",       User.Role.customer, "https://i.pravatar.cc/150?u=fin-chb-001", hash);
    }

    private void upsertUser(String uid, String name, String email, User.Role role, String avatarUrl, String hash) {
        if (!userRepository.existsById(uid)) {
            userRepository.save(User.builder()
                    .uid(uid).name(name).email(email).role(role)
                    .passwordHash(hash).avatarUrl(avatarUrl).isActive(true)
                    .build());
            log.info("Seeded user: {} ({})", email, role);
        }
    }

    private void seedTransactions() {
        upsertTransaction("fin-txn-001", "fin-usr-001", "250.00",  "USD", TransactionType.debit,    TransactionStatus.completed,  "Netflix Subscription",         "REF-NF-2026-001", "https://picsum.photos/seed/fin-txn-001/64/64");
        upsertTransaction("fin-txn-002", "fin-usr-001", "1500.00", "USD", TransactionType.transfer,  TransactionStatus.pending,    "Wire Transfer to Savings",     "REF-WT-2026-002", "https://picsum.photos/seed/fin-txn-002/64/64");
        upsertTransaction("fin-txn-003", "fin-usr-001", "89.99",   "USD", TransactionType.debit,    TransactionStatus.failed,     "Online Purchase – TechMart",   "REF-TM-2026-003", "https://picsum.photos/seed/fin-txn-003/64/64");
        upsertTransaction("fin-txn-004", "fin-cha-001", "300.00",  "USD", TransactionType.credit,   TransactionStatus.processing, "Payroll Deposit",              "REF-PD-2026-004", "https://picsum.photos/seed/fin-txn-004/64/64");
        upsertTransaction("fin-txn-005", "fin-usr-001", "89.99",   "USD", TransactionType.refund,   TransactionStatus.refunded,   "Refund – TechMart dispute",    "REF-RF-2026-005", "https://picsum.photos/seed/fin-txn-005/64/64");
    }

    private void upsertTransaction(String id, String customerId, String amount, String currency,
                                   TransactionType type, TransactionStatus status,
                                   String description, String referenceCode, String imageUrl) {
        if (!transactionRepository.existsById(id)) {
            transactionRepository.save(Transaction.builder()
                    .id(id).customerId(customerId).amount(amount).currency(currency)
                    .type(type).status(status).description(description)
                    .referenceCode(referenceCode).imageUrl(imageUrl)
                    .build());
            log.info("Seeded transaction: {}", id);
        }
    }

    private void seedTickets() {
        upsertTicket("fin-tkt-001", "fin-usr-001", "Failed transaction not refunded",
                "A card payment of USD 89.99 to TechMart failed at checkout on 14 July, but the amount was still "
                + "debited from my account. The merchant confirms they never received it. I have attached the "
                + "receipt and the bank statement line. Please reverse the charge.",
                TicketCategory.transaction_dispute, TicketPriority.high,     TicketStatus.open,           null,          "fin-txn-003", "https://picsum.photos/seed/fin-tkt-001/400/300");
        upsertTicket("fin-tkt-002", "fin-usr-001", "Cannot log into mobile app",
                "Since updating the app I get \"invalid credentials\" on every sign-in attempt, though the same "
                + "email and password work fine on the web portal. Password reset emails arrive but do not change "
                + "the outcome. Device: iPhone 15, app version 2.4.1.",
                TicketCategory.account_access,      TicketPriority.medium,   TicketStatus.in_progress,    "fin-usr-002", null,          "https://picsum.photos/seed/fin-tkt-002/400/300");
        upsertTicket("fin-tkt-003", "fin-cha-001", "Suspicious charge on account",
                "There is a USD 1,500.00 wire transfer to an account I do not recognise, dated 18 July. I did not "
                + "authorise it and I still have my card. Please freeze the account, open a fraud investigation "
                + "and confirm whether any other transfers were attempted.",
                TicketCategory.fraud_report,        TicketPriority.critical, TicketStatus.pending_review, "fin-usr-002", "fin-txn-004", "https://picsum.photos/seed/fin-tkt-003/400/300");
        upsertTicket("fin-tkt-004", "fin-usr-001", "Wire transfer fee inquiry",
                "I was charged a USD 25.00 fee on an outgoing domestic wire, but the published schedule lists "
                + "domestic wires at USD 15.00. Could you clarify which fee applies and refund the difference if "
                + "the lower rate is correct?",
                TicketCategory.product_inquiry,     TicketPriority.low,      TicketStatus.resolved,       "fin-usr-002", "fin-txn-002", "https://picsum.photos/seed/fin-tkt-004/400/300");
        upsertTicket("fin-tkt-005", "fin-cha-001", "Duplicate charge on credit card",
                "The same USD 42.10 subscription charge posted twice on 11 July, roughly a minute apart, with two "
                + "different reference codes. I only authorised one. I cancelled this ticket after the merchant "
                + "refunded the duplicate directly.",
                TicketCategory.transaction_dispute, TicketPriority.high,     TicketStatus.cancelled,      null,          null,          "https://picsum.photos/seed/fin-tkt-005/400/300");
    }

    private void upsertTicket(String id, String customerId, String title, String description,
                               TicketCategory category, TicketPriority priority,
                               TicketStatus status, String agentId,
                               String txnId, String attachmentUrl) {
        if (!ticketRepository.existsById(id)) {
            ticketRepository.save(SupportTicket.builder()
                    .id(id).customerId(customerId).title(title).description(description)
                    .category(category).priority(priority).status(status)
                    .assignedAgentId(agentId).linkedTransactionId(txnId)
                    .attachmentUrl(attachmentUrl)
                    .build());
            log.info("Seeded ticket: {}", id);
        }
    }

    private void seedNotes() {
        upsertNote("fin-tkt-002", "fin-usr-002", "Investigated — password reset email sent. Monitoring.", true);
        upsertNote("fin-tkt-003", "fin-usr-002", "Transaction log pulled. Escalated to fraud team.", true);
        upsertNote("fin-tkt-004", "fin-usr-002", "Standard wire fee applies. No waiver criteria met. Closing.", false);
    }

    private void upsertNote(String ticketId, String authorId, String content, boolean isInternal) {
        if (!noteRepository.existsByTicketIdAndContent(ticketId, content)) {
            noteRepository.save(TicketNote.builder()
                    .ticketId(ticketId).authorId(authorId)
                    .content(content).isInternal(isInternal)
                    .build());
            log.info("Seeded note for ticket: {}", ticketId);
        }
    }
}
