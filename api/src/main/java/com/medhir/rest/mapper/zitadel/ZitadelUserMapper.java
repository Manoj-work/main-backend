package com.medhir.rest.mapper.zitadel;

import com.medhir.rest.dto.EmployeeDTO;
import com.medhir.rest.dto.zitadel.HumanUserRequest;

public class ZitadelUserMapper {

    public static HumanUserRequest toZitadelRequest(EmployeeDTO employeeDTO) {
        // First name
        String firstName = employeeDTO.getFirstName();

        // Last name = middleName + lastName
        String lastName = ((employeeDTO.getMiddleName() != null ? employeeDTO.getMiddleName() + " " : "")
                + (employeeDTO.getLastName() != null ? employeeDTO.getLastName() : "")).trim();

        // Gender (directly mapped)
        String gender = employeeDTO.getGender();

        // Email
        String email = employeeDTO.getEmailPersonal();

        // Phone
        String phone = "+91" + employeeDTO.getPhone();

        // Initial password = First 3 chars of firstname + "@" + last 4 of phone
        String password = generateInitialPassword(employeeDTO);

        // Username = employeeId
        String username = employeeDTO.getEmployeeId();

        return HumanUserRequest.builder()
                .profile(HumanUserRequest.Profile.builder()
                        .firstName(firstName)
                        .lastName(lastName)
                        .gender(gender)
                        .build())
                .email(HumanUserRequest.Email.builder()
                        .email(email)
                        .emailVerified(true)
                        .build())
                .phone(HumanUserRequest.Phone.builder()
                        .phone(phone)
                        .phoneVerified(true)
                        .build())
                .initialPassword(password)
                .userName(username)
                .build();
    }

    private static String generateInitialPassword(EmployeeDTO employeeDTO) {
        String firstName = employeeDTO.getFirstName();
        String phone = employeeDTO.getPhone();

        String prefix = firstName.length() >= 3
                ? firstName.substring(0, 3)
                : firstName; // if less than 3 chars
        prefix = prefix.substring(0, 1).toUpperCase() + prefix.substring(1).toLowerCase();

        String last4 = phone.substring(phone.length() - 4);

        return prefix + "@" + last4;
    }
}
