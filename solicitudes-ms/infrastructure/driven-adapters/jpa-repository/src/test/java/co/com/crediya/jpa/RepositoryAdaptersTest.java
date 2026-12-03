package co.com.crediya.jpa;

import co.com.crediya.jpa.entity.LoanApplicationEntity;
import co.com.crediya.jpa.entity.LoanTypeEntity;
import co.com.crediya.jpa.entity.StatusEntity;
import co.com.crediya.model.loanapplication.LoanApplication;
import co.com.crediya.model.loantype.LoanType;
import co.com.crediya.model.status.Status;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RepositoryAdaptersTest {

    @Test
    void shouldSaveLoanApplicationUsingForeignKeys() {
        LoanApplicationJpaRepository repository = mock(LoanApplicationJpaRepository.class);
        LoanApplicationRepositoryAdapter adapter = new LoanApplicationRepositoryAdapter(repository);
        LocalDateTime createdAt = LocalDateTime.of(2026, 12, 3, 10, 0);
        when(repository.saveAndFlush(any(LoanApplicationEntity.class))).thenAnswer(inv -> {
            LoanApplicationEntity entity = inv.getArgument(0);
            assertNull(entity.getId());
            assertEquals("1020304050", entity.getDocumentNumber());
            assertEquals(2, entity.getLoanTypeId());
            assertEquals(1, entity.getStatusId());
            return entity.toBuilder().id(7L).createdAt(createdAt).build();
        });
        LoanType loanType = LoanType.builder().id(2).name("VEHICULO").build();
        Status status = Status.builder().id(1).name(Status.PENDING_REVIEW).build();

        LoanApplication result = adapter.save(LoanApplication.builder()
                .documentNumber("1020304050")
                .amount(new BigDecimal("20000000"))
                .termMonths(48)
                .loanType(loanType)
                .status(status)
                .build());

        assertEquals(7L, result.getId());
        assertEquals(createdAt, result.getCreatedAt());
        assertSame(loanType, result.getLoanType());
        assertSame(status, result.getStatus());
        assertEquals(48, result.getTermMonths());
    }

    @Test
    void shouldFindLoanTypeById() {
        LoanTypeJpaRepository repository = mock(LoanTypeJpaRepository.class);
        LoanTypeRepositoryAdapter adapter = new LoanTypeRepositoryAdapter(repository);
        when(repository.findById(1)).thenReturn(Optional.of(LoanTypeEntity.builder()
                .id(1).name("LIBRE_INVERSION")
                .minAmount(new BigDecimal("1000000")).maxAmount(new BigDecimal("50000000"))
                .interestRate(new BigDecimal("24.00")).automaticValidation(true)
                .build()));

        LoanType result = adapter.findById(1).orElseThrow();

        assertEquals("LIBRE_INVERSION", result.getName());
        assertEquals(new BigDecimal("50000000"), result.getMaxAmount());
        assertTrue(result.getAutomaticValidation());
        assertTrue(adapter.findById(99).isEmpty());
    }

    @Test
    void shouldFindStatusByName() {
        StatusJpaRepository repository = mock(StatusJpaRepository.class);
        StatusRepositoryAdapter adapter = new StatusRepositoryAdapter(repository);
        when(repository.findByName(Status.PENDING_REVIEW)).thenReturn(Optional.of(
                StatusEntity.builder().id(1).name(Status.PENDING_REVIEW).description("desc").build()));

        Status result = adapter.findByName(Status.PENDING_REVIEW).orElseThrow();

        assertEquals(1, result.getId());
        assertEquals("desc", result.getDescription());
        assertTrue(adapter.findByName("otro").isEmpty());
    }
}
