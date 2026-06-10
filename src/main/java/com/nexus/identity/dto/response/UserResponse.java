package com.nexus.identity.dto.response;

import com.nexus.identity.entity.Role;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserResponse {

    private Long id;

    private String email;

    private Role role;

    private Boolean active;

    private LocalDateTime createdAt;
}