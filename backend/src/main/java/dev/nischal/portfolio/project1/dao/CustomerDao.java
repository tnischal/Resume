package dev.nischal.portfolio.project1.dao;

import dev.nischal.portfolio.project1.entity.Customer;
import dev.nischal.portfolio.project1.repo.CustomerRepository;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Repository
public class CustomerDao extends TrackedDao<Customer, CustomerRepository> {

    public CustomerDao(CustomerRepository repository, ChangeTracker tracker) {
        super(repository, tracker, "customers", "customer");
    }

    public Customer create(String name, String email, int accountAgeDays, String persona, String hint,
                           boolean vip, int startingTrust) {
        Customer c = new Customer();
        c.setName(name);
        c.setEmail(email);
        c.setPersona(persona);
        c.setPersonaHint(hint);
        c.setVip(vip);
        c.setTrustScore(startingTrust);
        c.setCreatedAt(Instant.now().minus(Duration.ofDays(accountAgeDays)));
        return insert(c);
    }

    public Customer setTrustScore(Customer c, int score) {
        return update(c, x -> x.setTrustScore(score));
    }

    /** Returns true if the flag actually changed. */
    public boolean setFlagged(Customer c, boolean flagged) {
        if (c.isFlagged() == flagged) return false;
        update(c, x -> x.setFlagged(flagged));
        return true;
    }

    /** Summarised purchase history from before the sandbox existed (seeding only). */
    public Customer setHistory(Customer c, int orders12m, int returns12m, int claims30d, int trustScore) {
        return update(c, x -> {
            x.setPastOrders12m(orders12m);
            x.setPastReturns12m(returns12m);
            x.setPastClaims30d(claims30d);
            x.setTrustScore(trustScore);
        });
    }

    public List<Customer> allById() {
        return repository.findAllByOrderByIdAsc();
    }

    public List<Customer> flagged() {
        return repository.findByFlaggedTrue();
    }

    public List<Customer> byPersona(String persona) {
        return repository.findByPersona(persona);
    }
}
