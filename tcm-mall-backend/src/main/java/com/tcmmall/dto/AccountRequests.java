package com.tcmmall.dto;

import jakarta.validation.constraints.*;
import java.util.List;

public final class AccountRequests {
    private AccountRequests() {}

    public record Login(@NotBlank @Size(max = 50) String username,
                        @NotBlank @Size(max = 72) String password) {}

    public record Register(@NotBlank @Size(min = 2, max = 50) @Pattern(regexp = "[^\\s]+") String username,
                           @NotBlank @Size(min = 6, max = 72) String password,
                           @Size(max = 50) String nickname, @Size(max = 20) String phone,
                           @Email @Size(max = 100) String email) {}

    public record Profile(@Size(max = 50) String nickname, @Size(max = 20) String phone,
                          @Email @Size(max = 100) String email, @Size(max = 255) String avatar) {}

    public record Password(@NotBlank @Size(max = 72) String oldPassword,
                           @NotBlank @Size(min = 6, max = 72) String newPassword) {}

    public record Status(@NotNull @Min(0) @Max(1) Integer status) {}

    public record AssignRoleRequest(@NotNull @Positive Long userId,
                                    @NotNull @Size(max = 200) List<@NotNull @Positive Long> roleIds) {}

    public record AssignPermissionRequest(@NotNull @Positive Long roleId,
                                          @NotNull @Size(max = 500) List<@NotNull @Positive Long> permissionIds) {}
}
