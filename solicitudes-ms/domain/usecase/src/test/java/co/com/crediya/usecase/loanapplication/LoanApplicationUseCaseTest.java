package co.com.crediya.usecase.loanapplication;

import co.com.crediya.model.client.gateways.ClientGateway;
import co.com.crediya.model.exceptions.ClientNotFoundException;
import co.com.crediya.model.exceptions.ExternalServiceException;
import co.com.crediya.model.exceptions.ForbiddenOperationException;
import co.com.crediya.model.exceptions.ValidationException;
import co.com.crediya.model.loanapplication.LoanApplication;
import co.com.crediya.model.loanapplication.gateways.LoanApplicationRepository;
import co.com.crediya.model.loantype.LoanType;
import co.com.crediya.model.loantype.gateways.LoanTypeRepository;
import co.com.crediya.model.status.Status;
import co.com.crediya.model.status.gateways.StatusRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LoanApplicationUseCaseTest {

    private static final LoanType FREE_INVESTMENT = LoanType.builder()
            .id(1).name("LIBRE_INVERSION")
            .minAmount(new BigDecimal("1000000")).maxAmount(new BigDecimal("50000000"))
            .interestRate(new BigDecimal("24.00")).automaticValidation(true)
            .build();
    /** Document of the authenticated client, as read from the access token. */
    private static final String CLIENT_DOCUMENT = "1020304050";
    private static final Status PENDING = Status.builder().id(1).name(Status.PENDING_REVIEW).build();

    private LoanApplicationRepository loanApplicationRepository;
    private LoanTypeRepository loanTypeRepository;
    private StatusRepository statusRepository;
    private ClientGateway clientGateway;
    private LoanApplicationUseCase useCase;

    @BeforeEach
    void setUp() {
        loanApplicationRepository = mock(LoanApplicationRepository.class);
        loanTypeRepository = mock(LoanTypeRepository.class);
        statusRepository = mock(StatusRepository.class);
        clientGateway = mock(ClientGateway.class);
        useCase = new LoanApplicationUseCase(loanApplicationRepository, loanTypeRepository, statusRepository,
                clientGateway);

        when(loanTypeRepository.findById(1)).thenReturn(Optional.of(FREE_INVESTMENT));
        when(statusRepository.findByName(Status.PENDING_REVIEW)).thenReturn(Optional.of(PENDING));
        when(clientGateway.existsByDocumentNumber(anyString())).thenReturn(true);
        when(loanApplicationRepository.save(any(LoanApplication.class))).thenAnswer(inv ->
                inv.<LoanApplication>getArgument(0).toBuilder().id(10L).createdAt(LocalDateTime.now()).build());
    }

    private static LoanApplication validApplication() {
        return LoanApplication.builder()
                .documentNumber("1020304050")
                .amount(new BigDecimal("5000000"))
                .termMonths(24)
                .loanType(LoanType.builder().id(1).build())
                .build();
    }

    @Test
    void shouldRegisterApplicationWithPendingReviewStatus() {
        LoanApplication result = useCase.registerLoanApplication(validApplication(), CLIENT_DOCUMENT);

        assertEquals(10L, result.getId());
        assertEquals(Status.PENDING_REVIEW, result.getStatus().getName());
        assertEquals("LIBRE_INVERSION", result.getLoanType().getName());

        ArgumentCaptor<LoanApplication> captor = ArgumentCaptor.forClass(LoanApplication.class);
        verify(loanApplicationRepository).save(captor.capture());
        assertEquals(PENDING.getId(), captor.getValue().getStatus().getId());
        assertEquals(FREE_INVESTMENT.getId(), captor.getValue().getLoanType().getId());
        assertEquals(24, captor.getValue().getTermMonths());
    }

    @Test
    void shouldIgnoreClientProvidedIdAndStatus() {
        LoanApplication input = validApplication().toBuilder()
                .id(99L)
                .status(Status.builder().id(3).name("Aprobada").build())
                .documentNumber("  1020304050 ")
                .build();

        useCase.registerLoanApplication(input, CLIENT_DOCUMENT);

        ArgumentCaptor<LoanApplication> captor = ArgumentCaptor.forClass(LoanApplication.class);
        verify(loanApplicationRepository).save(captor.capture());
        assertNull(captor.getValue().getId());
        assertEquals(Status.PENDING_REVIEW, captor.getValue().getStatus().getName());
        assertEquals("1020304050", captor.getValue().getDocumentNumber());
        verify(clientGateway).existsByDocumentNumber("1020304050");
    }

    @Test
    void shouldReportAllMissingFields() {
        LoanApplication input = LoanApplication.builder().documentNumber(" ").build();

        ValidationException ex = assertThrows(ValidationException.class, () -> useCase.registerLoanApplication(input, CLIENT_DOCUMENT));

        assertEquals(4, ex.getErrors().size());
        assertTrue(ex.getErrors().contains("El campo documento_identidad es obligatorio"));
        assertTrue(ex.getErrors().contains("El campo monto es obligatorio"));
        assertTrue(ex.getErrors().contains("El campo plazo es obligatorio"));
        assertTrue(ex.getErrors().contains("El campo id_tipo_prestamo es obligatorio"));
        verify(loanTypeRepository, never()).findById(anyInt());
        verify(clientGateway, never()).existsByDocumentNumber(anyString());
        verify(loanApplicationRepository, never()).save(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1"})
    void shouldRejectNonPositiveAmount(String amount) {
        LoanApplication input = validApplication().toBuilder().amount(new BigDecimal(amount)).build();

        ValidationException ex = assertThrows(ValidationException.class, () -> useCase.registerLoanApplication(input, CLIENT_DOCUMENT));

        assertEquals("El campo monto debe ser mayor a 0", ex.getErrors().getFirst());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -12})
    void shouldRejectNonPositiveTerm(int term) {
        LoanApplication input = validApplication().toBuilder().termMonths(term).build();

        ValidationException ex = assertThrows(ValidationException.class, () -> useCase.registerLoanApplication(input, CLIENT_DOCUMENT));

        assertEquals("El campo plazo debe ser un número de meses mayor a 0", ex.getErrors().getFirst());
    }

    @Test
    void shouldRejectDocumentLongerThanLimit() {
        LoanApplication input = validApplication().toBuilder().documentNumber("1".repeat(21)).build();

        ValidationException ex = assertThrows(ValidationException.class, () -> useCase.registerLoanApplication(input, CLIENT_DOCUMENT));

        assertEquals("El campo documento_identidad no puede tener más de 20 caracteres", ex.getErrors().getFirst());
    }

    @Test
    void shouldRejectUnknownLoanType() {
        when(loanTypeRepository.findById(99)).thenReturn(Optional.empty());
        LoanApplication input = validApplication().toBuilder().loanType(LoanType.builder().id(99).build()).build();

        ValidationException ex = assertThrows(ValidationException.class, () -> useCase.registerLoanApplication(input, CLIENT_DOCUMENT));

        assertEquals("El campo id_tipo_prestamo no corresponde a un tipo de préstamo existente",
                ex.getErrors().getFirst());
        verify(clientGateway, never()).existsByDocumentNumber(anyString());
        verify(loanApplicationRepository, never()).save(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"999999.99", "50000000.01"})
    void shouldRejectAmountOutsideLoanTypeLimits(String amount) {
        LoanApplication input = validApplication().toBuilder().amount(new BigDecimal(amount)).build();

        ValidationException ex = assertThrows(ValidationException.class, () -> useCase.registerLoanApplication(input, CLIENT_DOCUMENT));

        assertEquals("El campo monto debe estar entre 1000000 y 50000000 para el tipo de préstamo LIBRE_INVERSION",
                ex.getErrors().getFirst());
        verify(loanApplicationRepository, never()).save(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"1000000", "50000000"})
    void shouldAcceptAmountAtLoanTypeLimits(String amount) {
        LoanApplication input = validApplication().toBuilder().amount(new BigDecimal(amount)).build();

        LoanApplication result = useCase.registerLoanApplication(input, CLIENT_DOCUMENT);

        assertEquals(10L, result.getId());
    }

    @Test
    void shouldRejectApplicationForAnotherPersonsDocument() {
        LoanApplication input = validApplication();

        ForbiddenOperationException ex = assertThrows(ForbiddenOperationException.class,
                () -> useCase.registerLoanApplication(input, "9999999999"));

        assertEquals(ForbiddenOperationException.CODE, ex.getCode());
        assertEquals("Solo puedes crear solicitudes de préstamo a tu nombre", ex.getMessage());
        verify(clientGateway, never()).existsByDocumentNumber(anyString());
        verify(loanApplicationRepository, never()).save(any());
    }

    @Test
    void shouldRejectApplicationWhenRequesterHasNoDocument() {
        LoanApplication input = validApplication();

        assertThrows(ForbiddenOperationException.class, () -> useCase.registerLoanApplication(input, null));
        verify(loanApplicationRepository, never()).save(any());
    }

    @Test
    void shouldValidateFieldsBeforeCheckingOwnership() {
        LoanApplication input = validApplication().toBuilder().documentNumber(null).build();

        assertThrows(ValidationException.class, () -> useCase.registerLoanApplication(input, CLIENT_DOCUMENT));
    }

    @Test
    void shouldRejectUnknownClient() {
        when(clientGateway.existsByDocumentNumber("1020304050")).thenReturn(false);
        LoanApplication input = validApplication();

        ClientNotFoundException ex = assertThrows(ClientNotFoundException.class,
                () -> useCase.registerLoanApplication(input, CLIENT_DOCUMENT));

        assertEquals(ClientNotFoundException.CODE, ex.getCode());
        verify(loanApplicationRepository, never()).save(any());
    }

    @Test
    void shouldPropagateAuthenticationServiceFailure() {
        when(clientGateway.existsByDocumentNumber(anyString()))
                .thenThrow(new ExternalServiceException("auth", "down", null));
        LoanApplication input = validApplication();

        assertThrows(ExternalServiceException.class, () -> useCase.registerLoanApplication(input, CLIENT_DOCUMENT));
        verify(loanApplicationRepository, never()).save(any());
    }

    @Test
    void shouldFailWhenInitialStatusIsMissing() {
        when(statusRepository.findByName(Status.PENDING_REVIEW)).thenReturn(Optional.empty());
        LoanApplication input = validApplication();

        assertThrows(IllegalStateException.class, () -> useCase.registerLoanApplication(input, CLIENT_DOCUMENT));
        verify(loanApplicationRepository, never()).save(any());
    }
}
