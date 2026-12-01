package com.evagainzarain.portfolio.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FotografiaTextoAlternativoRequest(@NotNull @Size(max = 300) String textoAlternativo) {
}