package com.tour.dto;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import java.time.LocalDate;
import java.util.List;

public record OrderRequest(
    @NotNull Long productId,
    @Positive Integer quantity,
    @NotNull LocalDate travelDate,
    @NotNull @Valid List<PassengerDTO> passengers) {}
