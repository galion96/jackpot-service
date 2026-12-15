package io.galion.jackpot.domain.policy;

import java.math.BigDecimal;

public record PoolState(BigDecimal initialPool, BigDecimal currentPool) {

    public BigDecimal growth() {
        return currentPool.subtract(initialPool).max(BigDecimal.ZERO);
    }
}
