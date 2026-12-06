package com.autosalone.domain.enums;

import java.math.BigDecimal;

import com.autosalone.domain.models.discounts.DiscountStrategy;
import com.autosalone.domain.models.discounts.FixedAmountDiscountStrategy;
import com.autosalone.domain.models.discounts.NoDiscountStrategy;
import com.autosalone.domain.models.discounts.PercentageDiscountStrategy;

public enum DiscountType {

    FIXED {
        @Override
        public DiscountStrategy createStrategy(BigDecimal value) {
            return new FixedAmountDiscountStrategy(value);
        }
    },
    PERCENTAGE {
        @Override
        public DiscountStrategy createStrategy(BigDecimal value) {
            return new PercentageDiscountStrategy(value);
        }
    },
    NONE {
        @Override
        public DiscountStrategy createStrategy(BigDecimal value) {
            return new NoDiscountStrategy();
        }
    };

    public abstract DiscountStrategy createStrategy(BigDecimal value);
}