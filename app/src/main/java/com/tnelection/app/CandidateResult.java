package com.tnelection.app;

public class CandidateResult {
    public final String name;
    public final String party;
    public final String partyShortName;
    public final int votes;
    public final boolean isWinning;
    public final int partyColor;

    public CandidateResult(String name, String party, String partyShortName,
                           int votes, boolean isWinning, int partyColor) {
        this.name = name;
        this.party = party;
        this.partyShortName = partyShortName;
        this.votes = votes;
        this.isWinning = isWinning;
        this.partyColor = partyColor;
    }
}
