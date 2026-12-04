package com.dyma.Tennis;

import jakarta.validation.constraints.NotBlank;

public record UserCredentials(@NotBlank(message = "Login is Mandatory") String login, @NotBlank(message = "Password is mandatory") String password) { }
