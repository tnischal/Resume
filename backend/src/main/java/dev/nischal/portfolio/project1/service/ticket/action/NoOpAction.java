package dev.nischal.portfolio.project1.service.ticket.action;

import dev.nischal.portfolio.project1.entity.Ticket;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/** Default when a ticket needs a reply but no system change. */
@Component
public class NoOpAction implements TicketAction {
    @Override
    public Set<String> codes() {
        return Set.of("NONE");
    }

    @Override
    public List<String> execute(Ticket ticket, String actor) {
        return List.of("No system action needed");
    }

    @Override
    public String customerReply(BigDecimal amount) {
        return "Thanks for your patience. Our team has resolved the issue on your order.";
    }
}
