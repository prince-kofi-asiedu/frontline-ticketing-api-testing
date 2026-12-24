package com.frontline.tickets.config;

import com.frontline.tickets.model.Event;
import com.frontline.tickets.model.TicketType;
import com.frontline.tickets.repository.EventRepository;
import com.frontline.tickets.repository.TicketTypeRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SeedData {

    @Bean
    public CommandLineRunner seed(EventRepository events, TicketTypeRepository ticketTypes) {
        return args -> {
            Event highlifeNight = events.save(new Event(null, "Highlife Night", "Accra Arena",
                    LocalDateTime.of(2026, 12, 19, 20, 0)));
            ticketTypes.save(new TicketType(null, highlifeNight.id(), "General admission",
                    new BigDecimal("150.00"), 500));
            ticketTypes.save(new TicketType(null, highlifeNight.id(), "Early bird",
                    new BigDecimal("100.00"), 50));

            Event techInKumasi = events.save(new Event(null, "Tech in Kumasi", "Kumasi City Hall",
                    LocalDateTime.of(2027, 1, 23, 9, 0)));
            ticketTypes.save(new TicketType(null, techInKumasi.id(), "Conference pass",
                    new BigDecimal("300.00"), 5));
        };
    }
}
