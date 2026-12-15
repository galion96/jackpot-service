package io.galion.jackpot.application.port;

public interface RandomSource {

    /** Uniform value in [0, 1). */
    double nextRoll();
}
