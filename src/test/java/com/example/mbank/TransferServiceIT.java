package com.example.mbank;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.mbank.entity.Account;
import com.example.mbank.entity.User;
import com.example.mbank.repository.UserRepository;
import com.example.mbank.service.TransferService;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Tag("integration")
@SpringBootTest
@Testcontainers
class TransferServiceIT {

  @Container
  static PostgreSQLContainer<?> postgres =
      new PostgreSQLContainer<>("postgres:15-alpine");

  @DynamicPropertySource
  static void properties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", postgres::getJdbcUrl);
    registry.add("spring.datasource.username", postgres::getUsername);
    registry.add("spring.datasource.password", postgres::getPassword);
    registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
  }

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private TransferService transferService;

  private Long senderId;
  private Long recipientId;

  @BeforeEach
  @Transactional
  void setUp() {
    User sender = new User();
    sender.setName("sender");

    Account senderAccount = new Account();
    senderAccount.setBalance(BigDecimal.valueOf(100));
    senderAccount.setUser(sender);
    sender.setAccount(senderAccount);

    User recipient = new User();
    recipient.setName("recipient");

    Account recipientAccount = new Account();
    recipientAccount.setBalance(BigDecimal.valueOf(50));
    recipientAccount.setUser(recipient);
    recipient.setAccount(recipientAccount);

    userRepository.save(sender);
    userRepository.save(recipient);

    senderId = sender.getId();
    recipientId = recipient.getId();
  }

  @Test
  @Transactional
  void transferMoney_success_balancesAreUpdated() {
    // Act
    transferService.transferMoney("sender", recipientId, BigDecimal.valueOf(30));

    // Assert — БЕЗ clear()  Там проблемы с правильными связями, и очисткой кеша, изучать....
    User senderFromDb = userRepository.findById(senderId).orElseThrow();
    User recipientFromDb = userRepository.findById(recipientId).orElseThrow();

    assertThat(senderFromDb.getAccount().getBalance())
        .isEqualByComparingTo("70");

    assertThat(recipientFromDb.getAccount().getBalance())
        .isEqualByComparingTo("80");
  }
}



