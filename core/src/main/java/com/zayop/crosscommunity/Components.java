package com.zayop.crosscommunity;

/**
 * The parts of a score, so anyone can redo the calculation.
 *
 * @param proximity      P, closeness of the subject (level of the closest common ancestor / 3; 1 for a shared topic)
 * @param contrast       C, difference of angle (from the link type)
 * @param balance        E, size balance (1 − size gap / 3)
 * @param novelty        N, novelty (1 if never crossed, else days since the last encounter / horizon, at most 1)
 * @param themeWeight    product of the two themes' weights
 * @param languageFactor 1 with a common language, else the settings' factor
 */
public record Components(double proximity, double contrast, double balance, double novelty,
                         double themeWeight, double languageFactor) {
}
