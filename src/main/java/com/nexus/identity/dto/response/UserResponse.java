package com.nexus.identity.dto.response;

import com.nexus.identity.entity.Role;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserResponse {

    private UUID id;

    private String email;

    private Role role;

    private Boolean active;

    private LocalDateTime createdAt;
}