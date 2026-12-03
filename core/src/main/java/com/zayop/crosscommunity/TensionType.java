package com.zayop.crosscommunity;

/** What a link of the tension graph brings together. */
public enum TensionType {
    /** Two sides of the same game (Orange FC and Azur FC). Usual intensity 1. */
    RIVALRY,
    /** Two ways to love the same thing (SF books and SF films). Usual intensity 1. */
    COMPLEMENT,
    /** Two priorities that cross (gastronomy and nutrition). Usual intensity 2. */
    CONTRAST,
    /** Two positions on a public question (cycling and driving in town). Usual intensity 2. */
    DEBATE
}
