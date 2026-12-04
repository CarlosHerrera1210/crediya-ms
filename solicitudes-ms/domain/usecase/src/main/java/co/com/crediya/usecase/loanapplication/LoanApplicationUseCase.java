package co.com.crediya.usecase.loanapplication;

import co.com.crediya.model.client.gateways.ClientGateway;
import co.com.crediya.model.exceptions.ClientNotFoundException;
import co.com.crediya.model.exceptions.ForbiddenOperationException;
import co.com.crediya.model.exceptions.ValidationException;
import co.com.crediya.model.loanapplication.LoanApplication;
import co.com.crediya.model.loanapplication.gateways.LoanApplicationRepository;
import co.com.crediya.model.loantype.LoanType;
import co.com.crediya.model.loantype.gateways.LoanTypeRepository;
import co.com.crediya.model.status.Status;
import co.com.crediya.model.status.gateways.StatusRepository;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

@RequiredArgsConstructor
public class LoanApplicationUseCase {

    private static final Logger LOG = Logger.getLogger(LoanApplicationUseCase.class.getName());

    private final LoanApplicationRepository loanApplicationRepository;
    private final LoanTypeRepository loanTypeRepository;
    private final StatusRepository statusRepository;
    private final ClientGateway clientGateway;

    /**
     * @param application       the loan application to register
     * @param requesterDocument identity document of the authenticated client (taken from the access token);
     *                          a client may only apply for loans in his own name
     */
    public LoanApplication registerLoanApplication(LoanApplication application, String requesterDocument) {
        LoanApplication normalized = normalize(application);
        LOG.log(Level.INFO, "Iniciando registro de solicitud para el documento {0}", normalized.getDocumentNumber());

        LoanApplicationValidator.validateFields(normalized);
        ensureRequesterOwnsApplication(normalized.getDocumentNumber(), requesterDocument);

        LoanType loanType = loanTypeRepository.findById(normalized.getLoanType().getId())
                .orElseThrow(() -> {
                    LOG.log(Level.WARNING, "Solicitud rechazada: el tipo de prestamo {0} no existe",
                            normalized.getLoanType().getId());
                    return new ValidationException(
                            List.of("El campo id_tipo_prestamo no corresponde a un tipo de préstamo existente"));
                });

        LoanApplicationValidator.validateAmountForLoanType(normalized.getAmount(), loanType);

        if (!clientGateway.existsByDocumentNumber(normalized.getDocumentNumber())) {
            LOG.log(Level.WARNING, "Solicitud rechazada: no existe cliente con documento {0}",
                    normalized.getDocumentNumber());
            throw new ClientNotFoundException(normalized.getDocumentNumber());
        }

        Status initialStatus = statusRepository.findByName(Status.PENDING_REVIEW)
                .orElseThrow(() -> new IllegalStateException(
                        "No existe el estado inicial '" + Status.PENDING_REVIEW + "' en la base de datos"));

        LoanApplication saved = loanApplicationRepository.save(normalized.toBuilder()
                .loanType(loanType)
                .status(initialStatus)
                .build());
        LOG.log(Level.INFO, "Solicitud {0} registrada en estado {1}",
                new Object[]{saved.getId(), initialStatus.getName()});
        return saved;
    }

    private static void ensureRequesterOwnsApplication(String applicationDocument, String requesterDocument) {
        String requester = requesterDocument == null ? null : requesterDocument.trim();
        if (!Objects.equals(applicationDocument, requester)) {
            LOG.log(Level.WARNING, "Solicitud rechazada: el cliente autenticado (documento {0}) intento crear "
                    + "una solicitud para el documento {1}", new Object[]{requester, applicationDocument});
            throw new ForbiddenOperationException("Solo puedes crear solicitudes de préstamo a tu nombre");
        }
    }

    private static LoanApplication normalize(LoanApplication application) {
        String document = application.getDocumentNumber();
        return application.toBuilder()
                .id(null)
                .status(null)
                .createdAt(null)
                .documentNumber(document == null ? null : document.trim())
                .build();
    }
}
