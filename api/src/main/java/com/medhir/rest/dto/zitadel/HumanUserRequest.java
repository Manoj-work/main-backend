package com.medhir.rest.dto.zitadel;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HumanUserRequest {

    private Profile profile;
    private Email email;
    private Phone phone;
    private String initialPassword;
    private String userName;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Profile {
        private String firstName;
        private String lastName;
        private String gender; // e.g. GENDER_MALE
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Email {
        private String email;
        
        @JsonProperty("isEmailVerified")
        private boolean emailVerified;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Phone {
        private String phone;
        
        @JsonProperty("isPhoneVerified")
        private boolean phoneVerified;
    }
}
