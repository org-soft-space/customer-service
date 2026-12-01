package org.softspace.customer.service.validation;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.openapitools.jackson.nullable.JsonNullable;
import org.softspace.customer.client.UserProfileClient;
import org.softspace.customer.client.dto.UserProfileClientResponse;
import org.softspace.customer.client.exception.CustomerTypeTransferException;
import org.softspace.customer.client.exception.UserProfileServiceUnavailableException;
import org.softspace.customer.dto.customer.request.CreateCustomerRequest;
import org.softspace.customer.dto.customer.request.UpdateCustomerRequest;
import org.softspace.customer.enums.CustomerType;
import org.softspace.customer.exception.ValidationException;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
@RequiredArgsConstructor
public class CustomerValidator {

    private final UserProfileClient userProfileClient;

    public static final String NO_ONE_FIELD_FOR_CONNECTION = "Must have one or both field to contact.";
    public static final String NO_ONE_FIELD_IN_OBJECT = "There is no one parameter.";

    // TODO: Дополнить логику: если Lead меняется на Customer и у него нет UserProfile выбросить
    //  соответствующее исключение.
    public void validateCreateCustomerRequest(CreateCustomerRequest createCustomerRequest) {

        if ((createCustomerRequest.email() == null || createCustomerRequest.email().isBlank())
                && (createCustomerRequest.phone() == null || createCustomerRequest.phone().isBlank())) {
            throw new ValidationException(
                    NO_ONE_FIELD_FOR_CONNECTION,
                    Map.of("fieldName", "email or phone")
            );
        }

        UUID userProfileGuid = createCustomerRequest.userProfileGuid();
        UUID responsibleManagerGuid = createCustomerRequest.responsibleManagerGuid();
        CustomerType customerType = createCustomerRequest.customerType();

        // Check user-profile guids
        validateUserProfileGuids(userProfileGuid, responsibleManagerGuid);

        // Check customerType transfer
        validateCustomerTypeTransfer(customerType, userProfileGuid);
    }

    public void validateUpdateCustomerRequest(
            UpdateCustomerRequest updateCustomerRequest,
            String actualEmail,
            String actualPhone
    ) {

        validateParameter(
                updateCustomerRequest.name(),
                name -> name == null || name.isBlank(),
                "name",
                "name must not be blank"
        );

        validateParameter(
                updateCustomerRequest.customerType(),
                customerType -> customerType == null,
                "customerType",
                "customer type must not be null"
        );

        JsonNullable<String> email = updateCustomerRequest.email();
        if (email.isPresent()) {
            actualEmail = email.get();
        }

        JsonNullable<String> phone = updateCustomerRequest.phone();
        if (phone.isPresent()) {
            actualPhone = phone.get();
        }

        if (StringUtils.isBlank(actualEmail) && StringUtils.isBlank(actualPhone)) {
            throw new ValidationException(
                    NO_ONE_FIELD_FOR_CONNECTION,
                    Map.of("cause", "Email or phone must be present")
            );
        }

        UUID userProfileGuid = updateCustomerRequest.userProfileGuid().orElse(null);
        UUID responsibleManagerGuid = updateCustomerRequest.responsibleManagerGuid().orElse(null);
        CustomerType customerType = updateCustomerRequest.customerType().orElse(null);

        // Check user-profile guids
        validateUserProfileGuids(userProfileGuid, responsibleManagerGuid);

        // Check customerType transfer
        validateCustomerTypeTransfer(customerType, userProfileGuid);

        if (!isOneParameter(updateCustomerRequest)) {
            throw new ValidationException(
                    NO_ONE_FIELD_IN_OBJECT,
                    Map.of()
            );
        }
    }

    private <T> void validateParameter(
            JsonNullable<T> value,
            Predicate<T> predicate,
            String fieldName,
            String reason
    ) {
        if (value == null || !value.isPresent()) {
            return;
        }
        boolean result = predicate.test(value.orElse(null));
        if (result) {
            throw new ValidationException(
                    "Validation error of field.",
                    Map.of(fieldName, reason)
            );
        }
    }

    private boolean isOneParameter(UpdateCustomerRequest updateCustomerRequest) {
        return (updateCustomerRequest.name().isPresent())
                || (updateCustomerRequest.surname().isPresent())
                || (updateCustomerRequest.middleName().isPresent())
                || (updateCustomerRequest.email().isPresent())
                || (updateCustomerRequest.phone().isPresent())
                || (updateCustomerRequest.customerType().isPresent())
                || (updateCustomerRequest.userProfileGuid().isPresent())
                || (updateCustomerRequest.responsibleManagerGuid().isPresent());
    }

    private void validateUserProfileGuids(UUID userProfileGuid, UUID responsibleManagerGuid) {

        Set<UUID> guids = Stream.of(userProfileGuid, responsibleManagerGuid)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        if (guids.isEmpty()) {
            return;
        }

        try {

            UserProfileClientResponse userProfileClientResponse = userProfileClient.checkExistence(guids);

            Set<UUID> guidsResponse = userProfileClientResponse.guids();
            if (!guids.equals(guidsResponse)) {
                Map<String, Object> errorDetails = new HashMap<>();
                if (userProfileGuid != null && !guidsResponse.contains(userProfileGuid)) {
                    errorDetails.put("userProfileGuid", userProfileGuid);
                }
                if (responsibleManagerGuid != null && !guidsResponse.contains(responsibleManagerGuid)) {
                    errorDetails.put("responsibleManagerGuid", responsibleManagerGuid);
                }
                throw new ValidationException(
                        "User-profile guids were not found",
                        errorDetails
                );
            }
        } catch (FeignException exception) {
            throw new UserProfileServiceUnavailableException(
                    "User profile service unavailable",
                    exception,
                    Map.of()
            );
        }
    }

    private void validateCustomerTypeTransfer(CustomerType customerType, UUID userProfileGuid) {
        // TODO: CustomerTypeTransferException
        if (customerType == CustomerType.CUSTOMER && userProfileGuid == null) {
            throw new CustomerTypeTransferException(
                    "Type Customer must have user-profile guid",
                    Map.of()
            );
        }
    }
}
