package com.qls.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

public class LeaderboardEntry implements Comparable<LeaderboardEntry> {

    @JsonProperty("participant")
    private String participant;

    @JsonProperty("totalScore")
    private int totalScore;

    public LeaderboardEntry() {}

    public LeaderboardEntry(String participant, int totalScore) {
        this.participant = participant;
        this.totalScore = totalScore;
    }

    public String getParticipant() { return participant; }
    public int    getTotalScore()  { return totalScore; }

    public void setParticipant(String participant) { this.participant = participant; }
    public void setTotalScore(int totalScore)      { this.totalScore = totalScore; }

    @Override
    public int compareTo(LeaderboardEntry other) {

        int scoreCompare = Integer.compare(other.totalScore, this.totalScore);
        if (scoreCompare != 0) return scoreCompare;

        return this.participant.compareTo(other.participant);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        LeaderboardEntry that = (LeaderboardEntry) o;
        return totalScore == that.totalScore &&
               Objects.equals(participant, that.participant);
    }

    @Override
    public int hashCode() {
        return Objects.hash(participant, totalScore);
    }

    @Override
    public String toString() {
        return String.format("%-20s | %6d pts", participant, totalScore);
    }
}
