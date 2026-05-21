package com.tnelection.app;

public class PartyResult {
    public final String partyName;
    public final String partyShortName;
    public final int won;
    public final int leading;
    public final int total;
    public final int color;

    public PartyResult(String partyName, String partyShortName, int won, int leading, int total, int color) {
        this.partyName = partyName;
        this.partyShortName = partyShortName;
        this.won = won;
        this.leading = leading;
        this.total = won + leading;
        this.color = color;
    }
}
