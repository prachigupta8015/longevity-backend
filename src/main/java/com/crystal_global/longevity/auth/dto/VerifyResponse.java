package com.crystal_global.longevity.auth.dto;

/** A right code either signs the person in, or lets a new number sign up. */
public sealed interface VerifyResponse permits SessionResponse, RegistrationRequiredResponse {
}
