package io.galion.jackpot.application.service;

import io.galion.jackpot.application.model.CreateJackpotCommand;
import io.galion.jackpot.application.port.JackpotRepository;
import io.galion.jackpot.domain.exception.JackpotAlreadyExistsException;
import io.galion.jackpot.domain.exception.JackpotNotFoundException;
import io.galion.jackpot.domain.model.Jackpot;
import io.galion.jackpot.domain.model.JackpotConfiguration;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.util.List;

@Service
public class JackpotConfigurationService {

    private final JackpotRepository jackpots;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public JackpotConfigurationService(JackpotRepository jackpots, TransactionTemplate transaction, Clock clock) {
        this.jackpots = jackpots;
        this.transaction = transaction;
        this.clock = clock;
    }

    /** Two concurrent creations of the same id race on the primary key; the loser gets the conflict. */
    public Jackpot create(CreateJackpotCommand command) {
        try {
            return transaction.execute(status -> {
                if (jackpots.existsById(command.jackpotId())) {
                    throw new JackpotAlreadyExistsException(command.jackpotId());
                }
                return persist(command);
            });
        } catch (DataIntegrityViolationException raceLost) {
            throw new JackpotAlreadyExistsException(command.jackpotId());
        }
    }

    /** Creates the jackpot unless one with the same id exists; used for seeding. */
    @Transactional
    public void createIfAbsent(CreateJackpotCommand command) {
        if (!jackpots.existsById(command.jackpotId())) {
            persist(command);
        }
    }

    private Jackpot persist(CreateJackpotCommand command) {
        return jackpots.save(Jackpot.create(command.jackpotId(), command.configuration(), clock.instant()));
    }

    /** Schedules a configuration for the next cycle; the running cycle is not changed. */
    @Transactional
    public Jackpot scheduleConfiguration(String jackpotId, JackpotConfiguration next) {
        Jackpot jackpot = jackpots.findByIdForUpdate(jackpotId).orElseThrow(() -> new JackpotNotFoundException(jackpotId));
        jackpot.scheduleConfiguration(next, clock.instant());
        return jackpots.save(jackpot);
    }

    @Transactional(readOnly = true)
    public Jackpot get(String jackpotId) {
        return jackpots.findById(jackpotId).orElseThrow(() -> new JackpotNotFoundException(jackpotId));
    }

    @Transactional(readOnly = true)
    public List<Jackpot> list() {
        return jackpots.findAll();
    }
}
