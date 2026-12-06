package com.autosalone.domain.models.discounts;

import java.math.BigDecimal;

import com.autosalone.domain.enums.DiscountType;

public interface DiscountStrategy {
    BigDecimal calculateDiscountAmount(BigDecimal subtotal);

    DiscountType getType();

    BigDecimal getValue();
}
