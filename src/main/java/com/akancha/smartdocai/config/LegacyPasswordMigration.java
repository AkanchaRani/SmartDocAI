package com.akancha.smartdocai.config;

import com.akancha.smartdocai.repository.UserRepository;
import com.akancha.smartdocai.service.PasswordStorage;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class LegacyPasswordMigration implements ApplicationRunner {

    private final UserRepository users;
    private final PasswordStorage passwords;
    private final TransactionTemplate transactions;

    public LegacyPasswordMigration(UserRepository users, PasswordStorage passwords, TransactionTemplate transactions) {
        this.users = users;
        this.passwords = passwords;
        this.transactions = transactions;
    }

    @Override
    public void run(ApplicationArguments args) {
        while (Boolean.TRUE.equals(transactions.execute(status -> {
            var batch = users.findLegacyPasswords(PageRequest.of(0, 25));
            for (var user : batch) {
                user.setPassword(passwords.encode(user.getPassword()));
                user.setPasswordHashed(true);
            }
            return !batch.isEmpty();
        }))) {
            // Each committed batch can be skipped on restart.
        }
    }
}
